package com.app.pillar.domain.model.scan

import android.location.Location

data class TimedLocation(
    val location: Location,
    val receivedAt: Long
)