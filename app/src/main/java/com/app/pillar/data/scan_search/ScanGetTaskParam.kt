package com.app.pillar.data.scan_search

data class ScanGetTaskParam (
    val id: Int,
    val uid: String,
    val name: String,
    val cellSites: MutableList<ScanCellInfoParam>
)