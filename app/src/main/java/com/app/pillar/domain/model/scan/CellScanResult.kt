package com.app.pillar.domain.model.scan

/**
 * Grouped model for scanning results.
 * Keep fields typed when possible. Missing values are null or "-" in String fields.
 *
 * This does NOT flatten — CsvWriterManager will flatten in exact CSV header order.
 */

data class CellScanResult(
    val timestampMillis: Long = System.currentTimeMillis(),

    // Location & motion
    val location: LocationInfo = LocationInfo(),

    // App / event / throughput
    val app: AppMetrics = AppMetrics(),

    // SIM / network / operator
    val network: NetworkInfo = NetworkInfo(),

    // Primary cell info
    val lte: LteInfo = LteInfo(),
    val nr: NrInfo = NrInfo(),
    val gsm: GsmInfo = GsmInfo(),
    val wcdma: WcdmaInfo = WcdmaInfo(),
    val cdma: CdmaInfo = CdmaInfo(),

    // neighbors
    val neighbors: NeighborInfo = NeighborInfo(),

    // battery / device
    val battery: BatteryInfo = BatteryInfo(),
    val device: DeviceInfo = DeviceInfo()
)




















