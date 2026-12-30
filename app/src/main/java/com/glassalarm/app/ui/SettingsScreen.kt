package com.glassalarm.app.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.data.AppSettings
import com.glassalarm.app.ui.theme.LocalGlassColors

enum class SettingsSubPage {
    APPEARANCE,
    LANGUAGE,
    AI,
    PERMISSIONS,
    ABOUT,
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onOpen: (SettingsSubPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val languageLabel = stringResource(
        if (settings.language == "ru") R.string.language_russian else R.string.language_english,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        MainHeader(
            title = stringResource(R.string.settings_title),
            subtitle = stringResource(R.string.settings_subtitle),
        )
        Spacer(Modifier.height(14.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(6.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            SettingsRow(
                icon = Icons.Rounded.Palette,
                tint = c.accent,
                title = stringResource(R.string.settings_appearance),
                subtitle = stringResource(R.string.settings_appearance_desc),
                onClick = { onOpen(SettingsSubPage.APPEARANCE) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Language,
                tint = Color(0xFF60A5FA),
                title = stringResource(R.string.settings_language),
                subtitle = stringResource(R.string.settings_language_desc),
                trailingText = languageLabel,
                onClick = { onOpen(SettingsSubPage.LANGUAGE) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.AutoAwesome,
                tint = Color(0xFFFBBF24),
                title = stringResource(R.string.settings_ai),
                subtitle = stringResource(R.string.settings_ai_desc),
                onClick = { onOpen(SettingsSubPage.AI) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Lock,
                tint = Color(0xFF34D399),
                title = stringResource(R.string.settings_permissions),
                subtitle = stringResource(R.string.settings_permissions_desc),
                onClick = { onOpen(SettingsSubPage.PERMISSIONS) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Info,
                tint = Color(0xFFA78BFA),
                title = stringResource(R.string.settings_about),
                subtitle = stringResource(R.string.settings_about_desc),
                onClick = { onOpen(SettingsSubPage.ABOUT) },
            )
        }

        Spacer(Modifier.height(14.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(16.dp),
            shape = RoundedCornerShape(24.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_alarm_info),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.free_local),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
            color = c.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
fun SettingsDivider(modifier: Modifier = Modifier) {
    val c = LocalGlassColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(c.divider),
    )
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
) {
    val c = LocalGlassColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(
            icon = icon,
            tint = tint,
            background = tint.copy(alpha = 0.15f),
            size = 42.dp,
            iconSize = 21.dp,
            shape = RoundedCornerShape(14.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailingText != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = c.textTertiary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = c.textTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun LanguageScreen(
    selected: String,
    onLanguageChange: (String) -> Unit,
    onBack: () -> Unit,
) {
    val c = LocalGlassColors.current
    val options = listOf(
        "ru" to stringResource(R.string.language_russian),
        "en" to stringResource(R.string.language_english),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        SubScreenHeader(
            title = stringResource(R.string.settings_language_title),
            onBack = onBack,
        )
        Spacer(Modifier.height(14.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(8.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            options.forEachIndexed { index, (tag, label) ->
                val isSelected = selected == tag
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) c.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onLanguageChange(tag) }
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) c.accent else c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = c.accent,
                        )
                    }
                }
                if (index == 0) {
                    SettingsDivider(modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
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
            title = stringResource(R.string.settings_about_title),
            onBack = onBack,
        )
        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(c.accent, c.accentSecondary)))
                .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                .align(Alignment.CenterHorizontally),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(42.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.version_fmt, versionName),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(18.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_about_free),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_about_license),
                style = MaterialTheme.typography.labelLarge,
                color = c.accentSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "GNU General Public License v3.0",
                style = MaterialTheme.typography.bodySmall,
                color = c.textTertiary,
            )
        }
        Spacer(Modifier.height(12.dp))

        SecondaryButton(
            text = stringResource(R.string.settings_about_source),
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/baouleerqewrtyew123-cloud/GlassAlarm"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.Code,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.free_local),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
            color = c.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(30.dp))
    }
}