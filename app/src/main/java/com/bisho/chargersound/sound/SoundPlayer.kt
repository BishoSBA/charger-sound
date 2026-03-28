package com.bisho.chargersound.sound

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper

object SoundPlayer {

    private const val MAX_DURATION_MS = 3_000L
    private val handler = Handler(Looper.getMainLooper())

    fun play(context: Context, uri: Uri, volume: Float) {
        try {
            val player = MediaPlayer()
            player.setDataSource(context, uri)
            player.setVolume(volume, volume)
            player.setOnPreparedListener { mp ->
                mp.start()
                handler.postDelayed({
                    runCatching { mp.stop() }
                    mp.release()
                }, MAX_DURATION_MS)
            }
            player.setOnErrorListener { mp, _, _ ->
                mp.release()
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            // Fail silently — missing or corrupt file should not crash the app
        }
    }
}
