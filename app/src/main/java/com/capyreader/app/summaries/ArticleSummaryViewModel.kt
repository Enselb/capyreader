package com.capyreader.app.summaries

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capyreader.app.preferences.AppPreferences
import com.capyreader.app.preferences.SummaryLength
import com.capyreader.app.preferences.SummaryProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class ArticleSummary(
    val provider: SummaryProvider,
    val length: SummaryLength,
    val status: Status,
) {
    sealed interface Status {
        data object Loading : Status

        data class Ready(val text: String) : Status

        data class Failed(val error: SummaryError) : Status
    }
}

/** Holds the summary box of each article, keyed by article ID. No entry means no box. */
class ArticleSummaryViewModel(
    private val appPreferences: AppPreferences,
    private val summarizer: ArticleSummarizer,
) : ViewModel() {
    private val summaries = mutableStateMapOf<String, ArticleSummary>()

    private val jobs = mutableMapOf<String, Job>()

    fun summary(articleID: String): ArticleSummary? = summaries[articleID]

    fun load(
        articleID: String,
        title: String,
        text: String,
        length: SummaryLength = appPreferences.summaryOptions.length.get(),
    ) {
        val options = appPreferences.summaryOptions
        val provider = options.provider.get()

        fun show(status: ArticleSummary.Status) {
            summaries[articleID] = ArticleSummary(provider, length, status)
        }

        jobs.remove(articleID)?.cancel()
        show(ArticleSummary.Status.Loading)

        jobs[articleID] = viewModelScope.launch {
            try {
                val summary = summarizer.summarize(
                    title = title,
                    text = text,
                    provider = provider,
                    apiKey = options.apiKey(provider).get().trim(),
                    length = length,
                )

                show(ArticleSummary.Status.Ready(summary))
            } catch (error: SummaryError) {
                show(ArticleSummary.Status.Failed(error))
            }
        }
    }

    fun close(articleID: String) {
        jobs.remove(articleID)?.cancel()
        summaries.remove(articleID)
    }
}
