package com.app.pillar.domain.model.scan

data class CdmaInfo(
    var nid: String = "-",
    var bid: String = "-",
    var sid: String = "-",
    var cdmaDbm: String = "-",
    var evdoDbm: String = "-",
    var cdmaEcio: String = "-",
    var evdoEcio: String = "-"
)