package com.capyreader.app.summaries

import com.capyreader.app.preferences.SummaryLength
import com.capyreader.app.preferences.SummaryProvider
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ArticleSummarizerTest {
    private val article = "Un paragraphe. ".repeat(50)

    private var requests = 0

    @Test
    fun `asks once per length`() = runTest {
        val summarizer = summarizer { respond(it) }

        assertEquals("Un résumé.", summarizer.summarize(SummaryLength.SHORT))
        assertEquals("Un résumé.", summarizer.summarize(SummaryLength.SHORT))
        assertEquals(1, requests)

        summarizer.summarize(SummaryLength.LONG)
        assertEquals(2, requests)
    }

    @Test
    fun `sends nothing without a usable key or text`() = runTest {
        val summarizer = summarizer { respond(it) }

        assertTrue(errorOf { summarizer.summarize(apiKey = "") } is SummaryError.MissingKey)
        assertTrue(errorOf { summarizer.summarize(apiKey = "clé secrète") } is SummaryError.InvalidKey)
        assertTrue(errorOf { summarizer.summarize(text = "Trop court") } is SummaryError.TooShort)
        assertEquals(0, requests)
    }

    @Test
    fun `reports network failures`() = runTest {
        val summarizer = summarizer { throw IOException("offline") }

        assertTrue(errorOf { summarizer.summarize() } is SummaryError.Network)
    }

    private suspend fun ArticleSummarizer.summarize(
        length: SummaryLength = SummaryLength.MEDIUM,
        apiKey: String = "test-key",
        text: String = article,
    ) = summarize(
        title = "Titre",
        text = text,
        provider = SummaryProvider.GEMINI,
        apiKey = apiKey,
        length = length,
    )

    private suspend fun errorOf(block: suspend () -> Unit): SummaryError? {
        return try {
            block()
            null
        } catch (error: SummaryError) {
            error
        }
    }

    private fun summarizer(reply: (Interceptor.Chain) -> Response) = ArticleSummarizer(
        client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                requests++
                reply(chain)
            })
            .build(),
        language = { "French" },
    )

    private fun respond(chain: Interceptor.Chain) = Response.Builder()
        .request(chain.request())
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .body("""{"choices":[{"message":{"content":"Un résumé."}}]}""".toResponseBody())
        .build()
}
