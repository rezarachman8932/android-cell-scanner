package com.app.pillar.scanner.foreground

import android.content.Context
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.annotation.RequiresApi
import com.app.pillar.domain.model.scan.CellScanResult
import com.app.pillar.domain.model.scan.WcdmaInfo
import com.app.pillar.helper.CsvHelper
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
) {
    private val lock = ReentrantLock()
    private var writer: BufferedWriter? = null
    private var currentFile: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var partIndex = 0

    var onFileClosed: ((File) -> Unit)? = null

    init {
        openNewFile()
        if (rotateIntervalMs > 0) startRotationLoop()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun writeRecord(r: CellScanResult) {
        val skipRecord =
            r.lte.eci == null ||
                    r.lte.eci == Long.MAX_VALUE ||
                    r.lte.eci == Int.MAX_VALUE.toLong()
        if (skipRecord) {
            return
        }

        if (r.location.latitude == null || r.location.longitude == null) {
            Log.i(context.packageName, "Skipping write — location not yet available")
            return
        }

        lock.withLock {
            try {
                val row = r.toCsvRow()
                writer?.apply {
                    write(row.joinToString(","))
                    newLine()
                    flush()
                }

                Log.i(context.packageName, "Scan Result >>> $row")
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }
    }

    fun rotateFile(): File? = lock.withLock {
        try {
            val closed = currentFile
            writer?.flush()
            writer?.close()
            writer = null
            currentFile = null

            // notify closed file if exist
            if (closed != null && closed.exists()) {
                onFileClosed?.invoke(closed)
            }

            // short pause to ensure filesystem flushed on some OEMs
            Thread.sleep(50)

            // open a new one
            openNewFile()

            return closed
        } catch (t: Throwable) {
            t.printStackTrace()

            // still try to open new writer
            openNewFile()

            return null
        }
    }

    fun closeAndReturnCurrent(): File? = lock.withLock {
        try {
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
        scope.coroutineContext.cancel()
        closeAndReturnCurrent()
    }

    private fun openNewFile() {
        lock.withLock {
            try {
                Log.i(context.packageName, "Start scanning open new file interval >>> $rotateIntervalMs")

                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "scans").apply {
                    if (!exists()) mkdirs()
                }

                val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val name = "scan_${sessionId}_part${partIndex}_$ts.csv"
                val f = File(dir, name)

                Log.i(context.packageName, "Start scanning open new file name >>> $name + ${System.currentTimeMillis()}")
                Log.i(context.packageName, "Start scanning open new file directory >>> $dir")

                writer?.flush()
                writer?.close()
                writer = BufferedWriter(FileWriter(f, true))

                currentFile = f

                // write header on new file (quoted headers)
                writer?.apply {
                    val quotedHeaders = CsvHelper.getHeaders().joinToString(",") { "\"$it\"" }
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

    private fun Any?.fmt(): String {
        return when (this) {
            null -> "-"
            // ----- INT -----
            is Int -> if (this == Int.MAX_VALUE || this < 0) "-" else this.toString()
            // ----- LONG -----
            is Long -> {
                // Android modem sometimes returns Int.MAX_VALUE (2147483647) even for Long fields.
                if (this == Long.MAX_VALUE || this == Int.MAX_VALUE.toLong() || this < 0) "-"
                else this.toString()
            }
            // ----- FLOAT -----
            is Float -> if (this.isNaN() || this == Float.MAX_VALUE) "-" else this.toString()
            // ----- DOUBLE -----
            is Double -> if (this.isNaN() || this == Double.MAX_VALUE) "-" else this.toString()
            // ----- STRING -----
            is String -> {
                val clean = this.trim()
                when {
                    clean.isEmpty() -> "-"
                    clean == Int.MAX_VALUE.toString() -> "-"
                    clean == Float.MAX_VALUE.toString() -> "-"
                    clean == Double.MAX_VALUE.toString() -> "-"
                    clean == Long.MAX_VALUE.toString() -> "-"
                    clean.equals("null", ignoreCase = true) -> "-"
                    else -> clean.replace(",", " ")
                }
            }
            // ----- BOOLEAN -----
            is Boolean -> this.toString()
            // ----- FALLBACK -----
            else -> this.toString().ifBlank { "-" }
        }
    }

    private fun convertNull(number: Int?): String {
        return number?.toString() ?: "-"
    }

    private fun addZeroPrefixMNC(mnc: Int?): String {
        mnc?.let { it ->
            if (mnc < 10) {
                val newFormat = "0" + mnc.fmt()
                return newFormat
            }
        }
        return mnc.fmt()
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
        row.add(addZeroPrefixMNC(network.mnc))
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
        row.add(convertNull(lte.rsrp))
        row.add(convertNull(lte.rsrq))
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
        row.add(convertNull(nr.ssRsrp))
        row.add(convertNull(nr.ssRsrq))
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

        return row
    }

    private fun wcdmaLacOr(gsm: WcdmaInfo): Any? {
        return gsm.lac
    }
}