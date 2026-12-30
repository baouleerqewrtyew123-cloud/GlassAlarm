package com.glassalarm.app.music

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.glassalarm.app.GlassAlarmApplication
import com.glassalarm.app.MainActivity
import com.glassalarm.app.R
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.data.CustomSoundIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Plays one user-imported MP3 as sleep music in the background (looping) and stops itself
 * when the off-timer ends. State is mirrored in [AppPrefs] so the UI and a sticky restart
 * always know what is playing and when it must stop.
 */
class SleepMusicService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: MediaPlayer? = null
    private var timerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var focusRequest: AudioFocusRequest? = null
    private var currentSoundId: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GlassAlarm:sleep-music").apply {
            setReferenceCounted(false)
            runCatching { acquire(12 * 60 * 60 * 1000L) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val prefs = AppPrefs.get(this)
        val fromIntent = !intent?.getStringExtra(EXTRA_SOUND_ID).isNullOrBlank()
        var soundId = intent?.getStringExtra(EXTRA_SOUND_ID).orEmpty()
        var timerMinutes = intent?.getIntExtra(EXTRA_TIMER_MINUTES, -1) ?: -1

        // START_STICKY restart without extras: restore the persisted playback state.
        if (!fromIntent) {
            if (!prefs.sleepMusicPlaying()) {
                stopSelf()
                return START_NOT_STICKY
            }
            soundId = prefs.sleepMusicSoundId()
            val remaining = prefs.sleepMusicEndsAt() - System.currentTimeMillis()
            if (prefs.sleepMusicEndsAt() > 0L && remaining <= 0L) {
                prefs.clearSleepMusicState()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val sound = prefs.getCustomSoundByKey(soundId)
        if (sound == null || !File(sound.filePath).exists()) {
            prefs.clearSleepMusicState()
            stopSelf()
            return START_NOT_STICKY
        }
        val path = sound.filePath

        val now = System.currentTimeMillis()
        val startedAt: Long
        val endsAt: Long
        if (fromIntent) {
            startedAt = now
            endsAt = if (timerMinutes > 0) now + timerMinutes * 60_000L else 0L
        } else {
            startedAt = prefs.sleepMusicStartedAt()
            endsAt = prefs.sleepMusicEndsAt()
        }
        // If restarted after the timer already elapsed while the process was dead, stop.
        if (endsAt > 0L && endsAt <= now) {
            prefs.clearSleepMusicState()
            stopSelf()
            return START_NOT_STICKY
        }
        currentSoundId = soundId
        prefs.setSleepMusicState(soundId, startedAt, endsAt)

        val trackName = sound.name
        val notification = buildNotification(trackName, endsAt)
        val started = runCatching { startForegroundCompat(notification) }.isSuccess
        if (!started) {
            prefs.clearSleepMusicState()
            stopSelf()
            return START_NOT_STICKY
        }

        stopPlayer()
        runCatching {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            runCatching {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes)
                    .build()
                focusRequest = request
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.requestAudioFocus(request)
            }
            val mp = MediaPlayer()
            mp.setAudioAttributes(attributes)
            mp.setDataSource(path)
            mp.isLooping = true
            mp.setVolume(0.9f, 0.9f)
            mp.prepare()
            mp.start()
            player = mp
        }.onFailure {
            prefs.clearSleepMusicState()
            stopSelf()
            return START_NOT_STICKY
        }

        timerJob?.cancel()
        timerJob = null
        if (endsAt > 0L) {
            timerJob = scope.launch {
                val remaining = (endsAt - System.currentTimeMillis()).coerceAtLeast(1L)
                delay(remaining)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun stopPlayer() {
        timerJob?.cancel()
        timerJob = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        focusRequest?.let { request ->
            runCatching {
                (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(request)
            }
        }
        focusRequest = null
        currentSoundId = ""
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                GlassAlarmApplication.SLEEP_NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                },
            )
        } else {
            startForeground(GlassAlarmApplication.SLEEP_NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(trackName: String, endsAt: Long): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, SleepMusicService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val timerText = if (endsAt > 0L) {
            getString(R.string.music_notification_timer_fmt, clockText(endsAt))
        } else {
            getString(R.string.music_timer_off)
        }
        return NotificationCompat.Builder(this, GlassAlarmApplication.SLEEP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sleep)
            .setContentTitle(getString(R.string.music_notification_title))
            .setContentText(trackName + " · " + timerText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(open)
            .addAction(
                R.drawable.ic_stat_alarm,
                getString(R.string.stop),
                stop,
            )
            .build()
    }

    private fun clockText(millis: Long): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            java.util.Locale.US,
            "%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE),
        )
    }

    override fun onDestroy() {
        stopPlayer()
        scope.cancel()
        runCatching { AppPrefs.get(this).clearSleepMusicState() }
        runCatching {
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.cancel(GlassAlarmApplication.SLEEP_NOTIFICATION_ID)
        }
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.glassalarm.app.action.STOP_SLEEP_MUSIC"
        private const val EXTRA_SOUND_ID = "sound_id"
        private const val EXTRA_TIMER_MINUTES = "timer_minutes"

        fun start(context: Context, soundId: String, timerMinutes: Int) {
            val intent = Intent(context, SleepMusicService::class.java).apply {
                putExtra(EXTRA_SOUND_ID, soundId)
                putExtra(EXTRA_TIMER_MINUTES, timerMinutes)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            runCatching { AppPrefs.get(context).clearSleepMusicState() }
            runCatching { context.stopService(Intent(context, SleepMusicService::class.java)) }
        }
    }
}
