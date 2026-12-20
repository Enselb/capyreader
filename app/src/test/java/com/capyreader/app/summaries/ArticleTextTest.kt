package com.capyreader.app.summaries

import com.jocmp.mallet.LinearArticle
import com.jocmp.mallet.LinearBlockQuote
import com.jocmp.mallet.LinearImage
import com.jocmp.mallet.LinearListItem
import com.jocmp.mallet.LinearText
import com.jocmp.mallet.LinearTextBlockStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleTextTest {
    @Test
    fun `keeps text and leaves out images`() {
        val article = LinearArticle(
            elements = listOf(
                text("Un titre"),
                LinearImage(ids = emptySet(), sources = emptyList(), caption = text("Légende"), link = null),
                LinearListItem(emptySet(), null, text("Un point")),
                LinearBlockQuote(emptySet(), null, text("Une citation")),
                text("  "),
            )
        )

        assertEquals("Un titre\n- Un point\nUne citation", article.plainText())
    }

    private fun text(value: String) = LinearText(emptySet(), value, LinearTextBlockStyle.TEXT)
}
