package com.glassalarm.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glassalarm.app.R
import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.ui.theme.LocalGlassColors

@Composable
fun AiSettingsScreen(
    initial: AiConfig,
    onBack: () -> Unit,
    onSave: (AiConfig) -> Unit,
) {
    val c = LocalGlassColors.current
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
            title = stringResource(R.string.settings_ai_title),
            onBack = onBack,
        )
        Spacer(Modifier.height(12.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(16.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            AiSettingsPanel(
                initial = initial,
                onSave = onSave,
                showSavedMessage = true,
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}