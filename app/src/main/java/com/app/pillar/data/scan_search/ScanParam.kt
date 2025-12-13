package com.app.pillar.data.scan_search

data class ScanParam(
    val rat: String?,
    val operator: String?,
    val cellId: String?,
    val eNodeB: String?,
    val sectorId: String? = null
)