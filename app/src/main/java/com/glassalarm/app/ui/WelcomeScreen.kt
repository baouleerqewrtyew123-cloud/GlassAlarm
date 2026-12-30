package com.glassalarm.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.data.AppSettings
import com.glassalarm.app.data.StyleMode

@Composable
fun WelcomeScreen(
    settings: AppSettings,
    onLanguageChange: (String) -> Unit,
    onStyleSelected: (StyleMode) -> Unit,
    onContinue: () -> Unit,
) {
    val c = com.glassalarm.app.ui.theme.LocalGlassColors.current
    GlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            GlassBadge(text = stringResource(R.string.welcome_badge))
            Spacer(Modifier.height(20.dp))

            // Glass emblem
            Box(
                modifier = Modifier
                    .size(94.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                c.accent.copy(alpha = 0.95f),
                                c.accentSecondary.copy(alpha = 0.85f),
                            ),
                        ),
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(46.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 5.sp),
                color = c.accentSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.displaySmall,
                color = c.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            Spacer(Modifier.height(24.dp))

            SectionLabel(
                text = stringResource(R.string.welcome_language),
                modifier = Modifier.fillMaxWidth(),
            )
            SegmentedControl(
                options = listOf(
                    "ru" to stringResource(R.string.language_russian),
                    "en" to stringResource(R.string.language_english),
                ),
                selected = settings.language,
                onSelect = onLanguageChange,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))

            SectionLabel(
                text = stringResource(R.string.welcome_style),
                modifier = Modifier.fillMaxWidth(),
            )
            StyleChoiceCard(
                title = stringResource(R.string.style_default),
                description = stringResource(R.string.style_default_desc),
                selected = settings.style == StyleMode.DEFAULT,
                onClick = { onStyleSelected(StyleMode.DEFAULT) },
                preview = { DefaultStylePreview(Modifier.fillMaxSize()) },
            )
            Spacer(Modifier.height(12.dp))
            StyleChoiceCard(
                title = stringResource(R.string.style_glass),
                description = stringResource(R.string.style_glass_desc),
                selected = settings.style == StyleMode.LIQUID_GLASS,
                onClick = { onStyleSelected(StyleMode.LIQUID_GLASS) },
                preview = { LiquidGlassPreview(Modifier.fillMaxSize()) },
            )
            Spacer(Modifier.height(22.dp))

            FeatureRow(
                icon = Icons.Rounded.AutoAwesome,
                tint = c.accent,
                title = stringResource(R.string.welcome_feature_missions_title),
                description = stringResource(R.string.welcome_feature_missions_desc),
            )
            Spacer(Modifier.height(12.dp))
            FeatureRow(
                icon = Icons.Rounded.Bolt,
                tint = Color(0xFFFBBF24),
                title = stringResource(R.string.welcome_feature_ai_title),
                description = stringResource(R.string.welcome_feature_ai_desc),
            )
            Spacer(Modifier.height(12.dp))
            FeatureRow(
                icon = Icons.Rounded.Lock,
                tint = Color(0xFF34D399),
                title = stringResource(R.string.welcome_feature_local_title),
                description = stringResource(R.string.welcome_feature_local_desc),
            )
            Spacer(Modifier.height(26.dp))
            PrimaryButton(
                text = stringResource(R.string.welcome_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GlassBadge(text: String) {
    val c = com.glassalarm.app.ui.theme.LocalGlassColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(c.surface)
            .border(1.dp, c.cardBorder, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = c.textSecondary,
        )
    }
}

@Composable
private fun StyleChoiceCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val c = com.glassalarm.app.ui.theme.LocalGlassColors.current
    val shape = RoundedCornerShape(26.dp)
    var modifier = Modifier.fillMaxWidth()
    if (selected) {
        modifier = modifier.border(2.dp, c.accent.copy(alpha = 0.95f), shape)
    }
    GlassCard(
        modifier = modifier,
        shape = shape,
        padding = PaddingValues(12.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .height(82.dp)
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                preview()
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(c.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = c.onAccent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String,
) {
    val c = com.glassalarm.app.ui.theme.LocalGlassColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        IconBubble(
            icon = icon,
            tint = tint,
            background = tint.copy(alpha = 0.14f),
            size = 40.dp,
            iconSize = 20.dp,
            shape = RoundedCornerShape(13.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = c.textPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
        }
    }
}

@Composable
private fun DefaultStylePreview(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Color(0xFF0A0A0F))
            .padding(9.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "07:00",
                    color = Color(0xFFF5F5F7),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFF3B5C)),
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f)),
            )
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f)),
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(4) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (i == 0) Color(0xFFFF3B5C).copy(alpha = 0.9f)
                                else Color.White.copy(alpha = 0.10f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassPreview(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(Color(0xFF0A1028), Color(0xFF1B2454), Color(0xFF3A2A6A)),
            ),
        ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c1 = Offset(size.width * 0.82f, size.height * 0.18f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x995FD8FF), Color.Transparent),
                    center = c1,
                    radius = size.width * 0.55f,
                ),
                radius = size.width * 0.55f,
                center = c1,
            )
            val c2 = Offset(size.width * 0.15f, size.height * 0.9f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x88A78BFA), Color.Transparent),
                    center = c2,
                    radius = size.width * 0.5f,
                ),
                radius = size.width * 0.5f,
                center = c2,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(9.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                .padding(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "07:00",
                    color = Color.White,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF7DD3FC).copy(alpha = 0.75f)),
                )
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.22f + 0.08f * i)),
                    )
                }
            }
        }
    }
}