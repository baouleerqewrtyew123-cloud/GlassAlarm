package com.glassalarm.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlinx.coroutines.delay

private const val EMERGENCY_TAPS = 15

/**
 * Comparison rules for the copy-the-template apology.
 * Case, extra spaces, «ё», punctuation and line breaks are forgiven, and the user may also
 * make typos in up to [MAX_WORD_TYPOS] words (word-level edit distance).
 */
object ApologyTemplate {
    const val MAX_WORD_TYPOS = 10
    private val whitespace = Regex("[\\s\\u00A0]+")
    private val punctuation = Regex("[.,!?;…]+")

    fun normalize(text: String): String = text
        .lowercase()
        .replace('ё', 'е')
        .replace('«', '"')
        .replace('»', '"')
        .replace('“', '"')
        .replace('”', '"')
        .replace(whitespace, " ")
        .trim()

    fun words(text: String): List<String> = normalize(text)
        .replace(punctuation, " ")
        .replace(whitespace, " ")
        .trim()
        .split(' ')
        .map { it.trim('"', '\'', '(', ')') }
        .filter { it.isNotEmpty() }

    /** Levenshtein distance on word lists: substitutions, missing and extra words count as 1. */
    fun wordDistance(typed: List<String>, expected: List<String>): Int {
        if (typed.isEmpty()) return expected.size
        if (expected.isEmpty()) return typed.size
        var prev = IntArray(expected.size + 1) { it }
        var curr = IntArray(expected.size + 1)
        for (i in 1..typed.size) {
            curr[0] = i
            for (j in 1..expected.size) {
                val cost = if (typed[i - 1] == expected[j - 1]) 0 else 1
                curr[j] = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost,
                )
            }
            val swap = prev
            prev = curr
            curr = swap
        }
        return prev[expected.size]
    }

    fun matches(typed: String, template: String, maxTypos: Int = MAX_WORD_TYPOS): Boolean {
        val typedWords = words(typed)
        if (typedWords.isEmpty()) return false
        return wordDistance(typedWords, words(template)) <= maxTypos
    }
}

private enum class EmergencyStage {
    TAPS,
    APOLOGY,
    ACCEPTED,
}

/**
 * Emergency skip:
 *  1. tap the big button 15 times (each tap pulses, fills the ring and vibrates);
 *  2. copy the UwU catboy template (with humiliating **actions** inside) word for word;
 *     any mistake clears the text and forces a full rewrite;
 *  3. only then the alarm is dismissed.
 */
@Composable
fun EmergencySkipOverlay(
    onCancel: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var stage by remember { mutableStateOf(EmergencyStage.TAPS) }
    var apology by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var errorSerial by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(errorSerial) {
        if (errorSerial > 0) {
            shake.snapTo(0f)
            for (target in listOf(-22f, 19f, -15f, 12f, -8f, 5f, -2f, 0f)) {
                shake.animateTo(target, tween(52))
            }
        }
    }
    LaunchedEffect(stage) {
        if (stage == EmergencyStage.ACCEPTED) {
            delay(1500L)
            onComplete()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { },
            ),
    ) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(200)) },
            label = "emergencyStage",
            modifier = Modifier.fillMaxSize(),
        ) { current ->
            when (current) {
                EmergencyStage.TAPS -> EmergencyTapStage(onDone = { stage = EmergencyStage.APOLOGY })
                EmergencyStage.APOLOGY -> EmergencyApologyStage(
                    apology = apology,
                    onApologyChange = {
                        apology = it
                        if (error != null) error = null
                    },
                    error = error,
                    shake = shake.value,
                    onReject = { message ->
                        apology = ""
                        error = message
                        errorSerial += 1
                        runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    },
                    onSubmit = { stage = EmergencyStage.ACCEPTED },
                )
                EmergencyStage.ACCEPTED -> EmergencyAcceptedStage()
            }
        }

        if (stage != EmergencyStage.ACCEPTED) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(14.dp),
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.emergency_cancel),
                    onClick = onCancel,
                )
            }
        }
    }
}

@Composable
private fun EmergencyTapStage(onDone: () -> Unit) {
    val c = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current
    var count by remember { mutableIntStateOf(0) }
    var tapSerial by remember { mutableIntStateOf(0) }
    val pulse = remember { Animatable(1f) }
    val pressedInteraction = remember { MutableInteractionSource() }
    val pressed by pressedInteraction.collectIsPressedAsState()
    val pressedScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "emergencyPress",
    )
    val ringProgress by animateFloatAsState(
        targetValue = count.toFloat() / EMERGENCY_TAPS,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 320f),
        label = "emergencyRing",
    )

    LaunchedEffect(tapSerial) {
        if (tapSerial > 0) {
            pulse.snapTo(0.90f)
            pulse.animateTo(1.09f, spring(dampingRatio = 0.45f, stiffness = 520f))
            pulse.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f))
        }
    }
    LaunchedEffect(count) {
        if (count >= EMERGENCY_TAPS) {
            delay(340)
            onDone()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(54.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(20.dp),
            shape = RoundedCornerShape(30.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(c.danger.copy(alpha = 0.15f))
                        .border(1.dp, c.danger.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = c.danger,
                        modifier = Modifier.size(27.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.emergency_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.emergency_text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(22.dp))

        Box(
            modifier = Modifier.size(172.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                if (ringProgress > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(c.accent, c.accentSecondary, Color(0xFFFFD166), c.accent),
                            center = center,
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        scaleX = pulse.value * pressedScale
                        scaleY = pulse.value * pressedScale
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                c.danger.copy(alpha = if (count >= EMERGENCY_TAPS) 0.55f else 0.95f),
                                c.accent.copy(alpha = 0.90f),
                            ),
                        ),
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .clickable(
                        interactionSource = pressedInteraction,
                        indication = null,
                        enabled = count < EMERGENCY_TAPS,
                        onClick = {
                            if (count < EMERGENCY_TAPS) {
                                count += 1
                                tapSerial += 1
                                runCatching {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$count/$EMERGENCY_TAPS",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.emergency_tap),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.4.sp),
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (count == 0) {
                stringResource(R.string.emergency_button_ready)
            } else {
                stringResource(R.string.emergency_button_fmt, count)
            },
            style = MaterialTheme.typography.titleMedium,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.emergency_hint),
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun EmergencyApologyStage(
    apology: String,
    onApologyChange: (String) -> Unit,
    error: String?,
    shake: Float,
    onReject: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val c = LocalGlassColors.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val template = stringResource(R.string.emergency_apology_template)
    val charCount = apology.trim().length
    val templateWords = remember(template) { ApologyTemplate.words(template) }
    val apologyWords = remember(apology) { ApologyTemplate.words(apology) }
    val typoCount = remember(apologyWords, templateWords) {
        ApologyTemplate.wordDistance(apologyWords, templateWords)
    }
    val withinLimit = apologyWords.isNotEmpty() && typoCount <= ApologyTemplate.MAX_WORD_TYPOS
    val progress by animateFloatAsState(
        targetValue = (charCount.toFloat() / template.length.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(180),
        label = "apologyProgress",
    )
    val msgMismatch = stringResource(R.string.emergency_apology_error_mismatch)

    fun validate(text: String): String? {
        if (text.isBlank()) return msgMismatch
        if (!ApologyTemplate.matches(text, template)) return msgMismatch
        return null
    }

    LaunchedEffect(Unit) {
        delay(380L)
        runCatching {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(54.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(18.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconBubble(
                    icon = Icons.Rounded.Keyboard,
                    tint = c.accent,
                    background = c.accent.copy(alpha = 0.15f),
                    size = 54.dp,
                    iconSize = 26.dp,
                    shape = RoundedCornerShape(17.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.emergency_apology_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.emergency_apology_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(14.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Text(
                text = stringResource(R.string.emergency_apology_rules),
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
        }
        Spacer(Modifier.height(12.dp))

        // The template the catboy must copy word for word, including **humiliating actions**.
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(14.dp),
            shape = RoundedCornerShape(22.dp),
        ) {
            Text(
                text = stringResource(R.string.emergency_apology_template_label),
                style = MaterialTheme.typography.labelMedium,
                color = c.accentSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface)
                    .border(1.dp, c.cardBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text(
                    text = template,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textPrimary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        GlassTextField(
            value = apology,
            onValueChange = { onApologyChange(it.replace('\n', ' ').take(template.length + 300)) },
            placeholder = stringResource(R.string.emergency_apology_placeholder),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            singleLine = true,
            minLines = 1,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(c.surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (withinLimit) c.success else c.accent),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.emergency_apology_counter_fmt, charCount, template.length),
                style = MaterialTheme.typography.labelMedium,
                color = if (withinLimit) c.success else c.textTertiary,
            )
        }
        if (charCount * 10 >= template.length * 8) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.emergency_apology_typos_fmt,
                    typoCount.coerceAtMost(999),
                    ApologyTemplate.MAX_WORD_TYPOS,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = if (withinLimit) c.success else c.danger,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = shake },
                padding = PaddingValues(12.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.danger,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.emergency_apology_submit),
            onClick = {
                val problem = validate(apology)
                if (problem != null) onReject(problem) else onSubmit()
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = apology.isNotBlank(),
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun EmergencyAcceptedStage() {
    val c = LocalGlassColors.current
    val scale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 360f))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            padding = PaddingValues(26.dp),
            shape = RoundedCornerShape(30.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconBubble(
                    icon = Icons.Rounded.Check,
                    tint = c.success,
                    background = c.success.copy(alpha = 0.16f),
                    size = 72.dp,
                    iconSize = 36.dp,
                    shape = CircleShape,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.emergency_apology_accepted),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
