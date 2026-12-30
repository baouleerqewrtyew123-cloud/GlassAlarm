package com.glassalarm.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassalarm.app.R
import com.glassalarm.app.data.AppPrefs
import com.glassalarm.app.data.Mission
import com.glassalarm.app.data.MissionCodec
import com.glassalarm.app.ui.theme.GlassAlarmTheme
import com.glassalarm.app.ui.theme.LocalGlassColors
import org.json.JSONObject

/** Full-screen trial run of a single mission, launched from the mission configuration sheet. */
class MissionPreviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val missionJson = intent.getStringExtra(EXTRA_MISSION)
        val backgroundPath = intent.getStringExtra(EXTRA_BG)
        val previewHour = intent.getIntExtra(EXTRA_HOUR, 7)
        val previewMinute = intent.getIntExtra(EXTRA_MINUTE, 0)
        val previewLabel = intent.getStringExtra(EXTRA_LABEL).orEmpty()

        setContent {
            val mission = remember(missionJson) {
                missionJson?.let {
                    runCatching { MissionCodec.fromJson(JSONObject(it)) }.getOrNull()
                }
            }
            val settings = remember { AppPrefs.get(applicationContext).loadSettings() }
            GlassAlarmTheme(settings) {
                BackHandler { finish() }
                PreviewScreen(
                    mission = mission,
                    backgroundPath = backgroundPath,
                    hour = previewHour,
                    minute = previewMinute,
                    label = previewLabel,
                    onClose = { finish() },
                )
            }
        }
    }

    companion object {
        private const val EXTRA_MISSION = "preview_mission"
        private const val EXTRA_BG = "preview_bg"
        private const val EXTRA_HOUR = "preview_hour"
        private const val EXTRA_MINUTE = "preview_minute"
        private const val EXTRA_LABEL = "preview_label"

        fun createIntent(
            context: Context,
            mission: Mission,
            backgroundPath: String?,
            hour: Int,
            minute: Int,
            label: String,
        ): Intent = Intent(context, MissionPreviewActivity::class.java).apply {
            putExtra(EXTRA_MISSION, MissionCodec.toJson(mission).toString())
            putExtra(EXTRA_BG, backgroundPath)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
            putExtra(EXTRA_LABEL, label)
        }
    }
}

@Composable
private fun PreviewScreen(
    mission: Mission?,
    backgroundPath: String?,
    hour: Int,
    minute: Int,
    label: String,
    onClose: () -> Unit,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val settings = remember { AppPrefs.get(context.applicationContext).loadSettings() }
    val phrases = motivationPhrases()
    val phrase = remember(phrases) { phrases.random() }
    var completed by remember(mission?.id) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        GlassBackgroundInternal(
            imagePath = backgroundPath,
            useAppBackground = false,
            dim = 0.48f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.mission_preview_close),
                        onClick = onClose,
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.accent.copy(alpha = 0.16f))
                            .border(1.dp, c.accent.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.mission_preview_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = c.accent,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                Text(
                    text = formatTime(hour, minute),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 58.sp,
                        lineHeight = 62.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = c.textPrimary,
                )
                if (label.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        color = c.accentSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.mission_preview_clock_fmt, formatTime(hour, minute)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.mission_preview_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textTertiary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))

                if (mission != null) {
                    MissionRunner(
                        mission = mission,
                        aiConfig = settings.ai,
                        onPassed = { completed = true },
                    )
                } else {
                    Text(
                        text = stringResource(R.string.mission_preview_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        if (completed) {
            MissionCelebrationOverlay(
                phrase = phrase,
                buttonText = stringResource(R.string.mission_preview_done),
                onButton = onClose,
                onClose = onClose,
            )
        }
    }
}