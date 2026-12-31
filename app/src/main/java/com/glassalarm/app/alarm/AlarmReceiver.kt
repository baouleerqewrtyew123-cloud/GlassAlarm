package com.glassalarm.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.glassalarm.app.data.AppPrefs

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_RING) return
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return
        val prefs = AppPrefs.get(context)
        val alarm = prefs.getAlarm(alarmId) ?: return
        // A wake-up check must ring even when the original one-time alarm was switched off.
        val wakeCheck = intent.getBooleanExtra(AlarmScheduler.EXTRA_WAKE_CHECK, false)
        // A snoozed alarm is always due: the lock guarantees it cannot be silently disabled.
        val snoozeDue = prefs.snoozeLockAlarmId() == alarmId &&
            System.currentTimeMillis() < prefs.snoozeLockUntil() + 5 * 60_000L
        if (!alarm.enabled && !wakeCheck && !snoozeDue) return

        val snoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0)
        val scheduledAt = intent.getLongExtra(
            AlarmScheduler.EXTRA_SCHEDULED_AT,
            System.currentTimeMillis(),
        )

        // The snoozed alarm is ringing again: its lock is released until the user snoozes it again.
        if (prefs.snoozeLockAlarmId() == alarmId) prefs.clearSnoozeLock()

        // Activate the accessibility guard / overlay immediately, even before the activity opens.
        runCatching {
            com.glassalarm.app.guard.AlarmGuardState.update(alarmId, snoozeCount, wakeCheck, scheduledAt)
            prefs.setRingingState(alarmId, snoozeCount, wakeCheck, scheduledAt)
        }

        // Keep the CPU awake long enough to start the foreground service and full-screen UI.
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = power.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "GlassAlarm:ring-receiver",
        )
        runCatching { wakeLock.acquire(15_000L) }
        try {
            AlarmRingService.start(context, alarmId, snoozeCount, wakeCheck, scheduledAt)
        } finally {
            runCatching { if (wakeLock.isHeld) wakeLock.release() }
        }

        // Extra fallback for devices where the full-screen-intent notification is delayed.
        runCatching {
            context.startActivity(
                AlarmRingActivity.createIntent(context, alarmId, snoozeCount, wakeCheck, scheduledAt)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        }
    }
}