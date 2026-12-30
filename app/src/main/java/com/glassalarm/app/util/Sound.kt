package com.glassalarm.app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.glassalarm.app.R
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.data.CustomSoundIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

fun soundResId(soundId: String): Int? = when (soundId) {
    "dawn" -> R.raw.dawn
    "pulse" -> R.raw.pulse
    "beep" -> R.raw.beep
    "chime" -> R.raw.chime
    "tide" -> R.raw.tide
    "digital" -> R.raw.digital
    else -> null
}

/** Absolute path of an imported custom MP3 for [soundId] ("custom:<id>") if it still exists. */
fun customSoundPath(context: Context, soundId: String): String? {
    if (CustomSoundIds.idFromKey(soundId) == null) return null
    val sound = AppPrefs.get(context).getCustomSoundByKey(soundId) ?: return null
    return sound.filePath.takeIf { File(it).exists() }
}

/** Small looping preview player used by the sound picker (presets, system and custom MP3). */
class SoundPreviewPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var ringtone: android.media.Ringtone? = null

    var currentId: String? = null
        private set

    @Synchronized
    fun toggle(soundId: String): String? {
        val previouslyPlaying = currentId
        stop()
        if (previouslyPlaying == soundId) return null
        runCatching {
            val customPath = customSoundPath(context, soundId)
            when {
                customPath != null -> {
                    val mp = MediaPlayer()
                    mp.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    mp.setDataSource(customPath)
                    mp.isLooping = true
                    mp.setVolume(0.75f, 0.75f)
                    mp.prepare()
                    mp.start()
                    player = mp
                }
                soundId == "system" -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ringtone = RingtoneManager.getRingtone(context, uri)?.also { it.play() }
                }
                else -> {
                    val res = soundResId(soundId) ?: return null
                    player = MediaPlayer.create(context, res)?.also {
                        it.isLooping = true
                        it.setVolume(0.75f, 0.75f)
                        it.start()
                    }
                }
            }
            currentId = soundId
        }
        return currentId
    }

    @Synchronized
    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { ringtone?.stop() }
        ringtone = null
        currentId = null
    }
}

/** Owns alarm audio, vibration, audio focus and gradual volume ramp. */
class AlarmRinger(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: MediaPlayer? = null
    private var rampJob: Job? = null
    private var vibrator: Vibrator? = null
    private var originalAlarmVolume: Int? = null
    private var focusRequest: AudioFocusRequest? = null

    fun start(
        soundId: String,
        volume: Float,
        vibration: Boolean,
        gradualWakeSeconds: Int,
    ) {
        stop()
        val safeVolume = volume.coerceIn(0.05f, 1f)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        runCatching {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                .setWillPauseWhenDucked(false)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        }

        // Make sure the alarm stream is audible even if the user left it low, then restore on stop.
        runCatching {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val targetStream = (max * (0.55f + 0.45f * safeVolume)).roundToInt().coerceIn(1, max.coerceAtLeast(1))
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetStream, 0)
        }

        runCatching {
            val customPath = customSoundPath(context, soundId)
            val res = soundResId(soundId)
            val mp = MediaPlayer()
            mp.setAudioAttributes(attributes)
            when {
                customPath != null -> mp.setDataSource(customPath)
                res != null -> mp.setDataSource(
                    context,
                    Uri.parse("android.resource://${context.packageName}/$res"),
                )
                else -> {
                    val uri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (uri == null) {
                        mp.release()
                        return@runCatching
                    }
                    mp.setDataSource(context, uri)
                }
            }
            mp.isLooping = true
            val initial = if (gradualWakeSeconds > 0) 0.08f.coerceAtMost(safeVolume) else safeVolume
            mp.setVolume(initial, initial)
            mp.prepare()
            mp.start()
            player = mp
            if (gradualWakeSeconds > 0) {
                rampJob = scope.launch {
                    val steps = (gradualWakeSeconds * 2).coerceAtLeast(1)
                    val startVolume = initial
                    for (step in 1..steps) {
                        delay(500)
                        if (!isActive) break
                        val fraction = step.toFloat() / steps
                        val v = startVolume + (safeVolume - startVolume) * fraction
                        runCatching { player?.setVolume(v, v) }
                    }
                }
            }
        }

        if (vibration) {
            runCatching {
                val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    manager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                vibrator = v
                val effect = VibrationEffect.createWaveform(longArrayOf(0L, 700L, 500L), 0)
                v.vibrate(effect)
            }
        }
    }

    fun stop() {
        rampJob?.cancel()
        rampJob = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        originalAlarmVolume?.let { original ->
            runCatching { audioManager.setStreamVolume(AudioManager.STREAM_ALARM, original, 0) }
        }
        originalAlarmVolume = null
        focusRequest?.let { request ->
            runCatching { audioManager.abandonAudioFocusRequest(request) }
        }
        focusRequest = null
    }
}
