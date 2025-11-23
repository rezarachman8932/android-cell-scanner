package com.app.pillar.helper

import android.content.Context
import android.media.MediaPlayer

object SoundHelper {

    fun play(context: Context, resId: Int) {
        try {
            val player = MediaPlayer.create(context, resId)
            player.start()
            player.setOnCompletionListener { it.release() }
        } catch (exception: Exception) {
            exception.message
        }
    }

}