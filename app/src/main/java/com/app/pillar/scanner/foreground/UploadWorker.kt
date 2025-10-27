package com.app.pillar.scanner.foreground

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.app.pillar.data.config.FtpConfig
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import org.apache.commons.net.ftp.FTPClient
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.io.FileInputStream
import java.net.SocketException
import java.net.SocketTimeoutException

/**
 * Upload a single file to FTP. Cooperative cancellation supported via isStopped.
 */
class UploadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val ftpConfig: FtpConfig by inject()

    override suspend fun doWork(): Result = coroutineScope {
        val path = inputData.getString("file_path") ?: return@coroutineScope Result.failure()
        val sessionId = inputData.getString("session_id") ?: "unknown"

        val file = File(path)
        if (!file.exists()) return@coroutineScope Result.failure()

        val ftp = FTPClient()
        try {
            ftp.defaultTimeout = ftpConfig.timeout
            ftp.connectTimeout = ftpConfig.timeout
            ftp.connect(ftpConfig.host)

            ensureActive()

            if (!ftp.isConnected) return@coroutineScope Result.retry()

            if (!ftp.login(ftpConfig.username, ftpConfig.password)) {
                ftp.logout()
                ftp.disconnect()
                return@coroutineScope Result.retry()
            }

            ftp.enterLocalPassiveMode()
            ftp.setFileType(FTPClient.BINARY_FILE_TYPE)

            // Upload to a temp name to avoid partially visible files on server
            val tmpName = "${file.name}.uploading"

            FileInputStream(file).use { fis ->
                ensureActive()

                val uploaded = ftp.storeFile(tmpName, fis)
                if (!uploaded) {
                    ftp.logout()
                    ftp.disconnect()
                    return@coroutineScope Result.retry()
                }
            }

            ensureActive()

            ftp.rename(tmpName, file.name)
            ftp.logout()
            ftp.disconnect()

            val output = Data.Builder()
                .putString("uploaded_file", file.name)
                .putString("session_id", sessionId)
                .build()

            Result.success(output)
        } catch (e: SocketTimeoutException) {
            e.printStackTrace()
            safeDisconnect(ftp)
            Result.retry()
        } catch (e: SocketException) {
            e.printStackTrace()
            safeDisconnect(ftp)
            Result.retry()
        } catch (e: Exception) {
            e.printStackTrace()
            safeDisconnect(ftp)
            Result.retry()
        }
    }

    private fun safeDisconnect(ftp: FTPClient) {
        try {
            if (ftp.isConnected) {
                ftp.logout()
                ftp.disconnect()
            }
        } catch (_: Exception) { }
    }

}