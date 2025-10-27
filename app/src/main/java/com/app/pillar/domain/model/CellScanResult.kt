package com.app.pillar.domain.model

import com.google.android.gms.maps.model.LatLng

data class CellScanResult(
    val sessionId: String,
    val timestampMillis: Long,
    val deviceInfo: DeviceInfo,
    val cell: CellTowerInfo,
    val location: LatLng?,
    val locationAccuracyMeters: Float?
)