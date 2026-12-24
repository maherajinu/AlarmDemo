package com.example.clockapp.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.clockapp.ClockMainActivity
import com.example.clockapp.data.local.ClockItemEntity
import com.example.clockapp.receiver.ClockAlarmReceiver
import com.example.clockapp.util.ClockConstants
import com.example.clockapp.util.ClockTimeUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClockSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ClockScheduler {

    companion object {
        private const val TAG = "ClockScheduler"
        private const val SNOOZE_CODE_OFFSET = 100000
    }

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun scheduleAlarm(alarm: ClockItemEntity) {
        if (!alarm.isEnabled) {
            cancelAlarm(alarm)
            return
        }

        val triggerTime = ClockTimeUtils.calculateNextTriggerTime(alarm)
        if (triggerTime <= System.currentTimeMillis()) {
            Log.w(TAG, "Not scheduling alarm ${alarm.id} because trigger time is in the past: $triggerTime")
            return
        }

        val intent = Intent(context, ClockAlarmReceiver::class.java).apply {
            action = ClockConstants.ACTION_ALARM_TRIGGER
            putExtra(ClockConstants.EXTRA_ALARM_ID, alarm.id)
            putExtra(ClockConstants.EXTRA_ALARM_TITLE, alarm.title)
            putExtra(ClockConstants.EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(ClockConstants.EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(ClockConstants.EXTRA_SNOOZE_MINUTES, alarm.snoozeDurationMinutes)
            putExtra(ClockConstants.EXTRA_IS_VIBRATE, alarm.isVibrationEnabled)
            putExtra(ClockConstants.EXTRA_IS_SNOOZE, false)
        }

        val requestCode = alarm.id.toInt()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, ClockMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExact(triggerTime, showPendingIntent, pendingIntent)
        Log.d(TAG, "Scheduled alarm ${alarm.id} for $triggerTime")
    }

    override fun cancelAlarm(alarm: ClockItemEntity) {
        cancelAlarmById(alarm.id)
    }

    override fun cancelAlarmById(alarmId: Long) {
        val requestCode = alarmId.toInt()
        val intent = Intent(context, ClockAlarmReceiver::class.java).apply {
            action = ClockConstants.ACTION_ALARM_TRIGGER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.cancel(pendingIntent)
        pendingIntent.cancel()

        cancelSnooze(alarmId)
        Log.d(TAG, "Cancelled alarm $alarmId")
    }

    override fun scheduleSnooze(alarmId: Long, title: String, snoozeMinutes: Int, isVibrate: Boolean) {
        val snoozeTriggerTime = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000L)
        val requestCode = (alarmId + SNOOZE_CODE_OFFSET).toInt()

        val intent = Intent(context, ClockAlarmReceiver::class.java).apply {
            action = ClockConstants.ACTION_ALARM_TRIGGER
            putExtra(ClockConstants.EXTRA_ALARM_ID, alarmId)
            putExtra(ClockConstants.EXTRA_ALARM_TITLE, title)
            putExtra(ClockConstants.EXTRA_IS_SNOOZE, true)
            putExtra(ClockConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(ClockConstants.EXTRA_IS_VIBRATE, isVibrate)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, ClockMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExact(snoozeTriggerTime, showPendingIntent, pendingIntent)
        Log.d(TAG, "Scheduled snooze for alarm $alarmId in $snoozeMinutes minutes")
    }

    override fun cancelSnooze(alarmId: Long) {
        val requestCode = (alarmId + SNOOZE_CODE_OFFSET).toInt()
        val intent = Intent(context, ClockAlarmReceiver::class.java).apply {
            action = ClockConstants.ACTION_ALARM_TRIGGER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun scheduleExact(
        triggerTime: Long,
        showPendingIntent: PendingIntent,
        pendingIntent: PendingIntent
    ) {
        val manager = alarmManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (manager.canScheduleExactAlarms()) {
                    manager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent),
                        pendingIntent
                    )
                } else {
                    manager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                }
            } else {
                manager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent),
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while scheduling exact alarm, falling back to inexact", e)
            try {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } catch (ex: Exception) {
                Log.e(TAG, "Failed fallback alarm scheduling", ex)
            }
        }
    }
}
