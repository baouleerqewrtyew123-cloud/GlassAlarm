package com.glassalarm.app.data

import android.content.Context
import android.content.res.Resources
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * All app data lives in one private SharedPreferences file as JSON.
 * No database, no network sync, no accounts.
 */
class AppPrefs private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val sp = appContext.getSharedPreferences("glass_alarm_prefs", Context.MODE_PRIVATE)

    /**
     * Monotonic counter of every write through this singleton. The ViewModel uses it to skip
     * re-parsing JSON on every ON_RESUME when nothing changed.
     */
    @Volatile
    var revision: Long = 0L
        private set

    private var alarmsCache: List<Alarm>? = null
    private var soundsCache: List<CustomSound>? = null
    private var settingsCache: AppSettings? = null

    private fun bump() {
        revision += 1
    }

    // ---------------------------------------------------------------- Alarms

    @Synchronized
    fun loadAlarms(): List<Alarm> {
        alarmsCache?.let { return it }
        val raw = sp.getString(KEY_ALARMS, null) ?: run {
            alarmsCache = emptyList()
            return emptyList()
        }
        val parsed = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    runCatching { alarmFromJson(o) }.getOrNull()?.let { add(it) }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
        alarmsCache = parsed
        return parsed
    }

    @Synchronized
    fun saveAlarms(alarms: List<Alarm>) {
        val arr = JSONArray()
        alarms.forEach { arr.put(alarmToJson(it)) }
        sp.edit().putString(KEY_ALARMS, arr.toString()).apply()
        alarmsCache = alarms.toList()
        bump()
    }

    @Synchronized
    fun getAlarm(id: Long): Alarm? = loadAlarms().firstOrNull { it.id == id }

    @Synchronized
    fun upsertAlarm(alarm: Alarm) {
        val list = loadAlarms().toMutableList()
        val index = list.indexOfFirst { it.id == alarm.id }
        if (index >= 0) list[index] = alarm else list.add(alarm)
        saveAlarms(list)
    }

    @Synchronized
    fun deleteAlarm(id: Long) {
        saveAlarms(loadAlarms().filterNot { it.id == id })
    }

    // ---------------------------------------------------------- Custom sounds

    @Synchronized
    fun loadCustomSounds(): List<CustomSound> {
        soundsCache?.let { return it }
        val raw = sp.getString(KEY_CUSTOM_SOUNDS, null) ?: run {
            soundsCache = emptyList()
            return emptyList()
        }
        val parsed = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "")
                    val path = o.optString("filePath", "")
                    if (id.isBlank() || path.isBlank()) continue
                    add(
                        CustomSound(
                            id = id,
                            name = o.optString("name", "MP3"),
                            filePath = path,
                            coverPath = if (o.has("coverPath") && !o.isNull("coverPath")) {
                                o.optString("coverPath", "").takeIf { it.isNotBlank() }
                            } else {
                                null
                            },
                            addedAt = o.optLong("addedAt", 0L),
                        ),
                    )
                }
            }.sortedByDescending { it.addedAt }
        } catch (_: Exception) {
            emptyList()
        }
        soundsCache = parsed
        return parsed
    }

    @Synchronized
    fun saveCustomSounds(sounds: List<CustomSound>) {
        val arr = JSONArray()
        sounds.sortedByDescending { it.addedAt }.forEach { s ->
            val o = JSONObject()
                .put("id", s.id)
                .put("name", s.name)
                .put("filePath", s.filePath)
                .put("addedAt", s.addedAt)
            if (s.coverPath != null) o.put("coverPath", s.coverPath)
            arr.put(o)
        }
        sp.edit().putString(KEY_CUSTOM_SOUNDS, arr.toString()).apply()
        soundsCache = sounds.sortedByDescending { it.addedAt }
        bump()
    }

    @Synchronized
    fun addCustomSound(sound: CustomSound) {
        saveCustomSounds(loadCustomSounds().filterNot { it.id == sound.id } + sound)
    }

    @Synchronized
    fun updateCustomSound(sound: CustomSound) {
        val list = loadCustomSounds().toMutableList()
        val index = list.indexOfFirst { it.id == sound.id }
        if (index >= 0) list[index] = sound else list.add(sound)
        saveCustomSounds(list)
    }

    @Synchronized
    fun deleteCustomSound(id: String) {
        saveCustomSounds(loadCustomSounds().filterNot { it.id == id })
    }

    @Synchronized
    fun getCustomSound(id: String): CustomSound? = loadCustomSounds().firstOrNull { it.id == id }

    @Synchronized
    fun getCustomSoundByKey(soundId: String?): CustomSound? {
        val id = CustomSoundIds.idFromKey(soundId) ?: return null
        return getCustomSound(id)
    }

    // --------------------------------------------------------------- Records

    @Synchronized
    fun loadWakeRecords(): List<WakeRecord> {
        val raw = sp.getString(KEY_WAKE_RECORDS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        WakeRecord(
                            id = o.optLong("id", 0L),
                            alarmId = o.optLong("alarmId", 0L),
                            label = o.optString("label", ""),
                            scheduledAt = o.optLong("scheduledAt", 0L),
                            dismissedAt = o.optLong("dismissedAt", 0L),
                            snoozeCount = o.optInt("snoozeCount", 0),
                            missionsCompleted = o.optInt("missionsCompleted", 0),
                            quick = o.optBoolean("quick", false),
                            emergencySkip = o.optBoolean("emergencySkip", false),
                        ),
                    )
                }
            }.sortedByDescending { it.dismissedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun addWakeRecord(record: WakeRecord) {
        val list = (loadWakeRecords() + record).sortedByDescending { it.dismissedAt }.take(MAX_RECORDS)
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("alarmId", r.alarmId)
                    .put("label", r.label)
                    .put("scheduledAt", r.scheduledAt)
                    .put("dismissedAt", r.dismissedAt)
                    .put("snoozeCount", r.snoozeCount)
                    .put("missionsCompleted", r.missionsCompleted)
                    .put("quick", r.quick)
                    .put("emergencySkip", r.emergencySkip),
            )
        }
        sp.edit().putString(KEY_WAKE_RECORDS, arr.toString()).apply()
        bump()
    }

    @Synchronized
    fun clearHistory() {
        // Also drops legacy sleep-report data left over from older versions.
        sp.edit()
            .remove(KEY_WAKE_RECORDS)
            .remove(LEGACY_KEY_SLEEP_SESSIONS)
            .remove(LEGACY_KEY_SLEEP_EVENTS)
            .apply()
        bump()
        runCatching {
            File(appContext.filesDir, "sleep_events").listFiles()?.forEach { it.delete() }
        }
    }

    // ----------------------------------------------------------- Sleep music

    @Synchronized
    fun sleepMusicPlaying(): Boolean = sp.getBoolean(KEY_SLEEP_MUSIC_PLAYING, false)

    @Synchronized
    fun sleepMusicSoundId(): String = sp.getString(KEY_SLEEP_MUSIC_SOUND, "") ?: ""

    @Synchronized
    fun sleepMusicStartedAt(): Long = sp.getLong(KEY_SLEEP_MUSIC_STARTED_AT, 0L)

    @Synchronized
    fun sleepMusicEndsAt(): Long = sp.getLong(KEY_SLEEP_MUSIC_ENDS_AT, 0L)

    @Synchronized
    fun setSleepMusicState(soundId: String, startedAt: Long, endsAt: Long) {
        sp.edit()
            .putBoolean(KEY_SLEEP_MUSIC_PLAYING, true)
            .putString(KEY_SLEEP_MUSIC_SOUND, soundId)
            .putLong(KEY_SLEEP_MUSIC_STARTED_AT, startedAt)
            .putLong(KEY_SLEEP_MUSIC_ENDS_AT, endsAt)
            .apply()
        bump()
    }

    @Synchronized
    fun clearSleepMusicState() {
        sp.edit()
            .remove(KEY_SLEEP_MUSIC_PLAYING)
            .remove(KEY_SLEEP_MUSIC_SOUND)
            .remove(KEY_SLEEP_MUSIC_STARTED_AT)
            .remove(KEY_SLEEP_MUSIC_ENDS_AT)
            .apply()
        bump()
    }

    // ------------------------------------------------ Ringing state (guard)

    @Synchronized
    fun setRingingState(alarmId: Long, snoozeCount: Int, wakeCheck: Boolean, scheduledAt: Long) {
        sp.edit()
            .putLong(KEY_RINGING_ALARM_ID, alarmId)
            .putInt(KEY_RINGING_SNOOZE_COUNT, snoozeCount)
            .putBoolean(KEY_RINGING_WAKE_CHECK, wakeCheck)
            .putLong(KEY_RINGING_SCHEDULED_AT, scheduledAt)
            .apply()
        bump()
    }

    @Synchronized
    fun clearRingingState() {
        sp.edit()
            .remove(KEY_RINGING_ALARM_ID)
            .remove(KEY_RINGING_SNOOZE_COUNT)
            .remove(KEY_RINGING_WAKE_CHECK)
            .remove(KEY_RINGING_SCHEDULED_AT)
            .apply()
        bump()
    }

    @Synchronized
    fun ringingAlarmId(): Long = sp.getLong(KEY_RINGING_ALARM_ID, -1L)

    @Synchronized
    fun ringingSnoozeCount(): Int = sp.getInt(KEY_RINGING_SNOOZE_COUNT, 0)

    @Synchronized
    fun ringingWakeCheck(): Boolean = sp.getBoolean(KEY_RINGING_WAKE_CHECK, false)

    @Synchronized
    fun ringingScheduledAt(): Long = sp.getLong(KEY_RINGING_SCHEDULED_AT, 0L)

    // ------------------------------------------------------- Snooze lock
    // While an alarm is snoozed it must not be switchable off from the app.

    @Synchronized
    fun setSnoozeLock(alarmId: Long, untilMillis: Long, snoozeCount: Int) {
        sp.edit()
            .putLong(KEY_SNOOZE_ALARM_ID, alarmId)
            .putLong(KEY_SNOOZE_UNTIL, untilMillis)
            .putInt(KEY_SNOOZE_COUNT, snoozeCount)
            .apply()
        bump()
    }

    @Synchronized
    fun clearSnoozeLock() {
        if (sp.getLong(KEY_SNOOZE_ALARM_ID, -1L) <= 0L) return
        sp.edit()
            .remove(KEY_SNOOZE_ALARM_ID)
            .remove(KEY_SNOOZE_UNTIL)
            .remove(KEY_SNOOZE_COUNT)
            .apply()
        bump()
    }

    @Synchronized
    fun snoozeLockAlarmId(): Long = sp.getLong(KEY_SNOOZE_ALARM_ID, -1L)

    @Synchronized
    fun snoozeLockUntil(): Long = sp.getLong(KEY_SNOOZE_UNTIL, 0L)

    @Synchronized
    fun snoozeLockCount(): Int = sp.getInt(KEY_SNOOZE_COUNT, 0)

    // -------------------------------------------------------------- Settings

    @Synchronized
    fun loadSettings(): AppSettings {
        settingsCache?.let { return it }
        val provider = AiProvider.fromKey(sp.getString(KEY_AI_PROVIDER, null))
        val ai = AiConfig(
            provider = provider,
            baseUrl = sp.getString(KEY_AI_BASE_URL, null)?.takeIf { it.isNotBlank() }
                ?: AiDefaults.baseUrl(provider),
            model = sp.getString(KEY_AI_MODEL, null)?.takeIf { it.isNotBlank() }
                ?: AiDefaults.model(provider),
            apiKey = sp.getString(KEY_AI_API_KEY, "") ?: "",
        )
        return AppSettings(
            style = StyleMode.fromKey(sp.getString(KEY_STYLE, null)),
            palette = PaletteId.fromKey(sp.getString(KEY_PALETTE, null)),
            language = sp.getString(KEY_LANGUAGE, null)?.takeIf { it.isNotBlank() } ?: systemLanguage(),
            fontChoice = FontChoice.fromKey(sp.getString(KEY_FONT_CHOICE, null)),
            customFontPath = sp.getString(KEY_CUSTOM_FONT_PATH, null)?.takeIf { it.isNotBlank() },
            fontScale = sp.getFloat(KEY_FONT_SCALE, 1f).coerceIn(0.85f, 1.2f),
            glassDepth = sp.getFloat(KEY_GLASS_DEPTH, 0.5f).coerceIn(0f, 1f),
            onboarded = sp.getBoolean(KEY_ONBOARDED, false),
            backgroundImagePath = sp.getString(KEY_BACKGROUND_IMAGE, null)?.takeIf { it.isNotBlank() },
            ai = ai,
        ).also { settingsCache = it }
    }

    @Synchronized
    fun saveSettings(settings: AppSettings) {
        sp.edit()
            .putString(KEY_STYLE, settings.style.key)
            .putString(KEY_PALETTE, settings.palette.key)
            .putString(KEY_LANGUAGE, settings.language)
            .putString(KEY_FONT_CHOICE, settings.fontChoice.key)
            .putString(KEY_CUSTOM_FONT_PATH, settings.customFontPath)
            .putFloat(KEY_FONT_SCALE, settings.fontScale)
            .putFloat(KEY_GLASS_DEPTH, settings.glassDepth)
            .putBoolean(KEY_ONBOARDED, settings.onboarded)
            .putString(KEY_BACKGROUND_IMAGE, settings.backgroundImagePath)
            .putString(KEY_AI_PROVIDER, settings.ai.provider.key)
            .putString(KEY_AI_BASE_URL, settings.ai.baseUrl)
            .putString(KEY_AI_MODEL, settings.ai.model)
            .putString(KEY_AI_API_KEY, settings.ai.apiKey)
            .apply()
        settingsCache = settings
        bump()
    }

    @Synchronized
    fun saveAiConfig(ai: AiConfig) {
        sp.edit()
            .putString(KEY_AI_PROVIDER, ai.provider.key)
            .putString(KEY_AI_BASE_URL, ai.baseUrl)
            .putString(KEY_AI_MODEL, ai.model)
            .putString(KEY_AI_API_KEY, ai.apiKey)
            .apply()
        settingsCache = settingsCache?.copy(ai = ai)
        bump()
    }

    @Synchronized
    fun saveLanguage(lang: String) {
        sp.edit().putString(KEY_LANGUAGE, lang).apply()
        settingsCache = settingsCache?.copy(language = lang)
        bump()
    }

    @Synchronized
    fun setOnboarded() {
        sp.edit().putBoolean(KEY_ONBOARDED, true).apply()
        settingsCache = settingsCache?.copy(onboarded = true)
        bump()
    }

    // --------------------------------------------------------------- Mapping

    private fun alarmToJson(a: Alarm): JSONObject {
        val missions = JSONArray()
        a.missions.forEach { m -> missions.put(MissionCodec.toJson(m)) }
        val json = JSONObject()
            .put("id", a.id)
            .put("hour", a.hour)
            .put("minute", a.minute)
            .put("label", a.label)
            .put("enabled", a.enabled)
            .put("repeatMask", a.repeatMask)
            .put("soundId", a.soundId)
            .put("volume", a.volume.toDouble())
            .put("vibration", a.vibration)
            .put("gradualWakeSeconds", a.gradualWakeSeconds)
            .put("snoozeMinutes", a.snoozeMinutes)
            .put("snoozeTimes", a.snoozeTimes)
            .put("wakeCheckMinutes", a.wakeCheckMinutes)
            .put("missions", missions)
            .put("quick", a.quick)
            .put("iconKey", a.iconKey)
        val oneShot = a.oneShotAt
        if (oneShot != null) json.put("oneShotAt", oneShot)
        if (a.backgroundImagePath != null) json.put("backgroundImagePath", a.backgroundImagePath)
        return json
    }

    private fun alarmFromJson(o: JSONObject): Alarm {
        val missionsArr = o.optJSONArray("missions")
        val missions = buildList {
            if (missionsArr != null) {
                for (i in 0 until missionsArr.length()) {
                    val mo = missionsArr.optJSONObject(i) ?: continue
                    runCatching { MissionCodec.fromJson(mo) }.getOrNull()?.let { add(it) }
                }
            }
        }
        return Alarm(
            id = o.optLong("id", 0L),
            hour = o.optInt("hour", 7).coerceIn(0, 23),
            minute = o.optInt("minute", 0).coerceIn(0, 59),
            label = o.optString("label", ""),
            enabled = o.optBoolean("enabled", true),
            repeatMask = o.optInt("repeatMask", 0) and 0b1111111,
            soundId = o.optString("soundId", "system"),
            volume = o.optDouble("volume", 0.8).toFloat().coerceIn(0f, 1f),
            vibration = o.optBoolean("vibration", true),
            gradualWakeSeconds = o.optInt("gradualWakeSeconds", 30).coerceAtLeast(0),
            snoozeMinutes = o.optInt("snoozeMinutes", 5).coerceAtLeast(0),
            snoozeTimes = o.optInt("snoozeTimes", 3).coerceAtLeast(0),
            wakeCheckMinutes = o.optInt("wakeCheckMinutes", 0).coerceAtLeast(0),
            missions = missions.take(5),
            oneShotAt = if (o.has("oneShotAt") && !o.isNull("oneShotAt")) o.getLong("oneShotAt") else null,
            quick = o.optBoolean("quick", false),
            iconKey = o.optString("iconKey", "sun"),
            backgroundImagePath = if (o.has("backgroundImagePath") && !o.isNull("backgroundImagePath")) o.getString("backgroundImagePath") else null,
        )
    }

    companion object {
        private const val KEY_ALARMS = "alarms_json"
        private const val KEY_WAKE_RECORDS = "wake_records_json"
        private const val KEY_CUSTOM_SOUNDS = "custom_sounds_json"
        private const val KEY_SLEEP_MUSIC_PLAYING = "sleep_music_playing"
        private const val KEY_SLEEP_MUSIC_SOUND = "sleep_music_sound"
        private const val KEY_SLEEP_MUSIC_STARTED_AT = "sleep_music_started_at"
        private const val KEY_SLEEP_MUSIC_ENDS_AT = "sleep_music_ends_at"
        private const val LEGACY_KEY_SLEEP_SESSIONS = "sleep_sessions_json"
        private const val LEGACY_KEY_SLEEP_EVENTS = "sleep_events_json"
        private const val KEY_RINGING_ALARM_ID = "ringing_alarm_id"
        private const val KEY_RINGING_SNOOZE_COUNT = "ringing_snooze_count"
        private const val KEY_RINGING_WAKE_CHECK = "ringing_wake_check"
        private const val KEY_RINGING_SCHEDULED_AT = "ringing_scheduled_at"
        private const val KEY_SNOOZE_ALARM_ID = "snooze_lock_alarm_id"
        private const val KEY_SNOOZE_UNTIL = "snooze_lock_until"
        private const val KEY_SNOOZE_COUNT = "snooze_lock_count"
        private const val KEY_STYLE = "settings_style"
        private const val KEY_PALETTE = "settings_palette"
        private const val KEY_LANGUAGE = "settings_language"
        private const val KEY_FONT_CHOICE = "settings_font_choice"
        private const val KEY_CUSTOM_FONT_PATH = "settings_custom_font_path"
        private const val KEY_FONT_SCALE = "settings_font_scale"
        private const val KEY_GLASS_DEPTH = "settings_glass_depth"
        private const val KEY_ONBOARDED = "settings_onboarded"
        private const val KEY_BACKGROUND_IMAGE = "settings_background_image"
        private const val KEY_AI_PROVIDER = "settings_ai_provider"
        private const val KEY_AI_BASE_URL = "settings_ai_base_url"
        private const val KEY_AI_MODEL = "settings_ai_model"
        private const val KEY_AI_API_KEY = "settings_ai_api_key"
        private const val MAX_RECORDS = 200

        @Volatile
        private var instance: AppPrefs? = null

        fun get(context: Context): AppPrefs =
            instance ?: synchronized(this) {
                instance ?: AppPrefs(context).also { instance = it }
            }

        fun systemLanguage(): String {
            val lang = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Resources.getSystem().configuration.locales[0].language
            } else {
                @Suppress("DEPRECATION")
                Resources.getSystem().configuration.locale.language
            }
            return if (lang.equals("ru", ignoreCase = true)) "ru" else "en"
        }
    }
}
