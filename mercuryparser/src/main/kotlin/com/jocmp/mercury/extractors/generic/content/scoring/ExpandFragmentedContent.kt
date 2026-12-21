package com.jocmp.mercury.extractors.generic.content.scoring

import com.jocmp.mercury.dsl.Doc
import com.jocmp.mercury.dsl.Selection
import com.jocmp.mercury.utils.dom.AFTER_TEXT_ATTR
import org.jsoup.nodes.Element
import kotlin.math.max

// Capy Reader B: some layouts split the article into one block per group of
// paragraphs, with images, ads or headings between the blocks, e.g.
//
//   <article>
//     <div class="grid"><div class="row"><div class="text"><p>…</p></div></div></div>
//     <div class="grid"><div class="row"><div class="image">…</div></div></div>
//     <div class="grid"><div class="row"><div class="text"><p>…</p><p>…</p></div></div></div>
//   </article>
//
// Scores only reach a paragraph's parent and grandparent, so the top candidate
// is one of the blocks and mergeSiblings can't see the others, which are its
// cousins. Climb from the top candidate to the ancestor that holds the blocks:
//
// - through wrappers that hold nothing but the current node,
// - into a parent whose other children look like the current node (same tag,
//   a class in common) and add a good share of article text, and that holds
//   little besides those blocks.
//
// A parent that adds anything else, such as a lead-in, share buttons, a
// newsletter box or a pop-up, stops the climb: the article isn't split there.
internal fun expandFragmentedContent(
    candidate: Selection,
    doc: Doc,
): Selection {
    val start = candidate.elements.firstOrNull() ?: return candidate
    var best = start
    var bestLength = articleTextLength(start)

    if (bestLength == 0) {
        return candidate
    }

    var current = start
    var wrappers = 0

    while (wrappers <= MAX_WRAPPERS) {
        val parent = current.parent() ?: break

        if (parent.tagName() in TOP_LEVEL_TAGS || holdsSeveralArticles(parent)) {
            break
        }

        val parentText = normalizedLength(parent.text())

        when {
            holdsBlocksLike(parent, current, bestLength) -> {
                best = parent
                bestLength = articleTextLength(parent)
                wrappers = 0
            }

            parentText - normalizedLength(current.text()) <= MAX_WRAPPER_TEXT -> wrappers++

            else -> break
        }

        current = parent
    }

    if (best === start) {
        return candidate
    }

    markHeadingsAfterText(best)

    return doc.wrap(best)
}

// The parent's children that look like the current node carry enough more
// article text, and nearly all of the parent's text.
private fun holdsBlocksLike(
    parent: Element,
    current: Element,
    bestLength: Int,
): Boolean {
    val blocks = parent.children().filter { it === current || looksLike(it, current) }
    val blockArticleText = blocks.sumOf { articleTextLength(it) }
    val gain = blockArticleText - articleTextLength(current)

    if (gain < max(MIN_GAIN.toDouble(), bestLength * MIN_GAIN_SHARE)) {
        return false
    }

    val blockText = blocks.sumOf { normalizedLength(it.text()) }

    return blockText >= normalizedLength(parent.text()) * MIN_BLOCK_SHARE
}

private fun looksLike(
    element: Element,
    other: Element,
): Boolean {
    if (element.tagName() != other.tagName()) {
        return false
    }

    val classes = element.classNames()
    val otherClasses = other.classNames()

    if (classes.isEmpty() || otherClasses.isEmpty()) {
        return classes.isEmpty() && otherClasses.isEmpty()
    }

    return classes.any { it in otherClasses }
}

// Each heading of the blocks sits alone in its block, so cleanHeaders would take it
// for a title or a byline: mark those that come after article text.
private fun markHeadingsAfterText(element: Element) {
    var afterText = false

    element.allElements.forEach { child ->
        when {
            child.tagName() == "p" && normalizedLength(child.text()) >= MIN_PARAGRAPH_LENGTH -> afterText = true
            afterText && child.tagName() in HEADING_TAGS -> child.attr(AFTER_TEXT_ATTR, "")
        }
    }
}

// Length of the text of paragraphs that read like article text: long enough,
// and not mostly links like teasers and menus.
internal fun articleTextLength(element: Element): Int {
    return element.select("p").sumOf { paragraph ->
        val text = normalizedLength(paragraph.text())
        val links = normalizedLength(paragraph.select("a").text())

        if (text >= MIN_PARAGRAPH_LENGTH && links <= text * MAX_PARAGRAPH_LINK_SHARE) text else 0
    }
}

// Pages that preload the next story, or list several, keep each in its own
// <article> or under its own <h1>: never merge two stories.
private fun holdsSeveralArticles(element: Element): Boolean {
    if (element.select("h1").size > 1) {
        return true
    }

    return element.select("article").count { articleTextLength(it) >= STORY_LENGTH } > 1
}

private fun normalizedLength(text: String) = text.trim().replace(WHITESPACE, " ").length

private val WHITESPACE = Regex("""\s+""")

private val HEADING_TAGS = setOf("h2", "h3", "h4", "h5", "h6")

private val TOP_LEVEL_TAGS = setOf("body", "html")

// Wrappers to climb through without finding blocks before giving up
private const val MAX_WRAPPERS = 4

// Text a wrapper may hold besides the current node, such as a caption
private const val MAX_WRAPPER_TEXT = 40

// Share of the parent's text the blocks must hold
private const val MIN_BLOCK_SHARE = 0.7

private const val MIN_GAIN = 200

private const val MIN_GAIN_SHARE = 0.3

private const val MIN_PARAGRAPH_LENGTH = 40

private const val MAX_PARAGRAPH_LINK_SHARE = 0.33

private const val STORY_LENGTH = 500
