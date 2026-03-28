package com.bisho.chargersound

import com.bisho.chargersound.data.IPreferencesManager

class FakePreferencesManager : IPreferencesManager {
    override var isEnabled: Boolean = false
    override var connectedSoundUri: String? = null
    override var disconnectedSoundUri: String? = null
    override var volume: Float = 1.0f
    override var lastTriggerTimestamp: Long = 0L
}
