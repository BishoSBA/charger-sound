package com.bisho.chargersound.data

interface IPreferencesManager {
    var isEnabled: Boolean
    var connectedSoundUri: String?
    var disconnectedSoundUri: String?
    var volume: Float
    var lastTriggerTimestamp: Long
}
