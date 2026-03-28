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
        val clampedVolume = volume.coerceIn(0f, 1f)
        try {
            val player = MediaPlayer()
            player.setDataSource(context, uri)
            player.setVolume(clampedVolume, clampedVolume)
            player.setOnCompletionListener { mp ->
                // Clip ended naturally before 3s — cancel the pending stop callback
                handler.removeCallbacksAndMessages(mp)
                mp.release()
            }
            player.setOnErrorListener { mp, _, _ ->
                handler.removeCallbacksAndMessages(mp)
                mp.release()
                true
            }
            // Synchronous prepare keeps playback start inside onReceive() so Android
            // doesn't kill the process before the sound begins.
            player.prepare()
            player.start()
            // Use mp as token so we can cancel this specific callback from
            // the completion and error listeners (avoids double-release)
            handler.postDelayed({
                runCatching { player.stop() }
                player.release()
            }, player /* token */, MAX_DURATION_MS)
        } catch (e: Exception) {
            // Fail silently — missing or corrupt file should not crash the app
        }
    }
}
