package com.app.pillar.domain.model.scan

data class LteInfo(
    var tac: Int? = null,
    var pci: Int? = null,
    var eci: Long? = null,
    var enodeb: Long? = null,
    var ecellid: Long? = null,
    var earfcn: Int? = null,
    var lteBand: String? = null,
    var rsrp: Int? = null,
    var rsrq: Int? = null,
    var sinr: Int? = null,
    var cqi: Int? = null,
    var nci: Long? = null // sometimes used for NR combined
)