package com.example.clockapp

import com.example.clockapp.data.local.ClockItemEntity
import com.example.clockapp.util.ClockTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ClockTimeUtilsTest {

    @Test
    fun testFormatTime12Hour() {
        assertEquals("12:00", ClockTimeUtils.formatTime(0, 0, false))
        assertEquals("12:30", ClockTimeUtils.formatTime(12, 30, false))
        assertEquals("07:05", ClockTimeUtils.formatTime(7, 5, false))
        assertEquals("09:45", ClockTimeUtils.formatTime(21, 45, false))
    }

    @Test
    fun testFormatTime24Hour() {
        assertEquals("00:00", ClockTimeUtils.formatTime(0, 0, true))
        assertEquals("07:05", ClockTimeUtils.formatTime(7, 5, true))
        assertEquals("21:45", ClockTimeUtils.formatTime(21, 45, true))
    }

    @Test
    fun testGetAmPm() {
        assertEquals("AM", ClockTimeUtils.getAmPm(0))
        assertEquals("AM", ClockTimeUtils.getAmPm(11))
        assertEquals("PM", ClockTimeUtils.getAmPm(12))
        assertEquals("PM", ClockTimeUtils.getAmPm(23))
    }

    @Test
    fun testOneTimeAlarm_FutureToday() {
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fromTime = baseCal.timeInMillis

        val alarm = ClockItemEntity(hour = 9, minute = 0)
        val trigger = ClockTimeUtils.calculateNextTriggerTime(alarm, fromTime)

        val triggerCal = Calendar.getInstance().apply { timeInMillis = trigger }
        assertEquals(9, triggerCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, triggerCal.get(Calendar.MINUTE))
        assertEquals(baseCal.get(Calendar.DAY_OF_YEAR), triggerCal.get(Calendar.DAY_OF_YEAR))
        assertTrue(trigger > fromTime)
    }

    @Test
    fun testOneTimeAlarm_PastToday_SchedulesTomorrow() {
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fromTime = baseCal.timeInMillis

        val alarm = ClockItemEntity(hour = 10, minute = 0)
        val trigger = ClockTimeUtils.calculateNextTriggerTime(alarm, fromTime)

        val triggerCal = Calendar.getInstance().apply { timeInMillis = trigger }
        assertEquals(10, triggerCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, triggerCal.get(Calendar.MINUTE))
        assertTrue(trigger > fromTime)

        val expectedCal = (baseCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        assertEquals(expectedCal.get(Calendar.DAY_OF_YEAR), triggerCal.get(Calendar.DAY_OF_YEAR))
    }

    @Test
    fun testRecurringAlarm_NextOccurrence() {
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fromTime = baseCal.timeInMillis

        val alarm = ClockItemEntity(
            hour = 7,
            minute = 0,
            repeatDays = setOf(Calendar.WEDNESDAY, Calendar.FRIDAY)
        )
        val trigger = ClockTimeUtils.calculateNextTriggerTime(alarm, fromTime)
        val triggerCal = Calendar.getInstance().apply { timeInMillis = trigger }

        assertEquals(Calendar.WEDNESDAY, triggerCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(7, triggerCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, triggerCal.get(Calendar.MINUTE))
        assertTrue(trigger > fromTime)
    }

    @Test
    fun testIsDateInPast() {
        val pastCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        assertTrue(
            ClockTimeUtils.isDateInPast(
                pastCal.get(Calendar.YEAR),
                pastCal.get(Calendar.MONTH),
                pastCal.get(Calendar.DAY_OF_MONTH),
                12,
                0
            )
        )

        val futureCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 2)
        }
        assertFalse(
            ClockTimeUtils.isDateInPast(
                futureCal.get(Calendar.YEAR),
                futureCal.get(Calendar.MONTH),
                futureCal.get(Calendar.DAY_OF_MONTH),
                12,
                0
            )
        )
    }
}
