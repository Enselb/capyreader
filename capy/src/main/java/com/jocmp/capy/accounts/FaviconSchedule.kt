package com.jocmp.capy.accounts

/**
 * Capy Reader B: when to look up each feed's icon again. Feeds that were never looked
 * up, such as those from an OPML import, are due right away.
 *
 * Entries are stored as "<epoch seconds> <feed ID>".
 */
internal class FaviconSchedule(entries: Set<String>) {
    private val nextChecks = entries.mapNotNull { entry ->
        entry.substringBefore(' ').toLongOrNull()?.let { entry.substringAfter(' ') to it }
    }.toMap()

    fun isDue(feedID: String, now: Long): Boolean = (nextChecks[feedID] ?: 0L) <= now

    /** Adds [results] (feed ID to whether an icon was found) and drops unknown feeds */
    fun updated(results: Map<String, Boolean>, feedIDs: Set<String>, now: Long): Set<String> {
        val checked = results.mapValues { (_, found) -> now + if (found) FOUND_DELAY else RETRY_DELAY }

        return (nextChecks + checked)
            .filterKeys { it in feedIDs }
            .map { (feedID, nextCheck) -> "$nextCheck $feedID" }
            .toSet()
    }

    companion object {
        private const val DAY = 24 * 60 * 60L

        // Sites change their icon now and then
        const val FOUND_DELAY = 30 * DAY
        const val RETRY_DELAY = DAY
    }
}
