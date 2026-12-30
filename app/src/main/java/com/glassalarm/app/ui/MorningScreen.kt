package com.glassalarm.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.alarm.AlarmScheduler
import android.net.Uri
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.CustomSound
import com.glassalarm.app.data.WakeRecord
import com.glassalarm.app.ui.theme.LocalGlassColors
import java.util.Calendar

@Composable
fun MorningScreen(
    alarms: List<Alarm>,
    records: List<WakeRecord>,
    onNewAlarm: () -> Unit,
    onQuickSave: (minutes: Int, soundId: String, volume: Float) -> Unit,
    customSounds: List<CustomSound>,
    onImportSound: (Uri) -> CustomSound?,
    onOpenAlarms: () -> Unit,
    onOpenReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    var showQuick by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val nextPair = remember(alarms, now) {
        alarms.filter { it.enabled }
            .mapNotNull { alarm -> AlarmScheduler.nextTriggerMillis(alarm, now)?.let { alarm to it } }
            .minByOrNull { it.second }
    }
    val calendar = Calendar.getInstance()
    val greeting = stringResource(
        when (calendar.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.morning_greeting_morning
            in 12..17 -> R.string.morning_greeting_day
            else -> R.string.morning_greeting_evening
        },
    )
    val lastWake = records.firstOrNull()
    val defaultAlarmLabel = stringResource(R.string.alarm_default_label)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MainHeader(
                title = stringResource(R.string.morning_title),
                subtitle = stringResource(R.string.morning_subtitle),
            )
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(20.dp),
                shape = RoundedCornerShape(30.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(
                        icon = Icons.Rounded.WbSunny,
                        tint = c.accent,
                        background = c.accent.copy(alpha = 0.16f),
                        size = 56.dp,
                        iconSize = 28.dp,
                        shape = RoundedCornerShape(18.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = c.textPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = shortDateString(now),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                    }
                }
            }
        }

        item {
            SectionLabel(text = stringResource(R.string.morning_next_alarm))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(18.dp),
                shape = RoundedCornerShape(26.dp),
                onClick = onOpenAlarms,
            ) {
                if (nextPair == null) {
                    Text(
                        text = stringResource(R.string.morning_no_alarm),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.no_alarms_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                    )
                } else {
                    val (alarm, nextAt) = nextPair
                    val remaining = nextAt - System.currentTimeMillis()
                    val inText = if (remaining <= 60_000L) {
                        stringResource(R.string.alarm_will_ring_less_minute)
                    } else {
                        stringResource(R.string.morning_in_fmt, durationText(remaining))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatTime(alarm.hour, alarm.minute),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 38.sp,
                                    lineHeight = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = c.textPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = alarmTitle(alarm),
                                style = MaterialTheme.typography.titleSmall,
                                color = c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = inText,
                                style = MaterialTheme.typography.labelLarge,
                                color = c.accent,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = repeatSummary(alarm),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textTertiary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MiniStatCard(
                    modifier = Modifier.weight(1f).let { it },
                    label = stringResource(R.string.morning_last_wake),
                    value = lastWake?.let { clockString(it.dismissedAt) } ?: "—",
                    detail = lastWake?.let {
                        "${shortDateString(it.dismissedAt)} · ${it.label.ifBlank { defaultAlarmLabel }}"
                    } ?: stringResource(R.string.morning_no_wake),
                    tint = c.accentSecondary,
                    onClick = onOpenReport,
                )
                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.report_records_count),
                    value = records.size.toString(),
                    detail = stringResource(R.string.morning_open_report),
                    tint = c.success,
                    onClick = onOpenReport,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SecondaryButton(
                    text = stringResource(R.string.morning_quick_alarm),
                    onClick = { showQuick = true },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Bolt,
                    compact = true,
                )
                PrimaryButton(
                    text = stringResource(R.string.morning_new_alarm),
                    onClick = onNewAlarm,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Alarm,
                    compact = true,
                )
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(16.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    IconBubble(
                        icon = Icons.Rounded.Alarm,
                        tint = Color(0xFF60A5FA),
                        background = Color(0xFF60A5FA).copy(alpha = 0.15f),
                        size = 42.dp,
                        iconSize = 21.dp,
                        shape = RoundedCornerShape(13.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.morning_wake_check_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.morning_wake_check_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(16.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    IconBubble(
                        icon = Icons.Rounded.AutoAwesome,
                        tint = c.accent,
                        background = c.accent.copy(alpha = 0.15f),
                        size = 42.dp,
                        iconSize = 21.dp,
                        shape = RoundedCornerShape(13.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.morning_tip_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.morning_tip_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(16.dp),
                shape = RoundedCornerShape(24.dp),
                onClick = onOpenReport,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(
                        icon = Icons.Rounded.Bedtime,
                        tint = c.success,
                        background = c.success.copy(alpha = 0.15f),
                        size = 40.dp,
                        iconSize = 20.dp,
                        shape = RoundedCornerShape(13.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.nav_report),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.report_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }

    if (showQuick) {
        QuickAlarmSheet(
            customSounds = customSounds,
            onImportSound = onImportSound,
            onDismiss = { showQuick = false },
            onSave = { minutes, soundId, volume ->
                onQuickSave(minutes, soundId, volume)
                showQuick = false
            },
        )
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    detail: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(14.dp),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = c.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = tint,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}