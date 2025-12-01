package com.app.pillar.domain.model.scan

data class NrNeighbor(
    val arfcn: Long? = null,
    val band: String? = null,
    val pci: Int? = null,
    val rsrp: Int? = null,
    val rsrq: Int? = null,
    val sinr: Int? = null
)