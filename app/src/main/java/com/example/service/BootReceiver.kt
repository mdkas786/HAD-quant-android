package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.HADQuantApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "BOOT_COMPLETED received")
            
            val app = context.applicationContext as? HADQuantApplication ?: return
            val dataStore = app.container.alertDataStore
            
            // Check if there are active alerts before starting the service
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    val alerts = dataStore.alertsFlow.first()
                    val hasActiveAlerts = alerts.any { it.isActive }
                    
                    if (hasActiveAlerts) {
                        val serviceIntent = Intent(context, CryptoBotService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                        Log.d("BootReceiver", "Started CryptoBotService on Boot")
                    }
                } catch (e: Exception) {
                    Log.e("BootReceiver", "Failed to check active alerts on boot", e)
                }
            }
        }
    }
}
