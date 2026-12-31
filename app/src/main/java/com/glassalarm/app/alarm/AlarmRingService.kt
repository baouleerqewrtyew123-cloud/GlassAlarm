package com.glassalarm.app.alarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.glassalarm.app.GlassAlarmApplication
import com.glassalarm.app.R
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.music.SleepMusicService
import com.glassalarm.app.util.AlarmRinger

class AlarmRingService : Service() {

    private var ringer: AlarmRinger? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentAlarmId: Long = -1L
    @Volatile
    private var silenced = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GlassAlarm:ring-service").apply {
            setReferenceCounted(false)
            runCatching { acquire(60 * 60 * 1000L) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = AppPrefs.get(this)
        var alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        var snoozeCount = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0) ?: 0
        var wakeCheck = intent?.getBooleanExtra(AlarmScheduler.EXTRA_WAKE_CHECK, false) ?: false
        var scheduledAt = intent?.getLongExtra(
            AlarmScheduler.EXTRA_SCHEDULED_AT,
            System.currentTimeMillis(),
        ) ?: System.currentTimeMillis()

        // START_STICKY / onTaskRemoved restart without extras: restore the persisted ringing state.
        if (alarmId <= 0L) {
            alarmId = prefs.ringingAlarmId()
            snoozeCount = prefs.ringingSnoozeCount()
            wakeCheck = prefs.ringingWakeCheck()
            scheduledAt = prefs.ringingScheduledAt().takeIf { it > 0L } ?: scheduledAt
        }
        if (alarmId <= 0L) {
            stopSelf()
            return START_NOT_STICKY
        }

        val alarm = prefs.getAlarm(alarmId)
        if (alarm == null) {
            prefs.clearRingingState()
            com.glassalarm.app.guard.AlarmGuardState.clear()
            stopSelf()
            return START_NOT_STICKY
        }

        currentAlarmId = alarmId
        if (prefs.snoozeLockAlarmId() == alarmId) prefs.clearSnoozeLock()
        com.glassalarm.app.guard.AlarmGuardState.update(alarmId, snoozeCount, wakeCheck, scheduledAt)
        prefs.setRingingState(alarmId, snoozeCount, wakeCheck, scheduledAt)
        val notification = buildNotification(alarmId, alarm.label, snoozeCount, wakeCheck, scheduledAt)
        val foregroundOk = runCatching { startForegroundCompat(notification) }.isSuccess
        if (!foregroundOk) {
            // Extremely defensive fallback: still post the full-screen notification and keep ringing.
            runCatching { NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification) }
        }

        // The night is over: stop sleep music so it does not fight with the alarm tone.
        runCatching { SleepMusicService.stop(applicationContext) }

        // Fresh ringer for every start command (its coroutine scope is cancelled on stop).
        // If the emergency screen already silenced the ringtone, keep it silent until resumed.
        startRinger(alarm)
        return START_STICKY
    }

    private fun startRinger(alarm: com.glassalarm.app.data.Alarm) {
        ringer?.stop()
        ringer = null
        if (silencedRequested) {
            // Emergency screen was opened before the service finished starting.
            silenced = true
            return
        }
        silenced = false
        ringer = AlarmRinger(applicationContext).also {
            it.start(
                soundId = alarm.soundId,
                volume = alarm.volume,
                vibration = alarm.vibration,
                gradualWakeSeconds = alarm.gradualWakeSeconds,
            )
        }
    }

    /** Emergency button pressed: cut the ringtone and vibration immediately. */
    fun silenceRinging() {
        silenced = true
        ringer?.stop()
        ringer = null
    }

    /** Emergency screen closed without skipping: bring the ringtone back. */
    fun resumeRinging() {
        if (!silenced) return
        val alarm = AppPrefs.get(this).getAlarm(currentAlarmId) ?: return
        startRinger(alarm)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Swiping the app from Recents must not stop a ringing alarm.
        if (com.glassalarm.app.guard.AlarmGuardState.ringing) {
            val id = com.glassalarm.app.guard.AlarmGuardState.alarmId
            if (id > 0L) {
                val snooze = com.glassalarm.app.guard.AlarmGuardState.snoozeCount
                val wake = com.glassalarm.app.guard.AlarmGuardState.wakeCheck
                val scheduled = com.glassalarm.app.guard.AlarmGuardState.scheduledAt
                val restart = Intent(applicationContext, AlarmRingService::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, id)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snooze)
                    putExtra(AlarmScheduler.EXTRA_WAKE_CHECK, wake)
                    putExtra(AlarmScheduler.EXTRA_SCHEDULED_AT, scheduled)
                }
                runCatching { ContextCompat.startForegroundService(applicationContext, restart) }
                runCatching {
                    startActivity(
                        AlarmRingActivity.createIntent(applicationContext, id, snooze, wake, scheduled)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    )
                }
            }
        }
        super.onTaskRemoved(rootIntent)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                },
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(
        alarmId: Long,
        label: String,
        snoozeCount: Int,
        wakeCheck: Boolean,
        scheduledAt: Long,
    ): Notification {
        val ringIntent = AlarmRingActivity.createIntent(
            this, alarmId, snoozeCount, wakeCheck, scheduledAt,
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getActivity(
            this,
            AlarmScheduler.requestCode(alarmId),
            ringIntent,
            flags,
        )
        val title = label.ifBlank { getString(R.string.app_name) }
        return NotificationCompat.Builder(this, GlassAlarmApplication.RING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(getString(R.string.ring_alert))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, true)
            .build()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        ringer?.stop()
        ringer = null
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 4301

        @Volatile
        private var instance: AlarmRingService? = null

        @Volatile
        private var silencedRequested = false

        fun silence() {
            silencedRequested = true
            instance?.silenceRinging()
        }

        fun resume() {
            silencedRequested = false
            instance?.resumeRinging()
        }

        fun start(
            context: Context,
            alarmId: Long,
            snoozeCount: Int,
            wakeCheck: Boolean,
            scheduledAt: Long,
        ) {
            silencedRequested = false
            val intent = Intent(context, AlarmRingService::class.java).apply {
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
                putExtra(AlarmScheduler.EXTRA_WAKE_CHECK, wakeCheck)
                putExtra(AlarmScheduler.EXTRA_SCHEDULED_AT, scheduledAt)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            silencedRequested = false
            // Explicit user dismissal / snooze: clear the guard state before the service goes away.
            runCatching { com.glassalarm.app.guard.AlarmGuardState.clear() }
            runCatching { AppPrefs.get(context).clearRingingState() }
            runCatching { context.stopService(Intent(context, AlarmRingService::class.java)) }
        }
    }
}