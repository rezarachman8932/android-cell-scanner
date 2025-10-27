package com.app.pillar.data.config

data class FtpConfig(
    val host: String,
    val username: String,
    val password: String,
    val timeout: Int
)