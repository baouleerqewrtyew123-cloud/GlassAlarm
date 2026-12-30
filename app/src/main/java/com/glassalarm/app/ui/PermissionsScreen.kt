package com.glassalarm.app.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.glassalarm.app.R
import com.glassalarm.app.guard.AlarmGuardService
import com.glassalarm.app.ui.theme.LocalGlassColors
import com.glassalarm.app.util.SystemIntents

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var refreshKey by remember { mutableIntStateOf(0) }

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshKey += 1
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val notificationsGranted = remember(refreshKey) {
        val runtimeOk = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val exactGranted = remember(refreshKey) {
        Build.VERSION.SDK_INT < 31 ||
            (context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true)
    }
    val fullScreenGranted = remember(refreshKey) {
        Build.VERSION.SDK_INT < 34 ||
            (context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true)
    }
    val overlayGranted = remember(refreshKey) {
        Settings.canDrawOverlays(context)
    }
    val guardGranted = remember(refreshKey) {
        AlarmGuardService.isEnabled(context)
    }
    val cameraGranted = remember(refreshKey) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }
    val batteryGranted = remember(refreshKey) {
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    val openLabel = stringResource(R.string.perm_open)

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
            title = stringResource(R.string.settings_permissions_title),
            onBack = onBack,
        )
        Spacer(Modifier.height(12.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(6.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            PermissionRow(
                icon = Icons.Rounded.Notifications,
                tint = Color(0xFFFF6B8A),
                title = stringResource(R.string.perm_notifications),
                description = stringResource(R.string.perm_notifications_desc),
                granted = notificationsGranted,
                actionLabel = openLabel,
                onAction = { SystemIntents.openNotificationSettings(context) },
            )
            SettingsDivider()
            PermissionRow(
                icon = Icons.Rounded.Alarm,
                tint = Color(0xFF60A5FA),
                title = stringResource(R.string.perm_exact),
                description = stringResource(R.string.perm_exact_desc),
                granted = exactGranted,
                actionLabel = openLabel,
                onAction = { SystemIntents.openExactAlarmSettings(context) },
            )
            SettingsDivider()
            PermissionRow(
                icon = Icons.Rounded.Lock,
                tint = Color(0xFFFBBF24),
                title = stringResource(R.string.perm_fullscreen),
                description = stringResource(R.string.perm_fullscreen_desc),
                granted = fullScreenGranted,
                actionLabel = openLabel,
                onAction = { SystemIntents.openFullScreenIntentSettings(context) },
            )
            SettingsDivider()
            PermissionRow(
                icon = Icons.Rounded.Visibility,
                tint = Color(0xFFFF8FA3),
                title = stringResource(R.string.perm_overlay),
                description = stringResource(R.string.perm_overlay_desc),
                granted = overlayGranted,
                actionLabel = openLabel,
                onAction = { SystemIntents.openOverlaySettings(context) },
            )
            SettingsDivider()
            PermissionRow(
                icon = Icons.Rounded.Security,
                tint = Color(0xFFFF4D6D),
                title = stringResource(R.string.perm_guard),
                description = stringResource(R.string.perm_guard_desc),
                granted = guardGranted,
                actionLabel = openLabel,
                onAction = { SystemIntents.openAccessibilitySettings(context) },
            )
            SettingsDivider()
            PermissionRow(
                icon = Icons.Rounded.CameraAlt,
                tint = Color(0xFFA78BFA),
                title = stringResource(R.string.perm_camera),
                description = stringResource(R.string.perm_camera_desc),
                granted = cameraGranted,
                actionLabel = openLabel,
                onAction = { SystemIntents.openAppSettings(context) },
            )
            SettingsDivider()
            PermissionRow(
                icon = Icons.Rounded.BatteryChargingFull,
                tint = Color(0xFF34D399),
                title = stringResource(R.string.perm_battery),
                description = stringResource(R.string.perm_battery_desc),
                granted = batteryGranted,
                actionLabel = openLabel,
                onAction = { SystemIntents.openBatteryOptimizationSettings(context) },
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
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val c = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconBubble(
            icon = icon,
            tint = tint,
            background = tint.copy(alpha = 0.15f),
            size = 40.dp,
            iconSize = 20.dp,
            shape = RoundedCornerShape(13.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (granted) c.success.copy(alpha = 0.15f) else c.danger.copy(alpha = 0.15f),
                        )
                        .border(
                            1.dp,
                            if (granted) c.success.copy(alpha = 0.45f) else c.danger.copy(alpha = 0.45f),
                            RoundedCornerShape(50),
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(if (granted) R.string.perm_granted else R.string.perm_not_granted),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (granted) c.success else c.danger,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.accent.copy(alpha = 0.15f))
                        .border(1.dp, c.accent.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable(onClick = onAction)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.accent,
                    )
                }
            }
        }
    }
}