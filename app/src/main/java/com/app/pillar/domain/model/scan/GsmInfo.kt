package com.app.pillar.domain.model.scan

data class GsmInfo(
    var lac: Int? = null,
    var ci: Long? = null,
    var rxLev: Int? = null,
    var arfcn: Int? = null,
    var gsmBand: String? = null,
    var bsic: Int? = null
)