package com.glassalarm.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.glassalarm.app.R
import com.glassalarm.app.ai.AiClient
import com.glassalarm.app.data.AiConfig
import com.glassalarm.app.data.AiDefaults
import com.glassalarm.app.data.AiProvider
import com.glassalarm.app.ui.theme.LocalGlassColors
import kotlinx.coroutines.launch

@Composable
fun AiSettingsPanel(
    initial: AiConfig,
    onSave: (AiConfig) -> Unit,
    modifier: Modifier = Modifier,
    showSavedMessage: Boolean = true,
) {
    val c = LocalGlassColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val testPrompt = stringResource(R.string.ai_test_prompt)
    val msgSaved = stringResource(R.string.ai_saved)
    val msgNeedKey = stringResource(R.string.ai_need_key)
    val msgNeedModel = stringResource(R.string.ai_need_model)
    val msgNeedUrl = stringResource(R.string.ai_need_url)
    val msgTesting = stringResource(R.string.ai_testing)
    val msgTestOk = stringResource(R.string.ai_test_ok)

    var provider by remember(initial) { mutableStateOf(initial.provider) }
    var baseUrl by remember(initial) { mutableStateOf(initial.baseUrl) }
    var model by remember(initial) { mutableStateOf(initial.model) }
    var apiKey by remember(initial) { mutableStateOf(initial.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf<Boolean?>(null) }
    var testing by remember { mutableStateOf(false) }

    fun selectProvider(next: AiProvider) {
        if (next == provider) return
        if (baseUrl.isBlank() || baseUrl.trim() == AiDefaults.baseUrl(provider)) {
            baseUrl = AiDefaults.baseUrl(next)
        }
        if (model.isBlank() || model.trim() == AiDefaults.model(provider)) {
            model = AiDefaults.model(next)
        }
        provider = next
        status = null
        statusOk = null
    }

    fun currentConfig(): AiConfig? {
        val key = apiKey.trim()
        val url = baseUrl.trim()
        val m = model.trim()
        val error = when {
            key.isBlank() -> msgNeedKey
            m.isBlank() -> msgNeedModel
            url.isBlank() -> msgNeedUrl
            else -> null
        }
        if (error != null) {
            status = error
            statusOk = false
            return null
        }
        return AiConfig(provider = provider, baseUrl = url, model = m, apiKey = key)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.ai_settings_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
        )
        Spacer(Modifier.height(16.dp))

        SectionLabel(text = stringResource(R.string.ai_provider))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiProvider.entries.forEach { entry ->
                SelectableChip(
                    text = AiDefaults.displayName(entry),
                    selected = provider == entry,
                    onClick = { selectProvider(entry) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        GlassTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it; status = null },
            placeholder = AiDefaults.baseUrl(provider),
            label = stringResource(R.string.ai_base_url),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        Spacer(Modifier.height(10.dp))
        GlassTextField(
            value = model,
            onValueChange = { model = it; status = null },
            placeholder = AiDefaults.model(provider),
            label = stringResource(R.string.ai_model),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        GlassTextField(
            value = apiKey,
            onValueChange = { apiKey = it; status = null },
            placeholder = stringResource(R.string.ai_api_key_hint),
            label = stringResource(R.string.ai_api_key),
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showKey = !showKey }) {
                    Text(
                        text = stringResource(if (showKey) R.string.ai_hide_key else R.string.ai_show_key),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.accent,
                    )
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.ai_connection_note),
            style = MaterialTheme.typography.bodySmall,
            color = c.textTertiary,
        )
        Spacer(Modifier.height(16.dp))

        PrimaryButton(
            text = stringResource(R.string.ai_save),
            onClick = {
                val config = currentConfig() ?: return@PrimaryButton
                onSave(config)
                if (showSavedMessage) {
                    status = msgSaved
                    statusOk = true
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !testing,
        )
        Spacer(Modifier.height(10.dp))
        SecondaryButton(
            text = if (testing) msgTesting else stringResource(R.string.ai_test),
            onClick = {
                if (testing) return@SecondaryButton
                val config = currentConfig() ?: return@SecondaryButton
                testing = true
                status = msgTesting
                statusOk = null
                scope.launch {
                    val result = AiClient.testConnection(config, testPrompt)
                    testing = false
                    result.onSuccess {
                        status = msgTestOk
                        statusOk = true
                    }.onFailure { error ->
                        status = context.getString(
                            R.string.ai_test_fail,
                            error.message ?: error.javaClass.simpleName,
                        )
                        statusOk = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !testing,
        )
        status?.let { message ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = when (statusOk) {
                    true -> c.success
                    false -> c.danger
                    null -> c.textSecondary
                },
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}