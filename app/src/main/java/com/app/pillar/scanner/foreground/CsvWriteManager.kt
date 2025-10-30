package com.app.pillar.scanner.foreground

import android.content.Context
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.annotation.RequiresApi
import com.app.pillar.domain.model.CellScanResult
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
                writer?.write(csvHeader())
                writer?.newLine()
                writer?.flush()
                partIndex++
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }
    }

    private fun csvHeader(): String {
        return listOf(
            "session_id",
            "row_ts_iso",
            "brand",
            "model",
            "manufacturer",
            "os_version",
            "sdk_int",
            "type",
            "is_serving",
            "mcc",
            "mnc",
            "cid",
            "pci",
            "tac",
            "earfcn",
            "rsrp",
            "rsrq",
            "sinr",
            "rssi",
            "bandwidth",
            "operator",
            "latitude",
            "longitude",
            "accuracy_m"
        ).joinToString(",")
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun writeRecord(r: CellScanResult) {
        Log.i(context.packageName, "Start scanning write record bandwidth >>> ${r.cell.bandwidth}")

        lock.withLock {
            try {
                val row = buildRow(r)
                writer?.apply {
                    write(row)
                    newLine()
                    flush()
                }

                Log.i(context.packageName, "Scan Result >>> $row")
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildRow(r: CellScanResult): String {
        val iso = java.time.Instant.ofEpochMilli(r.timestampMillis).toString()
        val d = r.deviceInfo
        val c = r.cell
        val lat = r.location?.latitude?.toString() ?: ""
        val lon = r.location?.longitude?.toString() ?: ""
        val acc = r.locationAccuracyMeters?.toString() ?: ""
        return listOf(
            r.sessionId,
            iso,
            escape(d.brand),
            escape(d.model),
            escape(d.manufacturer),
            escape(d.osVersion),
            d.sdkInt.toString(),
            escape(c.type),
            c.isServing.toString(),
            c.mcc?.toString() ?: "",
            c.mnc?.toString() ?: "",
            c.cid?.toString() ?: "",
            c.pci?.toString() ?: "",
            c.tac?.toString() ?: "",
            c.earfcn?.toString() ?: "",
            c.rsrp?.toString() ?: "",
            c.rsrq?.toString() ?: "",
            c.sinr?.toString() ?: "",
            c.rssi?.toString() ?: "",
            c.bandwidth?.toString() ?: "",
            escape(c.operator),
            lat,
            lon,
            acc
        ).joinToString(",")
    }

    private fun escape(s: String?): String {
        if (s == null) return ""
        return s.replace(",", " ").replace("\n", " ").replace("\r", " ")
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
}