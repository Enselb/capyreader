package com.capyreader.app.summaries

import com.capyreader.app.preferences.SummaryProvider
import com.jocmp.capy.preferences.Preference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SummaryQuotaTest {
    private var today = LocalDate.of(2026, 12, 21)

    private val limits = mutableMapOf<SummaryProvider, FakePreference<Int>>()

    private val usages = mutableMapOf<SummaryProvider, FakePreference<String>>()

    private val quota = SummaryQuota(
        dailyLimit = { provider -> limits.getOrPut(provider) { FakePreference(provider.defaultDailyLimit) } },
        usage = { provider -> usages.getOrPut(provider) { FakePreference("") } },
        today = { today },
    )

    @Test
    fun `starts with the whole daily limit`() {
        assertEquals(20, quota.remaining(SummaryProvider.GEMINI))
    }

    @Test
    fun `has no count without a limit`() {
        quota.record(SummaryProvider.CLAUDE, code = 200, body = "{}")

        assertNull(quota.remaining(SummaryProvider.CLAUDE))
    }

    @Test
    fun `counts each summary made`() {
        repeat(3) { quota.record(SummaryProvider.GEMINI, code = 200, body = "{}") }

        assertEquals(17, quota.remaining(SummaryProvider.GEMINI))
    }

    @Test
    fun `does not count failed requests`() {
        quota.record(SummaryProvider.GEMINI, code = 400, body = "{}")
        quota.record(SummaryProvider.GEMINI, code = 503, body = "{}")

        assertEquals(20, quota.remaining(SummaryProvider.GEMINI))
    }

    @Test
    fun `starts again the next day`() {
        repeat(5) { quota.record(SummaryProvider.GEMINI, code = 200, body = "{}") }

        today = today.plusDays(1)

        assertEquals(20, quota.remaining(SummaryProvider.GEMINI))
    }

    @Test
    fun `never goes below zero`() {
        repeat(25) { quota.record(SummaryProvider.GEMINI, code = 200, body = "{}") }

        assertEquals(0, quota.remaining(SummaryProvider.GEMINI))
    }

    @Test
    fun `takes the limit from a daily quota error`() {
        quota.record(SummaryProvider.GEMINI, code = 429, body = dailyQuotaError)

        assertEquals(0, quota.remaining(SummaryProvider.GEMINI))
        assertEquals(10, limits.getValue(SummaryProvider.GEMINI).get())

        today = today.plusDays(1)

        assertEquals(10, quota.remaining(SummaryProvider.GEMINI))
    }

    @Test
    fun `ignores a per minute quota error`() {
        quota.record(SummaryProvider.GEMINI, code = 429, body = minuteQuotaError)

        assertEquals(20, quota.remaining(SummaryProvider.GEMINI))
    }

    @Test
    fun `reads the daily limit of an error`() {
        assertEquals(10, SummaryQuota.dailyLimitFromError(dailyQuotaError))
        assertNull(SummaryQuota.dailyLimitFromError(minuteQuotaError))
        assertNull(SummaryQuota.dailyLimitFromError("not json"))
    }

    private class FakePreference<T>(private val default: T) : Preference<T> {
        private val state = MutableStateFlow(default)

        override fun key() = "fake"

        override fun get() = state.value

        override fun set(value: T) {
            state.value = value
        }

        override fun isSet() = state.value != default

        override fun delete() {
            state.value = default
        }

        override fun defaultValue() = default

        override fun changes(): Flow<T> = state

        override fun stateIn(scope: CoroutineScope): StateFlow<T> = state
    }

    companion object {
        private val dailyQuotaError =
            """
            [{"error": {"code": 429, "message": "You exceeded your current quota.", "status": "RESOURCE_EXHAUSTED",
              "details": [{"@type": "type.googleapis.com/google.rpc.QuotaFailure", "violations": [{
                "quotaMetric": "generativelanguage.googleapis.com/generate_content_free_tier_requests",
                "quotaId": "GenerateRequestsPerDayPerProjectPerModel-FreeTier",
                "quotaDimensions": {"location": "global", "model": "gemini-helium"},
                "quotaValue": "10"}]},
                {"@type": "type.googleapis.com/google.rpc.RetryInfo", "retryDelay": "36s"}]}}]
            """.trimIndent()

        private val minuteQuotaError =
            """
            {"error": {"code": 429, "status": "RESOURCE_EXHAUSTED",
              "details": [{"@type": "type.googleapis.com/google.rpc.QuotaFailure", "violations": [{
                "quotaMetric": "generativelanguage.googleapis.com/generate_content_free_tier_requests",
                "quotaId": "GenerateRequestsPerMinutePerProjectPerModel-FreeTier",
                "quotaDimensions": {"location": "global", "model": "gemini-helium"},
                "quotaValue": "5"}]}]}}
            """.trimIndent()
    }
}
