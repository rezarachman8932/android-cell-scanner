package com.app.pillar.data.repository

import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.domain.repository.TaskRepository
import com.app.pillar.domain.service.TaskAPIService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TaskRepositoryImpl(
    private val taskAPIService: TaskAPIService
) : TaskRepository {

    override suspend fun getScanTask() = withContext(Dispatchers.IO) {
        taskAPIService.getScanTask(true)
    }

    override suspend fun startStop(request: StartStopRequest) = withContext(Dispatchers.IO) {
        taskAPIService.startStop(request)
    }

}
