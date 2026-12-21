package com.capyreader.app.summaries

import com.capyreader.app.preferences.SummaryLength
import com.capyreader.app.preferences.SummaryProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Asks the chosen service for a summary and keeps the results while the app is open. */
class ArticleSummarizer(
    private val client: OkHttpClient = defaultClient(),
    private val language: () -> String = { Locale.getDefault().getDisplayLanguage(Locale.ENGLISH) },
    private val quota: SummaryQuota? = null,
) {
    private data class CacheKey(
        val provider: SummaryProvider,
        val length: SummaryLength,
        val language: String,
        val article: String,
    )

    private val cache = ConcurrentHashMap<CacheKey, String>()

    /** Throws a [SummaryError] when no summary could be made */
    suspend fun summarize(
        title: String,
        text: String,
        provider: SummaryProvider,
        apiKey: String,
        length: SummaryLength,
    ): String {
        if (text.length < MIN_TEXT_LENGTH) {
            throw SummaryError.TooShort()
        }

        val key = CacheKey(
            provider = provider,
            length = length,
            language = language(),
            article = SummaryPrompt.article(title = title, text = text),
        )

        cache[key]?.let { return it }

        if (apiKey.isBlank()) {
            throw SummaryError.MissingKey()
        }

        // Anything else can't go in a header, so it isn't a key
        if (apiKey.any { it !in '!'..'~' }) {
            throw SummaryError.InvalidKey()
        }

        val request = SummaryApi.request(
            provider = provider,
            apiKey = apiKey,
            system = SummaryPrompt.system(length = length, language = key.language),
            article = key.article,
        )

        val (code, body) = client.newCall(request).await()

        quota?.record(provider, code, body)

        return SummaryApi.parse(provider, code, body).also { cache[key] = it }
    }

    private suspend fun Call.await(): Pair<Int, String> = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }

        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) {
                    continuation.resumeWithException(SummaryError.Network())
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = try {
                    response.use { it.code to it.body.string() }
                } catch (_: IOException) {
                    null
                }

                when {
                    !continuation.isActive -> Unit
                    result == null -> continuation.resumeWithException(SummaryError.Network())
                    else -> continuation.resume(result)
                }
            }
        })
    }

    companion object {
        const val MIN_TEXT_LENGTH = 400

        // Redirects stay off so a key is only ever sent to the service it belongs to
        private fun defaultClient() = OkHttpClient.Builder()
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }
}
