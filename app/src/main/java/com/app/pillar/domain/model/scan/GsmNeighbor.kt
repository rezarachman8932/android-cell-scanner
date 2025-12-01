package com.app.pillar.domain.model.scan

data class GsmNeighbor(
    val lac: Int? = null,
    val ci: Long? = null,
    val arfcn: Int? = null,
    val band: String? = null,
    val bsic: Int? = null,
    val rxlev: Int? = null
)