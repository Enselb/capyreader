package com.capyreader.app.summaries

import com.capyreader.app.preferences.SummaryProvider
import com.jocmp.capy.preferences.Preference
import java.time.LocalDate
import java.time.ZoneId

/**
 * Capy Reader B: counts the summaries asked of each service today.
 *
 * No service tells how many requests are left, so the app counts them itself against
 * a daily limit the reader sets. When Gemini answers that the daily quota is used up,
 * the limit it gives replaces the reader's one and nothing is left until the next day.
 */
class SummaryQuota(
    private val dailyLimit: (SummaryProvider) -> Preference<Int>,
    private val usage: (SummaryProvider) -> Preference<String>,
    private val today: () -> LocalDate = { LocalDate.now(RESET_ZONE) },
) {
    /** Summaries left today, or null when the reader set no limit */
    fun remaining(provider: SummaryProvider): Int? {
        return remaining(
            limit = dailyLimit(provider).get(),
            usage = usage(provider).get(),
            today = today(),
        )
    }

    /** Called with every answer of the service */
    fun record(provider: SummaryProvider, code: Int, body: String) {
        when {
            code in 200..299 -> {
                val preference = usage(provider)
                val used = usedToday(preference.get(), today())

                preference.set(format(today(), used + 1))
            }

            code == 429 -> {
                val limit = dailyLimitFromError(body) ?: return

                dailyLimit(provider).set(limit)
                usage(provider).set(format(today(), limit))
            }
        }
    }

    companion object {
        /** Gemini resets its daily quotas at midnight, Pacific time */
        val RESET_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")

        const val NO_LIMIT = 0

        fun remaining(limit: Int, usage: String, today: LocalDate): Int? {
            if (limit <= NO_LIMIT) {
                return null
            }

            return (limit - usedToday(usage, today)).coerceAtLeast(0)
        }

        fun usedToday(usage: String, today: LocalDate): Int {
            val date = usage.substringBefore(":", missingDelimiterValue = "")
            val count = usage.substringAfter(":", missingDelimiterValue = "").toIntOrNull()

            return if (date == today.toString() && count != null) count else 0
        }

        fun format(day: LocalDate, count: Int) = "$day:$count"

        private val DAILY_QUOTA_ID = Regex("\"quotaId\"\\s*:\\s*\"[^\"]*PerDay[^\"]*\"")

        private val QUOTA_VALUE = Regex("\"quotaValue\"\\s*:\\s*\"?(\\d+)")

        /**
         * The daily limit named in a quota error, when the error is about the daily quota.
         * Each violation lists quotaMetric, quotaId, quotaDimensions and quotaValue.
         */
        fun dailyLimitFromError(body: String): Int? {
            val quotaID = DAILY_QUOTA_ID.find(body) ?: return null
            val violation = body.substring(
                (body.lastIndexOf('{', quotaID.range.first).takeIf { it >= 0 } ?: 0),
                minOf(body.length, quotaID.range.last + 600),
            )

            return QUOTA_VALUE.find(violation)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 }
        }
    }
}
