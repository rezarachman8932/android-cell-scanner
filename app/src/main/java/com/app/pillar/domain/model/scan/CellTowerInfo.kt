package com.app.pillar.domain.model.scan

data class CellTowerInfo(
    val type: String,       // LTE, NR, GSM, WCDMA, etc.
    val isServing: Boolean,
    val mcc: Int?,
    val mnc: Int?,
    val cid: Long?,         // cell id / nci / ci
    val pci: Int?,
    val tac: Int?,
    val earfcn: Int?,
    val rsrp: Int?,
    val rsrq: Int?,
    val sinr: Int?,
    val rssi: Int?,
    val bandwidth: Int?,
    val operator: String?,
    val bsic: Int?,
    val psc: Int?,
    val cqi: Int?
)

