package com.bisho.chargersound

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bisho.chargersound.data.PreferencesManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PreferencesManagerTest {

    private lateinit var prefs: PreferencesManager

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Clear shared prefs before each test for isolation
        context.getSharedPreferences("charger_sound_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        prefs = PreferencesManager(context)
    }

    @Test
    fun isEnabled_defaultsFalse() {
        assertFalse(prefs.isEnabled)
    }

    @Test
    fun isEnabled_persistsAcrossInstances() {
        prefs.isEnabled = true
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs2 = PreferencesManager(context)
        assertTrue(prefs2.isEnabled)
    }

    @Test
    fun connectedSoundUri_defaultsNull() {
        assertNull(prefs.connectedSoundUri)
    }

    @Test
    fun connectedSoundUri_persists() {
        prefs.connectedSoundUri = "content://media/external/audio/1"
        assertEquals("content://media/external/audio/1", prefs.connectedSoundUri)
    }

    @Test
    fun disconnectedSoundUri_defaultsNull() {
        assertNull(prefs.disconnectedSoundUri)
    }

    @Test
    fun disconnectedSoundUri_persists() {
        prefs.disconnectedSoundUri = "content://media/external/audio/2"
        assertEquals("content://media/external/audio/2", prefs.disconnectedSoundUri)
    }

    @Test
    fun volume_defaults1f() {
        assertEquals(1.0f, prefs.volume, 0.001f)
    }

    @Test
    fun volume_persists() {
        prefs.volume = 0.5f
        assertEquals(0.5f, prefs.volume, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun volume_rejectsOutOfRangeValue() {
        prefs.volume = 1.5f
    }

    @Test
    fun lastTriggerTimestamp_defaults0() {
        assertEquals(0L, prefs.lastTriggerTimestamp)
    }

    @Test
    fun lastTriggerTimestamp_persists() {
        prefs.lastTriggerTimestamp = 123456789L
        assertEquals(123456789L, prefs.lastTriggerTimestamp)
    }
}
