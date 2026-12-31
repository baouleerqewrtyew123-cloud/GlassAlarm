package com.glassalarm.app.data

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class StyleMode(val key: String) {
    DEFAULT("default"),
    LIQUID_GLASS("glass"),
    FROSTED_GLASS("frosted");

    companion object {
        fun fromKey(key: String?): StyleMode = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class PaletteId(val key: String) {
    GLASS_DARK("glass_dark"),
    CRIMSON("crimson"),
    BLUE("blue"),
    VIOLET("violet"),
    EMERALD("emerald"),
    ORANGE("orange"),
    SOLAR("solar"),
    TEAL("teal"),
    ROSE("rose"),
    MINIMAL("minimal");

    companion object {
        fun fromKey(key: String?): PaletteId = entries.firstOrNull { it.key == key } ?: CRIMSON
    }
}

enum class FontChoice(val key: String) {
    SYSTEM("system"),
    SERIF("serif"),
    MONO("mono"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): FontChoice = entries.firstOrNull { it.key == key } ?: SERIF
    }
}

enum class MissionType(val key: String) {
    AI_ITEM_HUNT("ai_items"),
    COLOR_TILES("color_tiles"),
    TYPE_TEXT("type_text"),
    MATH("math"),
    BARCODE("barcode"),
    SHAKE("shake");

    companion object {
        fun fromKey(key: String?): MissionType? = entries.firstOrNull { it.key == key }
    }
}

enum class AiProvider(val key: String) {
    OPENAI("openai"),
    OPENROUTER("openrouter"),
    GEMINI("gemini");

    companion object {
        fun fromKey(key: String?): AiProvider = entries.firstOrNull { it.key == key } ?: OPENAI
    }
}

object AiDefaults {
    fun baseUrl(provider: AiProvider): String = when (provider) {
        AiProvider.OPENAI -> "https://api.openai.com/v1"
        AiProvider.OPENROUTER -> "https://openrouter.ai/api/v1"
        AiProvider.GEMINI -> "https://generativelanguage.googleapis.com/v1beta"
    }

    fun model(provider: AiProvider): String = when (provider) {
        AiProvider.OPENAI -> "openai/gpt-4o-mini"
        AiProvider.OPENROUTER -> "openai/gpt-4o-mini"
        AiProvider.GEMINI -> "gemini-2.0-flash"
    }

    fun displayName(provider: AiProvider): String = when (provider) {
        AiProvider.OPENAI -> "OpenAI"
        AiProvider.OPENROUTER -> "OpenRouter"
        AiProvider.GEMINI -> "Gemini"
    }
}

@Immutable
data class AiConfig(
    val provider: AiProvider = AiProvider.OPENAI,
    val baseUrl: String = AiDefaults.baseUrl(AiProvider.OPENAI),
    val model: String = AiDefaults.model(AiProvider.OPENAI),
    val apiKey: String = "",
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank()
}

/**
 * One wake-up mission. Every mission type carries its own tuning options so each one can be
 * configured separately in the editor and tried out in the full-screen preview.
 */
@Immutable
data class Mission(
    val id: String = UUID.randomUUID().toString(),
    val type: MissionType,
    val aiItems: List<String> = emptyList(),
    val barcodeValue: String? = null,
    val barcodeFormat: String? = null,
    // Color tiles
    val gridSize: Int = 4,
    val targetTiles: Int = 5,
    // Type the text
    val phraseCount: Int = 1,
    val textLong: Boolean = false,
    // Math
    val mathCount: Int = 3,
    val mathDifficulty: Int = 1,
    // Barcode / QR: how many times the saved code must be scanned
    val barcodeScans: Int = 1,
    // Shake
    val shakeCount: Int = 25,
    val shakeStrength: Float = 12.5f,
) {
    val isConfigured: Boolean
        get() = when (type) {
            MissionType.AI_ITEM_HUNT -> aiItems.isNotEmpty()
            MissionType.BARCODE -> !barcodeValue.isNullOrBlank()
            else -> true
        }
}

@Immutable
data class Alarm(
    val id: Long = System.currentTimeMillis(),
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "",
    val enabled: Boolean = true,
    val repeatMask: Int = 0,
    val soundId: String = "system",
    val volume: Float = 0.8f,
    val vibration: Boolean = true,
    val gradualWakeSeconds: Int = 30,
    val snoozeMinutes: Int = 5,
    val snoozeTimes: Int = 3,
    val wakeCheckMinutes: Int = 0,
    val missions: List<Mission> = emptyList(),
    val oneShotAt: Long? = null,
    val quick: Boolean = false,
    val iconKey: String = "sun",
    /** Full-screen background shown only while this alarm rings. */
    val backgroundImagePath: String? = null,
) {
    val hasRepeat: Boolean
        get() = repeatMask != 0 && oneShotAt == null

    val missionIds: List<String>
        get() = missions.map { it.id }
}

@Immutable
data class WakeRecord(
    val id: Long = System.currentTimeMillis(),
    val alarmId: Long,
    val label: String,
    val scheduledAt: Long,
    val dismissedAt: Long,
    val snoozeCount: Int,
    val missionsCompleted: Int,
    val quick: Boolean = false,
    val emergencySkip: Boolean = false,
)

/**
 * User-imported MP3/audio file. The same library feeds alarm ringtones and sleep music.
 * [coverPath] is an optional picture attached to the sound (shown in sleep music).
 */
@Immutable
data class CustomSound(
    val id: String,
    val name: String,
    val filePath: String,
    val coverPath: String? = null,
    val addedAt: Long = 0L,
)

/** Sound ids of custom files are stored as "custom:<id>" so they never collide with presets. */
object CustomSoundIds {
    const val PREFIX = "custom:"

    fun key(id: String): String = PREFIX + id

    fun idFromKey(soundId: String?): String? =
        soundId?.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.takeIf { it.isNotBlank() }
}

@Immutable
data class AppSettings(
    val style: StyleMode = StyleMode.DEFAULT,
    val palette: PaletteId = PaletteId.CRIMSON,
    val language: String = "",
    val fontChoice: FontChoice = FontChoice.SERIF,
    val customFontPath: String? = null,
    val fontScale: Float = 1f,
    /** 0 = crystal clear glass, 1 = dense frosted panels. */
    val glassDepth: Float = 0.5f,
    val onboarded: Boolean = false,
    /** User image shown behind the whole app (not the alarm ringing screen). */
    val backgroundImagePath: String? = null,
    val ai: AiConfig = AiConfig(),
)

/** Preset household items for the AI mission. Stored as "preset:<id>" so they can be localized. */
object AiItems {
    val presetIds: List<String> = listOf(
        "toothbrush", "toothpaste", "soap", "towel", "cup", "keys",
        "glasses", "pillow", "book", "charger", "spoon", "shoes",
    )

    private val englishNames = mapOf(
        "toothbrush" to "toothbrush",
        "toothpaste" to "toothpaste",
        "soap" to "soap",
        "towel" to "towel",
        "cup" to "cup or mug",
        "keys" to "keys",
        "glasses" to "glasses",
        "pillow" to "pillow",
        "book" to "book",
        "charger" to "charger",
        "spoon" to "spoon",
        "shoes" to "shoes",
    )

    fun encodePreset(id: String): String = "preset:$id"
    fun isPreset(item: String): Boolean = item.startsWith("preset:")
    fun presetId(item: String): String = item.removePrefix("preset:")
    fun promptName(item: String): String =
        if (isPreset(item)) englishNames[presetId(item)] ?: presetId(item) else item

    fun cleanupCustom(raw: String): String = raw.trim().take(60)
}

object SleepMusic {
    /** Timer options in minutes; 0 = no auto-off. */
    val timerOptionsMinutes: List<Int> = listOf(5, 15, 30, 60, 90, 120, 0)
    const val DEFAULT_TIMER_MINUTES = 30
}

object RepeatDays {
    /** bit 0 = Monday … bit 6 = Sunday */
    const val DAILY = 0b1111111
    const val WEEKDAYS = 0b0011111

    fun has(mask: Int, dayIndexMondayFirst: Int): Boolean =
        (mask and (1 shl dayIndexMondayFirst)) != 0

    fun toggle(mask: Int, dayIndexMondayFirst: Int): Int =
        mask xor (1 shl dayIndexMondayFirst)

    /** Calendar.DAY_OF_WEEK (Sunday=1 … Saturday=7) to Monday-first index. */
    fun mondayIndex(calendarDayOfWeek: Int): Int = (calendarDayOfWeek + 5) % 7
}