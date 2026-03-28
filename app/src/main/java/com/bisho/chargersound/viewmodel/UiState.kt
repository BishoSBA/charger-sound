package com.bisho.chargersound.viewmodel

data class UiState(
    val isEnabled: Boolean = false,
    val connectedSoundUri: String? = null,
    val disconnectedSoundUri: String? = null,
    val volume: Float = 1.0f
)
