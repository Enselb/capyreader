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
    );

    val apiKeyPreference: String
        get() = "ai_summary_api_key_${name.lowercase()}"

    val notice: Int
        get() = when (this) {
            GEMINI -> R.string.ai_summary_notice_gemini
            MISTRAL -> R.string.ai_summary_notice_mistral
            CLAUDE -> R.string.ai_summary_notice_claude
        }

    companion object {
        val default = GEMINI
    }
}
