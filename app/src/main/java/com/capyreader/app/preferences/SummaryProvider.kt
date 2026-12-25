package com.capyreader.app.preferences

import com.capyreader.app.R

/** Capy Reader B: services that can write the AI summary, each with the reader's own API key. */
enum class SummaryProvider(
    val displayName: String,
    val keyUrl: String,
) {
    GEMINI(
        displayName = "Gemini",
        keyUrl = "https://aistudio.google.com/apikey",
    ),
    MISTRAL(
        displayName = "Mistral",
        keyUrl = "https://console.mistral.ai/api-keys",
    ),
    CLAUDE(
        displayName = "Claude",
        keyUrl = "https://platform.claude.com/settings/keys",
    ),
    ONE_MIN(
        displayName = "1min.AI",
        keyUrl = "https://app.1min.ai/api",
    );

    val apiKeyPreference: String
        get() = "ai_summary_api_key_${name.lowercase()}"

    val dailyLimitPreference: String
        get() = "ai_summary_daily_limit_${name.lowercase()}"

    val usagePreference: String
        get() = "ai_summary_usage_${name.lowercase()}"

    // Gemini lists about 20 free requests a day for its Flash models; the reader can change it.
    // The others bill each request or take credits, so there is no limit unless the reader sets one.
    val defaultDailyLimit: Int
        get() = when (this) {
            GEMINI -> 20
            MISTRAL, CLAUDE, ONE_MIN -> 0
        }

    val notice: Int
        get() = when (this) {
            GEMINI -> R.string.ai_summary_notice_gemini
            MISTRAL -> R.string.ai_summary_notice_mistral
            CLAUDE -> R.string.ai_summary_notice_claude
            ONE_MIN -> R.string.ai_summary_notice_one_min
        }

    companion object {
        val default = GEMINI
    }
}
