package com.app.pillar.scanner.foreground

import android.Manifest
import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.domain.model.AppMetrics
import com.app.pillar.domain.model.BatteryInfo
import com.app.pillar.domain.model.CdmaInfo
import com.app.pillar.domain.model.CellScanResult
import com.app.pillar.domain.model.DeviceInfo
import com.app.pillar.domain.model.GsmInfo
import com.app.pillar.domain.model.GsmNeighbor
import com.app.pillar.domain.model.LocationInfo
import com.app.pillar.domain.model.LteInfo
import com.app.pillar.domain.model.LteNeighbor
import com.app.pillar.domain.model.NeighborInfo
import com.app.pillar.domain.model.NetworkInfo
import com.app.pillar.domain.model.NrInfo
import com.app.pillar.domain.model.NrNeighbor
import com.app.pillar.domain.model.WcdmaInfo
import com.app.pillar.domain.repository.ConfigRepository
import com.app.pillar.scanner.CellScanner
import com.app.pillar.scanner.collector.BatteryInfoCollector
import com.app.pillar.scanner.collector.DeviceInfoCollector
import com.app.pillar.scanner.collector.NetworkInfoCollector
import com.app.pillar.scanner.handler.SimScanHandler
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.*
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

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannel(this)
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
        val batteryInfo = batteryInfoCollector.collect()
        val networkInfo = networkInfoCollector.collect()

        val isMultipleSim = try { configRepository.isSimModeMultiple() } catch (_: Exception) { false }
        Log.i(packageName, "Start scanning multi-sim flag >>> $isMultipleSim")

        // launch scanning + location flows
        scope.launch(SupervisorJob() + Dispatchers.IO) {
            var latestLocation: Location? = null
            var latestLatLng: LatLng? = null
            var latestAccuracy: Float? = null

            locJob = launch {
                locationProvider.locationFlow(1000L).collect { loc ->
                    latestLocation = loc
                    latestLatLng = LatLng(loc.latitude, loc.longitude)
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
                        mcc = towers.firstOrNull()?.mcc,
                        mnc = towers.firstOrNull()?.mnc,
                        operatorName = towers.firstOrNull()?.operator,
                        networkType = networkInfo.networkType,
                        wifiConnected = networkInfo.wifiConnected,
                        signalLevel = towers.firstOrNull()?.rssi
                    )

                    var lteInfo = LteInfo()
                    var nrInfo = NrInfo()
                    var gsmInfo = GsmInfo()
                    var wcdmaInfo = WcdmaInfo()
                    val cdmaInfo = CdmaInfo()

                    val lteNeighbors = mutableListOf<LteNeighbor>()
                    val nrNeighbors = mutableListOf<NrNeighbor>()
                    val gsmNeighbors = mutableListOf<GsmNeighbor>()

                    towers.forEachIndexed { idx, ct ->
                        when (ct.type.uppercase()) {
                            "LTE" -> {
                                if (ct.isServing) {
                                    lteInfo = LteInfo(
                                        tac = ct.tac,
                                        pci = ct.pci,
                                        eci = ct.cid,
                                        earfcn = ct.earfcn,
                                        lteBand = ct.bandwidth?.toString(),
                                        rsrp = ct.rsrp,
                                        rsrq = ct.rsrq,
                                        sinr = ct.sinr,
                                        cqi = null,
                                        nci = null
                                    )
                                } else {
                                    lteNeighbors.add(
                                        LteNeighbor(
                                            earfcn = ct.earfcn,
                                            band = ct.bandwidth?.toString(),
                                            pci = ct.pci,
                                            rsrp = ct.rsrp,
                                            rsrq = ct.rsrq
                                        )
                                    )
                                }
                            }
                            "NR" -> {
                                if (ct.isServing) {
                                    nrInfo = NrInfo(
                                        nci = ct.cid,
                                        gnodeb = null,
                                        gcellid = null,
                                        nrTac = ct.tac,
                                        nrArfcn = ct.earfcn?.toLong(),
                                        nrBand = null,
                                        nrPci = ct.pci,
                                        ssRsrp = ct.rsrp,
                                        ssRsrq = ct.rsrq,
                                        ssSinr = ct.sinr
                                    )
                                } else {
                                    nrNeighbors.add(
                                        NrNeighbor(
                                            arfcn = ct.earfcn?.toLong(),
                                            band = null,
                                            pci = ct.pci,
                                            rsrp = ct.rsrp,
                                            rsrq = ct.rsrq,
                                            sinr = ct.sinr
                                        )
                                    )
                                }
                            }
                            "GSM" -> {
                                if (ct.isServing) {
                                    gsmInfo = GsmInfo(
                                        lac = ct.tac,
                                        ci = ct.cid,
                                        rxLev = ct.rssi,
                                        arfcn = ct.earfcn,
                                        gsmBand = null,
                                        bsic = null
                                    )
                                } else {
                                    gsmNeighbors.add(
                                        GsmNeighbor(
                                            lac = ct.tac,
                                            ci = ct.cid,
                                            arfcn = ct.earfcn,
                                            band = null,
                                            bsic = null,
                                            rxlev = ct.rssi
                                        )
                                    )
                                }
                            }
                            "WCDMA" -> {
                                if (ct.isServing) {
                                    wcdmaInfo = WcdmaInfo(
                                        lac = ct.tac,
                                        ci = ct.cid,
                                        band = null,
                                        rscp = ct.rsrp,
                                        psc = ct.pci,
                                        uarfcn = ct.earfcn
                                    )
                                }
                            }
                        }
                    }

                    val neighInfo = NeighborInfo(
                        lte = lteNeighbors.take(12),
                        nr = nrNeighbors.take(12),
                        gsm = gsmNeighbors.take(6)
                    )

                    val locInfo = LocationInfo(
                        latitude = latestLatLng?.latitude ?: latestLocation?.latitude,
                        longitude = latestLatLng?.longitude ?: latestLocation?.longitude,
                        speedMs = latestLocation?.speed?.toDouble(),
                        altitudeM = latestLocation?.altitude,
                        accuracyM = latestAccuracy?.toDouble(),
                        isOutdoor = latestLocation?.accuracy?.let { it < 30 }
                    )

                    // app metrics left as defaults
                    val appMetrics = AppMetrics()

                    val result = CellScanResult(
                        timestampMillis = now,
                        location = locInfo,
                        app = appMetrics,
                        network = network,
                        lte = lteInfo,
                        nr = nrInfo,
                        gsm = gsmInfo,
                        wcdma = wcdmaInfo,
                        cdma = cdmaInfo,
                        neighbors = neighInfo,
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