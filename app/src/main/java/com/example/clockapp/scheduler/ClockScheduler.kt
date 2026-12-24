package com.example.clockapp.scheduler

import com.example.clockapp.data.local.ClockItemEntity

interface ClockScheduler {
    fun scheduleAlarm(alarm: ClockItemEntity)
    fun cancelAlarm(alarm: ClockItemEntity)
    fun cancelAlarmById(alarmId: Long)
    fun scheduleSnooze(alarmId: Long, title: String, snoozeMinutes: Int, isVibrate: Boolean)
    fun cancelSnooze(alarmId: Long)
}
