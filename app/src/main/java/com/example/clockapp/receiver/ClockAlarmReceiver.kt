package com.example.clockapp.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.clockapp.service.ClockForegroundService

class ClockAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ClockAlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "onReceive action: $action")

        val serviceIntent = Intent(context, ClockForegroundService::class.java).apply {
            this.action = action
            putExtras(intent)
        }

        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting ClockForegroundService", e)
        }
    }
}
