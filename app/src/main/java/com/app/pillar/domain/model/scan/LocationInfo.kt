package com.app.pillar.domain.model.scan

data class LocationInfo(
    var latitude: Double? = null,
    var longitude: Double? = null,
    var speedMs: Double? = null,
    var altitudeM: Double? = null,
    var accuracyM: Double? = null,
    var isOutdoor: Boolean? = null,
    var xPos: String = "-",   // placeholder if you want map pixel coordinates
    var yPos: String = "-"
)