package com.app.pillar.scanner.foreground

import android.Manifest
import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.broadcast.ScanResultBroadcaster
import com.app.pillar.domain.model.scan.AppMetrics
import com.app.pillar.domain.model.scan.BatteryInfo
import com.app.pillar.domain.model.scan.CdmaInfo
import com.app.pillar.domain.model.scan.CellScanResult
import com.app.pillar.domain.model.scan.DeviceInfo
import com.app.pillar.domain.model.scan.LocationInfo
import com.app.pillar.domain.model.scan.NetworkInfo
import com.app.pillar.domain.model.scan.TimedLocation
import com.app.pillar.domain.repository.ConfigRepository
import com.app.pillar.scanner.CellScanner
import com.app.pillar.scanner.collector.BatteryInfoCollector
import com.app.pillar.scanner.collector.DeviceInfoCollector
import com.app.pillar.scanner.collector.NetworkInfoCollector
import com.app.pillar.scanner.handler.SimScanHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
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
    private val batteryInfoCollector: BatteryInfoCollector by inject()
    private val networkInfoCollector: NetworkInfoCollector by inject()
    private val uploadScheduler: UploadScheduler by inject()
    private val configRepository: ConfigRepository by inject()
    private val simScanHandler: SimScanHandler by inject()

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

    private val locationBuffer = ArrayDeque<TimedLocation>(20)
    private val locationLock = Any()

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannel(this)

        uploadScheduler.setUploadListener(object : UploadScheduler.UploadListener {
            override fun onProgress(file: File, progress: Int) {
                Log.i(packageName, "Upload progress for ${file.name}: $progress%")
            }

            override fun onSuccess(file: File) {
                Log.i(packageName, "Upload succeeded for ${file.name}")
            }

            override fun onFailure(file: File, reason: String?) {
                Log.e(packageName, "Upload failed for ${file.name}: $reason")
            }
        })
    }

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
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

    private fun resolveLocationForScan(scanTime: Long): Location? {
        synchronized(locationLock) {
            return locationBuffer
                .filter { scanTime - it.receivedAt <= 3_000 } // freshness gate
                .map { it.location }
                .firstOrNull { it.accuracy <= 50f } // accuracy gate
        }
    }

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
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
            rotateIntervalMs = rotateMs,
            configRepository = configRepository
        ).apply {
            onFileClosed = { file ->
                 uploadScheduler.scheduleUpload(sessionId, file)
            }
        }

        // start foreground notification
        startForeground(
            NotificationHelper.NOTIFICATION_ID,
            NotificationHelper.buildForegroundNotification(this, sessionId, true)
        )

        Log.i(packageName, "Start scanning just created a notification...")

        val deviceInfo = deviceInfoCollector.collect()
        val batteryInfo = batteryInfoCollector.collect()
        val networkInfo = networkInfoCollector.collect()

        val isMultipleSim = try { configRepository.isSimModeMultiple() } catch (_: Exception) { false }
        Log.i(packageName, "Start scanning multi-sim flag >>> $isMultipleSim")

        // launch scanning + location flows
        scope.launch(SupervisorJob() + Dispatchers.IO) {
//            var latestLocation: Location? = null
//            var latestLatLng: LatLng? = null
//            var latestAccuracy: Float? = null

            locJob = launch {
//                locationProvider.locationFlow(1000).collect { loc ->
//                    latestLocation = loc
//                    latestLatLng = LatLng(loc.latitude, loc.longitude)
//                    latestAccuracy = loc.accuracy
//                }
                locationProvider.locationFlow(2_000).collect { loc ->
                    val now = System.currentTimeMillis()
                    synchronized(locationLock) {
                        locationBuffer.addLast(TimedLocation(loc, now))
                        if (locationBuffer.size > 20) {
                            locationBuffer.removeFirst()
                        }
                    }
                }
            }

//            Log.i(packageName, "Start scanning latest location >>> $latestLocation")
//            Log.i(packageName, "Start scanning latest accuracy >>> $latestAccuracy")

            scanJob = launch {
                Log.i(packageName, "Start scanning scan job launch...")
                cellScanner.scanFlow(1000).collect { towers ->
                    val now = System.currentTimeMillis()

                    Log.i(packageName, "Start scanning scan towers...")

                    val battery = BatteryInfo(
                        batteryPercent = batteryInfo.batteryPercent,
                        batteryTemperature = batteryInfo.batteryTemperature,
                        batteryHealth = batteryInfo.batteryHealth
                    )

                    val device = DeviceInfo(
                        deviceModel = deviceInfo.deviceModel ?: "-",
                        deviceId = deviceInfo.deviceId ?: "-"
                    )

                    val network = NetworkInfo(
                        mcc = null,
                        mnc = null,
                        operatorName = null,
                        networkType = null,
                        wifiConnected = networkInfo.wifiConnected,
                        signalLevel = null
                    )

                    val scanTime = System.currentTimeMillis()
                    val resolvedLoc = resolveLocationForScan(scanTime)
                    val locInfo = LocationInfo(
//                        latitude = latestLatLng?.latitude ?: latestLocation?.latitude,
//                        longitude = latestLatLng?.longitude ?: latestLocation?.longitude,
//                        speedMs = latestLocation?.speed?.toDouble(),
//                        altitudeM = latestLocation?.altitude,
//                        accuracyM = latestAccuracy?.toDouble(),
//                        isOutdoor = latestLocation?.let { loc -> loc.accuracy < 8 && loc.provider == LocationManager.GPS_PROVIDER }
                        latitude = resolvedLoc?.latitude,
                        longitude = resolvedLoc?.longitude,
                        speedMs = resolvedLoc?.speed?.toDouble(),
                        altitudeM = resolvedLoc?.altitude,
                        accuracyM = resolvedLoc?.accuracy?.toDouble(),
                        isOutdoor = resolvedLoc?.let {
                            it.provider == LocationManager.GPS_PROVIDER && it.accuracy < 10
                        }
                    )

                    val result = CellScanResult(
                        timestampMillis = now,
                        location = locInfo,
                        app = AppMetrics(),
                        network = network,
                        cdma = CdmaInfo(),
                        battery = battery,
                        device = device
                    )

                    // Multi or single SIM handling via SimScanHandler
                    val rowsToWrite: List<CellScanResult> = try {
                        simScanHandler.handleScan(isMultipleSim, result)
                    } catch (t: Throwable) {
                        Log.e(packageName, "SimScanHandler failed: ${t.message}")
                        listOf(result)
                    }

                    // Write each resulting row to CSV & update in-memory cache
                    rowsToWrite.forEach { row ->
                        csvWriterManager?.writeRecord(row)

                        synchronized(_lastTowers) {
                            _lastTowers.add(0, row)
                            if (_lastTowers.size > 1000) _lastTowers.removeAt(_lastTowers.size - 1)
                        }

                        ScanResultBroadcaster.emit(row)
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