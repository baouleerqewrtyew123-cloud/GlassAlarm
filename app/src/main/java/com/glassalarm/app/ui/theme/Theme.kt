package com.glassalarm.app.ui.theme

import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.glassalarm.app.data.AppSettings
import com.glassalarm.app.data.FontChoice
import com.glassalarm.app.data.PaletteId
import com.glassalarm.app.data.StyleMode
import java.io.File

data class GlassColors(
    val isGlass: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorderStrong: Color,
    val cardBorder: Color,
    val cardBorderSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val glowA: Color,
    val glowB: Color,
    val glowC: Color,
    val onAccent: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val fieldBg: Color,
    val fieldBorder: Color,
    val divider: Color,
    val success: Color,
    val danger: Color,
    val navBackground: Color,
    val navSelected: Color,
)

val LocalGlassColors = staticCompositionLocalOf<GlassColors> { error("GlassAlarmTheme missing") }
val LocalStyleMode = staticCompositionLocalOf<StyleMode> { StyleMode.DEFAULT }
val LocalAccentPalette = staticCompositionLocalOf<PaletteId> { PaletteId.CRIMSON }
val LocalAppBackgroundPath = staticCompositionLocalOf<String?> { null }

private data class PaletteDef(
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val onAccent: Color,
)

private fun paletteDef(id: PaletteId): PaletteDef = when (id) {
    PaletteId.GLASS_DARK -> PaletteDef(Color(0xFFA5B4FF), Color(0xFF7DD3FC), Color(0xFF5B6CFF), Color(0xFF0A0A1A))
    PaletteId.CRIMSON -> PaletteDef(Color(0xFFFF3B5C), Color(0xFFFF8A9A), Color(0xFFE11D48), Color(0xFFFFFFFF))
    PaletteId.BLUE -> PaletteDef(Color(0xFF3B9EFF), Color(0xFF7DD3FC), Color(0xFF2563EB), Color(0xFF06101F))
    PaletteId.VIOLET -> PaletteDef(Color(0xFFA78BFA), Color(0xFFE0C3FC), Color(0xFF7C3AED), Color(0xFF120A24))
    PaletteId.EMERALD -> PaletteDef(Color(0xFF34D399), Color(0xFFA7F3D0), Color(0xFF059669), Color(0xFF04150E))
    PaletteId.ORANGE -> PaletteDef(Color(0xFFFB923C), Color(0xFFFDBA74), Color(0xFFEA580C), Color(0xFF1D0B02))
    PaletteId.SOLAR -> PaletteDef(Color(0xFFFACC15), Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF1A1400))
    PaletteId.TEAL -> PaletteDef(Color(0xFF2DD4BF), Color(0xFF99F6E4), Color(0xFF0D9488), Color(0xFF031A17))
    PaletteId.ROSE -> PaletteDef(Color(0xFFF472B6), Color(0xFFFBCFE8), Color(0xFFDB2777), Color(0xFF250617))
    PaletteId.MINIMAL -> PaletteDef(Color(0xFFE5E7EB), Color(0xFFFFFFFF), Color(0xFF9CA3AF), Color(0xFF0B0B0F))
}

fun palettePreview(id: PaletteId): Pair<Color, Color> {
    val p = paletteDef(id)
    return p.primary to p.secondary
}

fun buildGlassColors(style: StyleMode, palette: PaletteId): GlassColors {
    val p = paletteDef(palette)
    return if (style == StyleMode.LIQUID_GLASS) {
        GlassColors(
            isGlass = true,
            bgTop = Color(0xFF080B18),
            bgBottom = Color(0xFF05060D),
            cardTop = Color(0xFFB9CAFF).copy(alpha = 0.118f),
            cardBottom = Color(0xFF9FB4FF).copy(alpha = 0.045f),
            cardBorderStrong = Color.White.copy(alpha = 0.36f),
            cardBorder = Color.White.copy(alpha = 0.15f),
            cardBorderSoft = Color.White.copy(alpha = 0.04f),
            textPrimary = Color(0xFFF8FAFF),
            textSecondary = Color(0xFFC6D0E8),
            textTertiary = Color(0xFF8D99B8),
            accent = p.primary,
            accentSecondary = p.secondary,
            glowA = p.glow,
            glowB = p.secondary,
            glowC = p.primary,
            onAccent = p.onAccent,
            surface = Color.White.copy(alpha = 0.07f),
            surfaceHigh = Color.White.copy(alpha = 0.12f),
            fieldBg = Color.White.copy(alpha = 0.07f),
            fieldBorder = Color.White.copy(alpha = 0.14f),
            divider = Color.White.copy(alpha = 0.08f),
            success = Color(0xFF34D399),
            danger = Color(0xFFFF5D7A),
            navBackground = Color(0xFF12162A).copy(alpha = 0.72f),
            navSelected = Color.White.copy(alpha = 0.15f),
        )
    } else {
        GlassColors(
            isGlass = false,
            bgTop = Color(0xFF0B0B10),
            bgBottom = Color(0xFF08080C),
            cardTop = Color(0xFF1A1A20),
            cardBottom = Color(0xFF15151A),
            cardBorderStrong = Color.White.copy(alpha = 0.14f),
            cardBorder = Color.White.copy(alpha = 0.06f),
            cardBorderSoft = Color.White.copy(alpha = 0.02f),
            textPrimary = Color(0xFFF5F5F7),
            textSecondary = Color(0xFFA6A6B0),
            textTertiary = Color(0xFF6F6F7A),
            accent = if (palette == PaletteId.GLASS_DARK) p.primary else p.primary,
            accentSecondary = p.secondary,
            glowA = p.glow,
            glowB = p.secondary,
            glowC = p.primary,
            onAccent = p.onAccent,
            surface = Color(0xFF202027),
            surfaceHigh = Color(0xFF2A2A33),
            fieldBg = Color(0xFF1D1D24),
            fieldBorder = Color.White.copy(alpha = 0.10f),
            divider = Color.White.copy(alpha = 0.07f),
            success = Color(0xFF34D399),
            danger = Color(0xFFFF4D6D),
            navBackground = Color(0xFF111116),
            navSelected = Color.White.copy(alpha = 0.10f),
        )
    }
}

private fun scaledTypography(base: Typography, family: FontFamily): Typography = base.copy(
    displayLarge = base.displayLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp),
    displayMedium = base.displayMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 42.sp),
    displaySmall = base.displaySmall.copy(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp),
    headlineLarge = base.headlineLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 35.sp),
    headlineMedium = base.headlineMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp),
    headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 27.sp),
    titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp),
    titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = base.titleSmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = base.bodyLarge.copy(fontFamily = family, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = base.bodySmall.copy(fontFamily = family, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = base.labelMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = base.labelSmall.copy(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp),
)

@Composable
fun rememberAppFont(settings: AppSettings): FontFamily = remember(settings.fontChoice, settings.customFontPath) {
    when (settings.fontChoice) {
        FontChoice.SYSTEM -> FontFamily.SansSerif
        FontChoice.SERIF -> FontFamily.Serif
        FontChoice.MONO -> FontFamily.Monospace
        FontChoice.CUSTOM -> {
            val path = settings.customFontPath
            if (!path.isNullOrBlank()) {
                runCatching { FontFamily(Typeface.createFromFile(File(path))) }
                    .getOrNull() ?: FontFamily.Serif
            } else {
                FontFamily.Serif
            }
        }
    }
}

@Composable
fun GlassAlarmTheme(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    val colors = remember(settings.style, settings.palette) {
        buildGlassColors(settings.style, settings.palette)
    }
    val family = rememberAppFont(settings)
    val typography = remember(family) { scaledTypography(Typography(), family) }
    val density = LocalDensity.current
    val colorScheme = remember(colors) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accent.copy(alpha = 0.18f),
            onPrimaryContainer = colors.textPrimary,
            secondary = colors.accentSecondary,
            onSecondary = colors.onAccent,
            background = colors.bgTop,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceHigh,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.cardBorder,
            outlineVariant = colors.divider,
            error = colors.danger,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(
        LocalGlassColors provides colors,
        LocalStyleMode provides settings.style,
        LocalAccentPalette provides settings.palette,
        LocalAppBackgroundPath provides settings.backgroundImagePath,
        LocalDensity provides Density(density.density, (density.fontScale * settings.fontScale).coerceIn(0.6f, 1.6f)),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}

/** Only used to keep the unused-import detector quiet for isSystemInDarkTheme on older baselines. */
@Suppress("unused")
@Composable
private fun systemThemeIsDark(): Boolean = isSystemInDarkTheme()

@Suppress("unused")
private val defaultTextStyle = TextStyle(fontFamily = FontFamily.Serif)