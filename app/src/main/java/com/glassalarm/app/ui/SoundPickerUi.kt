package com.glassalarm.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glassalarm.app.R
import com.glassalarm.app.data.CustomSound
import com.glassalarm.app.data.CustomSoundIds
import com.glassalarm.app.ui.theme.LocalGlassColors
import com.glassalarm.app.util.SoundPreviewPlayer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundPickerSheet(
    selectedId: String,
    customSounds: List<CustomSound>,
    onSelect: (String) -> Unit,
    onImportSound: (Uri) -> CustomSound?,
    onDismiss: () -> Unit,
) {
    val c = LocalGlassColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                    text = stringResource(R.string.sound_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    onClick = onDismiss,
                )
            }
            Spacer(Modifier.height(4.dp))
            SoundPickerContent(
                selectedId = selectedId,
                customSounds = customSounds,
                onSelect = onSelect,
                onImportSound = onImportSound,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun SoundPickerContent(
    selectedId: String,
    customSounds: List<CustomSound>,
    onSelect: (String) -> Unit,
    onImportSound: (Uri) -> CustomSound?,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val preview = remember { SoundPreviewPlayer(context) }
    var playingId by remember { mutableStateOf<String?>(null) }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val sound = onImportSound(uri)
            if (sound != null) {
                onSelect(CustomSoundIds.key(sound.id))
                Toast.makeText(context, R.string.sound_imported, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, R.string.sound_import_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { preview.stop() }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (customSounds.isNotEmpty()) {
            SectionLabel(text = stringResource(R.string.sound_my_sounds))
            Spacer(Modifier.height(4.dp))
            customSounds.forEach { sound ->
                val id = CustomSoundIds.key(sound.id)
                SoundRow(
                    id = id,
                    name = sound.name,
                    subtitle = stringResource(R.string.sound_custom),
                    coverPath = sound.coverPath,
                    selected = selectedId == id,
                    playing = playingId == id,
                    onPlay = { playingId = preview.toggle(id) },
                    onSelect = { onSelect(id) },
                )
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(6.dp))
        }

        // Add your own MP3 ringtone / sleep music file.
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(12.dp),
            shape = RoundedCornerShape(20.dp),
            onClick = { runCatching { audioPicker.launch("audio/*") } },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(
                    icon = Icons.Rounded.Add,
                    tint = c.accent,
                    background = c.accent.copy(alpha = 0.15f),
                    size = 42.dp,
                    iconSize = 22.dp,
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sound_add_mp3),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.sound_add_mp3_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        SectionLabel(text = stringResource(R.string.sound_soft))
        Spacer(Modifier.height(4.dp))
        soundIds.take(3).forEach { id ->
            SoundRow(
                id = id,
                name = soundName(id),
                subtitle = stringResource(R.string.sound_soft),
                coverPath = null,
                selected = selectedId == id,
                playing = playingId == id,
                onPlay = { playingId = preview.toggle(id) },
                onSelect = { onSelect(id) },
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        SectionLabel(text = stringResource(R.string.sound_classic))
        Spacer(Modifier.height(4.dp))
        soundIds.drop(3).forEach { id ->
            SoundRow(
                id = id,
                name = soundName(id),
                subtitle = if (id == "system") stringResource(R.string.sound_system)
                else stringResource(R.string.sound_classic),
                coverPath = null,
                selected = selectedId == id,
                playing = playingId == id,
                onPlay = { playingId = preview.toggle(id) },
                onSelect = { onSelect(id) },
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SoundRow(
    id: String,
    name: String,
    subtitle: String,
    coverPath: String?,
    selected: Boolean,
    playing: Boolean,
    onPlay: () -> Unit,
    onSelect: () -> Unit,
) {
    val c = LocalGlassColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(10.dp),
        shape = RoundedCornerShape(20.dp),
        onClick = onSelect,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(if (playing) R.string.stop else R.string.play),
                onClick = onPlay,
                size = 42.dp,
                iconSize = 22.dp,
                tint = if (playing) c.onAccent else c.accent,
                background = if (playing) c.accent else c.accent.copy(alpha = 0.14f),
            )
            Spacer(Modifier.width(12.dp))
            if (coverPath != null) {
                BackgroundImagePreview(
                    path = coverPath,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                )
            } else if (CustomSoundIds.idFromKey(id) != null) {
                IconBubble(
                    icon = Icons.Rounded.MusicNote,
                    tint = c.accentSecondary,
                    background = c.accentSecondary.copy(alpha = 0.14f),
                    size = 40.dp,
                    iconSize = 20.dp,
                    shape = RoundedCornerShape(12.dp),
                )
            }
            if (coverPath != null || CustomSoundIds.idFromKey(id) != null) {
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = c.accent,
                )
            }
        }
    }
}
