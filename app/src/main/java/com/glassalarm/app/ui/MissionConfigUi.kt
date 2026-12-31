package com.glassalarm.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glassalarm.app.R
import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.data.AiItems
import com.glassalarm.app.data.Mission
import com.glassalarm.app.data.MissionType
import com.glassalarm.app.ui.theme.LocalGlassColors
import com.glassalarm.app.util.SystemIntents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionPickerSheet(
    onDismiss: () -> Unit,
    onPick: (MissionType) -> Unit,
) {
    val c = LocalGlassColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.sheet,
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
            SheetHeader(title = stringResource(R.string.missions_title), onClose = onDismiss)
            Spacer(Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.missions_popular),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            MissionPickRow(
                type = MissionType.AI_ITEM_HUNT,
                subtitle = stringResource(R.string.mission_ai_sub),
                badge = stringResource(R.string.badge_ai),
                badgeColor = Color(0xFFFFC857),
                onClick = { onPick(MissionType.AI_ITEM_HUNT) },
            )
            Spacer(Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.missions_brain),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            MissionPickRow(type = MissionType.COLOR_TILES, onClick = { onPick(MissionType.COLOR_TILES) })
            Spacer(Modifier.height(10.dp))
            MissionPickRow(type = MissionType.TYPE_TEXT, onClick = { onPick(MissionType.TYPE_TEXT) })
            Spacer(Modifier.height(10.dp))
            MissionPickRow(
                type = MissionType.MATH,
                badge = stringResource(R.string.badge_best),
                badgeColor = Color(0xFFFFC857),
                onClick = { onPick(MissionType.MATH) },
            )
            Spacer(Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.missions_body),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            MissionPickRow(type = MissionType.BARCODE, onClick = { onPick(MissionType.BARCODE) })
            Spacer(Modifier.height(10.dp))
            MissionPickRow(type = MissionType.SHAKE, onClick = { onPick(MissionType.SHAKE) })
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SheetHeader(title: String, onClose: () -> Unit) {
    val c = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(44.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.textPrimary,
            modifier = Modifier.weight(1f),
        )
        GlassIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.close),
            onClick = onClose,
        )
    }
}

@Composable
private fun MissionPickRow(
    type: MissionType,
    subtitle: String? = null,
    badge: String? = null,
    badgeColor: Color = Color(0xFFFFC857),
    onClick: () -> Unit,
) {
    val c = LocalGlassColors.current
    val tint = missionColor(type)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(
                icon = missionIcon(type),
                tint = tint,
                background = tint.copy(alpha = 0.16f),
                size = 50.dp,
                iconSize = 25.dp,
            )
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = missionTitle(type),
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }
            if (badge != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MissionConfigSheet(
    mission: Mission,
    aiConfig: AiConfig,
    onAiConfigSaved: (AiConfig) -> Unit,
    onMissionChange: (Mission) -> Unit,
    onPreview: (Mission) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalGlassColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.sheet,
        contentColor = c.textPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            SheetHeader(
                title = when (mission.type) {
                    MissionType.AI_ITEM_HUNT -> stringResource(R.string.mission_ai_config_title)
                    MissionType.BARCODE -> stringResource(R.string.mission_barcode_config_title)
                    else -> missionTitle(mission.type)
                },
                onClose = onDismiss,
            )
            Spacer(Modifier.height(4.dp))

            when (mission.type) {
                MissionType.AI_ITEM_HUNT -> AiMissionConfig(
                    mission = mission,
                    aiConfig = aiConfig,
                    onAiConfigSaved = onAiConfigSaved,
                    onMissionChange = onMissionChange,
                )

                MissionType.BARCODE -> BarcodeMissionConfig(
                    mission = mission,
                    onMissionChange = onMissionChange,
                )

                else -> SimpleMissionConfig(
                    mission = mission,
                    onMissionChange = onMissionChange,
                )
            }

            Spacer(Modifier.height(16.dp))
            val previewReady = mission.isConfigured &&
                (mission.type != MissionType.AI_ITEM_HUNT || aiConfig.isConfigured)
            SecondaryButton(
                text = stringResource(R.string.mission_preview),
                onClick = { onPreview(mission) },
                modifier = Modifier.fillMaxWidth(),
                enabled = previewReady,
                icon = Icons.Rounded.PlayArrow,
            )
            if (!previewReady) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        when {
                            mission.type == MissionType.BARCODE -> R.string.alarm_need_barcode
                            mission.type == MissionType.AI_ITEM_HUNT && mission.aiItems.isEmpty() -> R.string.alarm_need_ai_items
                            else -> R.string.alarm_need_ai_config
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                text = stringResource(R.string.mission_done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                enabled = when (mission.type) {
                    MissionType.BARCODE -> !mission.barcodeValue.isNullOrBlank()
                    else -> true
                },
            )
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onRemove,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.mission_remove),
                    color = c.danger,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimpleMissionConfig(
    mission: Mission,
    onMissionChange: (Mission) -> Unit,
) {
    val c = LocalGlassColors.current
    val descriptionRes = when (mission.type) {
        MissionType.COLOR_TILES -> R.string.color_desc
        MissionType.TYPE_TEXT -> R.string.type_desc
        MissionType.MATH -> R.string.math_desc
        MissionType.SHAKE -> R.string.shake_desc
        else -> R.string.mission_ai_config_desc
    }
    Text(
        text = stringResource(descriptionRes),
        style = MaterialTheme.typography.bodyMedium,
        color = c.textSecondary,
    )
    Spacer(Modifier.height(16.dp))

    when (mission.type) {
        MissionType.COLOR_TILES -> {
            ChipOptions(
                label = stringResource(R.string.mission_grid_size),
                options = listOf(
                    4 to stringResource(R.string.mission_grid_4x4),
                    5 to stringResource(R.string.mission_grid_5x5),
                    6 to stringResource(R.string.mission_grid_6x6),
                ),
                selected = mission.gridSize,
                onSelect = { onMissionChange(mission.copy(gridSize = it)) },
            )
            ChipOptions(
                label = stringResource(R.string.mission_target_tiles),
                options = listOf(
                    3 to stringResource(R.string.count_3),
                    5 to stringResource(R.string.count_5),
                    7 to stringResource(R.string.count_7),
                ),
                selected = mission.targetTiles,
                onSelect = { onMissionChange(mission.copy(targetTiles = it)) },
            )
        }

        MissionType.TYPE_TEXT -> {
            ChipOptions(
                label = stringResource(R.string.mission_phrases_count),
                options = listOf(
                    1 to stringResource(R.string.count_1),
                    2 to stringResource(R.string.count_2),
                    3 to stringResource(R.string.count_3),
                ),
                selected = mission.phraseCount,
                onSelect = { onMissionChange(mission.copy(phraseCount = it)) },
            )
            SectionLabel(text = stringResource(R.string.mission_text_length))
            SegmentedControl(
                options = listOf(
                    false to stringResource(R.string.mission_phrase_short),
                    true to stringResource(R.string.mission_phrase_long),
                ),
                selected = mission.textLong,
                onSelect = { onMissionChange(mission.copy(textLong = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }

        MissionType.MATH -> {
            ChipOptions(
                label = stringResource(R.string.mission_math_count),
                options = listOf(
                    1 to stringResource(R.string.count_1),
                    3 to stringResource(R.string.count_3),
                    5 to stringResource(R.string.count_5),
                ),
                selected = mission.mathCount,
                onSelect = { onMissionChange(mission.copy(mathCount = it)) },
            )
            ChipOptions(
                label = stringResource(R.string.mission_difficulty),
                options = listOf(
                    0 to stringResource(R.string.mission_math_easy),
                    1 to stringResource(R.string.mission_math_normal),
                    2 to stringResource(R.string.mission_math_hard),
                ),
                selected = mission.mathDifficulty,
                onSelect = { onMissionChange(mission.copy(mathDifficulty = it)) },
            )
        }

        MissionType.SHAKE -> {
            ChipOptions(
                label = stringResource(R.string.mission_shake_count),
                options = listOf(
                    10 to stringResource(R.string.count_10),
                    25 to stringResource(R.string.count_25),
                    40 to stringResource(R.string.count_40),
                    60 to stringResource(R.string.count_60),
                ),
                selected = mission.shakeCount,
                onSelect = { onMissionChange(mission.copy(shakeCount = it)) },
            )
            SectionLabel(text = stringResource(R.string.mission_shake_strength))
            SegmentedControl(
                options = listOf(
                    12.5f to stringResource(R.string.mission_shake_normal),
                    16.5f to stringResource(R.string.mission_shake_strong),
                ),
                selected = if (mission.shakeStrength < 14.5f) 12.5f else 16.5f,
                onSelect = { onMissionChange(mission.copy(shakeStrength = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }

        else -> Unit
    }
}

@Composable
private fun ChipOptions(
    label: String,
    options: List<Pair<Int, String>>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    SectionLabel(text = label)
    SegmentedControl(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMissionConfig(
    mission: Mission,
    aiConfig: AiConfig,
    onAiConfigSaved: (AiConfig) -> Unit,
    onMissionChange: (Mission) -> Unit,
) {
    val c = LocalGlassColors.current
    var customText by remember { mutableStateOf("") }
    var showAiSettings by remember { mutableStateOf(false) }
    val selected = mission.aiItems

    Text(
        text = stringResource(R.string.mission_ai_config_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = c.textSecondary,
    )
    Spacer(Modifier.height(16.dp))
    SectionLabel(text = stringResource(R.string.mission_items_pick))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AiItems.presetIds.forEach { id ->
            val encoded = AiItems.encodePreset(id)
            SelectableChip(
                text = aiItemLabel(encoded),
                selected = selected.contains(encoded),
                onClick = {
                    val next = if (selected.contains(encoded)) selected - encoded else selected + encoded
                    onMissionChange(mission.copy(aiItems = next))
                },
            )
        }
        selected.filterNot { AiItems.isPreset(it) }.forEach { custom ->
            SelectableChip(
                text = "$custom  ×",
                selected = true,
                onClick = { onMissionChange(mission.copy(aiItems = selected - custom)) },
            )
        }
    }
    Spacer(Modifier.height(12.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        GlassTextField(
            value = customText,
            onValueChange = { customText = it.take(60) },
            placeholder = stringResource(R.string.mission_items_custom_hint),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        PrimaryButton(
            text = stringResource(R.string.mission_items_add),
            onClick = {
                val clean = AiItems.cleanupCustom(customText)
                if (clean.isNotEmpty() && !selected.contains(clean)) {
                    onMissionChange(mission.copy(aiItems = selected + clean))
                }
                customText = ""
            },
            modifier = Modifier.width(106.dp),
            compact = true,
            enabled = customText.isNotBlank(),
        )
    }
    Spacer(Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.mission_items_selected, selected.size),
        style = MaterialTheme.typography.labelMedium,
        color = c.textTertiary,
    )
    if (selected.size > 1) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.mission_ai_multi_hint),
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
        )
    }
    Spacer(Modifier.height(14.dp))

    if (aiConfig.isConfigured) {
        GlassCard(padding = PaddingValues(14.dp), shape = RoundedCornerShape(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(
                    icon = missionIcon(MissionType.AI_ITEM_HUNT),
                    tint = c.success,
                    background = c.success.copy(alpha = 0.14f),
                    size = 38.dp,
                    iconSize = 19.dp,
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.mission_ai_ready_fmt,
                            aiProviderLabel(aiConfig.provider),
                            aiConfig.model,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.ai_connection_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        SecondaryButton(
            text = if (showAiSettings) stringResource(R.string.close) else stringResource(R.string.mission_ai_configure),
            onClick = { showAiSettings = !showAiSettings },
            modifier = Modifier.fillMaxWidth(),
            compact = true,
        )
    } else {
        GlassCard(padding = PaddingValues(14.dp), shape = RoundedCornerShape(20.dp)) {
            Text(
                text = stringResource(R.string.mission_ai_not_configured),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                text = if (showAiSettings) stringResource(R.string.close) else stringResource(R.string.mission_ai_configure),
                onClick = { showAiSettings = !showAiSettings },
                modifier = Modifier.fillMaxWidth(),
                compact = true,
            )
        }
    }

    if (showAiSettings) {
        Spacer(Modifier.height(14.dp))
        GlassCard(padding = PaddingValues(16.dp), shape = RoundedCornerShape(22.dp)) {
            AiSettingsPanel(
                initial = aiConfig,
                onSave = { saved ->
                    onAiConfigSaved(saved)
                    showAiSettings = false
                },
            )
        }
    }
}

@Composable
private fun BarcodeMissionConfig(
    mission: Mission,
    onMissionChange: (Mission) -> Unit,
) {
    val c = LocalGlassColors.current
    var scanning by remember(mission.id) { mutableStateOf(mission.barcodeValue.isNullOrBlank()) }
    var error by remember { mutableStateOf<String?>(null) }
    val permission = rememberCameraPermission()

    Text(
        text = stringResource(R.string.mission_barcode_config_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = c.textSecondary,
    )
    Spacer(Modifier.height(10.dp))
    ChipOptions(
        label = stringResource(R.string.mission_barcode_scans),
        options = listOf(
            1 to stringResource(R.string.count_1),
            2 to stringResource(R.string.count_2),
            3 to stringResource(R.string.count_3),
        ),
        selected = mission.barcodeScans,
        onSelect = { onMissionChange(mission.copy(barcodeScans = it)) },
    )
    Spacer(Modifier.height(4.dp))

    if (scanning) {
        if (!permission.granted) {
            CameraPermissionCard(
                description = stringResource(R.string.camera_permission_desc),
                onAllow = permission.request,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black)
                    .border(1.dp, c.cardBorderStrong, RoundedCornerShape(24.dp)),
            ) {
                BarcodeScannerView(
                    modifier = Modifier.fillMaxSize(),
                    paused = false,
                    onScanned = { raw, format ->
                        error = null
                        onMissionChange(mission.copy(barcodeValue = raw, barcodeFormat = format))
                        scanning = false
                    },
                    onError = { message -> error = message },
                )
                ScannerCorners(modifier = Modifier.fillMaxSize().padding(26.dp))
                Text(
                    text = stringResource(R.string.mission_barcode_point),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.danger,
                )
            }
        }
    } else {
        GlassCard(padding = PaddingValues(16.dp), shape = RoundedCornerShape(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(
                    icon = missionIcon(MissionType.BARCODE),
                    tint = c.success,
                    background = c.success.copy(alpha = 0.14f),
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = RoundedCornerShape(13.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mission_barcode_saved),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.textPrimary,
                    )
                    Text(
                        text = mission.barcodeFormat ?: "CODE",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textTertiary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = c.success,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.mission_barcode_value),
                style = MaterialTheme.typography.labelMedium,
                color = c.textTertiary,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = mission.barcodeValue.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                text = stringResource(R.string.mission_barcode_rescan),
                onClick = {
                    error = null
                    scanning = true
                },
                modifier = Modifier.fillMaxWidth(),
                compact = true,
            )
        }
    }
    if (mission.barcodeValue.isNullOrBlank() && !scanning) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.mission_barcode_no_code),
            style = MaterialTheme.typography.bodySmall,
            color = c.danger,
        )
    }
}

@Composable
fun CameraPermissionCard(
    description: String,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    GlassCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(18.dp), shape = RoundedCornerShape(22.dp)) {
        Text(
            text = stringResource(R.string.camera_permission_title),
            style = MaterialTheme.typography.titleMedium,
            color = c.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.camera_permission_button),
            onClick = onAllow,
            modifier = Modifier.fillMaxWidth(),
            compact = true,
        )
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = { SystemIntents.openAppSettings(context) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.open_settings),
                color = c.accent,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ScannerCorners(modifier: Modifier = Modifier) {
    val c = LocalGlassColors.current
    Canvas(modifier = modifier) {
        val len = 30.dp.toPx()
        val stroke = 4.dp.toPx()
        val w = size.width
        val h = size.height
        val color = Color.White.copy(alpha = 0.92f)
        val corners = listOf(
            Pair(Offset(0f, 0f), Pair(Offset(len, 0f), Offset(0f, len))),
            Pair(Offset(w, 0f), Pair(Offset(w - len, 0f), Offset(w, len))),
            Pair(Offset(0f, h), Pair(Offset(len, h), Offset(0f, h - len))),
            Pair(Offset(w, h), Pair(Offset(w - len, h), Offset(w, h - len))),
        )
        corners.forEach { (origin, ends) ->
            drawLine(color, origin, ends.first, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, origin, ends.second, strokeWidth = stroke, cap = StrokeCap.Round)
        }
        drawCircle(
            color = c.accent.copy(alpha = 0.9f),
            radius = 4.dp.toPx(),
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

@Suppress("unused")
@Composable
private fun AddIconPreview() {
    Icon(Icons.Rounded.Add, contentDescription = null)
}