package com.capyreader.app.ui.articles.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capyreader.app.R
import com.capyreader.app.preferences.SummaryLength
import com.capyreader.app.summaries.ArticleSummary
import com.capyreader.app.summaries.SummaryError

@Composable
fun ArticleSummaryCard(
    summary: ArticleSummary,
    onSelectLength: (SummaryLength) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val provider = summary.provider.displayName

    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        ) {
            DisableSelection {
                SummaryHeader(onClose = onClose)
            }
            DisableSelection {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryLength.entries.forEach { length ->
                        FilterChip(
                            selected = summary.length == length,
                            onClick = {
                                if (summary.length != length) {
                                    onSelectLength(length)
                                }
                            },
                            label = { Text(stringResource(length.translationKey)) },
                        )
                    }
                }
            }

            when (val status = summary.status) {
                is ArticleSummary.Status.Loading -> LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                is ArticleSummary.Status.Ready -> {
                    BidiLayoutDirection(paragraph = status.text) {
                        Text(
                            text = status.text,
                            style = LocalReaderStyle.current.bodyTextStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        text = stringResource(R.string.ai_summary_disclaimer, provider),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is ArticleSummary.Status.Failed -> {
                    Text(
                        text = errorMessage(status.error, provider),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(onClick = { onSelectLength(summary.length) }) {
                        Text(stringResource(R.string.ai_summary_retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryHeader(onClose: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(R.string.ai_summary_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onClose) {
            Icon(
                Icons.Outlined.Close,
                contentDescription = stringResource(R.string.ai_summary_close),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun errorMessage(error: SummaryError, provider: String): String {
    return when (error) {
        is SummaryError.MissingKey -> stringResource(R.string.ai_summary_error_missing_key, provider)
        is SummaryError.InvalidKey -> stringResource(R.string.ai_summary_error_invalid_key, provider)
        is SummaryError.TooShort -> stringResource(R.string.ai_summary_error_too_short)
        is SummaryError.RateLimited -> stringResource(R.string.ai_summary_error_rate_limited, provider)
        is SummaryError.PaymentRequired -> stringResource(R.string.ai_summary_error_payment, provider)
        is SummaryError.Refused -> stringResource(R.string.ai_summary_error_refused, provider)
        is SummaryError.Network -> stringResource(R.string.ai_summary_error_network, provider)
        is SummaryError.Unexpected -> stringResource(R.string.ai_summary_error_unexpected, provider, error.code)
    }
}
