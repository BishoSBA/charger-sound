package com.bisho.chargersound.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.bisho.chargersound.data.PreferencesManager
import com.bisho.chargersound.sound.SoundPlayer

class ChargingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive: ${intent.action}")
        val prefs = PreferencesManager(context)
        if (!prefs.isEnabled) { Log.d(TAG, "disabled, ignoring"); return }

        val now = System.currentTimeMillis()
        if (isWithinDebounce(prefs.lastTriggerTimestamp, now)) return
        prefs.lastTriggerTimestamp = now

        val uriString = when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> prefs.connectedSoundUri
            Intent.ACTION_POWER_DISCONNECTED -> prefs.disconnectedSoundUri
            else -> return
        } ?: return

        Log.d(TAG, "playing URI: $uriString")
        SoundPlayer.play(context, Uri.parse(uriString), prefs.volume)
    }

    companion object {
        private const val TAG = "ChargingReceiver"
        const val DEBOUNCE_MS = 2_000L
    }
}

// Internal so it's accessible from the test source set in the same module
internal fun isWithinDebounce(lastTriggerMs: Long, nowMs: Long): Boolean =
    nowMs - lastTriggerMs < ChargingReceiver.DEBOUNCE_MS
