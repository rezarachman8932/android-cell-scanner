package com.app.pillar.domain.model.scan

data class AppMetrics(
    var event: String = "-",
    var eventId: String = "-",
    var taskType: String = "-",
    var appDownMbps: Double? = null,
    var appUpMbps: Double? = null,
    var pingDelayMs: Double? = null
)