package com.app.pillar.domain.repository

import com.app.pillar.domain.model.task.GetScanTaskResponse
import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.domain.model.task.StartStopResponse
import retrofit2.Response

interface TaskRepository {
    suspend fun getScanTask(): Response<MutableList<GetScanTaskResponse>>
    suspend fun startStop(request: StartStopRequest): Response<StartStopResponse>
}


