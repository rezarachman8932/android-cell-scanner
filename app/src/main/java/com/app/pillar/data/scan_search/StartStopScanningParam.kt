package com.app.pillar.data.scan_search

data class StartStopScanningParam (
    val taskUid: String? = null,
    val sessionId: String? = null,
    val targets: MutableList<ScanParam>? = null
)