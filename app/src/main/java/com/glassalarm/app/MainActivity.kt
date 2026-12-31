package com.glassalarm.app

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.glassalarm.app.data.Alarm
import com.glassalarm.app.data.CustomSoundIds
import com.glassalarm.app.ui.AboutScreen
import com.glassalarm.app.ui.AiSettingsScreen
import com.glassalarm.app.ui.AlarmEditScreen
import com.glassalarm.app.ui.AlarmsScreen
import com.glassalarm.app.ui.AppViewModel
import com.glassalarm.app.ui.AppearanceScreen
import com.glassalarm.app.ui.GlassBackground
import com.glassalarm.app.ui.HabitFlowScreen
import com.glassalarm.app.ui.LanguageScreen
import com.glassalarm.app.ui.MorningScreen
import com.glassalarm.app.ui.PermissionsScreen
import com.glassalarm.app.ui.ReportScreen
import com.glassalarm.app.ui.SettingsScreen
import com.glassalarm.app.ui.SettingsSubPage
import com.glassalarm.app.ui.SleepMusicScreen
import com.glassalarm.app.ui.WelcomeScreen
import com.glassalarm.app.ui.rememberPressScale
import com.glassalarm.app.ui.theme.GlassAlarmTheme
import com.glassalarm.app.ui.theme.LocalGlassColors
import java.util.Calendar
import kotlin.math.roundToInt

private enum class MainTab {
    ALARMS, MUSIC, MORNING, REPORT, SETTINGS
}

private sealed interface RootScreen {
    data object Tabs : RootScreen
    data class Editor(val draft: Alarm, val isNew: Boolean, val configMissionId: String?) : RootScreen
    data object Habit : RootScreen
    data class Sub(val page: SettingsSubPage) : RootScreen
}

class MainActivity : AppCompatActivity() {

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val vm = appViewModel
            val settings = vm.settings
            GlassAlarmTheme(settings) {
                if (!settings.onboarded) {
                    WelcomeScreen(
                        settings = settings,
                        onLanguageChange = { vm.setLanguage(it) },
                        onStyleSelected = { vm.setStyle(it, fromWelcome = true) },
                        onContinue = { vm.completeOnboarding() },
                    )
                } else {
                    MainApp(vm)
                }
            }
        }
    }
}

@Composable
private fun MainApp(vm: AppViewModel) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val settings = vm.settings
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    var askedNotification by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!askedNotification) {
            askedNotification = true
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    var tabName by rememberSaveable { mutableStateOf(MainTab.ALARMS.name) }
    val tab = MainTab.entries.firstOrNull { it.name == tabName } ?: MainTab.ALARMS
    var subPageName by rememberSaveable { mutableStateOf<String?>(null) }
    val subPage = subPageName?.let { name -> SettingsSubPage.entries.firstOrNull { it.name == name } }
    var showHabit by rememberSaveable { mutableStateOf(false) }

    var editorDraft by remember { mutableStateOf<Alarm?>(null) }
    var editorIsNew by remember { mutableStateOf(true) }
    var editorConfigMissionId by remember { mutableStateOf<String?>(null) }
    // Hoisted so tab scroll positions survive opening the editor or settings sub-pages.
    val tabStateHolder = rememberSaveableStateHolder()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openNewAlarm() {
        val cal = Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        editorDraft = Alarm(
            id = System.currentTimeMillis(),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            label = "",
            enabled = true,
            repeatMask = 0,
            iconKey = "sun",
        )
        editorIsNew = true
        editorConfigMissionId = null
    }

    fun openEditAlarm(alarm: Alarm) {
        if (vm.isSnoozeLocked(alarm.id)) {
            Toast.makeText(context, R.string.snooze_lock_toast, Toast.LENGTH_SHORT).show()
            return
        }
        // Editing a quick alarm turns it into a regular alarm when saved.
        val draft = if (alarm.quick) {
            alarm.copy(
                quick = false,
                oneShotAt = null,
                enabled = true,
                label = "",
                snoozeMinutes = 5,
                snoozeTimes = 3,
            )
        } else {
            alarm
        }
        editorDraft = draft
        editorIsNew = false
        editorConfigMissionId = draft.missions.firstOrNull {
            !it.isConfigured && (it.type == com.glassalarm.app.data.MissionType.AI_ITEM_HUNT ||
                it.type == com.glassalarm.app.data.MissionType.BARCODE)
        }?.id
    }

    val rootScreen: RootScreen = when {
        editorDraft != null -> RootScreen.Editor(editorDraft!!, editorIsNew, editorConfigMissionId)
        showHabit -> RootScreen.Habit
        subPage != null -> RootScreen.Sub(subPage)
        else -> RootScreen.Tabs
    }

    AnimatedContent(
        targetState = rootScreen,
        transitionSpec = {
            if (targetState == RootScreen.Tabs) {
                (slideInHorizontally(tween(340)) { -it / 4 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(200)))
            } else {
                (slideInHorizontally(tween(340)) { it / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(300)) { -it / 5 } + fadeOut(tween(200)))
            }
        },
        label = "rootScreens",
    ) { target ->
        when (target) {
            RootScreen.Tabs -> {
                GlassBackground {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = tab,
                                transitionSpec = {
                                    val forward = targetState.ordinal > initialState.ordinal
                                    (
                                        fadeIn(tween(220)) +
                                            slideInHorizontally(
                                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                                            ) { if (forward) it / 8 else -it / 8 } +
                                            scaleIn(initialScale = 0.97f, animationSpec = tween(260))
                                        ) togetherWith (
                                        fadeOut(tween(140)) +
                                            slideOutHorizontally(tween(180)) { if (forward) -it / 14 else it / 14 } +
                                            scaleOut(targetScale = 0.985f, animationSpec = tween(180))
                                        )
                                },
                                label = "tabs",
                            ) { currentTab ->
                                tabStateHolder.SaveableStateProvider(currentTab.name) {
                                    when (currentTab) {
                                        MainTab.ALARMS -> AlarmsScreen(
                                            alarms = vm.alarms,
                                            onToggle = { alarm, enabled ->
                                                if (!vm.setAlarmEnabled(alarm, enabled)) {
                                                    Toast.makeText(context, R.string.snooze_lock_toast, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            onEdit = { openEditAlarm(it) },
                                            onDelete = { id ->
                                                if (vm.deleteAlarm(id)) {
                                                    Toast.makeText(context, R.string.alarm_deleted, Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, R.string.snooze_lock_toast, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            onQuickSave = { minutes, soundId, volume ->
                                                vm.addQuickAlarm(minutes, soundId, volume)
                                                Toast.makeText(context, R.string.quick_scheduled, Toast.LENGTH_SHORT).show()
                                            },
                                            customSounds = vm.customSounds,
                                            onImportSound = { uri -> vm.importCustomSound(uri) },
                                            onNewAlarm = { openNewAlarm() },
                                            onStartHabit = { showHabit = true },
                                            onOpenSettings = { tabName = MainTab.SETTINGS.name },
                                            onOpenPermissions = { subPageName = SettingsSubPage.PERMISSIONS.name },
                                            snoozedAlarmId = vm.snoozeLockAlarmId,
                                            snoozedUntil = vm.snoozeLockUntil,
                                        )

                                        MainTab.MUSIC -> SleepMusicScreen(
                                            sounds = vm.customSounds,
                                            playingSoundId = vm.sleepMusicSoundId.takeIf { vm.sleepMusicPlaying },
                                            startedAt = vm.sleepMusicStartedAt,
                                            endsAt = vm.sleepMusicEndsAt,
                                            onAddSound = { uri -> vm.importCustomSound(uri) },
                                            onImportCover = { id, uri -> vm.importSoundCover(id, uri) },
                                            onDeleteSound = { sound -> vm.deleteCustomSound(sound.id) },
                                            onPlay = { sound, timerMinutes ->
                                                vm.startSleepMusic(CustomSoundIds.key(sound.id), timerMinutes)
                                            },
                                            onStop = { vm.stopSleepMusic() },
                                        )

                                        MainTab.MORNING -> MorningScreen(
                                            alarms = vm.alarms,
                                            records = vm.records,
                                            onNewAlarm = { openNewAlarm() },
                                            onQuickSave = { minutes, soundId, volume ->
                                                vm.addQuickAlarm(minutes, soundId, volume)
                                                Toast.makeText(context, R.string.quick_scheduled, Toast.LENGTH_SHORT).show()
                                            },
                                            customSounds = vm.customSounds,
                                            onImportSound = { uri -> vm.importCustomSound(uri) },
                                            onOpenAlarms = { tabName = MainTab.ALARMS.name },
                                            onOpenReport = { tabName = MainTab.REPORT.name },
                                        )

                                        MainTab.REPORT -> ReportScreen(
                                            records = vm.records,
                                            onClearHistory = { vm.clearHistory() },
                                        )

                                        MainTab.SETTINGS -> SettingsScreen(
                                            settings = settings,
                                            onOpen = { subPageName = it.name },
                                        )
                                    }
                                }
                            }
                        }

                        GlassBottomBar(
                            selected = tab,
                            onSelect = { next -> tabName = next.name },
                        )
                    }
                }
            }

            is RootScreen.Editor -> {
                BackHandler {
                    editorDraft = null
                    editorConfigMissionId = null
                }
                AlarmEditScreen(
                    draft = target.draft,
                    isNew = target.isNew,
                    aiConfig = settings.ai,
                    onAiConfigSaved = { vm.updateAi(it) },
                    onImportAlarmBackground = { uri: Uri -> vm.importAlarmBackground(uri) },
                    customSounds = vm.customSounds,
                    onImportSound = { uri: Uri -> vm.importCustomSound(uri) },
                    onBack = {
                        editorDraft = null
                        editorConfigMissionId = null
                    },
                    onSave = { saved ->
                        if (vm.saveAlarm(saved)) {
                            Toast.makeText(context, R.string.alarm_saved, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, R.string.snooze_lock_toast, Toast.LENGTH_SHORT).show()
                        }
                        editorDraft = null
                        editorConfigMissionId = null
                    },
                    openConfigMissionId = target.configMissionId,
                )
            }

            RootScreen.Habit -> {
                BackHandler { showHabit = false }
                HabitFlowScreen(
                    aiConfigured = settings.ai.isConfigured,
                    onBack = { showHabit = false },
                    onFinish = { habitDraft ->
                        showHabit = false
                        editorDraft = habitDraft.copy(enabled = true)
                        editorIsNew = true
                        editorConfigMissionId = habitDraft.missions.firstOrNull { !it.isConfigured }?.id
                    },
                )
            }

            is RootScreen.Sub -> {
                BackHandler { subPageName = null }
                GlassBackground {
                    when (target.page) {
                        SettingsSubPage.APPEARANCE -> AppearanceScreen(
                            settings = settings,
                            onBack = { subPageName = null },
                            onStyleSelected = { vm.setStyle(it) },
                            onPaletteSelected = { vm.setPalette(it) },
                            onFontChoice = { choice -> vm.updateSettings(settings.copy(fontChoice = choice)) },
                            onFontScale = { scale -> vm.updateSettings(settings.copy(fontScale = scale)) },
                            onGlassDepth = { depth -> vm.updateSettings(settings.copy(glassDepth = depth)) },
                            onImportFont = { uri: Uri -> vm.importFont(uri) },
                            onResetFont = { vm.resetFont() },
                            onImportAppBackground = { uri: Uri -> vm.importAppBackground(uri) },
                            onClearAppBackground = { vm.clearAppBackground() },
                        )

                        SettingsSubPage.LANGUAGE -> LanguageScreen(
                            selected = settings.language,
                            onLanguageChange = { vm.setLanguage(it) },
                            onBack = { subPageName = null },
                        )

                        SettingsSubPage.AI -> AiSettingsScreen(
                            initial = settings.ai,
                            onBack = { subPageName = null },
                            onSave = { vm.updateAi(it) },
                        )

                        SettingsSubPage.PERMISSIONS -> PermissionsScreen(
                            onBack = { subPageName = null },
                        )

                        SettingsSubPage.ABOUT -> AboutScreen(
                            onBack = { subPageName = null },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
) {
    val c = LocalGlassColors.current
    val haptics = LocalHapticFeedback.current
    val items = listOf(
        Triple(MainTab.ALARMS, Icons.Rounded.Alarm, R.string.nav_alarm),
        Triple(MainTab.MUSIC, Icons.Rounded.MusicNote, R.string.nav_music),
        Triple(MainTab.MORNING, Icons.Rounded.WbSunny, R.string.nav_morning),
        Triple(MainTab.REPORT, Icons.Rounded.Assessment, R.string.nav_report),
        Triple(MainTab.SETTINGS, Icons.Rounded.Settings, R.string.nav_settings),
    )
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "dockIndex",
    )
    val indicatorColor by animateColorAsState(
        targetValue = when {
            c.isFrosted -> c.accent.copy(alpha = 0.13f)
            c.isGlass -> c.accent.copy(alpha = 0.16f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(260),
        label = "dockIndicator",
    )
    val shape = RoundedCornerShape(30.dp)
    val indicatorShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        c.bgBottom.copy(alpha = 0.34f),
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .shadow(10.dp, shape, clip = false)
                .clip(shape)
                .background(c.navBackground)
                .border(0.8.dp, c.cardBorderStrong, shape)
                .padding(4.dp),
        ) {
            val density = LocalDensity.current
            val itemWidth = maxWidth / items.size
            val itemWidthPx = with(density) { itemWidth.toPx() }

            // Sliding glass selection pill behind the dock items.
            Box(
                modifier = Modifier
                    .offset { IntOffset((animatedIndex * itemWidthPx).roundToInt(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 1.5.dp)
                    .clip(indicatorShape)
                    .background(indicatorColor)
                    .then(
                        if (c.isGlass) {
                            Modifier.border(0.8.dp, c.accent.copy(alpha = 0.35f), indicatorShape)
                        } else {
                            Modifier
                        },
                    ),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, (tab, icon, labelRes) ->
                    val isSelected = selected == tab
                    val iconColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (c.isLight) c.accent else c.accentSecondary
                        } else {
                            c.textTertiary
                        },
                        animationSpec = tween(220),
                        label = "dockIconColor$index",
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) c.textPrimary else c.textTertiary,
                        animationSpec = tween(220),
                        label = "dockTextColor$index",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = 480f),
                        label = "dockIconScale$index",
                    )
                    val iconLift by animateFloatAsState(
                        targetValue = if (isSelected) -1.5f else 0f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                        label = "dockIconLift$index",
                    )
                    val labelAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.70f,
                        animationSpec = tween(220),
                        label = "dockLabelAlpha$index",
                    )
                    val interaction = remember { MutableInteractionSource() }
                    val pressScale = rememberPressScale(interaction)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(indicatorShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onSelect(tab)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = stringResource(labelRes),
                            tint = iconColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    translationY = iconLift.dp.toPx()
                                },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.2.sp),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer { alpha = labelAlpha },
                        )
                    }
                }
            }
        }
    }
}
