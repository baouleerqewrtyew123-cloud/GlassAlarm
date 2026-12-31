package com.glassalarm.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.glassalarm.app.MainActivity
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.data.RepeatDays
import java.util.Calendar

object AlarmScheduler {
    const val ACTION_RING = "com.glassalarm.app.action.RING"
    const val EXTRA_ALARM_ID = "alarm_id"
    const val EXTRA_SNOOZE_COUNT = "snooze_count"
    const val EXTRA_WAKE_CHECK = "wake_check"
    const val EXTRA_SCHEDULED_AT = "scheduled_at"
    const val EXTRA_TRIGGER_AT = "trigger_at"

    private const val WAKE_CHECK_XOR = 0x2B2B2B2B

    fun requestCode(alarmId: Long): Int = (alarmId xor (alarmId ushr 32)).toInt()

    private fun wakeCheckRequestCode(alarmId: Long): Int = requestCode(alarmId) xor WAKE_CHECK_XOR

    /**
     * Returns the next wall-clock trigger for [alarm], or null when it should not ring again.
     * Pure function so it can be unit tested without Android.
     */
    fun nextTriggerMillis(alarm: Alarm, nowMillis: Long): Long? {
        val oneShot = alarm.oneShotAt
        if (oneShot != null) return if (oneShot > nowMillis) oneShot else null

        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (offset in 0..7) {
            val candidate = (target.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val millis = candidate.timeInMillis
            if (millis <= nowMillis) continue
            if (alarm.repeatMask == 0) return millis
            val dayIndex = RepeatDays.mondayIndex(candidate.get(Calendar.DAY_OF_WEEK))
            if (RepeatDays.has(alarm.repeatMask, dayIndex)) return millis
        }
        return null
    }

    /** Schedules the next occurrence of [alarm]. Returns the trigger time, or null if not scheduled. */
    fun scheduleAlarm(context: Context, alarm: Alarm): Long? {
        cancelAlarm(context, alarm.id)
        if (!alarm.enabled) return null
        val triggerAt = nextTriggerMillis(alarm, System.currentTimeMillis()) ?: return null
        val intent = ringIntent(context, alarm.id).apply {
            putExtra(EXTRA_SCHEDULED_AT, triggerAt)
            putExtra(EXTRA_TRIGGER_AT, triggerAt)
            putExtra(EXTRA_WAKE_CHECK, false)
            putExtra(EXTRA_SNOOZE_COUNT, 0)
        }
        setAlarm(context, requestCode(alarm.id), intent, triggerAt, alarm.id)
        return triggerAt
    }

    fun scheduleSnooze(
        context: Context,
        alarm: Alarm,
        snoozeCount: Int,
        minutes: Int,
    ): Long = scheduleSnoozeAt(
        context = context,
        alarm = alarm,
        snoozeCount = snoozeCount,
        triggerAt = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L,
    )

    /** Schedules a snooze for an exact wall-clock time (used to restore a snooze after reboot). */
    fun scheduleSnoozeAt(
        context: Context,
        alarm: Alarm,
        snoozeCount: Int,
        triggerAt: Long,
    ): Long {
        val intent = ringIntent(context, alarm.id).apply {
            putExtra(EXTRA_SCHEDULED_AT, triggerAt)
            putExtra(EXTRA_TRIGGER_AT, triggerAt)
            putExtra(EXTRA_WAKE_CHECK, false)
            putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        setAlarm(context, requestCode(alarm.id), intent, triggerAt, alarm.id)
        return triggerAt
    }

    /**
     * Restarts a ringing alarm right after reboot: the persisted ringing state was active, so
     * schedule the ring broadcast for "right now" instead of waiting for the next day.
     */
    fun triggerRingNow(
        context: Context,
        alarmId: Long,
        snoozeCount: Int,
        wakeCheck: Boolean,
        scheduledAt: Long,
    ) {
        if (alarmId <= 0L) return
        val triggerAt = System.currentTimeMillis() + 900L
        val intent = ringIntent(context, alarmId).apply {
            putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
            putExtra(EXTRA_WAKE_CHECK, wakeCheck)
            putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        val requestCode = requestCode(alarmId) xor 0x51A7E5
        setAlarm(context, requestCode, intent, triggerAt, alarmId)
    }

    fun scheduleWakeCheck(context: Context, alarm: Alarm, minutes: Int): Long {
        val triggerAt = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L
        val intent = ringIntent(context, alarm.id).apply {
            putExtra(EXTRA_SCHEDULED_AT, triggerAt)
            putExtra(EXTRA_TRIGGER_AT, triggerAt)
            putExtra(EXTRA_WAKE_CHECK, true)
            putExtra(EXTRA_SNOOZE_COUNT, 0)
        }
        setAlarm(context, wakeCheckRequestCode(alarm.id), intent, triggerAt, alarm.id)
        return triggerAt
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (req in listOf(requestCode(alarmId), wakeCheckRequestCode(alarmId))) {
            val intent = ringIntent(context, alarmId)
            val pi = PendingIntent.getBroadcast(
                context, req, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pi != null) {
                manager.cancel(pi)
                pi.cancel()
            }
        }
        // also cancel any obsolete source intent without extras
        val legacy = PendingIntent.getBroadcast(
            context, requestCode(alarmId), Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (legacy != null) {
            manager.cancel(legacy)
            legacy.cancel()
        }
    }

    fun rescheduleAll(context: Context) {
        val prefs = AppPrefs.get(context)
        val now = System.currentTimeMillis()

        // A snoozed alarm keeps its exact snooze time and its lock across a reboot.
        val snoozeId = prefs.snoozeLockAlarmId()
        val snoozeUntil = prefs.snoozeLockUntil()
        var restoredSnoozeId = -1L
        if (snoozeId > 0L) {
            val snoozed = prefs.getAlarm(snoozeId)
            if (snoozed != null && snoozeUntil > now) {
                // The lock guarantees the snooze rings even if the flag was flipped elsewhere.
                if (!snoozed.enabled) prefs.upsertAlarm(snoozed.copy(enabled = true))
                scheduleSnoozeAt(context, snoozed, prefs.snoozeLockCount(), snoozeUntil)
                restoredSnoozeId = snoozeId
            } else {
                prefs.clearSnoozeLock()
            }
        }

        prefs.loadAlarms().forEach { alarm ->
            if (alarm.id == restoredSnoozeId) return@forEach
            if (alarm.quick && (alarm.oneShotAt ?: 0L) <= now) {
                cancelAlarm(context, alarm.id)
                prefs.deleteAlarm(alarm.id)
            } else if (alarm.enabled) {
                scheduleAlarm(context, alarm)
            } else {
                cancelAlarm(context, alarm.id)
            }
        }
    }

    /**
     * Called after the user finishes the ringing screen. Schedules the next repeat or
     * a wake-up check, disables one-time alarms and removes finished quick alarms.
     */
    fun afterDismissed(context: Context, alarmId: Long, wasWakeCheck: Boolean): Alarm? {
        val prefs = AppPrefs.get(context)
        val alarm = prefs.getAlarm(alarmId) ?: return null
        if (wasWakeCheck) {
            cancelWakeCheck(context, alarmId)
            return alarm
        }

        if (alarm.quick) {
            cancelAlarm(context, alarmId)
            prefs.deleteAlarm(alarmId)
            return null
        }
        if (prefs.snoozeLockAlarmId() == alarmId) prefs.clearSnoozeLock()

        val updated: Alarm
        if (alarm.repeatMask == 0) {
            updated = alarm.copy(enabled = false)
            prefs.upsertAlarm(updated)
            cancelAlarm(context, alarmId)
        } else {
            updated = alarm
            scheduleAlarm(context, alarm)
        }
        if (updated.wakeCheckMinutes > 0) {
            scheduleWakeCheck(context, updated, updated.wakeCheckMinutes)
        }
        return updated
    }

    private fun cancelWakeCheck(context: Context, alarmId: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            wakeCheckRequestCode(alarmId),
            ringIntent(context, alarmId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            manager.cancel(pi)
            pi.cancel()
        }
    }

    private fun ringIntent(context: Context, alarmId: Long): Intent =
        Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_RING
            putExtra(EXTRA_ALARM_ID, alarmId)
        }

    private fun setAlarm(
        context: Context,
        requestCode: Int,
        intent: Intent,
        triggerAt: Long,
        alarmId: Long,
    ) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val broadcast = PendingIntent.getBroadcast(context, requestCode, intent, flags)
        val showIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            flags,
        )
        try {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), broadcast)
        } catch (_: SecurityException) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, broadcast)
                } else {
                    manager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, broadcast)
                }
            } catch (_: SecurityException) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, broadcast)
            }
        }
    }
}