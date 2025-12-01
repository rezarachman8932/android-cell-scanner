package com.app.pillar.domain.model.scan

data class BatteryInfo(
    var batteryPercent: Int? = null,
    var batteryTemperature: Double? = null,
    var batteryHealth: String? = null
)