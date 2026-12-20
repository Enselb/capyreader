package com.capyreader.app.preferences

import com.capyreader.app.R

enum class SummaryLength {
    SHORT,
    MEDIUM,
    LONG;

    val translationKey: Int
        get() = when (this) {
            SHORT -> R.string.ai_summary_length_short
            MEDIUM -> R.string.ai_summary_length_medium
            LONG -> R.string.ai_summary_length_long
        }

    companion object {
        val default = MEDIUM
    }
}
