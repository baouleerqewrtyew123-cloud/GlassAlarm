package com.glassalarm.app.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.glassalarm.app.R
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.CustomSound
import com.glassalarm.app.guard.AlarmGuardService
import com.glassalarm.app.data.MissionType
import com.glassalarm.app.ui.theme.LocalGlassColors

@Composable
fun AlarmsScreen(
    alarms: List<Alarm>,
    onToggle: (Alarm, Boolean) -> Unit,
    onEdit: (Alarm) -> Unit,
    onDelete: (Long) -> Unit,
    onQuickSave: (minutes: Int, soundId: String, volume: Float) -> Unit,
    customSounds: List<CustomSound>,
    onImportSound: (Uri) -> CustomSound?,
    onNewAlarm: () -> Unit,
    onStartHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var fabOpen by remember { mutableStateOf(false) }
    var showQuick by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Alarm?>(null) }
    var permissionTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permissionTick += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsGranted = remember(permissionTick) {
        val runtimeOk = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val exactGranted = remember(permissionTick) {
        Build.VERSION.SDK_INT < 31 ||
            (context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true)
    }
    val fullScreenGranted = remember(permissionTick) {
        Build.VERSION.SDK_INT < 34 ||
            (context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true)
    }
    val overlayGranted = remember(permissionTick) { Settings.canDrawOverlays(context) }
    val guardGranted = remember(permissionTick) { AlarmGuardService.isEnabled(context) }
    val needsPermissionSetup = !(notificationsGranted && exactGranted && fullScreenGranted && overlayGranted && guardGranted)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MainHeader(
                    title = stringResource(R.string.alarms_title),
                    subtitle = stringResource(R.string.alarms_subtitle, shortDateString(System.currentTimeMillis())),
                    trailing = {
                        GlassIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                            onClick = onOpenSettings,
                            size = 46.dp,
                        )
                    },
                )
            }

            if (needsPermissionSetup) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(14.dp),
                        shape = RoundedCornerShape(24.dp),
                        onClick = onOpenPermissions,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBubble(
                                icon = Icons.Rounded.Lock,
                                tint = c.accent,
                                background = c.accent.copy(alpha = 0.15f),
                                size = 42.dp,
                                iconSize = 21.dp,
                                shape = RoundedCornerShape(13.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.perm_banner_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.textPrimary,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.perm_banner_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(c.accent.copy(alpha = 0.16f))
                                    .border(1.dp, c.accent.copy(alpha = 0.5f), RoundedCornerShape(50))
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.perm_open),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.accent,
                                )
                            }
                        }
                    }
                }
            }

            if (alarms.isNotEmpty() && alarms.none { it.enabled }) {
                item {
                    Text(
                        text = stringResource(R.string.alarms_none_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            if (alarms.isEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    EmptyStateCard(
                        icon = Icons.Rounded.Alarm,
                        title = stringResource(R.string.no_alarms_title),
                        description = stringResource(R.string.no_alarms_desc),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onToggle = { onToggle(alarm, it) },
                        onEdit = { onEdit(alarm) },
                        onDeleteRequest = { pendingDelete = alarm },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        // Speed dial + FAB
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.End,
        ) {
            AnimatedVisibility(
                visible = fabOpen,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SpeedDialAction(
                        icon = Icons.Rounded.CalendarMonth,
                        label = stringResource(R.string.habit_alarm),
                        tint = Color(0xFFA78BFA),
                        onClick = {
                            fabOpen = false
                            onStartHabit()
                        },
                    )
                    SpeedDialAction(
                        icon = Icons.Rounded.Bolt,
                        label = stringResource(R.string.quick_alarm),
                        tint = Color(0xFF60A5FA),
                        onClick = {
                            fabOpen = false
                            showQuick = true
                        },
                    )
                    SpeedDialAction(
                        icon = Icons.Rounded.Alarm,
                        label = stringResource(R.string.new_alarm),
                        tint = c.accent,
                        onClick = {
                            fabOpen = false
                            onNewAlarm()
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }

            val rotation by animateFloatAsState(
                targetValue = if (fabOpen) 45f else 0f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                label = "fabRotation",
            )
            val openScale by animateFloatAsState(
                targetValue = if (fabOpen) 0.94f else 1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = 520f),
                label = "fabScale",
            )
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPress = rememberPressScale(fabInteraction)
            val shape = CircleShape
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = openScale * fabPress
                        scaleY = openScale * fabPress
                    }
                    .size(64.dp)
                    .clip(shape)
                    .background(
                        if (c.isGlass) {
                            Brush.linearGradient(listOf(c.accent, c.accentSecondary))
                        } else {
                            Brush.linearGradient(listOf(c.accent, c.accent))
                        },
                    )
                    .border(
                        width = if (c.isGlass) 1.5.dp else 1.dp,
                        color = if (c.isGlass) Color.White.copy(alpha = 0.45f) else c.accent.copy(alpha = 0.4f),
                        shape = shape,
                    )
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = LocalIndication.current,
                    ) { fabOpen = !fabOpen },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add),
                    tint = c.onAccent,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer { rotationZ = rotation },
                )
            }
        }
    }

    if (showQuick) {
        QuickAlarmSheet(
            customSounds = customSounds,
            onImportSound = onImportSound,
            onDismiss = { showQuick = false },
            onSave = { minutes, soundId, volume ->
                onQuickSave(minutes, soundId, volume)
                showQuick = false
            },
        )
    }

    pendingDelete?.let { alarm ->
        val solid = if (c.isGlass) Color(0xFF12172A) else Color(0xFF1A1A20)
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = solid,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.delete_alarm_title)) },
            text = { Text(stringResource(R.string.delete_alarm_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(alarm.id)
                        pendingDelete = null
                    },
                ) {
                    Text(stringResource(R.string.delete), color = c.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel), color = c.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun SpeedDialAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val c = LocalGlassColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction)
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(if (c.isGlass) Color(0xFF1A2140).copy(alpha = 0.9f) else Color(0xFF1E1E25))
            .border(1.dp, c.cardBorder, RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(
                icon = icon,
                tint = tint,
                background = tint.copy(alpha = 0.16f),
                size = 32.dp,
                iconSize = 17.dp,
                shape = RoundedCornerShape(11.dp),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = c.textPrimary,
            )
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: Alarm,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    var menuOpen by remember { mutableStateOf(false) }
    val contentAlpha = if (alarm.enabled) 1f else 0.46f

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
        onClick = onEdit,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).alpha(contentAlpha)) {
                Text(
                    text = repeatSummary(alarm).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                    color = c.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GlassSwitch(
                checked = alarm.enabled,
                onCheckedChange = onToggle,
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatTime(alarm.hour, alarm.minute),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (alarm.enabled) c.textPrimary else c.textTertiary,
                modifier = Modifier.weight(1f),
            )
            Box {
                GlassIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.edit),
                    onClick = { menuOpen = true },
                    size = 40.dp,
                    iconSize = 20.dp,
                    tint = c.textSecondary,
                    background = Color.Transparent,
                )
                if (menuOpen) {
                    val solidMenu = if (c.isGlass) Color(0xFF141A30) else Color(0xFF1D1D24)
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, 44),
                        onDismissRequest = { menuOpen = false },
                        properties = PopupProperties(focusable = true),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(180.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(solidMenu)
                                .border(1.dp, c.cardBorderStrong, RoundedCornerShape(20.dp))
                                .padding(6.dp),
                        ) {
                            PopupMenuItem(
                                icon = Icons.Rounded.Edit,
                                text = stringResource(R.string.edit),
                                tint = c.textPrimary,
                                onClick = {
                                    menuOpen = false
                                    onEdit()
                                },
                            )
                            PopupMenuItem(
                                icon = Icons.Rounded.Delete,
                                text = stringResource(R.string.delete),
                                tint = c.danger,
                                onClick = {
                                    menuOpen = false
                                    onDeleteRequest()
                                },
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.alpha(contentAlpha),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = alarmTitle(alarm),
                style = MaterialTheme.typography.titleMedium,
                color = if (alarm.enabled) c.textSecondary else c.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (alarm.missions.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.mission_slots_fmt, alarm.missions.size, 5),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textTertiary,
                )
            }
        }
        if (alarm.missions.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.alpha(contentAlpha),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                alarm.missions.forEach { mission ->
                    val tint = missionColor(mission.type)
                    IconBubble(
                        icon = missionIcon(mission.type),
                        tint = tint,
                        background = tint.copy(alpha = 0.15f),
                        size = 30.dp,
                        iconSize = 15.dp,
                        shape = RoundedCornerShape(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAlarmSheet(
    customSounds: List<CustomSound>,
    onImportSound: (Uri) -> CustomSound?,
    onDismiss: () -> Unit,
    onSave: (minutes: Int, soundId: String, volume: Float) -> Unit,
) {
    val c = LocalGlassColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var minutes by remember { mutableIntStateOf(0) }
    var soundId by remember { mutableStateOf("dawn") }
    var volume by remember { mutableStateOf(0.85f) }
    var showSound by remember { mutableStateOf(false) }
    val minuteShort = stringResource(R.string.minutes_short)
    val totalLabel = when {
        minutes <= 0 -> "0 $minuteShort"
        minutes >= 60 -> {
            val hours = minutes / 60
            val mins = minutes % 60
            if (mins == 0) "$hours ${stringResource(R.string.hours_short)}"
            else "$hours ${stringResource(R.string.hours_short)} $mins $minuteShort"
        }
        else -> "$minutes $minuteShort"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (c.isGlass) Color(0xFF0B0E1C) else Color(0xFF121217),
        contentColor = c.textPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(44.dp))
                Text(
                    text = stringResource(if (showSound) R.string.sound_picker_title else R.string.quick_alarm_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    onClick = { if (showSound) showSound = false else onDismiss() },
                )
            }

            if (showSound) {
                Spacer(Modifier.height(6.dp))
                SoundPickerContent(
                    selectedId = soundId,
                    customSounds = customSounds,
                    onSelect = { soundId = it },
                    onImportSound = onImportSound,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = stringResource(R.string.done),
                    onClick = { showSound = false },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(22.dp))
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "+$totalLabel",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (minutes > 0) c.textPrimary else c.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.quick_ring_at_fmt,
                        clockString(System.currentTimeMillis() + minutes * 60_000L),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))

                val options = listOf(
                    1 to stringResource(R.string.quick_add_1m),
                    5 to stringResource(R.string.quick_add_5m),
                    10 to stringResource(R.string.quick_add_10m),
                    15 to stringResource(R.string.quick_add_15m),
                    30 to stringResource(R.string.quick_add_30m),
                    60 to stringResource(R.string.quick_add_60m),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { (value, label) ->
                                SelectableChip(
                                    text = label,
                                    selected = false,
                                    onClick = { minutes = (minutes + value).coerceAtMost(24 * 60) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.quick_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                        modifier = Modifier.weight(1f),
                    )
                    if (minutes > 0) {
                        TextButton(onClick = { minutes = 0 }) {
                            Text(
                                text = stringResource(R.string.quick_reset),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accent,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Text(
                        text = stringResource(R.string.quick_no_missions),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(22.dp),
                    onClick = { showSound = true },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.sound_section),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textTertiary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = soundName(soundId),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = c.textSecondary,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.volume),
                        tint = c.textSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = volume,
                        onValueChange = { volume = it },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = c.accent,
                            activeTrackColor = c.accent,
                            inactiveTrackColor = c.cardBorderStrong,
                        ),
                    )
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = stringResource(R.string.save),
                    onClick = { if (minutes > 0) onSave(minutes, soundId, volume) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = minutes > 0,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}