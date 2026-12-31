package com.glassalarm.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import com.glassalarm.app.alarm.AlarmScheduler
import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.data.AppSettings
import com.glassalarm.app.data.CustomSound
import com.glassalarm.app.data.CustomSoundIds
import com.glassalarm.app.data.FontChoice
import com.glassalarm.app.data.PaletteId
import com.glassalarm.app.data.StyleMode
import com.glassalarm.app.data.WakeRecord
import com.glassalarm.app.music.SleepMusicService
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = AppPrefs.get(app)

    var alarms by mutableStateOf(sortAlarms(prefs.loadAlarms()))
        private set
    var settings by mutableStateOf(prefs.loadSettings())
        private set
    var records by mutableStateOf(prefs.loadWakeRecords())
        private set
    var customSounds by mutableStateOf(prefs.loadCustomSounds())
        private set
    var sleepMusicPlaying by mutableStateOf(prefs.sleepMusicPlaying())
        private set
    var sleepMusicSoundId by mutableStateOf(prefs.sleepMusicSoundId())
        private set
    var sleepMusicStartedAt by mutableStateOf(prefs.sleepMusicStartedAt())
        private set
    var sleepMusicEndsAt by mutableStateOf(prefs.sleepMusicEndsAt())
        private set
    var snoozeLockAlarmId by mutableStateOf(prefs.snoozeLockAlarmId())
        private set
    var snoozeLockUntil by mutableStateOf(prefs.snoozeLockUntil())
        private set

    private var lastRevision: Long = prefs.revision

    /**
     * Re-reads persisted state only when something actually changed in [AppPrefs].
     * This keeps ON_RESUME cheap instead of re-parsing every JSON blob on each resume.
     */
    fun refresh() {
        if (prefs.revision == lastRevision) {
            refreshSleepMusic()
            return
        }
        lastRevision = prefs.revision
        alarms = sortAlarms(prefs.loadAlarms())
        settings = prefs.loadSettings()
        records = prefs.loadWakeRecords()
        customSounds = prefs.loadCustomSounds()
        snoozeLockAlarmId = prefs.snoozeLockAlarmId()
        snoozeLockUntil = prefs.snoozeLockUntil()
        refreshSleepMusic()
    }

    /** True while [alarmId] is snoozed and therefore must not be switched off. */
    fun isSnoozeLocked(alarmId: Long): Boolean =
        prefs.snoozeLockAlarmId() == alarmId && System.currentTimeMillis() < prefs.snoozeLockUntil()

    fun refreshSleepMusic() {
        sleepMusicPlaying = prefs.sleepMusicPlaying()
        sleepMusicSoundId = prefs.sleepMusicSoundId()
        sleepMusicStartedAt = prefs.sleepMusicStartedAt()
        sleepMusicEndsAt = prefs.sleepMusicEndsAt()
    }

    // -------------------------------------------------------------- Settings

    fun updateSettings(newSettings: AppSettings) {
        prefs.saveSettings(newSettings)
        settings = newSettings
    }

    fun updateAi(ai: AiConfig) {
        val updated = settings.copy(ai = ai)
        prefs.saveAiConfig(ai)
        settings = updated
    }

    fun setStyle(style: StyleMode, fromWelcome: Boolean = false) {
        val current = settings.palette
        val palette = when (style) {
            StyleMode.FROSTED_GLASS ->
                if (current == PaletteId.GLASS_DARK || current == PaletteId.CRIMSON) PaletteId.BLUE else current
            StyleMode.LIQUID_GLASS ->
                if (current == PaletteId.CRIMSON) PaletteId.GLASS_DARK else current
            StyleMode.DEFAULT ->
                if (current == PaletteId.GLASS_DARK) PaletteId.CRIMSON else current
        }
        updateSettings(settings.copy(style = style, palette = palette))
    }

    fun setPalette(palette: PaletteId) {
        updateSettings(settings.copy(palette = palette))
    }

    fun setLanguage(lang: String) {
        val updated = settings.copy(language = lang)
        prefs.saveLanguage(lang)
        settings = updated
        runCatching {
            Locale.setDefault(Locale(lang))
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
        }
    }

    fun completeOnboarding() {
        prefs.setOnboarded()
        settings = settings.copy(onboarded = true)
    }

    // ---------------------------------------------------------------- Images

    /**
     * Decodes a picked image, respects EXIF rotation, scales it down and stores a private JPEG.
     * Returns the absolute path or null when the file could not be read.
     */
    private fun importImage(uri: Uri, prefix: String): String? {
        val app = getApplication<Application>()
        return try {
            val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            // TODO: читать потоком — на больших HEIC readBytes() держит файл в памяти целиком
            if (bytes.isEmpty()) return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val sourceLargest = max(bounds.outWidth, bounds.outHeight)
            if (sourceLargest <= 0) return null

            var sample = 1
            while (sourceLargest / sample > 2600) sample *= 2
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sample }
            var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions) ?: return null

            val orientation = runCatching {
                ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
            }
            if (!matrix.isIdentity) {
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            }

            val largest = max(bitmap.width, bitmap.height)
            if (largest > 2000) {
                val scale = 2000f / largest
                bitmap = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                    (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
            }

            val file = File(app.filesDir, "bg_${prefix}_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out) }
            if (file.length() <= 0L) {
                runCatching { file.delete() }
                return null
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun importAppBackground(uri: Uri): Boolean {
        val path = importImage(uri, "app") ?: return false
        val oldPath = settings.backgroundImagePath
        updateSettings(settings.copy(backgroundImagePath = path))
        if (!oldPath.isNullOrBlank() && oldPath != path) runCatching { File(oldPath).delete() }
        return true
    }

    fun clearAppBackground() {
        val oldPath = settings.backgroundImagePath
        updateSettings(settings.copy(backgroundImagePath = null))
        if (!oldPath.isNullOrBlank()) runCatching { File(oldPath).delete() }
    }

    /** Copies an image for an alarm background; the editor stores the returned path on the alarm. */
    fun importAlarmBackground(uri: Uri): String? = importImage(uri, "alarm")

    // ------------------------------------------------------------ Custom MP3

    /**
     * Copies a picked audio file (MP3 and other MediaPlayer-friendly formats) into private
     * app storage and adds it to the shared alarm/sleep-music sound library.
     */
    fun importCustomSound(uri: Uri): CustomSound? {
        val app = getApplication<Application>()
        val resolver = app.contentResolver
        return try {
            var displayName: String? = null
            runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) displayName = cursor.getString(index)
                    }
                }
            }
            val rawName = displayName?.substringBeforeLast('.')?.trim().orEmpty()
            val name = rawName.take(60).ifBlank { "MP3" }
            val extFromName = displayName
                ?.substringAfterLast('.', "")
                ?.lowercase(Locale.US)
                ?.takeIf { ext -> ext.length in 1..5 && ext.all { it.isLetterOrDigit() } }
            val extFromMime = when (resolver.getType(uri)?.lowercase(Locale.US)) {
                "audio/mpeg", "audio/mp3" -> "mp3"
                "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
                "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
                "audio/ogg" -> "ogg"
                "audio/flac", "audio/x-flac" -> "flac"
                "audio/aac" -> "aac"
                else -> null
            }
            val ext = extFromName ?: extFromMime ?: "mp3"

            val dir = File(app.filesDir, "sounds").apply { runCatching { mkdirs() } }
            val token = UUID.randomUUID().toString()
            val file = File(dir, "sound_$token.$ext")
            val input = resolver.openInputStream(uri) ?: return null
            input.use { source ->
                file.outputStream().use { target -> source.copyTo(target) }
            }
            if (file.length() <= 0L) {
                runCatching { file.delete() }
                return null
            }
            val sound = CustomSound(
                id = "s_$token",
                name = name,
                filePath = file.absolutePath,
                coverPath = null,
                addedAt = System.currentTimeMillis(),
            )
            prefs.addCustomSound(sound)
            customSounds = prefs.loadCustomSounds()
            sound
        } catch (_: Exception) {
            null
        }
    }

    /** Attaches/replaces a cover picture for a custom sound (raw id or "custom:<id>"). */
    fun importSoundCover(soundIdOrKey: String, uri: Uri): Boolean {
        val id = CustomSoundIds.idFromKey(soundIdOrKey) ?: soundIdOrKey
        val existing = prefs.getCustomSound(id) ?: return false
        val path = importImage(uri, "cover") ?: return false
        val oldPath = existing.coverPath
        val updated = existing.copy(coverPath = path)
        prefs.updateCustomSound(updated)
        if (!oldPath.isNullOrBlank() && oldPath != path) runCatching { File(oldPath).delete() }
        customSounds = prefs.loadCustomSounds()
        return true
    }

    fun deleteCustomSound(id: String) {
        val sound = prefs.getCustomSound(id) ?: return
        val key = CustomSoundIds.key(id)
        if (prefs.sleepMusicPlaying() && prefs.sleepMusicSoundId() == key) {
            stopSleepMusic()
        }
        // Alarms that referenced the deleted file fall back to the system alarm tone.
        prefs.loadAlarms().forEach { alarm ->
            if (alarm.soundId == key) {
                prefs.upsertAlarm(alarm.copy(soundId = "system"))
            }
        }
        alarms = sortAlarms(prefs.loadAlarms())
        runCatching { File(sound.filePath).delete() }
        sound.coverPath?.let { runCatching { File(it).delete() } }
        prefs.deleteCustomSound(id)
        customSounds = prefs.loadCustomSounds()
    }

    // ------------------------------------------------------------------ Fonts

    /** Copies a user-picked .ttf/.otf into app storage and activates it. */
    fun importFont(uri: Uri): Boolean {
        val app = getApplication<Application>()
        val newFile = File(app.filesDir, "custom_font_${System.currentTimeMillis()}.ttf")
        return try {
            val input = app.contentResolver.openInputStream(uri) ?: return false
            input.use { source ->
                newFile.outputStream().use { target -> source.copyTo(target) }
            }
            Typeface.createFromFile(newFile)
            val oldPath = settings.customFontPath
            updateSettings(settings.copy(fontChoice = FontChoice.CUSTOM, customFontPath = newFile.absolutePath))
            if (!oldPath.isNullOrBlank() && oldPath != newFile.absolutePath) {
                runCatching { File(oldPath).delete() }
            }
            true
        } catch (_: Exception) {
            runCatching { if (newFile.exists()) newFile.delete() }
            false
        }
    }

    fun resetFont() {
        val oldPath = settings.customFontPath
        updateSettings(settings.copy(fontChoice = FontChoice.SERIF, customFontPath = null))
        if (!oldPath.isNullOrBlank()) runCatching { File(oldPath).delete() }
    }

    // ---------------------------------------------------------------- Alarms

    /** Returns false when the alarm is snoozed and therefore locked against edits. */
    fun saveAlarm(alarm: Alarm): Boolean {
        if (isSnoozeLocked(alarm.id)) return false
        val previousBackground = prefs.getAlarm(alarm.id)?.backgroundImagePath
        prefs.upsertAlarm(alarm)
        if (alarm.enabled) {
            AlarmScheduler.scheduleAlarm(getApplication(), alarm)
        } else {
            AlarmScheduler.cancelAlarm(getApplication(), alarm.id)
        }
        if (!previousBackground.isNullOrBlank() &&
            previousBackground != alarm.backgroundImagePath &&
            previousBackground != settings.backgroundImagePath
        ) {
            runCatching { File(previousBackground).delete() }
        }
        alarms = sortAlarms(prefs.loadAlarms())
        return true
    }

    /** Returns false (and changes nothing) while the alarm is snoozed and locked. */
    fun setAlarmEnabled(alarm: Alarm, enabled: Boolean): Boolean {
        if (isSnoozeLocked(alarm.id)) return false
        return saveAlarm(alarm.copy(enabled = enabled))
    }

    /** Returns false (and changes nothing) while the alarm is snoozed and locked. */
    fun deleteAlarm(id: Long): Boolean {
        if (isSnoozeLocked(id)) return false
        val previousBackground = prefs.getAlarm(id)?.backgroundImagePath
        AlarmScheduler.cancelAlarm(getApplication(), id)
        prefs.deleteAlarm(id)
        if (!previousBackground.isNullOrBlank() && previousBackground != settings.backgroundImagePath) {
            runCatching { File(previousBackground).delete() }
        }
        alarms = sortAlarms(prefs.loadAlarms())
        return true
    }

    /** Quick alarm: no missions, rings at now + minutes. */
    fun addQuickAlarm(minutes: Int, soundId: String, volume: Float) {
        val now = System.currentTimeMillis()
        val target = now + minutes.coerceAtLeast(1) * 60_000L
        val cal = Calendar.getInstance().apply { timeInMillis = target }
        val quick = Alarm(
            id = now,
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            label = "",
            enabled = true,
            repeatMask = 0,
            soundId = soundId,
            volume = volume,
            vibration = true,
            gradualWakeSeconds = 0,
            snoozeMinutes = 0,
            snoozeTimes = 0,
            wakeCheckMinutes = 0,
            missions = emptyList(),
            oneShotAt = target,
            quick = true,
            iconKey = "bolt",
        )
        saveAlarm(quick)
    }

    // --------------------------------------------------------------- Records

    fun clearHistory() {
        prefs.clearHistory()
        records = emptyList()
    }

    // ----------------------------------------------------------- Sleep music

    fun startSleepMusic(soundKey: String, timerMinutes: Int) {
        val app = getApplication<Application>()
        val now = System.currentTimeMillis()
        val endsAt = if (timerMinutes > 0) now + timerMinutes * 60_000L else 0L
        prefs.setSleepMusicState(soundKey, now, endsAt)
        SleepMusicService.start(app, soundKey, timerMinutes)
        refreshSleepMusic()
    }

    fun stopSleepMusic() {
        val app = getApplication<Application>()
        prefs.clearSleepMusicState()
        SleepMusicService.stop(app)
        refreshSleepMusic()
    }

    private fun sortAlarms(list: List<Alarm>): List<Alarm> =
        list.sortedBy { it.hour * 60 + it.minute }
}
