package com.app.pillar.scanner.foreground

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Environment
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.domain.model.scan.CellScanResult
import com.app.pillar.domain.model.scan.WcdmaInfo
import com.app.pillar.domain.repository.ConfigRepository
import com.app.pillar.ext.fmt
import com.app.pillar.helper.CsvHelper
import com.app.pillar.helper.SimInfoHelper
import com.app.pillar.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Manages a current CSV file for a session and rotates every rotateIntervalMs.
 * When a file is rotated/closed it invokes the onFileClosed callback with the closed file.
 */
class CsvWriterManager(
    private val context: Context,
    private val sessionId: String,
    private val rotateIntervalMs: Long = 1 * 60 * 1000L, // default 1 minute
    private val configRepository: ConfigRepository
) {
    private val lock = ReentrantLock()
    private var writer: BufferedWriter? = null
    private var currentFile: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var partIndex = 0
    private val lastValidScanPerSlot = mutableMapOf<Int, CellScanResult>()

    private val pendingPerSecond = mutableMapOf<Int, MutableMap<Long, CellScanResult>>()

    var onFileClosed: ((File) -> Unit)? = null

    init {
        openNewFile()
        if (rotateIntervalMs > 0) startRotationLoop()
    }

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    @RequiresApi(Build.VERSION_CODES.O)
    fun writeRecord(r: CellScanResult) {
        val mnc = r.network.mnc ?: return

        if (!SimInfoHelper.isSelectedOperatorMatched(context, (mnc))) {
            return
        }

        if (CsvHelper.isLongitudeLatitudeInvalid(r.location.latitude, r.location.longitude)) {
            return
        }

        val currentSecond = r.timestampMillis / 1000

        lock.withLock {
            val perMnc = pendingPerSecond.getOrPut(mnc) { mutableMapOf() }

            // ---- FLUSH PREVIOUS SECONDS ----
            val oldSeconds = perMnc.keys.filter { it < currentSecond }

            for (sec in oldSeconds) {
                val bestRecord = perMnc.remove(sec)
                if (bestRecord != null) {
                    writeRow(bestRecord)
                }
            }

            // ---- PREPARE CURRENT RECORD WITH ECI FALLBACK ----
            val recordToConsider =
                if (CsvHelper.isInvalidECI(r.lte.eci)) {
                    lastValidScanPerSlot[mnc]?.let { mergeWithPrevious(it, r) } ?: r
                } else {
                    r
                }

            val existing = perMnc[currentSecond]

            if (existing == null) {
                perMnc[currentSecond] = recordToConsider
            } else {
                if (isMoreComplete(recordToConsider, existing)) {
                    perMnc[currentSecond] = recordToConsider
                }
            }

            if (!CsvHelper.isInvalidECI(recordToConsider.lte.eci)) {
                lastValidScanPerSlot[mnc] = recordToConsider
            }
        }
    }

    fun rotateFile(): File? = lock.withLock {
        try {
            flushPendingBeforeClose()

            val closed = currentFile
            writer?.flush()
            writer?.close()
            writer = null
            currentFile = null

            if (closed != null && closed.exists()) {
                onFileClosed?.invoke(closed)
            }

            Thread.sleep(50)
            openNewFile()

            return closed
        } catch (t: Throwable) {
            t.printStackTrace()
            openNewFile()
            return null
        }
    }

    fun closeAndReturnCurrent(): File? = lock.withLock {
        try {
            flushPendingBeforeClose()

            writer?.flush()
            writer?.close()

            val closed = currentFile
            writer = null
            currentFile = null

            if (closed != null && closed.exists()) {
                onFileClosed?.invoke(closed)
            }

            return closed
        } catch (t: Throwable) {
            t.printStackTrace()
            return null
        }
    }

    fun shutdown() {
        lock.withLock {
            flushPendingBeforeClose()
        }

        scope.coroutineContext.cancel()
        closeAndReturnCurrent()
    }

    private fun isMoreComplete(a: CellScanResult, b: CellScanResult): Boolean {
        fun score(r: CellScanResult): Int {
            var s = 0

            if (!CsvHelper.isInvalidECI(r.lte.eci)) s++
            if (r.lte.pci != null) s++
            if (r.lte.earfcn != null) s++
            if (r.lte.enodeb != null) s++
            if (r.lte.ecellid != null) s++

            if (r.location.accuracyM != null) s++
            if (r.network.networkType != null) s++

            return s
        }

        return score(a) > score(b)
    }

    private fun writeRow(record: CellScanResult) {
        try {
            val row = record.toCsvRow()
            writer?.apply {
                write(row.joinToString(","))
                newLine()
                flush()
            }
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    private fun flushPendingBeforeClose() {
        pendingPerSecond.forEach { (_, map) ->
            map.values.forEach { writeRow(it) }
        }
        pendingPerSecond.clear()
    }

    private fun openNewFile() {
        lock.withLock {
            try {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    "scans"
                ).apply {
                    if (!exists()) mkdirs()
                }

                val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val name = "scan_${sessionId}_part${partIndex}_$ts.csv"
                val f = File(dir, name)

                writer?.flush()
                writer?.close()
                writer = BufferedWriter(FileWriter(f, true))

                currentFile = f

                writer?.apply {
                    val quotedHeaders =
                        CsvHelper.getHeaders().joinToString(",") { "\"$it\"" }
                    write(quotedHeaders)
                    newLine()
                    flush()
                }

                partIndex++
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }
    }

    private fun startRotationLoop() {
        scope.launch {
            while (isActive) {
                delay(rotateIntervalMs)
                if (!isActive) break
                rotateFile()
            }
        }
    }

    private fun CellScanResult.toCsvRow(): List<String> {
        val row = mutableListOf<String>()

        // TIME
        row.add(TimeFormatter.format(System.currentTimeMillis()))

        // LOCATION
        row.add(location.latitude.fmt())
        row.add(location.longitude.fmt())
        row.add(location.speedMs.fmt())
        row.add(location.altitudeM.fmt())
        row.add(location.accuracyM.fmt())
        row.add(location.isOutdoor.fmt())
        row.add(location.xPos) // already "-" default
        row.add(location.yPos)

        // APP / EVENT
        row.add(app.event)
        row.add(app.eventId)
        row.add(app.taskType)
        row.add(app.appDownMbps.fmt())
        row.add(app.appUpMbps.fmt())
        row.add(app.pingDelayMs.fmt())

        // NETWORK
        row.add(network.mcc.fmt())
        row.add(CsvHelper.addZeroPrefixMNC(network.mnc))
        row.add(network.operatorName.fmt())
        row.add(network.slotId.fmt())
        row.add(network.isDataSlot.fmt())
        row.add(network.networkType.fmt())
        row.add(network.wifiConnected.fmt())
        row.add(network.signalLevel.fmt())

        // LTE primary
        row.add(lte.tac.fmt())
        row.add(lte.pci.fmt())
        row.add(lte.eci.fmt())
        row.add(lte.enodeb.fmt())
        row.add(lte.ecellid.fmt())
        row.add(lte.earfcn.fmt())
        row.add(lte.lteBand.fmt())
        row.add(CsvHelper.convertNull(lte.rsrp))
        row.add(CsvHelper.convertNull(lte.rsrq))
        row.add(lte.sinr.fmt())
        row.add(lte.cqi.fmt())
        row.add(lte.nci.fmt())

        // NR primary
        row.add(nr.gnodeb.fmt())
        row.add(nr.gcellid.fmt())
        row.add(nr.nrTac.fmt())
        row.add(nr.nrArfcn.fmt())
        row.add(nr.nrBand.fmt())
        row.add(nr.nrPci.fmt())
        row.add(CsvHelper.convertNull(nr.ssRsrp))
        row.add(CsvHelper.convertNull(nr.ssRsrq))
        row.add(nr.ssSinr.fmt())

        // LTE neighbors: up to 12 sets
        for (i in 0 until 12) {
            val n = neighbors.lte.getOrNull(i)
            row.add(n?.earfcn.fmt())
            row.add(n?.band.fmt())
            row.add(n?.pci.fmt())
            row.add(n?.rsrp.fmt())
            row.add(n?.rsrq.fmt())
        }

        // NR neighbors: up to 12 sets (6 fields each)
        for (i in 0 until 12) {
            val n = neighbors.nr.getOrNull(i)
            row.add(n?.arfcn.fmt())
            row.add(n?.band.fmt())
            row.add(n?.pci.fmt())
            row.add(n?.rsrp.fmt())
            row.add(n?.rsrq.fmt())
            row.add(n?.sinr.fmt())
        }

        // GSM primary
        row.add(gsm.lac.fmt())
        row.add(gsm.ci.fmt())
        row.add(gsm.rxLev.fmt())
        row.add(gsm.arfcn.fmt())
        row.add(gsm.gsmBand.fmt())
        row.add(gsm.bsic.fmt())

        // GSM neighbors up to 6 (6 cols each)
        for (i in 0 until 6) {
            val n = neighbors.gsm.getOrNull(i)
            row.add(n?.lac.fmt())
            row.add(n?.ci.fmt())
            row.add(n?.arfcn.fmt())
            row.add(n?.band.fmt())
            row.add(n?.bsic.fmt())
            row.add(n?.rxlev.fmt())
        }

        // WCDMA
        row.add(wcdmaLacOr(gsm = this.wcdma).fmt()) // uses wcdma or placeholder
        row.add(this.wcdma.ci.fmt())
        row.add(this.wcdma.band.fmt())
        row.add(this.wcdma.rscp.fmt())
        row.add(this.wcdma.psc.fmt())
        row.add(this.wcdma.uarfcn.fmt())

        // CDMA
        row.add(this.cdma.nid.fmt())
        row.add(this.cdma.bid.fmt())
        row.add(this.cdma.sid.fmt())
        row.add(this.cdma.cdmaDbm.fmt())
        row.add(this.cdma.evdoDbm.fmt())
        row.add(this.cdma.cdmaEcio.fmt())
        row.add(this.cdma.evdoEcio.fmt())

        // Battery & device
        row.add(this.battery.batteryPercent.fmt())
        row.add(this.battery.batteryTemperature.fmt())
        row.add(this.battery.batteryHealth.fmt())
        row.add(this.device.deviceModel.fmt())
        row.add(this.device.deviceId.fmt())
        configRepository.getSessionId()?.let { row.add(it) }

        return row
    }

    private fun wcdmaLacOr(gsm: WcdmaInfo): Any? {
        return gsm.lac
    }

    private fun mergeWithPrevious(
        previous: CellScanResult,
        current: CellScanResult
    ): CellScanResult {
        return previous.copy(
            timestampMillis = current.timestampMillis,

            lte = previous.lte.copy(
                eci = current.lte.eci,
                pci = current.lte.pci,
                earfcn = current.lte.earfcn,
                enodeb = current.lte.enodeb,
                ecellid = current.lte.ecellid
            ),

            // Always take latest dynamic / volatile fields
            location = current.location,
            app = current.app,
            battery = current.battery,
            network = current.network, // update this if we want get real network info (LTE / GPS)

            // Neighbor cells should be fresh
            neighbors = current.neighbors,

            // NR, GSM, WCDMA, CDMA can be taken from current
            nr = current.nr,
            gsm = current.gsm,
            wcdma = current.wcdma,
            cdma = current.cdma
        )
    }
}