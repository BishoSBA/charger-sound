package com.bisho.chargersound

import com.bisho.chargersound.viewmodel.MainViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class MainViewModelTest {

    private lateinit var fakePrefs: FakePreferencesManager
    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        fakePrefs = FakePreferencesManager()
        viewModel = MainViewModel(fakePrefs)
    }

    @Test
    fun `initial state reflects prefs defaults`() {
        assertFalse(viewModel.uiState.value.isEnabled)
        assertNull(viewModel.uiState.value.connectedSoundUri)
        assertNull(viewModel.uiState.value.disconnectedSoundUri)
        assertEquals(1.0f, viewModel.uiState.value.volume, 0.001f)
    }

    @Test
    fun `initial state loaded from populated prefs`() {
        fakePrefs.isEnabled = true
        fakePrefs.connectedSoundUri = "content://media/1"
        fakePrefs.volume = 0.5f
        val vm = MainViewModel(fakePrefs)

        assertTrue(vm.uiState.value.isEnabled)
        assertEquals("content://media/1", vm.uiState.value.connectedSoundUri)
        assertEquals(0.5f, vm.uiState.value.volume, 0.001f)
    }

    @Test
    fun `setEnabled updates state and persists`() {
        viewModel.setEnabled(true)
        assertTrue(viewModel.uiState.value.isEnabled)
        assertTrue(fakePrefs.isEnabled)
    }

    @Test
    fun `setConnectedUri updates state and persists`() {
        viewModel.setConnectedUri("content://media/audio/1")
        assertEquals("content://media/audio/1", viewModel.uiState.value.connectedSoundUri)
        assertEquals("content://media/audio/1", fakePrefs.connectedSoundUri)
    }

    @Test
    fun `setDisconnectedUri updates state and persists`() {
        viewModel.setDisconnectedUri("content://media/audio/2")
        assertEquals("content://media/audio/2", viewModel.uiState.value.disconnectedSoundUri)
        assertEquals("content://media/audio/2", fakePrefs.disconnectedSoundUri)
    }

    @Test
    fun `setVolume updates state and persists`() {
        viewModel.setVolume(0.75f)
        assertEquals(0.75f, viewModel.uiState.value.volume, 0.001f)
        assertEquals(0.75f, fakePrefs.volume, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `setVolume throws for out-of-range value`() {
        viewModel.setVolume(1.5f)
    }

    @Test
    fun `setEnabled false keeps state false`() {
        viewModel.setEnabled(false) // already false
        assertFalse(viewModel.uiState.value.isEnabled)
    }
}
