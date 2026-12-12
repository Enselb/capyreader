package com.jocmp.rssparser.rss

import com.jocmp.rssparser.ParserFactory
import com.jocmp.rssparser.readFileFromResources
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Seen on cda.chronomania.net: escaped <br> next to raw <img> tags in a description
class XmlParserUnescapedDescriptionTest {
    private suspend fun item() =
        ParserFactory.build().parse(readFileFromResources("feed-unescaped-description-images.xml")).items.single()

    @Test
    fun `uses the first raw image as the article image`() = runTest {
        assertEquals(
            "http://cda.chronomania.net/img/uploaded9/image84528.jpg",
            item().image,
        )
    }

    @Test
    fun `keeps raw images in the description`() = runTest {
        val description = item().description.orEmpty()

        assertTrue(description.startsWith("Par vendeur : <br>MARQUE : Tudor<br>"), description)
        assertTrue(description.contains("<img src=\"img/uploaded9/image84529.jpg\""), description)
    }
}
