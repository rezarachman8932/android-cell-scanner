package com.app.pillar.domain.model.task

import com.squareup.moshi.Json

data class GetScanTaskResponse(
    @Json(name = "id") val id: Int,
    @Json(name = "uid") val uid: String,
    @Json(name = "name") val name: String,
    @Json(name = "created_by") val createdBy: User,
    @Json(name = "assignments") val assignments: MutableList<Assignment>,
    @Json(name = "cell_sites") val cellSites: MutableList<CellSite>
)

data class StartStopResponse(
    @Json(name = "uid") val uid: String,
    @Json(name = "action") val action: String,
    @Json(name = "detail") val detail: String,
    @Json(name = "session") val session: Session
)

data class StartStopRequest(
    @Json(name = "session_id") val sessionId: String,
    @Json(name = "action") val action: String
)

data class Session(
    @Json(name = "user") val user: User,
    @Json(name = "started_at") val startedAt: String,
    @Json(name = "stopped_at") val stoppedAt: String,
    @Json(name = "is_active") val isActive: Boolean
)

data class User(
    @Json(name = "id") val id: Int,
    @Json(name = "username") val username: String
)

data class Assignment(
    @Json(name = "user") val user: User,
    @Json(name = "organization") val organization: Organization,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String
)

data class Organization(
    @Json(name = "id") val id: Int,
    @Json(name = "uid") val uid: String,
    @Json(name = "name") val name: String
)

data class CellSite(
    @Json(name = "id") val id: Int,
    @Json(name = "tac_lac") val tacLac: Int,
    @Json(name = "enodeb_id") val eNodeBId: Int,
    @Json(name = "eci") val eci: Int,
    @Json(name = "rat") val rat: Rat,
    @Json(name = "operator") val operator: Operator
)

data class Rat(
    @Json(name = "code") val code: String,
    @Json(name = "name") val name: String
)

data class Operator(
    @Json(name = "id") val id: Int,
    @Json(name = "mnc") val mnc: String,
    @Json(name = "name") val name: String,
    @Json(name = "group_name") val groupName: String
)