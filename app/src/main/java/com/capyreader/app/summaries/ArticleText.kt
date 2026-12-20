package com.capyreader.app.summaries

import com.jocmp.mallet.LinearArticle
import com.jocmp.mallet.LinearAudio
import com.jocmp.mallet.LinearBlockQuote
import com.jocmp.mallet.LinearElement
import com.jocmp.mallet.LinearEmbed
import com.jocmp.mallet.LinearImage
import com.jocmp.mallet.LinearListItem
import com.jocmp.mallet.LinearMath
import com.jocmp.mallet.LinearTable
import com.jocmp.mallet.LinearText
import com.jocmp.mallet.LinearVideo

/** The article as the reader shows it, without images, players and markup. */
fun LinearArticle.plainText(): String = elements.plainText()

private fun List<LinearElement>.plainText(): String {
    return map { it.plainText() }
        .filter { it.isNotBlank() }
        .joinToString("\n")
}

private fun LinearElement.plainText(): String {
    return when (this) {
        is LinearText -> text.trim()
        is LinearMath -> tex
        is LinearListItem -> "- ${content.plainText()}"
        is LinearBlockQuote -> content.plainText()
        is LinearTable -> cells.entries
            .filterNot { it.value.isFiller }
            .groupBy { it.key.row }
            .toSortedMap()
            .values
            .joinToString("\n") { row ->
                row.sortedBy { it.key.col }.joinToString(" | ") { it.value.content.plainText() }
            }

        is LinearImage,
        is LinearAudio,
        is LinearEmbed,
        is LinearVideo -> ""
    }
}
