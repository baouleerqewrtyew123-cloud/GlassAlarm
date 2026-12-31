package com.glassalarm.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

    var missionIndex by remember { mutableIntStateOf(0) }
    var allCompleted by remember { mutableStateOf(false) }
    var showEmergency by remember { mutableStateOf(false) }
    var celebrationPhrase by remember { mutableStateOf<String?>(null) }
    var pendingFinal by remember { mutableStateOf(false) }
    var finalPhrase by remember { mutableStateOf<String?>(null) }
    val phrases = motivationPhrases()
    val missions = alarm.missions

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

    // Entrance: the clock scales and fades in with a soft spring.
    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        intro.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 210f))
    }

    val stage = when {
        isWakeCheck -> "wake"
        missions.isEmpty() -> "none"
        allCompleted -> "done"
        else -> "m$missionIndex"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GlassBackgroundInternal(
            imagePath = alarm.backgroundImagePath,
            useAppBackground = false,
            dim = 0.46f,
        ) {
            // Breathing accent glow behind everything (layer alpha only, no recomposition).
            val ambient = rememberInfiniteTransition(label = "ringAmbient")
            val breathe by ambient.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2400),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "breathe",
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 0.18f + 0.22f * breathe }
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    c.accent.copy(alpha = 0.42f),
                                    c.accentSecondary.copy(alpha = 0.12f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.26f),
                                radius = size.width * 0.95f,
                            ),
                        )
                    },
            )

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
                    val dotTransition = rememberInfiniteTransition(label = "alertDot")
                    val dotPulse by dotTransition.animateFloat(
                        initialValue = 0.5f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(850),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "dotPulse",
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.danger.copy(alpha = 0.15f))
                            .border(0.8.dp, c.danger.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    alpha = dotPulse
                                    scaleX = 0.85f + 0.3f * dotPulse
                                    scaleY = 0.85f + 0.3f * dotPulse
                                }
                                .clip(CircleShape)
                                .background(c.danger),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = stringResource(if (isWakeCheck) R.string.wake_check_title else R.string.ring_alert).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.3.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = c.danger,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    RingClockText()
                }

                Spacer(Modifier.height(6.dp))

                // Clock block with expanding sonar rings
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .graphicsLayer {
                            val v = intro.value
                            alpha = v.coerceIn(0f, 1f)
                            val s = 0.86f + 0.14f * v
                            scaleX = s
                            scaleY = s
                            translationY = (1f - v) * 26.dp.toPx()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    PulseRings(modifier = Modifier.size(204.dp), color = c.accent)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatTime(alarm.hour, alarm.minute),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 64.sp,
                                lineHeight = 66.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-2).sp,
                            ),
                            color = c.textPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge,
                            color = c.accentSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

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
                            val dotBg by animateColorAsState(
                                targetValue = when {
                                    done -> c.accent
                                    current -> c.accent.copy(alpha = 0.16f)
                                    else -> c.surface
                                },
                                animationSpec = tween(280),
                                label = "dotBg$i",
                            )
                            val dotScale by animateFloatAsState(
                                targetValue = if (current) 1.08f else 1f,
                                animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
                                label = "dotScale$i",
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                    }
                                    .clip(CircleShape)
                                    .background(dotBg)
                                    .then(
                                        if (current) {
                                            Modifier.border(1.2.dp, c.accent, CircleShape)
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
                    Spacer(Modifier.height(16.dp))
                }

                AnimatedContent(
                    targetState = stage,
                    transitionSpec = {
                        (
                            fadeIn(tween(280)) +
                                slideInVertically(spring(dampingRatio = 0.80f, stiffness = 360f)) { it / 12 } +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(300))
                            ) togetherWith (
                            fadeOut(tween(160)) +
                                slideOutVertically(tween(200)) { -it / 16 } +
                                scaleOut(targetScale = 0.985f, animationSpec = tween(200))
                            )
                    },
                    label = "ringStage",
                ) { stageKey ->
                    when (stageKey) {
                        "wake" -> FinalPanel(
                            icon = Icons.Rounded.Alarm,
                            title = stringResource(R.string.ring_wake_check_title),
                            description = stringResource(R.string.ring_wake_check_desc),
                            buttonText = stringResource(R.string.ring_awake_button),
                            onButton = onDismiss,
                        )

                        "none" -> FinalPanel(
                            icon = Icons.Rounded.Alarm,
                            title = stringResource(R.string.ring_no_missions),
                            description = stringResource(R.string.ring_no_missions_desc),
                            buttonText = stringResource(R.string.ring_dismiss),
                            onButton = onDismiss,
                        )

                        "done" -> FinalPanel(
                            icon = Icons.Rounded.Check,
                            title = stringResource(R.string.ring_complete),
                            description = finalPhrase.orEmpty(),
                            buttonText = stringResource(R.string.ring_finish),
                            onButton = onDismiss,
                        )

                        else -> {
                            val idx = stageKey.removePrefix("m").toIntOrNull()
                                ?.coerceIn(0, missions.lastIndex) ?: 0
                            if (celebrationPhrase != null) {
                                // Unmount the runner while the celebration plays so it cannot fire twice.
                                Spacer(Modifier.height(260.dp))
                            } else {
                                val mission = missions[idx]
                                key(idx, mission.id) {
                                    MissionRunner(
                                        mission = mission,
                                        aiConfig = aiConfig,
                                        onPassed = {
                                            pendingFinal = idx >= missions.lastIndex
                                            celebrationPhrase = phrases.random()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = canSnooze,
                    enter = fadeIn(tween(240)) + slideInVertically(tween(280)) { it / 3 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 4 },
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.ring_snooze_fmt, alarm.snoozeMinutes),
                        onClick = onSnooze,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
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

/** Isolated one-second clock ticker so the whole ring screen is not recomposed every second. */
@Composable
private fun RingClockText() {
    val c = LocalGlassColors.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    Text(
        text = clockString(now),
        style = MaterialTheme.typography.titleMedium,
        color = c.textSecondary,
    )
}

/** Three expanding sonar rings around the clock. Scale/alpha are driven in the layer phase. */
@Composable
private fun PulseRings(
    modifier: Modifier = Modifier,
    color: Color,
) {
    val transition = rememberInfiniteTransition(label = "ringPulse")
    val p by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        repeat(3) { i ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = (p + i / 3f) % 1f
                        val s = 0.70f + 0.55f * t
                        scaleX = s
                        scaleY = s
                        alpha = (1f - t) * 0.42f
                    }
                    .border(1.dp, color, CircleShape),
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
                background = c.accent.copy(alpha = 0.14f),
                size = 58.dp,
                iconSize = 28.dp,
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
