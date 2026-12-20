package com.jocmp.capy.accounts

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FaviconScheduleTest {
    private val now = 1_800_000_000L
    private val feedID = "https://example.com/feed?a=b c"

    @Test
    fun `a feed that was never looked up is due`() {
        assertTrue(FaviconSchedule(emptySet()).isDue(feedID, now))
    }

    @Test
    fun `waits longer after an icon was found`() {
        val found = FaviconSchedule(update(found = true))
        val missing = FaviconSchedule(update(found = false))
        val twoDaysLater = now + 2 * FaviconSchedule.RETRY_DELAY

        assertFalse(found.isDue(feedID, twoDaysLater))
        assertTrue(missing.isDue(feedID, twoDaysLater))
        assertFalse(missing.isDue(feedID, now))
        assertTrue(found.isDue(feedID, now + FaviconSchedule.FOUND_DELAY))
    }

    @Test
    fun `forgets removed feeds`() {
        val entries = FaviconSchedule(update(found = true))
            .updated(emptyMap(), feedIDs = emptySet(), now = now)

        assertEquals(emptySet(), entries)
    }

    private fun update(found: Boolean) = FaviconSchedule(emptySet())
        .updated(mapOf(feedID to found), feedIDs = setOf(feedID), now = now)
}
