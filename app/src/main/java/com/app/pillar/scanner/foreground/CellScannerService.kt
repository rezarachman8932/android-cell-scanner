package com.app.pillar.scanner.foreground

import android.Manifest
import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.DeadObjectException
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
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.util.concurrent.Executors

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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val scanDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private var lastGoodLocation: Location? = null
    private var lastLocationTime: Long = 0L

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannel(this)

        uploadScheduler.setUploadListener(object : UploadScheduler.UploadListener {
            override fun onProgress(file: File, progress: Int) {
                Log.i(packageName, " CELL_SCANNER_SERVICE ON PROGRESS >>> ${file.name}")
            }
            override fun onSuccess(file: File) {
                Log.i(packageName, " CELL_SCANNER_SERVICE ON SUCCESS >>> ${file.name}")
            }
            override fun onFailure(file: File, reason: String?) {
                Log.i(packageName, " CELL_SCANNER_SERVICE ON FAILURE >>> ${file.name}")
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
                    }
                    startSession()
                }
            }
            ACTION_STOP -> stopSession()
        }

        return START_STICKY
    }

//    private fun resolveLocationForScan(scanTime: Long): Location? {
//        synchronized(locationLock) {
//            return locationBuffer
//                .filter { scanTime - it.receivedAt <= 3_000 } // freshness gate
//                .map { it.location }
//                .firstOrNull { it.accuracy <= 50f } // accuracy gate
//        }
//    }

    private fun resolveLocationForScan(scanTime: Long): Location? {
        synchronized(locationLock) {
            val fresh = locationBuffer
                .lastOrNull {
                    scanTime - it.receivedAt <= 3_000 && it.location.accuracy <= 50f
                }
                ?.location

            if (fresh != null) {
                lastGoodLocation = fresh
                lastLocationTime = scanTime
                return fresh
            }

            if (lastGoodLocation != null &&
                scanTime - lastLocationTime <= 15_000
            ) {
                return lastGoodLocation
            }

            return null
        }
    }

    private fun predictLocation(now: Long): Location? {
        val last = lastGoodLocation ?: return null
        val dtSec = (now - lastLocationTime) / 1000.0
        if (dtSec <= 0) return last

        val speed = last.speed
        if (speed <= 0f || !last.hasBearing()) return last

        val distance = speed * dtSec
        val result = Location(last)

        SphericalUtil.computeOffset(
            LatLng(last.latitude, last.longitude),
            distance,
            last.bearing.toDouble()
        ).also {
            result.latitude = it.latitude
            result.longitude = it.longitude
        }

        result.accuracy = last.accuracy + (dtSec * 2).toFloat() // drift growth

        return result
    }

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    @RequiresApi(Build.VERSION_CODES.S)
    private fun startSession() {
        isRunning = true
        sessionId = System.currentTimeMillis().toString()

        // Build new writer for this session
        csvWriterManager = CsvWriterManager(
            context = applicationContext,
            sessionId = sessionId,
            rotateIntervalMs = rotateMs,
            configRepository = configRepository
        ).apply {
            onFileClosed = { file -> uploadScheduler.scheduleUpload(sessionId, file) }
        }

        // Start foreground notification
        startForeground(
            NotificationHelper.NOTIFICATION_ID,
            NotificationHelper.buildForegroundNotification(this, sessionId, true)
        )

        val deviceInfo = deviceInfoCollector.collect()
        val batteryInfo = batteryInfoCollector.collect()
        val networkInfo = networkInfoCollector.collect()

        val isMultipleSim = try { configRepository.isSimModeMultiple() } catch (_: Exception) { false }

        // Launch scanning + location flows
        scope.launch {
            locJob = launch {
                locationProvider.locationFlow(2_000).collect { loc ->
                    val now = System.currentTimeMillis()
                    synchronized(locationLock) {
                        locationBuffer.addLast(TimedLocation(loc, now))
                        if (locationBuffer.size > 20) {
                            locationBuffer.removeFirst()
                        }
                    }
                    if (loc.accuracy <= 50f) {
                        lastGoodLocation = loc
                        lastLocationTime = now
                    }
                }
            }

            scanJob = launch(scanDispatcher) {
                cellScanner.scanFlow(1000).collect { towers ->
                    try {
                        val now = System.currentTimeMillis()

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

                        val resolvedLoc = resolveLocationForScan(now)
                            ?: predictLocation(now)
                        val locInfo = LocationInfo(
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
                    } catch (e: SecurityException) {
                        e.printStackTrace()
                    } catch (e: DeadObjectException) {
                        e.printStackTrace()
                    } catch (t: Throwable) {
                        t.printStackTrace()
                    }
                }
            }
        }
    }

    private fun stopSession() {
        if (!isRunning) return
        isRunning = false

        scope.launch {
            try {
                scanJob?.cancel()
                locJob?.cancel()

                // Finalize CSV and schedule upload
                val closedFile: File? = csvWriterManager?.closeAndReturnCurrent()
                if (closedFile != null) {
                    uploadScheduler.scheduleUpload(sessionId, closedFile)
                }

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
            scanDispatcher.close()
        } catch (_: Exception) {}
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}