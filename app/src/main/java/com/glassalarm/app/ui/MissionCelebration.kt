package com.glassalarm.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glassalarm.app.R
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Celebratory overlay shown after a mission is completed: animated confetti, a springy
 * check mark and a motivational phrase. In preview mode it also shows a Done button.
 */
@Composable
fun MissionCelebrationOverlay(
    phrase: String,
    modifier: Modifier = Modifier,
    buttonText: String? = null,
    onButton: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val c = LocalGlassColors.current
    val progress = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.68f) }
    val cardAlpha = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        progress.animateTo(1f, tween(1600, easing = LinearEasing))
    }
    LaunchedEffect(visible) {
        if (visible) {
            cardScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 360f))
            cardAlpha.animateTo(1f, tween(220))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { },
            ),
    ) {
        // Confetti
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            val colors = listOf(c.accent, c.accentSecondary, Color.White, Color(0xFFFFD166), c.success)
            val centerX = size.width / 2f
            val centerY = size.height * 0.42f
            repeat(84) { i ->
                val angleDeg = -90f + (((i * 37) % 141) - 70f)
                val angle = Math.toRadians(angleDeg.toDouble())
                val speed = size.height * (0.35f + ((i * 53) % 100) / 100f * 0.55f)
                val x = centerX + (cos(angle) * speed * p * 1.15).toFloat()
                val y = centerY + (sin(angle) * speed * p + size.height * 0.55f * p * p).toFloat()
                val alpha = (1f - p * 0.72f).coerceIn(0f, 1f)
                val color = colors[i % colors.size].copy(alpha = alpha)
                val w = (5f + (i % 4) * 2f) * density
                val h = (9f + (i % 3) * 3f) * density
                rotate(degrees = i * 23f + p * 420f, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x - w / 2f, y - h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(2f * density, 2f * density),
                    )
                }
            }
        }

        if (onClose != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp),
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    onClick = onClose,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        alpha = cardAlpha.value
                    },
                padding = PaddingValues(26.dp),
                shape = RoundedCornerShape(32.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer {
                                    scaleX = cardScale.value
                                    scaleY = cardScale.value
                                },
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.mission_complete_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = phrase,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.accentSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (buttonText != null && onButton != null) {
                        Spacer(Modifier.height(22.dp))
                        PrimaryButton(
                            text = buttonText,
                            onClick = onButton,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}