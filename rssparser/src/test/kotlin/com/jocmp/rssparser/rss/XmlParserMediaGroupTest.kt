package com.jocmp.rssparser.rss

import com.jocmp.rssparser.ParserFactory
import com.jocmp.rssparser.readFileFromResources
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Seen on tomshardware.fr: images are only listed in a media:group
class XmlParserMediaGroupTest {
    private suspend fun items() =
        ParserFactory.build().parse(readFileFromResources("feed-media-group.xml")).items

    @Test
    fun `uses the first image of a group`() = runTest {
        val item = items().first()

        assertEquals("https://www.tomshardware.fr/content/uploads/board.jpg", item.image)
        assertTrue(item.enclosures.isEmpty())
    }

    @Test
    fun `falls back to the thumbnail of a video group`() = runTest {
        assertEquals("https://www.tomshardware.fr/video.jpg", items().last().image)
    }
}
