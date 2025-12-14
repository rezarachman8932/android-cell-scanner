package com.app.pillar.domain.service

import com.app.pillar.domain.model.task.GetScanTaskResponse
import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.domain.model.task.StartStopResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface TaskAPIService {

    @GET("scan-task/")
    suspend fun getScanTask(
        @Query("assigned_to_me") assignedToMe: Boolean
    ) : Response<MutableList<GetScanTaskResponse>>

    @POST("mobile-scan-sessions/")
    suspend fun startStop(
        @Body request: StartStopRequest
    ) : Response<StartStopResponse>

}