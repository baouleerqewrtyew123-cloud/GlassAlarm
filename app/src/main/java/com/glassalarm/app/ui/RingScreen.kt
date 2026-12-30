package com.glassalarm.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlinx.coroutines.delay

@Composable
fun RingScreen(
    alarm: Alarm,
    snoozeCount: Int,
    isWakeCheck: Boolean,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    onEmergencyStart: () -> Unit,
    onEmergencyCancel: () -> Unit,
    onEmergencySkip: () -> Unit,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val aiConfig = remember(alarm.id) { AppPrefs.get(context).loadSettings().ai }
    // Keep the mission screen in front while the alarm is ringing.
    BackHandler(enabled = true) { }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var missionIndex by remember { mutableIntStateOf(0) }
    var allCompleted by remember { mutableStateOf(false) }
    var showEmergency by remember { mutableStateOf(false) }
    var celebrationPhrase by remember { mutableStateOf<String?>(null) }
    var pendingFinal by remember { mutableStateOf(false) }
    var finalPhrase by remember { mutableStateOf<String?>(null) }
    val phrases = motivationPhrases()
    val missions = alarm.missions

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(celebrationPhrase) {
        val phrase = celebrationPhrase ?: return@LaunchedEffect
        delay(1650L)
        if (pendingFinal) {
            allCompleted = true
            finalPhrase = phrase
        } else {
            missionIndex += 1
        }
        celebrationPhrase = null
    }

    val canSnooze = !isWakeCheck && !allCompleted && alarm.snoozeMinutes > 0 && snoozeCount < alarm.snoozeTimes
    val label = alarmTitle(alarm)

    Box(modifier = Modifier.fillMaxSize()) {
        GlassBackgroundInternal(
            imagePath = alarm.backgroundImagePath,
            useAppBackground = false,
            dim = 0.46f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(10.dp))

                // top status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.danger.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(c.danger),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = stringResource(if (isWakeCheck) R.string.wake_check_title else R.string.ring_alert).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.3.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = c.danger,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = clockString(now),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textSecondary,
                    )
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = formatTime(alarm.hour, alarm.minute),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 60.sp,
                        lineHeight = 64.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = c.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.accentSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))

                if (missions.isNotEmpty() && !isWakeCheck) {
                    Text(
                        text = stringResource(
                            R.string.ring_mission_fmt,
                            (missionIndex.coerceAtMost(missions.lastIndex)) + 1,
                            missions.size,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        missions.forEachIndexed { i, _ ->
                            val done = allCompleted || i < missionIndex
                            val current = !allCompleted && i == missionIndex
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            done -> c.accent
                                            current -> c.accent.copy(alpha = 0.18f)
                                            else -> c.surface
                                        },
                                    )
                                    .then(
                                        if (current) {
                                            Modifier.border(1.5.dp, c.accent, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (done) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = c.onAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Text(
                                        text = "${i + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (current) c.accent else c.textTertiary,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }

                when {
                    isWakeCheck -> FinalPanel(
                        icon = Icons.Rounded.Alarm,
                        title = stringResource(R.string.ring_wake_check_title),
                        description = stringResource(R.string.ring_wake_check_desc),
                        buttonText = stringResource(R.string.ring_awake_button),
                        onButton = onDismiss,
                    )

                    missions.isEmpty() -> FinalPanel(
                        icon = Icons.Rounded.Alarm,
                        title = stringResource(R.string.ring_no_missions),
                        description = stringResource(R.string.ring_no_missions_desc),
                        buttonText = stringResource(R.string.ring_dismiss),
                        onButton = onDismiss,
                    )

                    allCompleted -> FinalPanel(
                        icon = Icons.Rounded.Check,
                        title = stringResource(R.string.ring_complete),
                        description = finalPhrase.orEmpty(),
                        buttonText = stringResource(R.string.ring_finish),
                        onButton = onDismiss,
                    )

                    else -> {
                        val mission = missions[missionIndex.coerceIn(0, missions.lastIndex)]
                        if (celebrationPhrase == null) {
                            androidx.compose.runtime.key(missionIndex, mission.id) {
                                MissionRunner(
                                    mission = mission,
                                    aiConfig = aiConfig,
                                    onPassed = {
                                        val isLast = missionIndex >= missions.lastIndex
                                        pendingFinal = isLast
                                        celebrationPhrase = phrases.random()
                                    },
                                )
                            }
                        } else {
                            // Unmount the runner while the celebration plays so it cannot fire twice.
                            Spacer(Modifier.height(260.dp))
                        }
                    }
                }

                if (canSnooze) {
                    Spacer(Modifier.height(16.dp))
                    SecondaryButton(
                        text = stringResource(R.string.ring_snooze_fmt, alarm.snoozeMinutes),
                        onClick = onSnooze,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.Snooze,
                        compact = true,
                    )
                }
                if (!isWakeCheck && missions.isNotEmpty() && !allCompleted) {
                    Spacer(Modifier.height(2.dp))
                    TextButton(
                        onClick = {
                            // Emergency button pressed: every ringtone stops right now.
                            showEmergency = true
                            onEmergencyStart()
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.emergency_skip),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textTertiary,
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        celebrationPhrase?.let { phrase ->
            MissionCelebrationOverlay(phrase = phrase)
        }

        if (showEmergency) {
            EmergencySkipOverlay(
                onCancel = {
                    showEmergency = false
                    onEmergencyCancel()
                },
                onComplete = {
                    showEmergency = false
                    onEmergencySkip()
                },
            )
        }
    }
}

@Composable
private fun FinalPanel(
    icon: ImageVector,
    title: String,
    description: String,
    buttonText: String,
    onButton: () -> Unit,
) {
    val c = LocalGlassColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(22.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBubble(
                icon = icon,
                tint = c.accent,
                background = c.accent.copy(alpha = 0.16f),
                size = 62.dp,
                iconSize = 30.dp,
                shape = RoundedCornerShape(20.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = c.textPrimary,
                textAlign = TextAlign.Center,
            )
            if (description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = buttonText,
                onClick = onButton,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}