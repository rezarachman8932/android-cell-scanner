package com.app.pillar.domain.usecase.task

import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.domain.repository.ConfigRepository
import com.app.pillar.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TaskUseCase(
    private val taskRepository: TaskRepository,
    private val configRepository: ConfigRepository
) {

    suspend fun startStop(request: StartStopRequest) = withContext(Dispatchers.IO) {
        taskRepository.startStop(request)
    }

    suspend fun getScanTask() = withContext(Dispatchers.IO) {
        taskRepository.getScanTask()
    }

    suspend fun saveSessionId(sessionId: String) = withContext(Dispatchers.IO) {
        configRepository.saveSessionId(sessionId)
    }

    suspend fun getSessionId() = withContext(Dispatchers.IO) {
        configRepository.getSessionId()
    }

    suspend fun clearSessionId() = withContext(Dispatchers.IO) {
        configRepository.clearSessionId()
    }

    suspend fun saveScanTask(scanTaskList: MutableList<ScanGetTaskParam>) = withContext(Dispatchers.IO) {
        configRepository.saveCurrentScanTaskList(scanTaskList)
    }

    suspend fun getStoredScanTask() = withContext(Dispatchers.IO) {
        configRepository.getCurrentScanTaskList()
    }

    suspend fun clearScanTask() = withContext(Dispatchers.IO) {
        configRepository.clearCurrentScanTaskList()
    }

}