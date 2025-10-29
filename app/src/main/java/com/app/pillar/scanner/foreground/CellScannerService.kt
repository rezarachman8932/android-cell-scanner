package com.app.pillar.scanner.foreground

import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.annotation.RequiresApi
import com.app.pillar.domain.model.CellScanResult
import com.app.pillar.scanner.CellScanner
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File

class CellScannerService : Service(), KoinComponent {

    companion object {
        const val ACTION_START = "com.app.pillar.scanner.foreground.ACTION_START"
        const val ACTION_STOP = "com.app.pillar.scanner.foreground.ACTION_STOP"
        const val EXTRA_ROTATE_MS = "extra_rotate_ms"

        fun isRunning(context: Context): Boolean {
            val mgr = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            return mgr.getRunningServices(Int.MAX_VALUE).any {
                it.service.className == CellScannerService::class.java.name
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Injected components
    private val cellScanner: CellScanner by inject()
    private val locationProvider: LocationProvider by inject()
    private val deviceInfoCollector: DeviceInfoCollector by inject()
    private val uploadScheduler: UploadScheduler by inject()

    // Session-related
    private var sessionId: String = ""
    private var rotateMs: Long = 1 * 60 * 1000L // default: 1 minute
    private var isRunning = false

    // Runtime-created component
    private var csvWriterManager: CsvWriterManager? = null

    // Cached last towers
    private val _lastTowers = mutableListOf<CellScanResult>()

    // Reference to the scan job so we can cancel it directly
    private var scanJob: Job? = null
    private var locJob: Job? = null

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannel(this)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (!isRunning) {
                    if (intent.hasExtra(EXTRA_ROTATE_MS)) {
                        rotateMs = intent.getLongExtra(EXTRA_ROTATE_MS, rotateMs)
                        Log.i(packageName, "Get rotate parameter >>> $rotateMs")
                    }
                    startSession()
                }
            }
            ACTION_STOP -> stopSession()
        }

        return START_STICKY
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun startSession() {
        isRunning = true
        sessionId = System.currentTimeMillis().toString()

        Log.i(packageName, "Start scanning session with sessionId >>> $sessionId")
        Log.i(packageName, "Start scanning session with flag >>> $isRunning")

        // build new writer for this session
        csvWriterManager = CsvWriterManager(
            context = applicationContext,
            sessionId = sessionId,
            rotateIntervalMs = rotateMs
        ).apply {
            onFileClosed = { file ->
                //TODO
                // uploadScheduler.scheduleUpload(sessionId, file)
            }
        }

        // start foreground notification
        startForeground(
            NotificationHelper.NOTIFICATION_ID,
            NotificationHelper.buildForegroundNotification(this, sessionId, true)
        )

        Log.i(packageName, "Start scanning just created a notification...")

        val deviceInfo = deviceInfoCollector.collect()

        Log.i(packageName, "Start scanning device info >>> ${deviceInfo.toString()}")

        // launch scanning + location flows
        scope.launch(SupervisorJob() + Dispatchers.IO) {
            var latestLocation: LatLng? = null
            var latestAccuracy: Float? = null

            locJob = launch {
                locationProvider.locationFlow(1000L).collect { loc ->
                    latestLocation = LatLng(loc.latitude, loc.longitude)
                    latestAccuracy = loc.accuracy
                }
            }

            Log.i(packageName, "Start scanning latest location >>> $latestLocation")
            Log.i(packageName, "Start scanning latest accuracy >>> $latestAccuracy")

            scanJob = launch {
                Log.i(packageName, "Start scanning scan job launch...")
                cellScanner.scanFlow(1000L).collect { towers ->
                    val now = System.currentTimeMillis()
                    Log.i(packageName, "Start scanning scan towers...")
                    towers.forEach { ct ->
                        val result = CellScanResult(
                            sessionId = sessionId,
                            timestampMillis = now,
                            deviceInfo = deviceInfo,
                            cell = ct,
                            location = latestLocation,
                            locationAccuracyMeters = latestAccuracy
                        )

                        Log.i(packageName, "Start scanning scanned tower RSRP >>> ${result.cell.rsrp}")

                        csvWriterManager?.writeRecord(result)

                        synchronized(_lastTowers) {
                            _lastTowers.add(0, result)
                            if (_lastTowers.size > 1000) _lastTowers.removeAt(_lastTowers.size - 1)
                        }

                        Log.i(packageName, "Start scanning after synchronized...")

                        // TODO: broadcast or update shared repository
                    }
                }
            }

            locJob?.let { lj -> scanJob?.let { sj -> joinAll(lj, sj) } }
        }
    }

    private fun stopSession() {
        if (!isRunning) return
        isRunning = false

        scope.launch {
            try {
                scanJob?.cancelAndJoin()
                locJob?.cancelAndJoin()

                // finalize CSV and schedule upload
                val closedFile: File? = csvWriterManager?.closeAndReturnCurrent()
                if (closedFile != null) {
                    uploadScheduler.scheduleUpload(sessionId, closedFile)
                }

                uploadScheduler.cancelUploadsForSession(sessionId)
                csvWriterManager?.shutdown()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                stopForeground(true)
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            csvWriterManager?.shutdown()
            uploadScheduler.cancelUploadsForSession(sessionId)
        } catch (_: Exception) {}
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}