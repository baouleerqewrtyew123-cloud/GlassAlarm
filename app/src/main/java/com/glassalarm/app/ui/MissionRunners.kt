package com.glassalarm.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.ai.AiClient
import com.glassalarm.app.ai.AiVerdict
import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.data.AiItems
import com.glassalarm.app.data.Mission
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
private fun RunnerHeading(title: String, description: String) {
    val c = LocalGlassColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ------------------------------------------------------------------ AI items

@Composable
fun AiHuntMission(
    mission: Mission,
    aiConfig: AiConfig,
    onPassed: () -> Unit,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val items = mission.aiItems
    val promptNames = remember(items) { items.map { AiItems.promptName(it) } }
    val permission = rememberCameraPermission()

    // The hunt is a queue of per-item checks: check #1 for the first chosen item, check #2 for
    // the second one, and so on. If one photo shows several items, they are all accepted at once.
    var remaining by remember(items) { mutableStateOf(items.indices.toList()) }
    var foundIndices by remember(items) { mutableStateOf(emptySet<Int>()) }
    var completed by remember(items) { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var captureSignal by remember { mutableIntStateOf(0) }
    var pendingPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var verdict by remember { mutableStateOf<AiVerdict?>(null) }
    var targetFound by remember { mutableStateOf<Boolean?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val targetIndex = remaining.firstOrNull()
    val targetPrompt = targetIndex?.let { promptNames.getOrNull(it) }
    val targetLabel = targetIndex?.let { aiItemLabelText(context, items[it]) }.orEmpty()

    LaunchedEffect(pendingPhoto) {
        val photo = pendingPhoto ?: return@LaunchedEffect
        val focus = targetPrompt
        val checkList = remaining.mapNotNull { promptNames.getOrNull(it) }
        if (focus == null || checkList.isEmpty()) {
            pendingPhoto = null
            checking = false
            return@LaunchedEffect
        }
        val base64 = withContext(Dispatchers.Default) { bitmapToJpegBase64(photo) }
        val result = runCatching { AiClient.checkPhoto(aiConfig, checkList, base64, required = focus) }
        checking = false
        result.onSuccess { value ->
            verdict = value
            error = null
            val foundLower = value.found.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            fun matches(prompt: String?): Boolean {
                val p = prompt?.trim()?.lowercase().orEmpty()
                if (p.isEmpty()) return false
                return foundLower.any { f -> f == p || f.contains(p) || p.contains(f) }
            }
            val focusVisible = value.passed || matches(focus)
            targetFound = focusVisible
            if (focusVisible && !completed) {
                // Everything else that is also visible in this photo is accepted together with it.
                val newlyFound = remaining.filter { idx ->
                    idx == targetIndex || matches(promptNames.getOrNull(idx))
                }.toSet()
                foundIndices = foundIndices + newlyFound
                remaining = remaining.filterNot { it in newlyFound }
                if (remaining.isEmpty()) {
                    completed = true
                    onPassed()
                }
            }
        }.onFailure { failure ->
            error = context.getString(
                R.string.hunt_error,
                failure.message ?: failure.javaClass.simpleName,
            )
        }
        pendingPhoto = null
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        RunnerHeading(
            title = stringResource(R.string.hunt_title),
            description = stringResource(R.string.hunt_desc),
        )
        Spacer(Modifier.height(12.dp))

        // selected item chips; colour reflects progress and the latest AI verdict
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEachIndexed { index, item ->
                val isFound = foundIndices.contains(index)
                val isTarget = index == targetIndex && !isFound
                val missedNow = isTarget && verdict != null && targetFound == false
                val state = when {
                    isFound -> c.success
                    missedNow -> c.danger
                    isTarget -> c.accent
                    else -> c.textSecondary
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isTarget) c.accent.copy(alpha = 0.10f) else c.surface)
                        .border(
                            width = if (isTarget) 1.dp else 0.8.dp,
                            color = state.copy(alpha = if (isTarget) 0.85f else 0.35f),
                            shape = RoundedCornerShape(50),
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isFound) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = c.success,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = aiItemLabelText(context, item),
                        style = MaterialTheme.typography.labelMedium,
                        color = state,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (!aiConfig.isConfigured) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    text = stringResource(R.string.hunt_ai_needed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.danger,
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        if (!permission.granted) {
            CameraPermissionCard(
                description = stringResource(R.string.hunt_camera_needed),
                onAllow = permission.request,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black)
                    .border(0.8.dp, c.cardBorderStrong, RoundedCornerShape(26.dp)),
            ) {
                CameraCaptureView(
                    modifier = Modifier.fillMaxSize(),
                    captureSignal = captureSignal,
                    onImage = { photo ->
                        error = null
                        pendingPhoto = photo
                    },
                    onError = { message ->
                        checking = false
                        error = context.getString(R.string.hunt_error, message)
                    },
                )
                // AI lens badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFFD166),
                    )
                }
                if (!completed) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (items.size > 1) {
                            Text(
                                text = stringResource(
                                    R.string.hunt_step_fmt,
                                    (foundIndices.size + 1).coerceAtMost(items.size),
                                    items.size,
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.4.sp,
                                ),
                                color = Color(0xFFFFD166),
                                modifier = Modifier
                                    .padding(bottom = 5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.58f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (targetLabel.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.hunt_first_item, targetLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.58f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                if (checking) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.hunt_checking),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        PrimaryButton(
            text = if (checking) stringResource(R.string.hunt_checking) else stringResource(R.string.hunt_check),
            onClick = {
                if (!checking && !completed && permission.granted && aiConfig.isConfigured) {
                    error = null
                    verdict = null
                    targetFound = null
                    checking = true
                    captureSignal += 1
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !checking && !completed && items.isNotEmpty() &&
                permission.granted && aiConfig.isConfigured,
            icon = if (checking) null else Icons.Rounded.AutoAwesome,
        )

        error?.let { message ->
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = c.danger,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            )
        }

        val v = verdict
        if (v != null && !completed) {
            Spacer(Modifier.height(10.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    text = stringResource(R.string.hunt_items_fmt, foundIndices.size, items.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.textPrimary,
                )
                if (targetFound == false && targetLabel.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.hunt_missing_fmt, targetLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.danger,
                    )
                } else if (remaining.isNotEmpty() && targetLabel.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.hunt_next_fmt, targetLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.accent,
                    )
                }
                if (v.message.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = v.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

// --------------------------------------------------------------- Barcode/QR

@Composable
fun BarcodeMission(
    mission: Mission,
    onPassed: () -> Unit,
) {
    val c = LocalGlassColors.current
    val saved = mission.barcodeValue
    val scansRequired = mission.barcodeScans.coerceIn(1, 3)
    val permission = rememberCameraPermission()
    var matched by remember { mutableStateOf(false) }
    var scansDone by remember { mutableIntStateOf(0) }
    var pauseScan by remember { mutableStateOf(false) }
    var justScanned by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(matched) {
        if (matched) {
            delay(380)
            onPassed()
        }
    }
    LaunchedEffect(pauseScan) {
        if (pauseScan) {
            delay(1150)
            pauseScan = false
            justScanned = false
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        RunnerHeading(
            title = stringResource(R.string.barcode_scan_title),
            description = stringResource(R.string.barcode_scan_desc),
        )
        Spacer(Modifier.height(12.dp))

        if (saved.isNullOrBlank()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                Text(
                    text = stringResource(R.string.mission_barcode_no_code),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.danger,
                )
            }
            return@Column
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(14.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(
                    icon = missionIcon(com.glassalarm.app.data.MissionType.BARCODE),
                    tint = Color(0xFFFBBF24),
                    background = Color(0xFFFBBF24).copy(alpha = 0.16f),
                    size = 40.dp,
                    iconSize = 20.dp,
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${mission.barcodeFormat ?: "CODE"} · ${stringResource(R.string.mission_barcode_value)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textTertiary,
                    )
                    Text(
                        text = saved,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (scansRequired > 1) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${scansDone.coerceAtMost(scansRequired)}/$scansRequired",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (scansDone >= scansRequired) c.success else c.accent,
                    )
                }
            }
            if (scansRequired > 1) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.barcode_progress_fmt, scansDone.coerceAtMost(scansRequired), scansRequired),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (!permission.granted) {
            CameraPermissionCard(
                description = stringResource(R.string.camera_permission_desc),
                onAllow = permission.request,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black)
                    .border(1.dp, c.cardBorderStrong, RoundedCornerShape(26.dp)),
            ) {
                BarcodeScannerView(
                    modifier = Modifier.fillMaxSize(),
                    paused = matched || pauseScan,
                    onScanned = { raw, _ ->
                        if (raw == saved) {
                            cameraError = null
                            wrong = false
                            val next = scansDone + 1
                            if (next >= scansRequired) {
                                scansDone = next
                                matched = true
                            } else {
                                scansDone = next
                                justScanned = true
                                pauseScan = true
                            }
                        } else {
                            wrong = true
                        }
                    },
                    onError = { message ->
                        if (cameraError == null) cameraError = message
                    },
                )
                if (matched) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.success.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = c.success)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.barcode_done),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (justScanned) stringResource(R.string.barcode_again) else stringResource(R.string.barcode_scanning),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            if (wrong && !matched) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.barcode_wrong),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.danger,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            cameraError?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

// -------------------------------------------------------------------- Shake

@Composable
fun ShakeMission(mission: Mission, onPassed: () -> Unit) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val required = mission.shakeCount.coerceIn(5, 100)
    val threshold = mission.shakeStrength.coerceIn(8f, 22f)
    var count by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    var sensorAvailable by remember { mutableStateOf(true) }
    val currentOnPassed = rememberUpdatedState(onPassed)

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var listener: SensorEventListener? = null
        if (sensorManager == null || accelerometer == null) {
            sensorAvailable = false
        } else {
            var lastShakeAt = 0L
            val l = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (done) return
                    val v = event.values
                    val magnitude = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                    val delta = abs(magnitude - SensorManager.GRAVITY_EARTH)
                    val now = SystemClock.elapsedRealtime()
                    if (delta > threshold && now - lastShakeAt > 110L) {
                        lastShakeAt = now
                        count = (count + 1).coerceAtMost(required)
                        if (count >= required) {
                            done = true
                            runCatching { sensorManager.unregisterListener(this) }
                            currentOnPassed.value()
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            listener = l
            runCatching { sensorManager.registerListener(l, accelerometer, SensorManager.SENSOR_DELAY_GAME) }
        }
        onDispose {
            listener?.let { runCatching { sensorManager?.unregisterListener(it) } }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RunnerHeading(
            title = stringResource(R.string.shake_title),
            description = stringResource(R.string.shake_desc),
        )
        Spacer(Modifier.height(10.dp))

        if (!sensorAvailable) {
            Text(
                text = stringResource(R.string.shake_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = c.danger,
                textAlign = TextAlign.Center,
            )
        }

        val fraction = (count.toFloat() / required).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(208.dp)) {
                val strokeWidth = 14.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                drawArc(
                    color = c.cardBorder,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                if (fraction > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(c.accent, c.accentSecondary, c.accent),
                            center = center,
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                )
                Text(
                    text = "/ $required",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.textTertiary,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.shake_progress, count, required),
            style = MaterialTheme.typography.titleMedium,
            color = c.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.shake_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
    }
}

// -------------------------------------------------------------- Color tiles

private data class ColorTile(
    val color: Color,
    val isTarget: Boolean,
    val id: Int,
)

private fun generateColorBoard(round: Int, gridSize: Int, targetTiles: Int): List<ColorTile> {
    val columns = gridSize.coerceIn(3, 6)
    val total = columns * columns
    val targets = targetTiles.coerceIn(2, total - 2)
    val rnd = Random(round * 7919L + columns * 997L + targets * 131L + 104729L)
    val targetHue = rnd.nextFloat() * 360f
    val targetSat = 0.58f + rnd.nextFloat() * 0.28f
    val targetVal = 0.80f + rnd.nextFloat() * 0.16f

    fun hsv(h: Float, s: Float, v: Float): Color =
        Color(AndroidColor.HSVToColor(floatArrayOf(h, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))))

    val target = hsv(targetHue, targetSat, targetVal)
    val tiles = mutableListOf<ColorTile>()
    var id = 0
    repeat(targets) {
        tiles += ColorTile(target, true, id++)
    }
    repeat(total - targets) {
        val offset = 55f + rnd.nextFloat() * 240f
        val h = (targetHue + offset) % 360f
        val s = targetSat + (-0.25f + rnd.nextFloat() * 0.5f)
        val v = targetVal + (-0.15f + rnd.nextFloat() * 0.30f)
        tiles += ColorTile(hsv(h, s, v), false, id++)
    }
    return tiles.shuffled(Random(round * 131L + targets * 17L + 7L))
}

@Composable
fun ColorTilesMission(mission: Mission, onPassed: () -> Unit) {
    val c = LocalGlassColors.current
    val columns = mission.gridSize.coerceIn(3, 6)
    val targetTiles = mission.targetTiles.coerceIn(2, columns * columns - 2)
    var round by remember { mutableIntStateOf(0) }
    val board = remember(round, columns, targetTiles) { generateColorBoard(round, columns, targetTiles) }
    val targetColor = remember(board) { board.first { it.isTarget }.color }
    val need = remember(board) { board.count { it.isTarget } }
    var found by remember(round, columns, targetTiles) { mutableStateOf(setOf<Int>()) }
    var wrong by remember { mutableStateOf(false) }
    val gap = when {
        columns >= 6 -> 5.dp
        columns == 5 -> 6.dp
        else -> 8.dp
    }
    val tileShape = RoundedCornerShape(if (columns >= 6) 11.dp else if (columns == 5) 13.dp else 16.dp)

    LaunchedEffect(found.size, round) {
        if (found.size >= need && need > 0) {
            delay(480)
            onPassed()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        RunnerHeading(
            title = stringResource(R.string.color_title),
            description = stringResource(R.string.color_desc),
        )
        Spacer(Modifier.height(12.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(12.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(targetColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.color_target),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textTertiary,
                    )
                    Text(
                        text = stringResource(R.string.color_progress, found.size, need),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (found.size >= need) c.success else c.textPrimary,
                    )
                }
                if (found.size >= need) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = c.success)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (found.size >= need) {
            Text(
                text = stringResource(R.string.color_done),
                style = MaterialTheme.typography.titleSmall,
                color = c.success,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }

        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            board.chunked(columns).forEach { rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    rowTiles.forEach { tile ->
                        val isFound = tile.id in found
                        val shape = tileShape
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(shape)
                                .background(tile.color)
                                .border(
                                    width = if (isFound) 2.5.dp else 1.dp,
                                    color = if (isFound) Color.White else Color.White.copy(alpha = 0.12f),
                                    shape = shape,
                                )
                                .clickable {
                                    if (isFound) return@clickable
                                    if (tile.isTarget) {
                                        wrong = false
                                        found = found + tile.id
                                    } else {
                                        wrong = true
                                        found = emptySet()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isFound) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (wrong) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.color_wrong),
                style = MaterialTheme.typography.bodyMedium,
                color = c.danger,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

// ------------------------------------------------------------------ Typing

@Composable
fun TypeTextMission(mission: Mission, onPassed: () -> Unit) {
    val c = LocalGlassColors.current
    val phraseCount = mission.phraseCount.coerceIn(1, 3)
    val pool = listOf(
        stringResource(R.string.type_phrase_1),
        stringResource(R.string.type_phrase_2),
        stringResource(R.string.type_phrase_3),
        stringResource(R.string.type_phrase_4),
    )
    val phrases = remember(pool, phraseCount, mission.textLong) {
        val ordered = if (mission.textLong) pool.sortedByDescending { it.length } else pool
        ordered.shuffled().take(phraseCount)
    }
    var index by remember { mutableIntStateOf(0) }
    val phrase = phrases[index.coerceIn(0, phrases.lastIndex)]
    var input by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        RunnerHeading(
            title = stringResource(R.string.type_title),
            description = stringResource(R.string.type_desc),
        )
        if (phrases.size > 1) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.type_progress_fmt, index + 1, phrases.size),
                style = MaterialTheme.typography.labelLarge,
                color = c.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(18.dp),
            shape = RoundedCornerShape(24.dp),
        ) {
            Text(
                text = "“",
                style = MaterialTheme.typography.headlineLarge,
                color = c.accent,
            )
            Text(
                text = phrase,
                style = MaterialTheme.typography.titleLarge,
                color = c.textPrimary,
            )
        }
        Spacer(Modifier.height(12.dp))

        GlassTextField(
            value = input,
            onValueChange = {
                input = it
                wrong = false
            },
            placeholder = stringResource(R.string.type_hint),
            modifier = Modifier.fillMaxWidth(),
            singleLine = false,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
            ),
        )
        if (wrong) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.type_wrong),
                style = MaterialTheme.typography.bodyMedium,
                color = c.danger,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.type_check),
            onClick = {
                val typed = input.trim().replace(Regex("\\s+"), " ")
                val expected = phrase.trim().replace(Regex("\\s+"), " ")
                if (typed.equals(expected, ignoreCase = true)) {
                    input = ""
                    wrong = false
                    if (index >= phrases.lastIndex) {
                        onPassed()
                    } else {
                        index += 1
                    }
                } else {
                    wrong = true
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = input.isNotBlank(),
        )
        Spacer(Modifier.height(6.dp))
    }
}

// -------------------------------------------------------------------- Math

data class MathProblem(val text: String, val answer: Int)

fun generateMathProblems(
    seed: Long = System.nanoTime(),
    count: Int = 3,
    difficulty: Int = 1,
): List<MathProblem> {
    val rnd = Random(seed)
    val diff = difficulty.coerceIn(0, 2)
    val total = count.coerceIn(1, 5)
    return buildList {
        repeat(total) { index ->
            when (diff) {
                0 -> when (index % 3) {
                    0 -> {
                        val a = rnd.nextInt(2, 13)
                        val b = rnd.nextInt(2, 13)
                        add(MathProblem("$a + $b", a + b))
                    }
                    1 -> {
                        val a = rnd.nextInt(8, 30)
                        val b = rnd.nextInt(2, minOf(a - 1, 12))
                        add(MathProblem("$a − $b", a - b))
                    }
                    else -> {
                        val a = rnd.nextInt(2, 10)
                        val b = rnd.nextInt(2, 10)
                        add(MathProblem("$a × $b", a * b))
                    }
                }
                1 -> when (index % 3) {
                    0 -> {
                        val a = rnd.nextInt(12, 30)
                        val b = rnd.nextInt(3, 10)
                        add(MathProblem("$a × $b", a * b))
                    }
                    1 -> {
                        val a = rnd.nextInt(6, 16)
                        val b = rnd.nextInt(3, 9)
                        val c = rnd.nextInt(5, 40)
                        add(MathProblem("$a × $b + $c", a * b + c))
                    }
                    else -> {
                        val a = rnd.nextInt(5, 20)
                        val b = rnd.nextInt(3, 13)
                        val c = rnd.nextInt(3, 8)
                        add(MathProblem("($a + $b) × $c", (a + b) * c))
                    }
                }
                else -> when (index % 3) {
                    0 -> {
                        val a = rnd.nextInt(14, 40)
                        val b = rnd.nextInt(6, 13)
                        val c = rnd.nextInt(8, 60)
                        add(MathProblem("$a × $b + $c", a * b + c))
                    }
                    1 -> {
                        val a = rnd.nextInt(12, 34)
                        val b = rnd.nextInt(4, 14)
                        val c = rnd.nextInt(3, 9)
                        add(MathProblem("($a + $b) × $c", (a + b) * c))
                    }
                    else -> {
                        val b = rnd.nextInt(4, 12)
                        val c = rnd.nextInt(5, 40)
                        val a = rnd.nextInt(b * 5 + c + 5, b * 12 + c + 30)
                        add(MathProblem("$a × $b − $c", a * b - c))
                    }
                }
            }
        }
    }
}

@Composable
fun MathMission(mission: Mission, onPassed: () -> Unit) {
    val c = LocalGlassColors.current
    val count = mission.mathCount.coerceIn(1, 5)
    val difficulty = mission.mathDifficulty.coerceIn(0, 2)
    val problems = remember(count, difficulty) {
        generateMathProblems(count = count, difficulty = difficulty)
    }
    var index by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val problem = problems[index.coerceIn(0, problems.lastIndex)]

    Column(modifier = Modifier.fillMaxWidth()) {
        RunnerHeading(
            title = stringResource(R.string.math_title),
            description = stringResource(R.string.math_desc),
        )
        Spacer(Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.math_progress, index + 1, problems.size),
            style = MaterialTheme.typography.labelLarge,
            color = c.textTertiary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(vertical = 22.dp, horizontal = 18.dp),
            shape = RoundedCornerShape(24.dp),
        ) {
            Text(
                text = problem.text,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))

        GlassTextField(
            value = input,
            onValueChange = { value ->
                input = value.filter { it.isDigit() }.take(6)
                wrong = false
            },
            placeholder = stringResource(R.string.math_answer_hint),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        if (wrong) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.math_wrong),
                style = MaterialTheme.typography.bodyMedium,
                color = c.danger,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.math_check),
            onClick = {
                val given = input.trim().toIntOrNull()
                if (given == problem.answer) {
                    input = ""
                    wrong = false
                    if (index >= problems.lastIndex) {
                        onPassed()
                    } else {
                        index += 1
                    }
                } else {
                    wrong = true
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = input.isNotBlank(),
        )
        Spacer(Modifier.height(6.dp))
    }
}
/** Dispatches the configured mission to its interactive runner. */
@Composable
fun MissionRunner(
    mission: Mission,
    aiConfig: AiConfig,
    onPassed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxWidth()) {
        when (mission.type) {
            com.glassalarm.app.data.MissionType.AI_ITEM_HUNT -> AiHuntMission(mission, aiConfig, onPassed)
            com.glassalarm.app.data.MissionType.COLOR_TILES -> ColorTilesMission(mission, onPassed)
            com.glassalarm.app.data.MissionType.TYPE_TEXT -> TypeTextMission(mission, onPassed)
            com.glassalarm.app.data.MissionType.MATH -> MathMission(mission, onPassed)
            com.glassalarm.app.data.MissionType.BARCODE -> BarcodeMission(mission, onPassed)
            com.glassalarm.app.data.MissionType.SHAKE -> ShakeMission(mission, onPassed)
        }
    }
}
