package com.glassalarm.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.data.AppSettings
import com.glassalarm.app.data.FontChoice
import com.glassalarm.app.data.PaletteId
import com.glassalarm.app.data.StyleMode
import com.glassalarm.app.ui.theme.LocalGlassColors
import com.glassalarm.app.ui.theme.palettePreview
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onStyleSelected: (StyleMode) -> Unit,
    onPaletteSelected: (PaletteId) -> Unit,
    onFontChoice: (FontChoice) -> Unit,
    onFontScale: (Float) -> Unit,
    onGlassDepth: (Float) -> Unit,
    onImportFont: (Uri) -> Boolean,
    onResetFont: () -> Unit,
    onImportAppBackground: (Uri) -> Boolean,
    onClearAppBackground: () -> Unit,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    var localScale by remember(settings.fontScale) { mutableFloatStateOf(settings.fontScale) }
    var localDepth by remember(settings.glassDepth) { mutableFloatStateOf(settings.glassDepth) }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val ok = runCatching { onImportAppBackground(uri) }.getOrDefault(false)
            Toast.makeText(
                context,
                if (ok) R.string.settings_background_imported else R.string.image_pick_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = runCatching { onImportFont(uri) }.getOrDefault(false)
            Toast.makeText(
                context,
                if (ok) R.string.settings_font_import_ok else R.string.settings_font_import_fail,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        SubScreenHeader(
            title = stringResource(R.string.settings_appearance_title),
            onBack = onBack,
        )
        Spacer(Modifier.height(10.dp))

        SectionLabel(text = stringResource(R.string.settings_style))
        SegmentedControl(
            options = listOf(
                StyleMode.DEFAULT to stringResource(R.string.style_default),
                StyleMode.LIQUID_GLASS to stringResource(R.string.style_glass),
                StyleMode.FROSTED_GLASS to stringResource(R.string.style_frosted),
            ),
            selected = settings.style,
            onSelect = onStyleSelected,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(
                when (settings.style) {
                    StyleMode.DEFAULT -> R.string.style_default_desc
                    StyleMode.LIQUID_GLASS -> R.string.style_glass_desc
                    StyleMode.FROSTED_GLASS -> R.string.style_frosted_desc
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
        AnimatedVisibility(
            visible = settings.style != StyleMode.DEFAULT,
            enter = fadeIn(tween(220)) + expandVertically(tween(240)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
        ) {
            Column {
                SectionLabel(text = stringResource(R.string.settings_glass_depth))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.settings_glass_depth),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_glass_depth_desc,
                                (localDepth * 100).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.accent,
                        )
                    }
                    Slider(
                        value = localDepth,
                        onValueChange = { localDepth = it },
                        onValueChangeFinished = { onGlassDepth(localDepth) },
                        valueRange = 0f..1f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = c.accent,
                            activeTrackColor = c.accent,
                            inactiveTrackColor = c.cardBorderStrong,
                        ),
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.height(8.dp))

        SectionLabel(text = stringResource(R.string.settings_background))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(14.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            BackgroundImagePreview(
                path = settings.backgroundImagePath,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(138.dp),
                shape = RoundedCornerShape(20.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.settings_background_desc),
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_background_hint),
                style = MaterialTheme.typography.bodySmall,
                color = c.textTertiary,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecondaryButton(
                    text = stringResource(
                        if (settings.backgroundImagePath == null) R.string.settings_background_choose else R.string.change_image,
                    ),
                    onClick = { runCatching { backgroundPicker.launch("image/*") } },
                    modifier = Modifier.weight(1.3f),
                    compact = true,
                )
                if (settings.backgroundImagePath != null) {
                    SecondaryButton(
                        text = stringResource(R.string.settings_background_remove),
                        onClick = onClearAppBackground,
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))

        SectionLabel(text = stringResource(R.string.settings_accent))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(10.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaletteId.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { palette ->
                            PaletteCell(
                                palette = palette,
                                selected = settings.palette == palette,
                                style = settings.style,
                                onClick = { onPaletteSelected(palette) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))

        SectionLabel(text = stringResource(R.string.settings_font))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(16.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.accent.copy(alpha = 0.15f))
                        .border(1.dp, c.accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.accent,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_font),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.settings_font_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectableChip(
                    text = stringResource(R.string.settings_font_system),
                    selected = settings.fontChoice == FontChoice.SYSTEM,
                    onClick = { onFontChoice(FontChoice.SYSTEM) },
                )
                SelectableChip(
                    text = stringResource(R.string.settings_font_serif),
                    selected = settings.fontChoice == FontChoice.SERIF,
                    onClick = { onFontChoice(FontChoice.SERIF) },
                )
                SelectableChip(
                    text = stringResource(R.string.settings_font_mono),
                    selected = settings.fontChoice == FontChoice.MONO,
                    onClick = { onFontChoice(FontChoice.MONO) },
                )
                if (!settings.customFontPath.isNullOrBlank()) {
                    SelectableChip(
                        text = stringResource(R.string.settings_font_custom),
                        selected = settings.fontChoice == FontChoice.CUSTOM,
                        onClick = { onFontChoice(FontChoice.CUSTOM) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                text = stringResource(R.string.settings_font_import),
                onClick = {
                    runCatching {
                        fontPicker.launch(
                            arrayOf(
                                "font/ttf",
                                "font/otf",
                                "application/x-font-ttf",
                                "application/x-font-otf",
                                "application/octet-stream",
                            ),
                        )
                    }.onFailure {
                        Toast.makeText(context, R.string.settings_font_import_fail, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                compact = true,
            )
            if (!settings.customFontPath.isNullOrBlank() && settings.fontChoice == FontChoice.CUSTOM) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.settings_font_imported),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.success,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onResetFont) {
                        Text(
                            text = stringResource(R.string.settings_font_reset),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accent,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))

        SectionLabel(text = stringResource(R.string.settings_text_size))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(16.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.settings_text_size),
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.settings_text_size_desc, (localScale * 100).roundToInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.accent,
                )
            }
            Slider(
                value = localScale,
                onValueChange = { localScale = it },
                onValueChangeFinished = { onFontScale(localScale) },
                valueRange = 0.85f..1.20f,
                steps = 6,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = c.accent,
                    activeTrackColor = c.accent,
                    inactiveTrackColor = c.cardBorderStrong,
                ),
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PaletteCell(
    palette: PaletteId,
    selected: Boolean,
    style: StyleMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val (first, second) = palettePreview(palette, style)
    val shape = RoundedCornerShape(17.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.accent.copy(alpha = 0.14f) else c.surface)
            .border(1.dp, if (selected) c.accent else c.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(first, second)))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = paletteLabel(palette),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) c.textPrimary else c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}