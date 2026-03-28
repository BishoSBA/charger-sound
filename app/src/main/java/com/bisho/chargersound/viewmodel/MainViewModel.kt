package com.bisho.chargersound.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bisho.chargersound.data.IPreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainViewModel(private val prefs: IPreferencesManager) : ViewModel() {

    private val _uiState = MutableStateFlow(
        UiState(
            isEnabled = prefs.isEnabled,
            connectedSoundUri = prefs.connectedSoundUri,
            disconnectedSoundUri = prefs.disconnectedSoundUri,
            volume = prefs.volume
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        prefs.isEnabled = enabled
        _uiState.value = _uiState.value.copy(isEnabled = enabled)
    }

    fun setConnectedUri(uri: String?) {
        prefs.connectedSoundUri = uri
        _uiState.value = _uiState.value.copy(connectedSoundUri = uri)
    }

    fun setDisconnectedUri(uri: String?) {
        prefs.disconnectedSoundUri = uri
        _uiState.value = _uiState.value.copy(disconnectedSoundUri = uri)
    }

    fun setVolume(volume: Float) {
        require(volume in 0f..1f) { "Volume must be between 0.0 and 1.0, got $volume" }
        prefs.volume = volume
        _uiState.value = _uiState.value.copy(volume = volume)
    }
}

class MainViewModelFactory(private val prefs: IPreferencesManager) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(prefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
