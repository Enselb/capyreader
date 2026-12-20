package com.capyreader.app.ui.settings.panels

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.capyreader.app.R
import com.capyreader.app.common.RowItem
import com.capyreader.app.preferences.AppPreferences
import com.capyreader.app.preferences.SummaryLength
import com.capyreader.app.preferences.SummaryProvider
import com.capyreader.app.ui.collectChangesWithCurrent
import com.capyreader.app.ui.settings.PreferenceSelect
import org.koin.compose.koinInject

@Composable
fun SummaryProviderRow(appPreferences: AppPreferences = koinInject()) {
    val provider by appPreferences.summaryOptions.provider.collectChangesWithCurrent()

    PreferenceSelect(
        selected = provider,
        update = { appPreferences.summaryOptions.provider.set(it) },
        options = SummaryProvider.entries,
        label = R.string.ai_summary_provider,
        optionText = { it.displayName },
    )
}

@Composable
fun SummaryApiKeyRow(appPreferences: AppPreferences = koinInject()) {
    val provider by appPreferences.summaryOptions.provider.collectChangesWithCurrent()
    val preference = appPreferences.summaryOptions.apiKey(provider)
    val uriHandler = LocalUriHandler.current

    var apiKey by remember(provider) { mutableStateOf(preference.get()) }
    var isVisible by remember(provider) { mutableStateOf(false) }

    RowItem {
        Column {
            OutlinedTextField(
                value = apiKey,
                onValueChange = {
                    apiKey = it
                    preference.set(it.trim())
                },
                label = { Text(stringResource(R.string.ai_summary_api_key_label, provider.displayName)) },
                supportingText = { Text(stringResource(provider.notice)) },
                singleLine = true,
                visualTransformation = if (isVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                ),
                trailingIcon = {
                    IconButton(onClick = { isVisible = !isVisible }) {
                        Icon(
                            if (isVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(
                                if (isVisible) R.string.ai_summary_hide_key else R.string.ai_summary_show_key
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { uriHandler.openUri(provider.keyUrl) }) {
                Text(stringResource(R.string.ai_summary_get_key, provider.displayName))
            }
        }
    }
}

@Composable
fun SummaryLengthRow(appPreferences: AppPreferences = koinInject()) {
    val length by appPreferences.summaryOptions.length.collectChangesWithCurrent()

    PreferenceSelect(
        selected = length,
        update = { appPreferences.summaryOptions.length.set(it) },
        options = SummaryLength.entries,
        label = R.string.ai_summary_length,
        optionText = { stringResource(it.translationKey) },
    )
}
