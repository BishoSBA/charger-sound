package com.bisho.chargersound

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bisho.chargersound.service.ChargingMonitorService
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChargingMonitorServiceTest {

    @Test
    fun serviceStartsWithoutCrashing() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Should not throw — if service class doesn't exist this test won't compile
        val intent = Intent(context, ChargingMonitorService::class.java)
        context.startForegroundService(intent)
        Thread.sleep(500)
    }
}
