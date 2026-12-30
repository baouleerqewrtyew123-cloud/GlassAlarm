package com.glassalarm.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.ui.theme.LocalAppBackgroundPath
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun rememberPressScale(
    interaction: MutableInteractionSource,
    enabled: Boolean = true,
): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 680f),
        label = "pressScale",
    )
    return scale
}

@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    GlassBackgroundInternal(
        modifier = modifier,
        animated = animated,
        imagePath = LocalAppBackgroundPath.current,
        dim = 0.52f,
        content = content,
    )
}

/**
 * Full-screen background. When [useAppBackground] is false only [imagePath] is used
 * (or the built-in gradient if it is null), so the alarm screen never borrows the app image.
 */
@Composable
fun GlassBackgroundInternal(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    imagePath: String? = null,
    useAppBackground: Boolean = true,
    dim: Float = 0.52f,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = LocalGlassColors.current
    val appBackground = LocalAppBackgroundPath.current
    val effectivePath = if (useAppBackground) appBackground else imagePath
    var bitmap by remember(effectivePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(effectivePath) {
        bitmap = if (effectivePath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(effectivePath) }.getOrNull()
            }
        }
    }
    val imageAlpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(450),
        label = "bgImageAlpha",
    )

    val transition = rememberInfiniteTransition(label = "bg")
    val drift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (animated) 16000 else 1, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )
    val d = if (animated) drift else 0f
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom))),
    ) {
        bitmap?.let { picture ->
            Image(
                bitmap = picture.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = imageAlpha },
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = (dim * 0.72f).coerceIn(0f, 0.9f)),
                                Color.Black.copy(alpha = dim.coerceIn(0f, 0.9f)),
                                Color.Black.copy(alpha = (dim + 0.18f).coerceIn(0f, 0.92f)),
                            ),
                        ),
                    ),
            )
        }
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val strength = (if (c.isGlass) 1f else 0.20f) * (if (bitmap != null) 0.55f else 1f)

            val r1 = w * 0.82f
            val c1 = Offset(w * (0.90f + 0.05f * d), h * (0.08f + 0.025f * d))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.glowA.copy(alpha = 0.46f * strength),
                        c.glowA.copy(alpha = 0.14f * strength),
                        Color.Transparent,
                    ),
                    center = c1,
                    radius = r1,
                ),
                radius = r1,
                center = c1,
            )

            val r2 = w * 0.72f
            val c2 = Offset(w * (0.06f - 0.05f * d), h * (0.46f + 0.04f * d))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.glowB.copy(alpha = 0.32f * strength),
                        c.glowB.copy(alpha = 0.08f * strength),
                        Color.Transparent,
                    ),
                    center = c2,
                    radius = r2,
                ),
                radius = r2,
                center = c2,
            )

            val r3 = w * 0.85f
            val c3 = Offset(w * (0.82f - 0.05f * d), h * (0.92f + 0.03f * d))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.glowC.copy(alpha = 0.30f * strength),
                        c.glowC.copy(alpha = 0.06f * strength),
                        Color.Transparent,
                    ),
                    center = c3,
                    radius = r3,
                ),
                radius = r3,
                center = c3,
            )

            if (c.isGlass) {
                // faint diagonal light sheet, like light across glass
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.055f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.025f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h * 0.55f),
                    ),
                )
                // soft specks
                for (i in 0 until 34) {
                    val x = ((i * 73 + 17) % 101) / 101f * w
                    val y = ((i * 37 + 11) % 97) / 97f * h
                    val a = 0.04f + 0.09f * (((i * 13) % 7) / 7f)
                    drawCircle(Color.White.copy(alpha = a), radius = 1.25f * density, center = Offset(x, y))
                }
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalGlassColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, onClick != null)
    var base = modifier
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .clip(shape)
    if (onClick != null) {
        base = base.clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClick = onClick,
        )
    }
    base = base
        .background(Brush.verticalGradient(listOf(c.cardTop, c.cardBottom)))
        .drawBehind {
            // top gloss inside the card
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (c.isGlass) 0.11f else 0.035f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.42f,
                ),
            )
            if (c.isGlass) {
                // thin specular line along the top edge
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                    ),
                    start = Offset(size.width * 0.08f, 1.2f),
                    end = Offset(size.width * 0.92f, 1.2f),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(c.cardBorderStrong, c.cardBorder, c.cardBorderSoft),
            ),
            shape = shape,
        )
    Column(modifier = base.padding(padding), content = content)
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    tint: Color? = null,
    background: Color? = null,
) {
    val c = LocalGlassColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction)
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .size(size)
            .clip(CircleShape)
            .background(background ?: c.surface)
            .border(1.dp, c.cardBorder, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: c.textPrimary,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    compact: Boolean = false,
) {
    val c = LocalGlassColors.current
    val shape = RoundedCornerShape(if (compact) 18.dp else 22.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, enabled)
    Box(
        modifier = modifier
            .height(if (compact) 46.dp else 56.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(
                if (c.isGlass) {
                    Brush.horizontalGradient(listOf(c.accent, c.accentSecondary))
                } else {
                    Brush.horizontalGradient(listOf(c.accent, c.accent))
                },
            )
            .border(
                width = 1.dp,
                color = if (c.isGlass) Color.White.copy(alpha = 0.42f) else Color.Transparent,
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = c.onAccent,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    compact: Boolean = false,
) {
    val c = LocalGlassColors.current
    val shape = RoundedCornerShape(if (compact) 18.dp else 22.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, enabled)
    Box(
        modifier = modifier
            .height(if (compact) 44.dp else 54.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(c.cardTop, c.cardBottom)))
            .border(1.dp, c.cardBorderStrong, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = c.textPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = LocalGlassColors.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = if (c.isGlass) Color.White else c.onAccent,
            checkedTrackColor = c.accent,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = if (c.isGlass) Color.White.copy(alpha = 0.9f) else Color(0xFFD4D4D8),
            uncheckedTrackColor = if (c.isGlass) Color.White.copy(alpha = 0.14f) else Color(0xFF2A2A31),
            uncheckedBorderColor = c.cardBorder,
        ),
    )
}

/**
 * iOS-style segmented toggle with a springy thumb that slides between options.
 * Used for style/language pickers and for every multi-option mission setting.
 */
@Composable
fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val selectedIndex = options.indexOfFirst { it.first == selected }
        .coerceAtLeast(0)
        .coerceAtMost((options.size - 1).coerceAtLeast(0))
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 430f),
        label = "segmentedIndex",
    )
    val shape = RoundedCornerShape(22.dp)
    val thumbShape = RoundedCornerShape(18.dp)
    val thumbBrush = if (c.isGlass) {
        Brush.horizontalGradient(listOf(c.accent, c.accentSecondary))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEDEDF2)))
    }
    val thumbText = if (c.isGlass) c.onAccent else Color(0xFF101014)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(if (c.isGlass) c.surface else Color(0xFF16161B))
            .border(1.dp, c.cardBorder, shape)
            .padding(4.dp),
    ) {
        if (options.isNotEmpty()) {
            val itemWidth = maxWidth / options.size
            val itemWidthPx = with(LocalDensity.current) { itemWidth.toPx() }

            // Sliding thumb
            Box(
                modifier = Modifier
                    .offset { IntOffset((animatedIndex * itemWidthPx).roundToInt(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 1.dp)
                    .clip(thumbShape)
                    .background(thumbBrush)
                    .then(
                        if (c.isGlass) {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), thumbShape)
                        } else {
                            Modifier
                        },
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, (value, label) ->
                    val isSelected = value == selected
                    val foreground by animateColorAsState(
                        targetValue = if (isSelected) thumbText else c.textSecondary,
                        animationSpec = tween(220),
                        label = "segmentedFg$index",
                    )
                    val interaction = remember { MutableInteractionSource() }
                    val pressScale = rememberPressScale(interaction)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(thumbShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = LocalIndication.current,
                            ) { onSelect(value) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = LocalGlassColors.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
        color = c.textTertiary,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
fun MainHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = LocalGlassColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = c.textPrimary,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = trailing,
        )
    }
}

@Composable
fun SubScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = LocalGlassColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = trailing,
            )
        } else {
            Spacer(Modifier.width(44.dp))
        }
    }
}

@Composable
fun IconBubble(
    icon: ImageVector,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 23.dp,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background)
            .border(1.dp, tint.copy(alpha = 0.20f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun Waveform(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    color: Color? = null,
    lines: Int = 5,
) {
    val c = LocalGlassColors.current
    val baseColor = color ?: c.accent
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (active) 2800 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val mid = h / 2f
        for (line in 0 until lines) {
            val amp = h * (0.09f + 0.065f * line) * (if (active) 1f else 0.35f)
            val path = Path()
            var x = 0f
            while (x <= w) {
                val u = x / w
                val envelope = sin(PI * u).coerceAtLeast(0.0).pow(1.5).toFloat()
                val shift = if (line % 2 == 0) 1f else -1f
                val y = mid + sin(u * (2f * PI).toFloat() * (1.9f + line * 0.38f) + phase * shift + line * 0.7f) * amp * envelope
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += 3.dp.toPx()
            }
            val alpha = 0.20f + 0.12f * (line + 1)
            drawPath(
                path = path,
                color = baseColor.copy(alpha = alpha.coerceAtMost(0.6f)),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        drawLine(
            color = c.cardBorder,
            start = Offset(0f, mid),
            end = Offset(w, mid),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

@Composable
fun TextFieldSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable () -> Unit,
) {
    val c = LocalGlassColors.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(c.fieldBg)
            .border(1.dp, c.fieldBorder, shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    GlassCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(24.dp)) {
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
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun SelectableChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = LocalGlassColors.current
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, enabled)
    val background by animateColorAsState(
        targetValue = if (selected) c.accent.copy(alpha = 0.20f) else c.surface,
        animationSpec = tween(220),
        label = "chipBackground",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.accent.copy(alpha = 0.85f) else c.cardBorder,
        animationSpec = tween(220),
        label = "chipBorder",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) c.accent else c.textSecondary,
        animationSpec = tween(220),
        label = "chipText",
    )
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Small rounded preview of a chosen background image, with a gradient placeholder. */
@Composable
fun BackgroundImagePreview(
    path: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    label: String? = null,
) {
    val c = LocalGlassColors.current
    val bitmap = remember(path) {
        path?.takeIf { it.isNotBlank() }?.let { file ->
            runCatching { BitmapFactory.decodeFile(file) }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom)))
            .border(1.dp, c.cardBorderStrong, shape),
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.18f)),
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                c.glowA.copy(alpha = 0.40f),
                                c.glowC.copy(alpha = 0.22f),
                                c.bgBottom,
                            ),
                        ),
                    ),
            )
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.76f, size.height * 0.3f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.accent.copy(alpha = 0.5f), Color.Transparent),
                        center = center,
                        radius = size.width * 0.45f,
                    ),
                    radius = size.width * 0.45f,
                    center = center,
                )
            }
        }
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions =
        androidx.compose.foundation.text.KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val c = LocalGlassColors.current
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines.coerceAtLeast(1),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.textPrimary),
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = c.textTertiary) }
        } else {
            null
        },
        label = if (label != null) {
            { Text(label, style = MaterialTheme.typography.bodySmall) }
        } else {
            null
        },
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
            focusedContainerColor = c.fieldBg,
            unfocusedContainerColor = c.fieldBg,
            cursorColor = c.accent,
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.fieldBorder,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.textSecondary,
            focusedPlaceholderColor = c.textTertiary,
            unfocusedPlaceholderColor = c.textTertiary,
        ),
    )
}

@Suppress("unused")
@Composable
private fun dpToPx(value: Dp): Float = with(LocalDensity.current) { value.toPx() }