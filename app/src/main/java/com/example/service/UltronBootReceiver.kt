package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.UltronPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class UltronBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UltronPreferencesRepository(context).preferencesFlow.first()
                if (prefs.sentinel24x7Enabled && prefs.startOnBootEnabled) {
                    UltronSentinelService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
