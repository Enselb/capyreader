package com.capyreader.app.summaries

sealed class SummaryError(message: String) : Exception(message) {
    class MissingKey : SummaryError("No API key")

    class InvalidKey : SummaryError("API key rejected")

    class TooShort : SummaryError("Not enough text to summarize")

    /** Too many requests, or the free quota is used up */
    class RateLimited : SummaryError("Rate limited")

    /** The account has no credits or plan covering the API */
    class PaymentRequired : SummaryError("Payment required")

    class Refused : SummaryError("The service declined to summarize")

    class Network : SummaryError("Could not reach the service")

    class Unexpected(val code: Int) : SummaryError("Unexpected response ($code)")
}
