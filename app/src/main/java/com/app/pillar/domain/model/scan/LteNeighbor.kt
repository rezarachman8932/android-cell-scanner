package com.app.pillar.domain.model.scan

data class LteNeighbor(
    val earfcn: Int? = null,
    val band: String? = null,
    val pci: Int? = null,
    val rsrp: Int? = null,
    val rsrq: Int? = null
)