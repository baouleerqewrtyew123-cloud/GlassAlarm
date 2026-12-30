package com.glassalarm.app

import com.glassalarm.app.alarm.AlarmScheduler
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.RepeatDays
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AlarmMathTest {

    private lateinit var previousZone: TimeZone

    @Before
    fun setUp() {
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(previousZone)
    }

    private fun utc(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
        }.timeInMillis

    @Test
    fun nonRepeatingAlarmLaterTodayRingsToday() {
        val alarm = Alarm(hour = 7, minute = 30, repeatMask = 0)
        val now = utc(2026, 1, 5, 6, 0)
        assertEquals(utc(2026, 1, 5, 7, 30), AlarmScheduler.nextTriggerMillis(alarm, now))
    }

    @Test
    fun nonRepeatingAlarmAfterTimeRingsTomorrow() {
        val alarm = Alarm(hour = 7, minute = 30, repeatMask = 0)
        val now = utc(2026, 1, 5, 8, 0)
        assertEquals(utc(2026, 1, 6, 7, 30), AlarmScheduler.nextTriggerMillis(alarm, now))
    }

    @Test
    fun nonRepeatingAlarmAtExactMinuteMovesToTomorrow() {
        val alarm = Alarm(hour = 7, minute = 30, repeatMask = 0)
        val now = utc(2026, 1, 5, 7, 30)
        assertEquals(utc(2026, 1, 6, 7, 30), AlarmScheduler.nextTriggerMillis(alarm, now))
    }

    @Test
    fun weekdayAlarmSkipsWeekend() {
        // 2026-01-09 is a Friday. Next weekday occurrence is Monday 2026-01-12.
        val alarm = Alarm(hour = 7, minute = 0, repeatMask = RepeatDays.WEEKDAYS)
        val now = utc(2026, 1, 9, 8, 0)
        assertEquals(utc(2026, 1, 12, 7, 0), AlarmScheduler.nextTriggerMillis(alarm, now))
    }

    @Test
    fun sundayOnlyAlarmFindsNextSunday() {
        // 2026-01-05 is a Monday; bit 6 is Sunday.
        val alarm = Alarm(hour = 9, minute = 15, repeatMask = 1 shl 6)
        val now = utc(2026, 1, 5, 10, 0)
        assertEquals(utc(2026, 1, 11, 9, 15), AlarmScheduler.nextTriggerMillis(alarm, now))
    }

    @Test
    fun repeatingAlarmEarlierOnSameDayRingsToday() {
        val alarm = Alarm(hour = 6, minute = 45, repeatMask = RepeatDays.DAILY)
        val now = utc(2026, 1, 5, 6, 0)
        assertEquals(utc(2026, 1, 5, 6, 45), AlarmScheduler.nextTriggerMillis(alarm, now))
    }

    @Test
    fun oneShotAlarmUsesExactTimestampWhenFuture() {
        val target = utc(2026, 2, 1, 12, 0)
        val alarm = Alarm(oneShotAt = target, quick = true)
        assertEquals(target, AlarmScheduler.nextTriggerMillis(alarm, target - 60_000))
        assertNull(AlarmScheduler.nextTriggerMillis(alarm, target))
        assertNull(AlarmScheduler.nextTriggerMillis(alarm, target + 1))
    }
}