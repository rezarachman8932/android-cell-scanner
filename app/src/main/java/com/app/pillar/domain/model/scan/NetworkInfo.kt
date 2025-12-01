package com.app.pillar.domain.model.scan

data class NetworkInfo(
    var mcc: Int? = null,
    var mnc: Int? = null,
    var operatorName: String? = null,
    var slotId: Int? = null,
    var isDataSlot: Boolean? = null,
    var networkType: String? = null,
    var wifiConnected: Boolean? = null,
    var signalLevel: Int? = null
)