package com.app.pillar.helper

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper

object SoundHelper {

    private var ringtone: Ringtone? = null
    private val handler = Handler(Looper.getMainLooper())
    private var stopRunnable: Runnable? = null

    fun play(context: Context, durationMs: Long = 1500L) {
        try {
            if (ringtone == null) {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ringtone = RingtoneManager.getRingtone(
                    context.applicationContext,
                    uri
                )
            }

            if (ringtone?.isPlaying == true) return

            ringtone?.play()

            // 🔒 HARD STOP after duration
            stopRunnable?.let { handler.removeCallbacks(it) }
            stopRunnable = Runnable { stop() }
            handler.postDelayed(stopRunnable!!, durationMs)
        } catch (_: Exception) {}
    }

    fun stop() {
        try {
            stopRunnable?.let { handler.removeCallbacks(it) }
            stopRunnable = null

            ringtone?.stop()
        } catch (_: Exception) {}
    }

}