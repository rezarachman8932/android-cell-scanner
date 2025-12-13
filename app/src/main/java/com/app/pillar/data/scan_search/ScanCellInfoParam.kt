package com.app.pillar.data.scan_search

data class ScanCellInfoParam(
    val id: Int,
    val tacLac: Int,
    val eNodeBId: Int,
    val eci: Int,
    val rat: String,
    val operatorId: Int,
    val operatorMnc: String,
    val operatorName: String
)