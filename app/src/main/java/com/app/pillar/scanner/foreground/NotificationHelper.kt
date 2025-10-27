package com.app.pillar.scanner.foreground

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.app.pillar.R

object NotificationHelper {
    const val CHANNEL_ID = "cell_scan_channel"
    const val CHANNEL_NAME = "Cell Scanner"
    const val NOTIFICATION_ID = 1001

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
                channel.description = "Foreground service for cell scanning"
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun buildForegroundNotification(context: Context, sessionId: String, isScanning: Boolean): Notification {
        val stopIntent = Intent(context, CellScannerService::class.java).apply {
            action = CellScannerService.ACTION_STOP
        }

        val pendingStop = PendingIntent.getService(
            context, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            context.packageManager.getLaunchIntentForPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(if (isScanning) "Scanning cell towers" else "Preparing scanner")
            .setContentText("Session: $sessionId")
            .setSmallIcon(R.drawable.ic_network_check_24px)
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_stop_circle_24px, "Stop", pendingStop)
            .setOngoing(isScanning)
            .build()
    }
}