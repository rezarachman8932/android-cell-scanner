package com.app.pillar.domain.model.scan

data class NrInfo(
    var nci: Long? = null,
    var gnodeb: Long? = null,
    var gcellid: Long? = null,
    var nrTac: Int? = null,
    var nrArfcn: Long? = null,
    var nrBand: String? = null,
    var nrPci: Int? = null,
    var ssRsrp: Int? = null,
    var ssRsrq: Int? = null,
    var ssSinr: Int? = null
)