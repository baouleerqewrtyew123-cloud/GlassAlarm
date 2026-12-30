package com.glassalarm.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glassalarm.app.R
import com.glassalarm.app.data.WakeRecord
import com.glassalarm.app.ui.theme.LocalGlassColors
import java.util.Calendar

@Composable
fun ReportScreen(
    records: List<WakeRecord>,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    var weekOffset by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val (weekStart, weekEnd) = remember(weekOffset, now) { weekRange(weekOffset, now) }
    val weekRecords = remember(records, weekStart, weekEnd) {
        records.filter { it.dismissedAt >= weekStart && it.dismissedAt < weekEnd }
            .sortedByDescending { it.dismissedAt }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MainHeader(
                title = stringResource(R.string.report_title),
                subtitle = stringResource(R.string.report_subtitle),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.report_prev_week),
                    onClick = { weekOffset -= 1 },
                    size = 38.dp,
                    iconSize = 20.dp,
                )
                Text(
                    text = stringResource(
                        R.string.report_week_fmt,
                        dayMonthString(weekStart),
                        dayMonthString(weekEnd - 1),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.report_next_week),
                    onClick = { if (weekOffset < 0) weekOffset += 1 },
                    size = 38.dp,
                    iconSize = 20.dp,
                    modifier = Modifier.alpha(if (weekOffset >= 0) 0.3f else 1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ReportStatCard(
                    label = stringResource(R.string.report_avg_wake),
                    value = if (weekRecords.isEmpty()) "—" else averageWakeTime(weekRecords),
                    modifier = Modifier.weight(1f),
                )
                ReportStatCard(
                    label = stringResource(R.string.report_records_count),
                    value = weekRecords.size.toString(),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (weekRecords.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Alarm,
                    title = stringResource(R.string.report_empty_wake),
                    description = stringResource(R.string.report_empty_wake_desc),
                )
            }
        } else {
            item {
                val values = (0..6).map { day ->
                    val (dayStart, dayEnd) = dayBounds(weekStart, day)
                    val dayRecords = weekRecords.filter { it.dismissedAt >= dayStart && it.dismissedAt < dayEnd }
                    if (dayRecords.isEmpty()) null else averageWakeMinutes(dayRecords).toFloat()
                }
                WeekChartCard(
                    values = values,
                    zeroBased = false,
                    tint = c.accent,
                )
            }
            item {
                SectionLabel(text = stringResource(R.string.report_daily))
            }
            items(weekRecords, key = { it.id }) { record ->
                WakeReportRow(record)
            }
        }

        if (records.isNotEmpty()) {
            item {
                TextButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.report_clear_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.danger,
                    )
                }
            }
        }
    }

    if (confirmClear) {
        val solid = if (c.isGlass) Color(0xFF12172A) else Color(0xFF1A1A20)
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = solid,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.report_clear_title)) },
            text = { Text(stringResource(R.string.report_clear_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearHistory()
                    },
                ) {
                    Text(stringResource(R.string.report_clear_button), color = c.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.cancel), color = c.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun ReportStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    GlassCard(
        modifier = modifier,
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = c.textTertiary,
            maxLines = 2,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WeekChartCard(
    values: List<Float?>,
    zeroBased: Boolean,
    tint: Color,
) {
    val c = LocalGlassColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        if (values.all { it == null }) {
            Text(
                text = stringResource(R.string.report_no_data_chart),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
            )
            return@GlassCard
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp),
        ) {
            val nonNull = values.filterNotNull()
            val minValue = if (zeroBased) 0f else (nonNull.minOrNull() ?: 0f)
            val maxValue = nonNull.maxOrNull() ?: 1f
            val range = (maxValue - minValue).takeIf { it > 0.001f } ?: 1f
            val slot = size.width / 7f
            val barWidth = slot * 0.42f
            for (i in 0..6) {
                val value = values.getOrNull(i)
                val cx = slot * i + slot / 2f
                // track
                drawRoundRect(
                    color = c.cardBorder.copy(alpha = 0.35f),
                    topLeft = Offset(cx - barWidth / 2f, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
                if (value != null) {
                    val normalized = ((value - minValue) / range).coerceIn(0f, 1f)
                    val barHeight = size.height * (0.18f + 0.82f * normalized)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(tint, tint.copy(alpha = 0.55f)),
                            startY = size.height - barHeight,
                            endY = size.height,
                        ),
                        topLeft = Offset(cx - barWidth / 2f, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            val dayLabels = listOf(
                R.string.day_mon_short, R.string.day_tue_short, R.string.day_wed_short,
                R.string.day_thu_short, R.string.day_fri_short, R.string.day_sat_short,
                R.string.day_sun_short,
            )
            dayLabels.forEach { res ->
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WakeReportRow(record: WakeRecord) {
    val c = LocalGlassColors.current
    val defaultLabel = stringResource(R.string.alarm_default_label)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(14.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(
                icon = Icons.Rounded.AccessTime,
                tint = c.accent,
                background = c.accent.copy(alpha = 0.14f),
                size = 40.dp,
                iconSize = 20.dp,
                shape = RoundedCornerShape(13.dp),
            )
            Spacer(Modifier.width(12.dp))
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${clockString(record.dismissedAt)} · ${record.label.ifBlank { defaultLabel }}",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(shortDateString(record.dismissedAt))
                        append(" · ")
                        if (record.emergencySkip) {
                            append(stringResource(R.string.report_emergency_skip))
                        } else {
                            append(stringResource(R.string.report_missions_fmt, record.missionsCompleted))
                        }
                        if (record.snoozeCount > 0) {
                            append(" · ")
                            append(stringResource(R.string.report_snoozes_fmt, record.snoozeCount))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }
        }
    }
}

private fun weekRange(offsetWeeks: Int, nowMillis: Long): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        firstDayOfWeek = Calendar.MONDAY
    }
    val diff = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -diff + offsetWeeks * 7)
    val start = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, 7)
    return start to cal.timeInMillis
}

private fun dayBounds(weekStart: Long, dayIndex: Int): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
        timeInMillis = weekStart
        add(Calendar.DAY_OF_YEAR, dayIndex)
    }
    val start = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, 1)
    return start to cal.timeInMillis
}

private fun minutesOfDay(millis: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun averageWakeMinutes(records: List<WakeRecord>): Int {
    if (records.isEmpty()) return 0
    return records.sumOf { minutesOfDay(it.dismissedAt) } / records.size
}

private fun averageWakeTime(records: List<WakeRecord>): String {
    val avg = averageWakeMinutes(records)
    return formatTime(avg / 60, avg % 60)
}
