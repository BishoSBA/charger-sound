package com.bisho.chargersound.data

import android.content.Context
import androidx.core.content.edit

class PreferencesManager(context: Context) : IPreferencesManager {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    override var connectedSoundUri: String?
        get() = prefs.getString(KEY_CONNECTED_URI, null)
        set(value) = prefs.edit { putString(KEY_CONNECTED_URI, value) }

    override var disconnectedSoundUri: String?
        get() = prefs.getString(KEY_DISCONNECTED_URI, null)
        set(value) = prefs.edit { putString(KEY_DISCONNECTED_URI, value) }

    override var volume: Float
        get() = prefs.getFloat(KEY_VOLUME, 1.0f)
        set(value) {
            require(value in 0f..1f) { "Volume must be between 0.0 and 1.0, got $value" }
            prefs.edit { putFloat(KEY_VOLUME, value) }
        }

    override var lastTriggerTimestamp: Long
        get() = prefs.getLong(KEY_LAST_TRIGGER, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_TRIGGER, value) }

    companion object {
        private const val PREFS_NAME = "charger_sound_prefs"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_CONNECTED_URI = "connected_uri"
        private const val KEY_DISCONNECTED_URI = "disconnected_uri"
        private const val KEY_VOLUME = "volume"
        private const val KEY_LAST_TRIGGER = "last_trigger"
    }
}
