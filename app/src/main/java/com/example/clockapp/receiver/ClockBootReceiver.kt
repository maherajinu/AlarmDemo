package com.example.clockapp.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.clockapp.data.repository.ClockRepository
import com.example.clockapp.scheduler.ClockScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ClockBootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ClockBootReceiver"
    }

    @Inject
    lateinit var clockRepository: ClockRepository

    @Inject
    lateinit var clockScheduler: ClockScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "Device booted with action: $action, rescheduling alarms...")

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val enabledAlarms = clockRepository.getAllEnabledAlarms()
                    Log.d(TAG, "Restoring ${enabledAlarms.size} enabled alarms")
                    for (alarm in enabledAlarms) {
                        clockScheduler.scheduleAlarm(alarm)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to reschedule alarms after boot", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
