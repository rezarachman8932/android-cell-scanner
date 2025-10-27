package com.app.pillar.scanner.foreground

import android.content.Context
import androidx.work.*
import androidx.work.BackoffPolicy
import java.io.File
import java.util.concurrent.TimeUnit

class UploadScheduler(private val context: Context) {

    /**
     * Enqueue a WorkManager request for this file, tagging by sessionId so we can cancel.
     */
    fun scheduleUpload(sessionId: String, file: File) {
        val data = workDataOf(
            "file_path" to file.absolutePath,
            "session_id" to sessionId
        )

        val wr = OneTimeWorkRequestBuilder<UploadWorker>()
            .setInputData(data)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(sessionId)
            .build()

        val uniqueName = "upload_${sessionId}_${file.name}"

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueName,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            wr
        )
    }

    fun cancelUploadsForSession(sessionId: String) {
        WorkManager.getInstance(context).cancelAllWorkByTag(sessionId)
    }

}
