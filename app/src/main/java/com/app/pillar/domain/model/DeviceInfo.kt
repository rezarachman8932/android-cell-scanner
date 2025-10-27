package com.app.pillar.domain.model

data class DeviceInfo(
    val brand: String,
    val model: String,
    val manufacturer: String,
    val hardware: String?,
    val osVersion: String,
    val sdkInt: Int
)