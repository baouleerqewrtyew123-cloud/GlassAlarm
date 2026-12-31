package com.glassalarm.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.glassalarm.app.R
import com.glassalarm.app.data.AiItems
import com.glassalarm.app.data.AiProvider
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.MissionType
import com.glassalarm.app.data.PaletteId
import com.glassalarm.app.data.RepeatDays
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.data.CustomSoundIds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

@Composable
fun missionTitle(type: MissionType): String = stringResource(
    when (type) {
        MissionType.AI_ITEM_HUNT -> R.string.mission_ai_title
        MissionType.COLOR_TILES -> R.string.mission_color_title
        MissionType.TYPE_TEXT -> R.string.mission_text_title
        MissionType.MATH -> R.string.mission_math_title
        MissionType.BARCODE -> R.string.mission_barcode_title
        MissionType.SHAKE -> R.string.mission_shake_title
    },
)

fun missionIcon(type: MissionType): ImageVector = when (type) {
    MissionType.AI_ITEM_HUNT -> Icons.Rounded.AutoAwesome
    MissionType.COLOR_TILES -> Icons.Rounded.GridOn
    MissionType.TYPE_TEXT -> Icons.Rounded.Keyboard
    MissionType.MATH -> Icons.Rounded.Calculate
    MissionType.BARCODE -> Icons.Rounded.QrCodeScanner
    MissionType.SHAKE -> Icons.Rounded.Vibration
}

fun missionColor(type: MissionType): Color = when (type) {
    MissionType.AI_ITEM_HUNT -> Color(0xFFFF708D)
    MissionType.COLOR_TILES -> Color(0xFF38BDF8)
    MissionType.TYPE_TEXT -> Color(0xFF60A5FA)
    MissionType.MATH -> Color(0xFFA78BFA)
    MissionType.BARCODE -> Color(0xFFFBBF24)
    MissionType.SHAKE -> Color(0xFF34D399)
}

@Composable
fun soundName(soundId: String): String {
    val context = LocalContext.current
    val customName = remember(soundId) {
        val id = CustomSoundIds.idFromKey(soundId) ?: return@remember null
        AppPrefs.get(context).getCustomSound(id)?.name
    }
    val res = when (soundId) {
        "dawn" -> R.string.sound_dawn
        "pulse" -> R.string.sound_pulse
        "beep" -> R.string.sound_beep
        "chime" -> R.string.sound_chime
        "tide" -> R.string.sound_tide
        "digital" -> R.string.sound_digital
        else -> R.string.sound_system
    }
    return customName ?: stringResource(res)
}

val soundIds: List<String> = listOf("system", "dawn", "pulse", "chime", "beep", "tide", "digital")

fun aiItemLabelText(context: android.content.Context, item: String): String {
    if (!AiItems.isPreset(item)) return item
    val id = AiItems.presetId(item)
    val res = when (id) {
        "toothbrush" -> R.string.ai_item_toothbrush
        "toothpaste" -> R.string.ai_item_toothpaste
        "soap" -> R.string.ai_item_soap
        "towel" -> R.string.ai_item_towel
        "cup" -> R.string.ai_item_cup
        "keys" -> R.string.ai_item_keys
        "glasses" -> R.string.ai_item_glasses
        "pillow" -> R.string.ai_item_pillow
        "book" -> R.string.ai_item_book
        "charger" -> R.string.ai_item_charger
        "spoon" -> R.string.ai_item_spoon
        "shoes" -> R.string.ai_item_shoes
        else -> R.string.ai_item_book
    }
    return context.getString(res)
}

@Composable
fun aiItemLabel(item: String): String = aiItemLabelText(LocalContext.current, item)

@Composable
fun alarmTitle(alarm: Alarm): String {
    if (alarm.label.isNotBlank()) return alarm.label
    if (alarm.quick) return stringResource(R.string.quick_alarm)
    if (alarm.missions.isNotEmpty()) {
        val parts = mutableListOf<String>()
        for (mission in alarm.missions) {
            parts.add(missionTitle(mission.type))
        }
        return parts.joinToString(" · ")
    }
    return stringResource(R.string.alarm_default_label)
}

@Composable
fun repeatSummary(alarm: Alarm): String {
    if (alarm.oneShotAt != null) return stringResource(R.string.once)
    val mask = alarm.repeatMask and 0b1111111
    if (mask == 0) return stringResource(R.string.once)
    if (mask == RepeatDays.DAILY) return stringResource(R.string.every_day)
    val days = listOf(
        R.string.day_mon, R.string.day_tue, R.string.day_wed, R.string.day_thu,
        R.string.day_fri, R.string.day_sat, R.string.day_sun,
    )
    val labels = mutableListOf<String>()
    for (index in days.indices) {
        if (RepeatDays.has(mask, index)) labels.add(stringResource(days[index]))
    }
    return labels.joinToString(", ")
}

@Composable
fun missionSummary(alarm: Alarm): String {
    val parts = mutableListOf<String>()
    for (mission in alarm.missions) {
        parts.add(missionTitle(mission.type))
    }
    return parts.joinToString(" · ")
}

@Composable
fun aiProviderLabel(provider: AiProvider): String = stringResource(
    when (provider) {
        AiProvider.OPENAI -> R.string.provider_openai
        AiProvider.OPENROUTER -> R.string.provider_openrouter
        AiProvider.GEMINI -> R.string.provider_gemini
    },
)

@Composable
fun paletteLabel(id: PaletteId): String = stringResource(
    when (id) {
        PaletteId.GLASS_DARK -> R.string.palette_glass_dark
        PaletteId.CRIMSON -> R.string.palette_crimson
        PaletteId.BLUE -> R.string.palette_blue
        PaletteId.VIOLET -> R.string.palette_violet
        PaletteId.EMERALD -> R.string.palette_emerald
        PaletteId.ORANGE -> R.string.palette_orange
        PaletteId.SOLAR -> R.string.palette_solar
        PaletteId.TEAL -> R.string.palette_teal
        PaletteId.ROSE -> R.string.palette_rose
        PaletteId.MINIMAL -> R.string.palette_minimal
    },
)

fun alarmIconEmoji(key: String): String = when (key) {
    "chick" -> "🐣"
    "pill" -> "💊"
    "stretch" -> "🏋️"
    "water" -> "💧"
    "pray" -> "🙏"
    "meditate" -> "🧘"
    "bolt" -> "⚡"
    "alarm" -> "⏰"
    "star" -> "✨"
    else -> "☀️"
}

fun formatTime(hour: Int, minute: Int): String = String.format(Locale.US, "%02d:%02d", hour, minute)

/** Short ticking countdown: "4:37" or "1:04:37". */
fun countdownShort(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) + 999L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes >= 60L) {
        String.format(Locale.US, "%d:%02d:%02d", minutes / 60L, minutes % 60L, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun clockString(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))

fun timeOfDayString(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))

fun shortDateString(millis: Long): String =
    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(millis))

fun dayMonthString(millis: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))

fun weekdayShort(millis: Long): String =
    SimpleDateFormat("EE", Locale.getDefault()).format(Date(millis))

@Composable
fun durationText(ms: Long): String {
    val totalMinutes = (ms.coerceAtLeast(0L) / 60_000L)
    return if (totalMinutes >= 60) {
        stringResource(R.string.duration_hm_fmt, (totalMinutes / 60).toInt(), (totalMinutes % 60).toInt())
    } else {
        stringResource(R.string.duration_m_fmt, totalMinutes.toInt().coerceAtLeast(if (ms > 0) 1 else 0))
    }
}

@Composable
fun countdownText(ms: Long): String {
    if (ms <= 60_000L) return stringResource(R.string.less_than_minute)
    val totalMinutes = ceil(ms / 60_000.0).toLong()
    return if (totalMinutes >= 60) {
        stringResource(R.string.duration_hm_fmt, (totalMinutes / 60).toInt(), (totalMinutes % 60).toInt())
    } else {
        stringResource(R.string.duration_m_fmt, totalMinutes.toInt())
    }
}

@Composable
fun elapsedHms(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    return stringResource(
        R.string.duration_hms_fmt,
        (totalSeconds / 3600).toInt(),
        ((totalSeconds % 3600) / 60).toInt(),
        (totalSeconds % 60).toInt(),
    )
}

@Composable
fun sleepMusicTimerLabel(minutes: Int): String = when {
    minutes <= 0 -> stringResource(R.string.music_timer_off)
    minutes == 60 -> stringResource(R.string.music_timer_60)
    minutes == 90 -> stringResource(R.string.music_timer_90)
    minutes == 120 -> stringResource(R.string.music_timer_120)
    else -> stringResource(R.string.duration_m_fmt, minutes)
}

@Composable
fun motivationPhrases(): List<String> = listOf(
    stringResource(R.string.motivation_1),
    stringResource(R.string.motivation_2),
    stringResource(R.string.motivation_3),
    stringResource(R.string.motivation_4),
    stringResource(R.string.motivation_5),
    stringResource(R.string.motivation_6),
    stringResource(R.string.motivation_7),
    stringResource(R.string.motivation_8),
)