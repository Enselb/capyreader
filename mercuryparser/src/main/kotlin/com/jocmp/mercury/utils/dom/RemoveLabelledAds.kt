package com.jocmp.mercury.utils.dom

import com.jocmp.mercury.dsl.Doc
import com.jocmp.mercury.dsl.Selection
import org.jsoup.nodes.Element

// Capy Reader B: removes ads that carry a "Sponsored" or "Publicité" label.
//
// Inline ads often have hashed class names that say nothing, but the law asks
// them to be labelled. From each label, climb to the largest block that still
// looks like an ad card (a title, a short text, a picture, a button) and remove
// it. The climb stops before a block that would take an article heading, more
// than a short text, or the article itself.
fun removeLabelledAds(
    article: Selection,
    doc: Doc,
): Doc {
    val root = article.elements.firstOrNull() ?: return doc

    val labels = root.allElements.filter { it !== root && isAdLabel(it) }

    labels.forEach { label ->
        // An earlier label may have taken this one away already
        if (!root.hasDescendant(label)) {
            return@forEach
        }

        var block: Element = label

        while (true) {
            val parent = block.parent() ?: break

            if (parent === root || !isAdCard(parent, block)) {
                break
            }

            block = parent
        }

        block.remove()
    }

    return doc
}

private fun isAdLabel(element: Element): Boolean {
    val text = element.text()

    if (text.length > MAX_LABEL_LENGTH) {
        return false
    }

    // Only the innermost element holding the label
    if (element.children().any { it.text() == text }) {
        return false
    }

    return normalizeLabel(text) in AD_LABELS
}

private fun isAdCard(candidate: Element, inner: Element): Boolean {
    if (textLength(candidate.text()) > MAX_AD_TEXT_LENGTH) {
        return false
    }

    val outside = { element: Element -> !inner.hasDescendant(element) && element !== inner }

    if (candidate.select("h1, h2").any(outside)) {
        return false
    }

    return candidate.select("p").count(outside) <= MAX_AD_PARAGRAPHS
}

private fun Element.hasDescendant(element: Element): Boolean {
    var parent = element.parent()

    while (parent != null) {
        if (parent === this) {
            return true
        }
        parent = parent.parent()
    }

    return false
}

private fun normalizeLabel(text: String): String {
    return text
        .lowercase()
        .replace(Regex("""[\s\u00a0]+"""), " ")
        .trim(' ', ':', '-', '|', '•', '·', '[', ']', '(', ')')
}

private const val MAX_LABEL_LENGTH = 40

private const val MAX_AD_TEXT_LENGTH = 600

private const val MAX_AD_PARAGRAPHS = 2

private val AD_LABELS =
    setOf(
        "ad",
        "ads",
        "advertisement",
        "advertising",
        "anzeige",
        "annonce",
        "contenu partenaire",
        "contenu sponsorisé",
        "contenu sponsorise",
        "paid content",
        "paid post",
        "partner content",
        "promoted",
        "pub",
        "publicidad",
        "publicité",
        "publicite",
        "pubblicità",
        "sponsored",
        "sponsored content",
        "sponsorisé",
        "sponsorise",
        "sponsorisée",
        "werbung",
    )
