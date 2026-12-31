package com.glassalarm.app.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.data.WakeRecord
import com.glassalarm.app.guard.AlarmGuardState
import com.glassalarm.app.ui.RingScreen
import com.glassalarm.app.ui.theme.GlassAlarmTheme

class AlarmRingActivity : AppCompatActivity() {

    private var alarmId by mutableLongStateOf(-1L)
    private var snoozeCount by mutableIntStateOf(0)
    private var wakeCheck by mutableStateOf(false)
    private var scheduledAt by mutableLongStateOf(System.currentTimeMillis())
    private var lockTaskRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureWindow()
        readIntent(intent)

        setContent {
            val appContext = LocalContext.current
            val settings = remember { AppPrefs.get(appContext).loadSettings() }
            GlassAlarmTheme(settings) {
                val currentId = alarmId
                val currentSnooze = snoozeCount
                val currentWake = wakeCheck
                val alarm = remember(currentId) { AppPrefs.get(appContext).getAlarm(currentId) }
                if (alarm == null) {
                    LaunchedEffect(Unit) { finish() }
                } else {
                    key(currentId, currentSnooze, currentWake) {
                        RingScreen(
                            alarm = alarm,
                            snoozeCount = currentSnooze,
                            isWakeCheck = currentWake,
                            onDismiss = { handleDismiss(alarm, emergencySkip = false) },
                            onSnooze = { handleSnooze(alarm) },
                            onEmergencyStart = { AlarmRingService.silence() },
                            onEmergencyCancel = { AlarmRingService.resume() },
                            onEmergencySkip = { handleDismiss(alarm, emergencySkip = true) },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        AlarmGuardState.setRingActivityVisible(true)
        applyImmersiveAndLock()
    }

    override fun onPause() {
        AlarmGuardState.setRingActivityVisible(false)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveAndLock()
    }

    override fun onDestroy() {
        AlarmGuardState.setRingActivityVisible(false)
        if (isFinishing) runCatching { stopLockTask() }
        super.onDestroy()
    }

    private fun readIntent(source: Intent?) {
        val id = source?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        if (id <= 0L) return
        alarmId = id
        snoozeCount = source?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0) ?: 0
        wakeCheck = source?.getBooleanExtra(AlarmScheduler.EXTRA_WAKE_CHECK, false) ?: false
        scheduledAt = source?.getLongExtra(AlarmScheduler.EXTRA_SCHEDULED_AT, System.currentTimeMillis())
            ?: System.currentTimeMillis()
        // Make the guard active immediately, even if the activity wins the race with the service.
        AlarmGuardState.update(alarmId, snoozeCount, wakeCheck, scheduledAt)
        AppPrefs.get(this).setRingingState(alarmId, snoozeCount, wakeCheck, scheduledAt)
    }

    private fun configureWindow() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        runCatching {
            val keyguard = getSystemService(KeyguardManager::class.java)
            keyguard?.requestDismissKeyguard(this, null)
        }
    }

    /** Hide status/navigation bars and try to pin this task so Home/Recents are blocked. */
    private fun applyImmersiveAndLock() {
        runCatching {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        if (!lockTaskRequested) {
            lockTaskRequested = true
            runCatching { startLockTask() }
        }
    }

    private fun handleDismiss(alarm: Alarm, emergencySkip: Boolean = false) {
        AlarmRingService.stop(this)
        AppPrefs.get(this).clearSnoozeLock()
        val finishedAt = System.currentTimeMillis()
        if (!wakeCheck) {
            AppPrefs.get(this).addWakeRecord(
                WakeRecord(
                    id = finishedAt,
                    alarmId = alarm.id,
                    label = alarm.label,
                    scheduledAt = scheduledAt,
                    dismissedAt = finishedAt,
                    snoozeCount = snoozeCount,
                    missionsCompleted = if (emergencySkip) 0 else alarm.missions.size,
                    quick = alarm.quick,
                    emergencySkip = emergencySkip,
                ),
            )
        }
        AlarmScheduler.afterDismissed(applicationContext, alarm.id, wakeCheck)
        runCatching { stopLockTask() }
        finishAndRemoveTask()
    }

    private fun handleSnooze(alarm: Alarm) {
        AlarmRingService.stop(this)
        val triggerAt = AlarmScheduler.scheduleSnooze(
            context = applicationContext,
            alarm = alarm,
            snoozeCount = snoozeCount + 1,
            minutes = alarm.snoozeMinutes,
        )
        // Lock the alarm until the snooze rings again: the in-app switch stays blocked.
        AppPrefs.get(this).setSnoozeLock(alarm.id, triggerAt, snoozeCount + 1)
        runCatching { stopLockTask() }
        finishAndRemoveTask()
    }

    companion object {
        fun createIntent(
            context: Context,
            alarmId: Long,
            snoozeCount: Int,
            wakeCheck: Boolean,
            scheduledAt: Long,
        ): Intent = Intent(context, AlarmRingActivity::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
            putExtra(AlarmScheduler.EXTRA_WAKE_CHECK, wakeCheck)
            putExtra(AlarmScheduler.EXTRA_SCHEDULED_AT, scheduledAt)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    }
}