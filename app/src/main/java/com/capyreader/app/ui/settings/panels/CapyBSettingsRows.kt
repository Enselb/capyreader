package com.capyreader.app.ui.settings.panels

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.capyreader.app.R
import com.capyreader.app.common.FeedListSpacing
import com.capyreader.app.common.RowItem
import com.capyreader.app.preferences.AppPreferences
import com.capyreader.app.ui.collectChangesWithCurrent
import com.capyreader.app.ui.components.FormSection
import com.capyreader.app.ui.components.LabelStyle
import com.capyreader.app.ui.components.TextSwitch
import org.koin.compose.koinInject
import kotlin.math.roundToInt

// Capy Reader B: settings rows of the fork's own options

@Composable
fun HideFloatingToolbarRow(appPreferences: AppPreferences = koinInject()) {
    val preference = appPreferences.readerOptions.hideFloatingToolbar
    val hide by preference.collectChangesWithCurrent()

    RowItem {
        TextSwitch(
            checked = hide,
            onCheckedChange = { preference.set(it) },
            title = stringResource(R.string.settings_reader_hide_floating_toolbar),
            subtitle = stringResource(R.string.settings_reader_hide_floating_toolbar_subtitle),
        )
    }
}

@Composable
fun FeedListSpacingRow(appPreferences: AppPreferences = koinInject()) {
    val preference = appPreferences.feedListRowHeight
    val height by preference.collectChangesWithCurrent()
    val steps = FeedListSpacing.steps

    FormSection(
        title = stringResource(R.string.settings_feed_list_spacing),
        labelStyle = LabelStyle.COMPACT,
    ) {
        RowItem {
            Slider(
                steps = steps.size - 2,
                valueRange = 0f..(steps.size - 1).toFloat(),
                value = FeedListSpacing.nearestStep(height).toFloat(),
                onValueChange = {
                    preference.set(steps[it.roundToInt()])
                }
            )
        }
    }
}

@Composable
fun SummaryDailyLimitRow(appPreferences: AppPreferences = koinInject()) {
    val options = appPreferences.summaryOptions
    val provider by options.provider.collectChangesWithCurrent()
    val preference = remember(provider) { options.dailyLimit(provider) }
    val limit by preference.collectChangesWithCurrent()

    var text by remember(provider, limit) { mutableStateOf(if (limit > 0) limit.toString() else "") }

    RowItem {
        OutlinedTextField(
            value = text,
            onValueChange = { value ->
                val digits = value.filter { it.isDigit() }.take(5)

                text = digits
                preference.set(digits.toIntOrNull() ?: 0)
            },
            label = { Text(stringResource(R.string.ai_summary_daily_limit_label, provider.displayName)) },
            supportingText = { Text(stringResource(R.string.ai_summary_daily_limit_notice)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
