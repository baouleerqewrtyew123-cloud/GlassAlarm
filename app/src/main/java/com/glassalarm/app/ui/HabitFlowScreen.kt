package com.glassalarm.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.Mission
import com.glassalarm.app.data.MissionType
import com.glassalarm.app.data.RepeatDays
import com.glassalarm.app.ui.theme.LocalGlassColors

private data class HabitOption(
    val iconKey: String,
    val label: String,
    val emoji: String,
    val custom: Boolean = false,
)

@Composable
fun HabitFlowScreen(
    aiConfigured: Boolean,
    onBack: () -> Unit,
    onFinish: (Alarm) -> Unit,
) {
    val c = LocalGlassColors.current
    val wakeLabel = stringResource(R.string.habit_wake_early)
    val options = listOf(
        HabitOption("chick", wakeLabel, "🐣"),
        HabitOption("pill", stringResource(R.string.habit_medicine), "💊"),
        HabitOption("stretch", stringResource(R.string.habit_stretch), "🏋️"),
        HabitOption("water", stringResource(R.string.habit_water), "💧"),
        HabitOption("pray", stringResource(R.string.habit_pray), "🙏"),
        HabitOption("meditate", stringResource(R.string.habit_meditate), "🧘"),
        HabitOption("star", stringResource(R.string.habit_custom), "➕", custom = true),
    )
    val defaultMission = if (aiConfigured) MissionType.AI_ITEM_HUNT else MissionType.MATH

    var step by remember { mutableIntStateOf(0) }
    var selectedLabel by remember { mutableStateOf(wakeLabel) }
    var selectedIcon by remember { mutableStateOf("chick") }
    var selectedEmoji by remember { mutableStateOf("🐣") }
    var customMode by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(0) }
    var selectedMission by remember { mutableStateOf<MissionType?>(defaultMission) }

    fun finish() {
        val mission = selectedMission?.let { listOf(Mission(type = it)) } ?: emptyList()
        val alarm = Alarm(
            id = System.currentTimeMillis(),
            hour = hour,
            minute = minute,
            label = selectedLabel.ifBlank { wakeLabel },
            enabled = true,
            repeatMask = RepeatDays.DAILY,
            iconKey = selectedIcon,
            missions = mission,
            snoozeMinutes = 5,
            snoozeTimes = 3,
        )
        onFinish(alarm)
    }

    fun next() {
        when (step) {
            0 -> {
                if (customMode) {
                    val clean = customText.trim().take(40)
                    if (clean.isBlank()) return
                    selectedLabel = clean
                    selectedIcon = "star"
                    selectedEmoji = "✨"
                }
                step = 1
            }
            1 -> step = 2
            else -> finish()
        }
    }

    fun skip() {
        if (step < 2) step += 1 else finish()
    }

    GlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    onClick = onBack,
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(c.surface),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((step + 1) / 3f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(c.accent),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.habit_step_fmt, step + 1, 3),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.textSecondary,
                )
                TextButton(onClick = { skip() }) {
                    Text(
                        text = stringResource(R.string.skip),
                        color = c.textSecondary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            when (step) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = stringResource(R.string.habit_q1),
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(20.dp))
                        options.forEach { option ->
                            val selected = if (option.custom) customMode else (!customMode && selectedLabel == option.label)
                            HabitOptionCard(
                                emoji = option.emoji,
                                label = option.label,
                                selected = selected,
                                onClick = {
                                    if (option.custom) {
                                        customMode = true
                                    } else {
                                        customMode = false
                                        selectedLabel = option.label
                                        selectedIcon = option.iconKey
                                        selectedEmoji = option.emoji
                                    }
                                },
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        if (customMode) {
                            GlassTextField(
                                value = customText,
                                onValueChange = { customText = it.take(40) },
                                placeholder = stringResource(R.string.habit_custom_hint),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.habit_q2),
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(26.dp))
                        TimeWheel(
                            hour = hour,
                            minute = minute,
                            onHourChange = { hour = it },
                            onMinuteChange = { minute = it },
                        )
                        Spacer(Modifier.height(26.dp))
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = stringResource(R.string.habit_q3),
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(20.dp))
                        HabitMissionCard(
                            type = MissionType.AI_ITEM_HUNT,
                            selected = selectedMission == MissionType.AI_ITEM_HUNT,
                            badge = stringResource(R.string.badge_best),
                            onClick = { selectedMission = MissionType.AI_ITEM_HUNT },
                        )
                        Spacer(Modifier.height(10.dp))
                        HabitMissionCard(
                            type = MissionType.MATH,
                            selected = selectedMission == MissionType.MATH,
                            onClick = { selectedMission = MissionType.MATH },
                        )
                        Spacer(Modifier.height(10.dp))
                        HabitMissionCard(
                            type = MissionType.COLOR_TILES,
                            selected = selectedMission == MissionType.COLOR_TILES,
                            onClick = { selectedMission = MissionType.COLOR_TILES },
                        )
                        Spacer(Modifier.height(10.dp))
                        HabitMissionCard(
                            type = MissionType.TYPE_TEXT,
                            selected = selectedMission == MissionType.TYPE_TEXT,
                            onClick = { selectedMission = MissionType.TYPE_TEXT },
                        )
                        Spacer(Modifier.height(10.dp))
                        HabitOffCard(
                            selected = selectedMission == null,
                            onClick = { selectedMission = null },
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }

            PrimaryButton(
                text = stringResource(R.string.next),
                onClick = { next() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !(step == 0 && customMode && customText.isBlank()),
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun HabitOptionCard(
    emoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalGlassColors.current
    val shape = RoundedCornerShape(24.dp)
    var modifier = Modifier.fillMaxWidth()
    if (selected) modifier = modifier.border(1.5.dp, c.accent, shape)
    GlassCard(
        modifier = modifier,
        shape = shape,
        padding = PaddingValues(13.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(c.surface)
                    .border(1.dp, c.cardBorder, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = emoji, fontSize = 23.sp)
            }
            Spacer(Modifier.width(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = c.accent)
            }
        }
    }
}

@Composable
private fun HabitMissionCard(
    type: MissionType,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    val c = LocalGlassColors.current
    val tint = missionColor(type)
    val shape = RoundedCornerShape(24.dp)
    var modifier = Modifier.fillMaxWidth()
    if (selected) modifier = modifier.border(1.5.dp, c.accent, shape)
    GlassCard(
        modifier = modifier,
        shape = shape,
        padding = PaddingValues(13.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(
                icon = missionIcon(type),
                tint = tint,
                background = tint.copy(alpha = 0.16f),
                size = 46.dp,
                iconSize = 23.dp,
            )
            Spacer(Modifier.width(13.dp))
            Text(
                text = missionTitle(type),
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.accent.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.accent,
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = c.accent)
            }
        }
    }
}

@Composable
private fun HabitOffCard(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalGlassColors.current
    val shape = RoundedCornerShape(24.dp)
    var modifier = Modifier.fillMaxWidth()
    if (selected) modifier = modifier.border(1.5.dp, c.accent, shape)
    GlassCard(
        modifier = modifier,
        shape = shape,
        padding = PaddingValues(13.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(c.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = c.textSecondary)
            }
            Spacer(Modifier.width(13.dp))
            Text(
                text = stringResource(R.string.habit_off),
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = c.accent)
            }
        }
    }
}