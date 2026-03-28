package com.bisho.chargersound

import com.bisho.chargersound.receiver.isWithinDebounce
import org.junit.Assert.*
import org.junit.Test

class ChargingReceiverTest {

    @Test
    fun `isWithinDebounce returns true when event is within 2 seconds`() {
        assertTrue(isWithinDebounce(lastTriggerMs = 1_000L, nowMs = 2_999L))
    }

    @Test
    fun `isWithinDebounce returns false when exactly at 2-second boundary`() {
        assertFalse(isWithinDebounce(lastTriggerMs = 1_000L, nowMs = 3_000L))
    }

    @Test
    fun `isWithinDebounce returns false when beyond 2 seconds`() {
        assertFalse(isWithinDebounce(lastTriggerMs = 1_000L, nowMs = 5_000L))
    }

    @Test
    fun `isWithinDebounce returns false when no previous trigger (timestamp zero)`() {
        assertFalse(isWithinDebounce(lastTriggerMs = 0L, nowMs = 5_000L))
    }
}
