package com.app.pillar.scanner.foreground

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.Observer
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.io.File
import java.util.concurrent.TimeUnit

class UploadScheduler(private val context: Context) {

    // Callback listener for upload status updates
    interface UploadListener {
        fun onProgress(file: File, progress: Int)
        fun onSuccess(file: File)
        fun onFailure(file: File, reason: String?)
    }

    private var listener: UploadListener? = null

    fun setUploadListener(uploadListener: UploadListener) {
        listener = uploadListener
    }

    /**
     * Enqueue a WorkManager request for this file, tagging by sessionId so we can cancel.
     */
    fun scheduleUpload(sessionId: String, file: File) {
        val data = workDataOf(
            "file_path" to file.absolutePath,
            "session_id" to sessionId
        )

        Log.i(context.packageName, "UPLOAD SCHEDULE >>: ${file.path}")

        val wr = OneTimeWorkRequestBuilder<UploadWorker>()
            .setInputData(data)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(sessionId)
            .build()

        val uniqueName = "upload_${sessionId}_${file.name}"

        val wm = WorkManager.getInstance(context)
        wm.enqueueUniqueWork(
            uniqueName,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            wr
        )

        Handler(Looper.getMainLooper()).post {
            val liveData = wm.getWorkInfoByIdLiveData(wr.id)

            val observer = object : Observer<WorkInfo?> {
                override fun onChanged(value: WorkInfo?) {
                    value ?: return

                    when (value.state) {
                        WorkInfo.State.RUNNING -> {
                            val progress = value.progress.getInt("progress", 0)
                            listener?.onProgress(file, progress)
                        }
                        WorkInfo.State.SUCCEEDED -> {
                            listener?.onSuccess(file)
                            liveData.removeObserver(this)
                        }
                        WorkInfo.State.FAILED -> {
                            val reason = value.outputData.getString("error_message")
                            listener?.onFailure(file, reason)
                            liveData.removeObserver(this)
                        }
                        WorkInfo.State.CANCELLED -> {
                            listener?.onFailure(file, "Cancelled")
                            liveData.removeObserver(this)
                        }
                        else -> Unit
                    }
                }
            }

            liveData.observeForever(observer)
        }
    }

//    fun cancelUploadsForSession(sessionId: String) {
//        WorkManager.getInstance(context).cancelAllWorkByTag(sessionId)
//    }

}