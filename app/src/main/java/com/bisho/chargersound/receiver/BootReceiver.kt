package com.bisho.chargersound.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bisho.chargersound.service.ChargingMonitorService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            context.startForegroundService(Intent(context, ChargingMonitorService::class.java))
        }
    }
}
