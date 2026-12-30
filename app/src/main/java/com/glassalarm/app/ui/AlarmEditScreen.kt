package com.glassalarm.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.alarm.AlarmScheduler
import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.CustomSound
import com.glassalarm.app.data.Mission
import com.glassalarm.app.data.MissionType
import com.glassalarm.app.data.RepeatDays
import com.glassalarm.app.ui.theme.LocalGlassColors

@Composable
fun AlarmEditScreen(
    draft: Alarm,
    isNew: Boolean,
    aiConfig: AiConfig,
    onAiConfigSaved: (AiConfig) -> Unit,
    onImportAlarmBackground: (Uri) -> String?,
    customSounds: List<CustomSound>,
    onImportSound: (Uri) -> CustomSound?,
    onBack: () -> Unit,
    onSave: (Alarm) -> Unit,
    openConfigMissionId: String? = null,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current

    var hour by remember(draft.id) { mutableIntStateOf(draft.hour) }
    var minute by remember(draft.id) { mutableIntStateOf(draft.minute) }
    var label by remember(draft.id) { mutableStateOf(draft.label) }
    var repeatMask by remember(draft.id) { mutableIntStateOf(draft.repeatMask) }
    var backgroundPath by remember(draft.id) { mutableStateOf(draft.backgroundImagePath) }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val path = onImportAlarmBackground(uri)
            if (path != null) {
                backgroundPath = path
                Toast.makeText(context, R.string.image_imported, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, R.string.image_pick_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    var soundId by remember(draft.id) { mutableStateOf(draft.soundId) }
    var volume by remember(draft.id) { mutableFloatStateOf(draft.volume) }
    var vibration by remember(draft.id) { mutableStateOf(draft.vibration) }
    var gradualSeconds by remember(draft.id) { mutableIntStateOf(draft.gradualWakeSeconds) }
    var snoozeMinutes by remember(draft.id) { mutableIntStateOf(draft.snoozeMinutes) }
    var snoozeTimes by remember(draft.id) { mutableIntStateOf(draft.snoozeTimes) }
    var wakeCheckMinutes by remember(draft.id) { mutableIntStateOf(draft.wakeCheckMinutes) }
    var missions by remember(draft.id) { mutableStateOf(draft.missions) }

    var showSoundPicker by remember { mutableStateOf(false) }
    var showMissionPicker by remember { mutableStateOf(false) }
    var configMissionId by remember(draft.id) { mutableStateOf(openConfigMissionId) }

    fun saveAlarm() {
        val barcodeMissing = missions.any {
            it.type == MissionType.BARCODE && it.barcodeValue.isNullOrBlank()
        }
        val aiItemsMissing = missions.any {
            it.type == MissionType.AI_ITEM_HUNT && it.aiItems.isEmpty()
        }
        val aiNeeded = missions.any { it.type == MissionType.AI_ITEM_HUNT } && !aiConfig.isConfigured
        val errorRes = when {
            barcodeMissing -> R.string.alarm_need_barcode
            aiItemsMissing -> R.string.alarm_need_ai_items
            aiNeeded -> R.string.alarm_need_ai_config
            else -> null
        }
        if (errorRes != null) {
            Toast.makeText(context, errorRes, Toast.LENGTH_LONG).show()
            return
        }
        val saved = draft.copy(
            hour = hour,
            minute = minute,
            label = label.trim().take(60),
            repeatMask = repeatMask and 0b1111111,
            soundId = soundId,
            volume = volume.coerceIn(0f, 1f),
            vibration = vibration,
            gradualWakeSeconds = gradualSeconds,
            snoozeMinutes = snoozeMinutes,
            snoozeTimes = if (snoozeMinutes > 0) snoozeTimes.coerceAtLeast(1) else 0,
            wakeCheckMinutes = wakeCheckMinutes,
            missions = missions.take(5),
            backgroundImagePath = backgroundPath,
        )
        onSave(saved)
    }

    GlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    onClick = onBack,
                )
                Text(
                    text = stringResource(if (isNew) R.string.alarm_new_title else R.string.alarm_edit_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(44.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(6.dp))

                // Clean raw-text alarm name, no emoji icon picker.
                GlassTextField(
                    value = label,
                    onValueChange = { label = it.take(40) },
                    placeholder = stringResource(R.string.label_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))

                // countdown
                val nextAt = remember(hour, minute, repeatMask) {
                    AlarmScheduler.nextTriggerMillis(
                        draft.copy(hour = hour, minute = minute, repeatMask = repeatMask, oneShotAt = null),
                        System.currentTimeMillis(),
                    )
                }
                if (nextAt != null) {
                    Text(
                        text = stringResource(
                            R.string.alarm_will_ring_in,
                            countdownText(nextAt - System.currentTimeMillis()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                }

                TimeWheel(
                    hour = hour,
                    minute = minute,
                    onHourChange = { hour = it },
                    onMinuteChange = { minute = it },
                )
                Spacer(Modifier.height(16.dp))

                // full-screen alarm background (separate from the app background)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BackgroundImagePreview(
                            path = backgroundPath,
                            modifier = Modifier
                                .width(108.dp)
                                .height(72.dp),
                            shape = RoundedCornerShape(16.dp),
                            label = if (backgroundPath == null) {
                                stringResource(R.string.alarm_background_default)
                            } else {
                                null
                            },
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.alarm_background_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = stringResource(R.string.alarm_background_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SecondaryButton(
                            text = stringResource(
                                if (backgroundPath == null) R.string.alarm_background_choose else R.string.change_image,
                            ),
                            onClick = { runCatching { backgroundPicker.launch("image/*") } },
                            modifier = Modifier.weight(1.3f),
                            compact = true,
                        )
                        if (backgroundPath != null) {
                            SecondaryButton(
                                text = stringResource(R.string.alarm_background_remove),
                                onClick = { backgroundPath = null },
                                modifier = Modifier.weight(1f),
                                compact = true,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.alarm_background_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                    )
                }
                Spacer(Modifier.height(14.dp))

                // repeat
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.repeat_days),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = repeatSummary(draft.copy(repeatMask = repeatMask, oneShotAt = null)),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        GlassSwitch(
                            checked = repeatMask == RepeatDays.DAILY,
                            onCheckedChange = { checked ->
                                repeatMask = if (checked) RepeatDays.DAILY else 0
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val dayLabels = listOf(
                        R.string.day_mon_short, R.string.day_tue_short, R.string.day_wed_short,
                        R.string.day_thu_short, R.string.day_fri_short, R.string.day_sat_short,
                        R.string.day_sun_short,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        dayLabels.forEachIndexed { index, res ->
                            val selected = RepeatDays.has(repeatMask, index)
                            val shape = RoundedCornerShape(13.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(shape)
                                    .background(if (selected) c.accent.copy(alpha = 0.20f) else c.surface)
                                    .border(1.dp, if (selected) c.accent else c.cardBorder, shape)
                                    .clickable { repeatMask = RepeatDays.toggle(repeatMask, index) and 0b1111111 },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(res),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) c.accent else c.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                // missions
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.wake_mission),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(R.string.mission_slots_fmt, missions.size, 5),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.textTertiary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        missions.forEach { mission ->
                            MissionSlot(
                                mission = mission,
                                onClick = { configMissionId = mission.id },
                            )
                        }
                        if (missions.size < 5) {
                            AddMissionSlot(onClick = { showMissionPicker = true })
                        }
                    }
                    if (missions.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.no_missions_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textTertiary,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))

                // sound & volume & gentle wake
                SectionLabel(text = stringResource(R.string.sound_section))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showSoundPicker = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBubble(
                            icon = Icons.Rounded.VolumeUp,
                            tint = c.accent,
                            background = c.accent.copy(alpha = 0.15f),
                            size = 40.dp,
                            iconSize = 20.dp,
                            shape = RoundedCornerShape(13.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.alarm_sound),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textTertiary,
                            )
                            Text(
                                text = soundName(soundId),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = c.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.volume),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            modifier = Modifier.width(78.dp),
                        )
                        Slider(
                            value = volume,
                            onValueChange = { volume = it },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = c.accent,
                                activeTrackColor = c.accent,
                                inactiveTrackColor = c.cardBorderStrong,
                            ),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.vibration),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        GlassSwitch(checked = vibration, onCheckedChange = { vibration = it })
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.gradual_wake),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    InlineChips(
                        options = listOf(
                            0 to stringResource(R.string.gradual_wake_off),
                            15 to stringResource(R.string.gradual_wake_fmt, 15),
                            30 to stringResource(R.string.gradual_wake_fmt, 30),
                            60 to stringResource(R.string.gradual_wake_fmt, 60),
                        ),
                        selected = gradualSeconds,
                        onSelect = { gradualSeconds = it },
                    )
                }
                Spacer(Modifier.height(18.dp))

                // snooze + wake check
                SectionLabel(text = stringResource(R.string.snooze))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    val snoozeSummary = if (snoozeMinutes <= 0) {
                        stringResource(R.string.snooze_off)
                    } else {
                        stringResource(R.string.snooze_value_fmt, snoozeMinutes, snoozeTimes.coerceAtLeast(1))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.snooze),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = snoozeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    InlineChips(
                        options = listOf(
                            0 to stringResource(R.string.snooze_off),
                            5 to stringResource(R.string.minutes_5),
                            10 to stringResource(R.string.minutes_10),
                            15 to stringResource(R.string.minutes_15),
                        ),
                        selected = snoozeMinutes,
                        onSelect = { value ->
                            snoozeMinutes = value
                            if (value > 0 && snoozeTimes <= 0) snoozeTimes = 3
                        },
                    )
                    if (snoozeMinutes > 0) {
                        Spacer(Modifier.height(8.dp))
                        InlineChips(
                            options = listOf(
                                1 to "×1",
                                2 to "×2",
                                3 to "×3",
                                5 to "×5",
                            ),
                            selected = snoozeTimes,
                            onSelect = { snoozeTimes = it },
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(c.divider),
                    )
                    Spacer(Modifier.height(12.dp))

                    val wakeSummary = if (wakeCheckMinutes <= 0) {
                        stringResource(R.string.wake_check_off)
                    } else {
                        stringResource(R.string.wake_check_value_fmt, wakeCheckMinutes)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.wake_check),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = wakeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.wake_check_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                    )
                    Spacer(Modifier.height(8.dp))
                    InlineChips(
                        options = listOf(
                            0 to stringResource(R.string.wake_check_option_off),
                            1 to stringResource(R.string.wake_check_option_fmt, 1),
                            3 to stringResource(R.string.wake_check_option_fmt, 3),
                            5 to stringResource(R.string.wake_check_option_fmt, 5),
                            7 to stringResource(R.string.wake_check_option_fmt, 7),
                            10 to stringResource(R.string.wake_check_option_fmt, 10),
                        ),
                        selected = wakeCheckMinutes,
                        onSelect = { wakeCheckMinutes = it },
                    )
                }
                Spacer(Modifier.height(24.dp))
            }

            // sticky save button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                c.bgBottom.copy(alpha = 0.94f),
                                c.bgBottom,
                            ),
                        ),
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                PrimaryButton(
                    text = stringResource(R.string.save),
                    onClick = { saveAlarm() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showSoundPicker) {
        SoundPickerSheet(
            selectedId = soundId,
            customSounds = customSounds,
            onSelect = { soundId = it },
            onImportSound = onImportSound,
            onDismiss = { showSoundPicker = false },
        )
    }

    if (showMissionPicker) {
        MissionPickerSheet(
            onDismiss = { showMissionPicker = false },
            onPick = { type ->
                showMissionPicker = false
                if (missions.size >= 5) {
                    Toast.makeText(context, R.string.mission_limit, Toast.LENGTH_SHORT).show()
                } else {
                    val mission = Mission(type = type)
                    missions = missions + mission
                    configMissionId = mission.id
                }
            },
        )
    }

    val configMission = configMissionId?.let { id -> missions.firstOrNull { it.id == id } }
    if (configMission != null) {
        MissionConfigSheet(
            mission = configMission,
            aiConfig = aiConfig,
            onAiConfigSaved = onAiConfigSaved,
            onMissionChange = { updated ->
                missions = missions.map { if (it.id == updated.id) updated else it }
            },
            onPreview = { previewMission ->
                runCatching {
                    context.startActivity(
                        MissionPreviewActivity.createIntent(
                            context = context,
                            mission = previewMission,
                            backgroundPath = backgroundPath,
                            hour = hour,
                            minute = minute,
                            label = label.ifBlank { context.getString(R.string.alarm_default_label) },
                        ),
                    )
                }
            },
            onRemove = {
                missions = missions.filterNot { it.id == configMission.id }
                configMissionId = null
            },
            onDismiss = { configMissionId = null },
        )
    }
}

@Composable
private fun InlineChips(
    options: List<Pair<Int, String>>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            SelectableChip(
                text = label,
                selected = selected == value,
                onClick = { onSelect(value) },
            )
        }
    }
}

@Composable
private fun MissionSlot(
    mission: Mission,
    onClick: () -> Unit,
) {
    val c = LocalGlassColors.current
    val tint = missionColor(mission.type)
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.width(82.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(shape)
                .background(tint.copy(alpha = 0.12f))
                .border(1.dp, if (mission.isConfigured) tint.copy(alpha = 0.45f) else c.danger.copy(alpha = 0.8f), shape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = missionIcon(mission.type),
                contentDescription = missionTitle(mission.type),
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
            if (!mission.isConfigured) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(c.danger),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = missionTitle(mission.type),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AddMissionSlot(onClick: () -> Unit) {
    val c = LocalGlassColors.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.width(82.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(shape)
                .background(c.surface)
                .border(1.dp, c.cardBorder, shape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.add_mission),
                tint = c.textSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = stringResource(R.string.add_mission),
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}