package com.app.pillar.domain.model.task

import com.squareup.moshi.Json

data class GetScanTaskResponse(
    @Json(name = "id") val id: Int,
    @Json(name = "uid") val uid: String,
    @Json(name = "name") val name: String,
    @Json(name = "created_by") val created_by: User,
    @Json(name = "assignments") val assignments: MutableList<Assignment>,
    @Json(name = "cell_sites") val cell_sites: MutableList<CellSite>?
)

data class StartStopResponse(
    @Json(name = "session_id") val session_id: String
)

data class StartStopRequest(
    @Json(name = "session_id") val session_id: String? = null,
    @Json(name = "action") val action: String,
    @Json(name = "session_type") val session_type: String? = null,
    @Json(name = "task_uid") val task_uid: String? = null,
    @Json(name = "targets") val targets: MutableList<Target>? = null
)

data class Target(
    @Json(name = "rat_code") val rat_code: String,
    @Json(name = "operator_mnc") val operator_mnc: String? = null,
    @Json(name = "operator_name") val operator_name: String? = null,
    @Json(name = "eci") val eci: Int? = null,
    @Json(name = "enodeb_id") val enodeb_id: String? = null,
    @Json(name = "ecell_id") val ecell_id: String? = null
)

data class User(
    @Json(name = "id") val id: Int,
    @Json(name = "username") val username: String
)

data class Assignment(
    @Json(name = "user") val user: User,
    @Json(name = "organization") val organization: Organization,
    @Json(name = "created_at") val created_at: String,
    @Json(name = "updated_at") val updated_at: String
)

data class Organization(
    @Json(name = "id") val id: Int,
    @Json(name = "uid") val uid: String,
    @Json(name = "name") val name: String
)

data class CellSite(
    @Json(name = "id") val id: Int,
    @Json(name = "tac_lac") val tac_lac: Int?,
    @Json(name = "enodeb_id") val enodeb_id: Int,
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
    @Json(name = "group_name") val group_name: String
)