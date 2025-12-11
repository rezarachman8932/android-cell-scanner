package com.app.pillar.domain.usecase.task

import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TaskUseCase(
    private val taskRepository: TaskRepository
) {

    suspend fun startStop(request: StartStopRequest) = withContext(Dispatchers.IO) {
        taskRepository.startStop(request)
    }

    suspend fun getScanTask() = withContext(Dispatchers.IO) {
        taskRepository.getScanTask()
    }

}