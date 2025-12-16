package com.app.pillar.domain.model.login

import com.squareup.moshi.Json

data class LoginRequest(
    @Json(name = "username") val username: String,
    @Json(name = "password") val password: String,
    @Json(name = "mobile_scan") val mobile_scan: Int,
    @Json(name = "device_id") val device_id: String,
    @Json(name = "device_model") val device_model: String,
)

data class LoginResponse(
    @Json(name = "refresh") val refresh: String,
    @Json(name = "access") val access: String,
    @Json(name = "user") val user: User,
    @Json(name = "superuser") val superUser: Int
)

data class User(
    @Json(name = "id") val id: Int,
    @Json(name = "username") val username: String,
    @Json(name = "roles/groups") val rolesOrGroups: MutableList<String>,
    @Json(name = "organization") val organization: Organization
)

data class Organization(
    @Json(name = "uid") val uid: String,
    @Json(name = "name") val name: String?
)