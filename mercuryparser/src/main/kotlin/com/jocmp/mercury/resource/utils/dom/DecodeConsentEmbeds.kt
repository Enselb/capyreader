package com.jocmp.mercury.resource.utils.dom

import com.jocmp.mercury.dsl.Doc
import java.util.Base64

private const val ENCODED_CONTENT_ATTR = "data-gdpr-encoded-content"

// Some publishers (e.g. huffingtonpost.fr) ship third-party embeds base64-encoded
// behind a cookie consent gate, next to a "content blocked" notice hidden with
// an inline display:none. cleanAttributes later drops both the data attribute
// and the inline style, which would leave only the notice. Restore the embed
// and drop the notice, as a browser with consent would.
fun decodeConsentEmbeds(doc: Doc): Doc {
    doc.document.select("[$ENCODED_CONTENT_ATTR]").forEach { snippet ->
        val html = decodeBase64(snippet.attr(ENCODED_CONTENT_ATTR)) ?: return@forEach
        val container = snippet.closest(".gdpr-snippet-container") ?: snippet

        container.before(html)
        container.remove()
    }

    doc.document.select(".fallback-consent").remove()

    return doc
}

internal fun decodeBase64(value: String): String? {
    if (value.isBlank()) {
        return null
    }

    return try {
        String(Base64.getMimeDecoder().decode(value), Charsets.UTF_8).ifBlank { null }
    } catch (_: IllegalArgumentException) {
        null
    }
}
