package com.app.pillar.domain.model.scan

data class WcdmaInfo(
    var lac: Int? = null,
    var ci: Long? = null,
    var band: String? = null,
    var rscp: Int? = null,
    var psc: Int? = null,
    var uarfcn: Int? = null
)