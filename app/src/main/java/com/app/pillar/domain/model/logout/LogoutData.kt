package com.app.pillar.domain.model.logout

import com.squareup.moshi.Json

data class LogoutRequest(
    @Json(name = "refresh") val refresh: String
)

data class LogoutResponse(
    @Json(name = "refresh") val refresh: String
)