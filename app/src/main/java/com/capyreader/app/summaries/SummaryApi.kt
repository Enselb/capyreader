package com.capyreader.app.summaries

import com.capyreader.app.preferences.SummaryProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Builds the request and reads the response of each service.
 *
 * Gemini, Mistral and 1min.AI share the chat completions format; Claude uses its Messages API.
 */
object SummaryApi {
    private const val GEMINI_URL =
        "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
    private const val MISTRAL_URL = "https://api.mistral.ai/v1/chat/completions"
    private const val CLAUDE_URL = "https://api.anthropic.com/v1/messages"
    private const val ONE_MIN_URL = "https://api.1min.ai/openai/v1/chat/completions"

    private const val GEMINI_MODEL = "gemini-helium"
    private const val MISTRAL_MODEL = "mistral-small-latest"
    private const val CLAUDE_MODEL = "claude-haiku-5-5"
    private const val ONE_MIN_MODEL = "gpt-6.1-terra"

    private const val CLAUDE_VERSION = "2026-10-21"
    private const val CLAUDE_MAX_TOKENS = 16_000

    // 1min.AI sets aside credits for the whole allowance, then gives back what wasn't used
    private const val ONE_MIN_MAX_TOKENS = 8_000

    // 1min.AI rejects requests over 100,000 characters, instructions included
    const val ONE_MIN_MAX_ARTICLE_LENGTH = 95_000

    private val jsonMediaType = "application/json".toMediaType()

    fun request(
        provider: SummaryProvider,
        apiKey: String,
        system: String,
        article: String,
    ): Request {
        val builder = Request.Builder()

        when (provider) {
            SummaryProvider.GEMINI -> builder
                .url(GEMINI_URL)
                .header("Authorization", "Bearer $apiKey")

            SummaryProvider.MISTRAL -> builder
                .url(MISTRAL_URL)
                .header("Authorization", "Bearer $apiKey")

            SummaryProvider.CLAUDE -> builder
                .url(CLAUDE_URL)
                .header("x-api-key", apiKey)
                .header("anthropic-version", CLAUDE_VERSION)

            SummaryProvider.ONE_MIN -> builder
                .url(ONE_MIN_URL)
                .header("Authorization", "Bearer $apiKey")
        }

        return builder
            .post(body(provider, system, article).toString().toRequestBody(jsonMediaType))
            .build()
    }

    fun body(provider: SummaryProvider, system: String, article: String): JsonObject {
        return when (provider) {
            SummaryProvider.GEMINI -> chatCompletion(GEMINI_MODEL, system, article, effort = "low")
            SummaryProvider.MISTRAL -> chatCompletion(MISTRAL_MODEL, system, article, effort = null)
            SummaryProvider.CLAUDE -> buildJsonObject {
                put("model", CLAUDE_MODEL)
                put("max_tokens", CLAUDE_MAX_TOKENS)
                put("system", system)
                putJsonObject("output_config") { put("effort", "low") }
                putJsonArray("messages") {
                    addJsonObject {
                        put("role", "user")
                        put("content", article)
                    }
                }
            }

            SummaryProvider.ONE_MIN -> chatCompletion(
                model = ONE_MIN_MODEL,
                system = system,
                article = article.take(ONE_MIN_MAX_ARTICLE_LENGTH),
                effort = "low",
                maxTokens = ONE_MIN_MAX_TOKENS,
            )
        }
    }

    /** Returns the summary, or throws a [SummaryError] */
    fun parse(provider: SummaryProvider, code: Int, body: String): String {
        if (code !in 200..299) {
            throw errorFor(code, body)
        }

        val root = try {
            Json.parseToJsonElement(body) as? JsonObject
        } catch (_: IllegalArgumentException) {
            null
        } ?: throw SummaryError.Unexpected(code)

        val text = when (provider) {
            SummaryProvider.GEMINI,
            SummaryProvider.MISTRAL,
            SummaryProvider.ONE_MIN -> parseChatCompletion(root)

            SummaryProvider.CLAUDE -> parseClaude(root)
        }

        return text.trim().ifEmpty { throw SummaryError.Unexpected(code) }
    }

    private fun chatCompletion(
        model: String,
        system: String,
        article: String,
        effort: String?,
        maxTokens: Int? = null,
    ) = buildJsonObject {
        put("model", model)
        if (effort != null) {
            put("reasoning_effort", effort)
        }
        if (maxTokens != null) {
            put("max_completion_tokens", maxTokens)
        }
        putJsonArray("messages") {
            addJsonObject {
                put("role", "system")
                put("content", system)
            }
            addJsonObject {
                put("role", "user")
                put("content", article)
            }
        }
    }

    private fun parseChatCompletion(root: JsonObject): String {
        val choice = (root["choices"] as? JsonArray)?.firstOrNull() as? JsonObject

        if (choice?.string("finish_reason") == "content_filter") {
            throw SummaryError.Refused()
        }

        val message = choice?.get("message") as? JsonObject

        if (!message?.string("refusal").isNullOrBlank()) {
            throw SummaryError.Refused()
        }

        return textOf(message?.get("content"))
    }

    private fun parseClaude(root: JsonObject): String {
        if (root.string("stop_reason") == "refusal") {
            throw SummaryError.Refused()
        }

        return textOf(root["content"])
    }

    /** Message content is either a string or a list of typed blocks, of which only text is shown */
    private fun textOf(content: JsonElement?): String {
        return when (content) {
            is JsonPrimitive -> content.contentOrNull.orEmpty()
            is JsonArray -> content
                .filterIsInstance<JsonObject>()
                .filter { it.string("type") == "text" }
                .joinToString("") { it.string("text").orEmpty() }

            else -> ""
        }
    }

    private fun errorFor(code: Int, body: String): SummaryError {
        return when {
            code == 401 || code == 403 -> SummaryError.InvalidKey()
            code == 402 -> SummaryError.PaymentRequired()
            // 1min.AI reports a lack of credits as a 429
            code == 429 && body.contains("insufficient_quota") -> SummaryError.PaymentRequired()
            code == 429 -> SummaryError.RateLimited()
            // Claude reports an empty balance, and Gemini a wrong key, as a plain 400
            code == 400 && body.contains("credit balance", ignoreCase = true) -> SummaryError.PaymentRequired()
            code == 400 && body.contains("API key", ignoreCase = true) -> SummaryError.InvalidKey()
            else -> SummaryError.Unexpected(code)
        }
    }

    private fun JsonObject.string(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull
}
