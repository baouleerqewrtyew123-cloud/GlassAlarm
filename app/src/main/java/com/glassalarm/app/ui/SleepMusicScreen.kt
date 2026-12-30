package com.glassalarm.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glassalarm.app.R
import com.glassalarm.app.data.CustomSound
import com.glassalarm.app.data.CustomSoundIds
import com.glassalarm.app.data.SleepMusic
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Sleep music section: the user's own MP3 files, each with an optional cover picture,
 * played in a background service with an off-timer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepMusicScreen(
    sounds: List<CustomSound>,
    playingSoundId: String?,
    startedAt: Long,
    endsAt: Long,
    onAddSound: (Uri) -> CustomSound?,
    onImportCover: (String, Uri) -> Boolean,
    onDeleteSound: (CustomSound) -> Unit,
    onPlay: (CustomSound, Int) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    var timerMinutes by rememberSaveable { mutableIntStateOf(SleepMusic.DEFAULT_TIMER_MINUTES) }
    var pendingCoverId by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<CustomSound?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val sound = onAddSound(uri)
            if (sound != null) {
                Toast.makeText(context, R.string.sound_imported, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, R.string.sound_import_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val id = pendingCoverId
        pendingCoverId = null
        if (uri != null && id != null) {
            val ok = onImportCover(id, uri)
            Toast.makeText(
                context,
                if (ok) R.string.music_cover_imported else R.string.music_cover_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    LaunchedEffect(playingSoundId) {
        while (playingSoundId != null) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    LaunchedEffect(now, endsAt, playingSoundId) {
        if (playingSoundId != null && endsAt > 0L && now >= endsAt) {
            onStop()
        }
    }

    val playing = sounds.firstOrNull { CustomSoundIds.key(it.id) == playingSoundId }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MainHeader(
                title = stringResource(R.string.music_title),
                subtitle = stringResource(R.string.music_subtitle),
            )
        }

        if (playing != null) {
            item {
                NowPlayingCard(
                    sound = playing,
                    startedAt = startedAt,
                    endsAt = endsAt,
                    now = now,
                    onStop = onStop,
                )
            }
        }

        item {
            SectionLabel(text = stringResource(R.string.music_timer_section))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(14.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SleepMusic.timerOptionsMinutes.forEach { option ->
                        SelectableChip(
                            text = sleepMusicTimerLabel(option),
                            selected = timerMinutes == option,
                            onClick = { timerMinutes = option },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (timerMinutes == 0) {
                        stringResource(R.string.music_timer_off_summary)
                    } else {
                        stringResource(R.string.music_timer_summary_fmt, sleepMusicTimerLabel(timerMinutes))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.accentSecondary,
                )
            }
        }

        item {
            SectionLabel(text = stringResource(R.string.music_my_sounds))
            PrimaryButton(
                text = stringResource(R.string.sound_add_mp3),
                onClick = { runCatching { audioPicker.launch("audio/*") } },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Add,
                compact = true,
            )
        }

        if (sounds.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.music_empty_title),
                    description = stringResource(R.string.music_empty_desc),
                )
            }
        } else {
            items(sounds, key = { it.id }) { sound ->
                val key = CustomSoundIds.key(sound.id)
                val isPlaying = key == playingSoundId
                MusicSoundCard(
                    sound = sound,
                    isPlaying = isPlaying,
                    onTogglePlay = {
                        if (isPlaying) onStop() else onPlay(sound, timerMinutes)
                    },
                    onPickCover = {
                        pendingCoverId = sound.id
                        runCatching { coverPicker.launch("image/*") }
                    },
                    onDelete = { pendingDelete = sound },
                )
            }
        }
    }

    pendingDelete?.let { sound ->
        val solid = if (c.isGlass) Color(0xFF12172A) else Color(0xFF1A1A20)
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = solid,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.music_delete_title)) },
            text = { Text(stringResource(R.string.music_delete_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteSound(sound)
                    },
                ) {
                    Text(
                        stringResource(R.string.delete),
                        color = c.danger,
                        fontWeight = FontWeight.Bold,
                    )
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
private fun NowPlayingCard(
    sound: CustomSound,
    startedAt: Long,
    endsAt: Long,
    now: Long,
    onStop: () -> Unit,
) {
    val c = LocalGlassColors.current
    val remaining = (endsAt - now).coerceAtLeast(0L)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        if (sound.coverPath != null) {
            BackgroundImagePreview(
                path = sound.coverPath,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                shape = RoundedCornerShape(22.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                contentAlignment = Alignment.Center,
            ) {
                IconBubble(
                    icon = Icons.Rounded.MusicNote,
                    tint = c.accentSecondary,
                    background = c.accentSecondary.copy(alpha = 0.15f),
                    size = 84.dp,
                    iconSize = 42.dp,
                    shape = RoundedCornerShape(28.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.music_now_playing),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accentSecondary,
                )
                Text(
                    text = sound.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        endsAt > 0L -> stringResource(R.string.music_stops_in_fmt, clockRemaining(remaining))
                        else -> stringResource(R.string.music_timer_off)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
                if (startedAt > 0L) {
                    Text(
                        text = stringResource(R.string.music_started_at_fmt, clockString(startedAt)),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textTertiary,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Waveform(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            active = true,
            color = c.accentSecondary,
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.stop),
            onClick = onStop,
            modifier = Modifier.fillMaxWidth(),
            compact = true,
        )
    }
}

@Composable
private fun MusicSoundCard(
    sound: CustomSound,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onPickCover: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = LocalGlassColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(12.dp),
        shape = RoundedCornerShape(24.dp),
        onClick = onTogglePlay,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (sound.coverPath != null) {
                BackgroundImagePreview(
                    path = sound.coverPath,
                    modifier = Modifier.size(62.dp),
                    shape = RoundedCornerShape(18.dp),
                )
            } else {
                IconBubble(
                    icon = Icons.Rounded.MusicNote,
                    tint = c.accentSecondary,
                    background = c.accentSecondary.copy(alpha = 0.14f),
                    size = 62.dp,
                    iconSize = 30.dp,
                    shape = RoundedCornerShape(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sound.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isPlaying) stringResource(R.string.music_playing_badge)
                    else stringResource(R.string.music_play_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPlaying) c.accentSecondary else c.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GlassIconButton(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(if (isPlaying) R.string.stop else R.string.play),
                onClick = onTogglePlay,
                size = 38.dp,
                iconSize = 20.dp,
                tint = if (isPlaying) c.onAccent else c.accent,
                background = if (isPlaying) c.accent else c.accent.copy(alpha = 0.14f),
            )
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.Image,
                contentDescription = stringResource(
                    if (sound.coverPath == null) R.string.music_add_cover else R.string.music_change_cover,
                ),
                onClick = onPickCover,
                size = 38.dp,
                iconSize = 19.dp,
                tint = c.accentSecondary,
                background = c.accentSecondary.copy(alpha = 0.14f),
            )
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.delete),
                onClick = onDelete,
                size = 38.dp,
                iconSize = 19.dp,
                tint = c.danger,
                background = c.danger.copy(alpha = 0.13f),
            )
        }
    }
}

private fun clockRemaining(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
