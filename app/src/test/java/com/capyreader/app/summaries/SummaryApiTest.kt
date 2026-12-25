package com.capyreader.app.summaries

import com.capyreader.app.preferences.SummaryProvider
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class SummaryApiTest {
    @Test
    fun `sends each key to its own service`() {
        val gemini = request(SummaryProvider.GEMINI)
        val mistral = request(SummaryProvider.MISTRAL)
        val claude = request(SummaryProvider.CLAUDE)
        val oneMin = request(SummaryProvider.ONE_MIN)

        assertEquals("generativelanguage.googleapis.com", gemini.url.host)
        assertEquals("Bearer test-key", gemini.header("Authorization"))
        assertEquals("api.mistral.ai", mistral.url.host)
        assertEquals("Bearer test-key", mistral.header("Authorization"))
        assertEquals("api.anthropic.com", claude.url.host)
        assertEquals("test-key", claude.header("x-api-key"))
        assertNull(claude.header("Authorization"))
        assertEquals("https://api.1min.ai/openai/v1/chat/completions", oneMin.url.toString())
        assertEquals("Bearer test-key", oneMin.header("Authorization"))
    }

    @Test
    fun `keeps 1min requests under its size limit`() {
        val body = SummaryApi.body(SummaryProvider.ONE_MIN, system = "rules", article = "a".repeat(120_000))
        val length = body.getValue("messages").jsonArray.sumOf {
            it.jsonObject.getValue("content").jsonPrimitive.content.length
        }

        assertEquals("rules".length + SummaryApi.ONE_MIN_MAX_ARTICLE_LENGTH, length)
    }

    @Test
    fun `keeps instructions apart from the article`() {
        val claude = SummaryApi.body(SummaryProvider.CLAUDE, system = "rules", article = "text")
        val gemini = SummaryApi.body(SummaryProvider.GEMINI, system = "rules", article = "text")
        val roles = gemini.getValue("messages").jsonArray.map {
            it.jsonObject.getValue("role").jsonPrimitive.content to
                    it.jsonObject.getValue("content").jsonPrimitive.content
        }

        assertEquals("rules", claude.getValue("system").jsonPrimitive.content)
        assertEquals(1, claude.getValue("messages").jsonArray.size)
        assertEquals(listOf("system" to "rules", "user" to "text"), roles)
    }

    @Test
    fun `reads chat completions`() {
        val body = """{"choices":[{"finish_reason":"stop","message":{"role":"assistant","content":" Un résumé. \n"}}]}"""

        assertEquals("Un résumé.", SummaryApi.parse(SummaryProvider.GEMINI, 200, body))
        assertEquals("Un résumé.", SummaryApi.parse(SummaryProvider.MISTRAL, 200, body))
        assertEquals("Un résumé.", SummaryApi.parse(SummaryProvider.ONE_MIN, 200, body))
    }

    @Test
    fun `reads chat completions made of chunks`() {
        val body = """{"choices":[{"message":{"content":[{"type":"thinking","thinking":[]},{"type":"text","text":"Un résumé."}]}}]}"""

        assertEquals("Un résumé.", SummaryApi.parse(SummaryProvider.MISTRAL, 200, body))
    }

    @Test
    fun `reads Claude messages without the thinking`() {
        val body = """{"stop_reason":"end_turn","content":[{"type":"thinking","thinking":""},{"type":"text","text":"Un résumé."}]}"""

        assertEquals("Un résumé.", SummaryApi.parse(SummaryProvider.CLAUDE, 200, body))
    }

    @Test
    fun `reports refusals`() {
        assertThrows(SummaryError.Refused::class.java) {
            SummaryApi.parse(SummaryProvider.CLAUDE, 200, """{"stop_reason":"refusal","content":[]}""")
        }
        assertThrows(SummaryError.Refused::class.java) {
            SummaryApi.parse(
                SummaryProvider.ONE_MIN,
                200,
                """{"choices":[{"finish_reason":"stop","message":{"content":null,"refusal":"I can't help."}}]}""",
            )
        }
    }

    @Test
    fun `reports rejected keys`() {
        assertThrows(SummaryError.InvalidKey::class.java) {
            SummaryApi.parse(SummaryProvider.CLAUDE, 401, "{}")
        }
        assertThrows(SummaryError.InvalidKey::class.java) {
            SummaryApi.parse(
                SummaryProvider.GEMINI,
                400,
                """[{"error":{"code":400,"message":"Please pass a valid API key","status":"INVALID_ARGUMENT"}}]""",
            )
        }
    }

    @Test
    fun `reports quota and billing errors`() {
        assertThrows(SummaryError.RateLimited::class.java) {
            SummaryApi.parse(SummaryProvider.GEMINI, 429, "")
        }
        assertThrows(SummaryError.PaymentRequired::class.java) {
            SummaryApi.parse(SummaryProvider.MISTRAL, 402, "")
        }
        assertThrows(SummaryError.PaymentRequired::class.java) {
            SummaryApi.parse(
                SummaryProvider.ONE_MIN,
                429,
                """{"error":{"message":"Not enough credits","type":"insufficient_quota","param":null,"code":"insufficient_quota"}}""",
            )
        }
        assertThrows(SummaryError.PaymentRequired::class.java) {
            SummaryApi.parse(
                SummaryProvider.CLAUDE,
                400,
                """{"error":{"message":"Your credit balance is too low to access the Anthropic API."}}""",
            )
        }
    }

    @Test
    fun `reports anything else as unexpected`() {
        listOf(500 to "oops", 200 to "<html>", 200 to "[]", 200 to "{}").forEach { (code, body) ->
            val error = assertThrows(SummaryError.Unexpected::class.java) {
                SummaryApi.parse(SummaryProvider.GEMINI, code, body)
            }

            assertEquals(code, error.code)
        }
    }

    private fun request(provider: SummaryProvider) = SummaryApi.request(
        provider = provider,
        apiKey = "test-key",
        system = "rules",
        article = "text",
    )
}
