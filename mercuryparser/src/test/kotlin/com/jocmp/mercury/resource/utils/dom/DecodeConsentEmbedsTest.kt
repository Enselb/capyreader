package com.jocmp.mercury.resource.utils.dom

import com.jocmp.mercury.dsl.Doc
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

class DecodeConsentEmbedsTest {
    @Test
    fun `replaces consent gated snippet with the decoded embed`() {
        val embed = """<blockquote class="twitter-tweet"><a href="https://x.com/a/status/42">x</a></blockquote>"""
        val encoded = Base64.getEncoder().encodeToString(embed.toByteArray())
        val doc =
            Doc.load(
                """
                <div><p>Avant</p><div class="gdpr-snippet-container"><div class="snippet-content" data-gdpr-encoded-content="$encoded"></div><div class="fallback-consent" style="display: none;"><p>Contenu bloqué</p></div></div></div>
                """.trimIndent(),
            )

        assertEquals("<div><p>Avant</p>$embed</div>", decodeConsentEmbeds(doc)("body").html())
    }

    @Test
    fun `drops the notice when the snippet cannot be decoded`() {
        val doc =
            Doc.load(
                """<div><div class="snippet-content" data-gdpr-encoded-content="%%%"></div><div class="fallback-consent"><p>Contenu bloqué</p></div></div>""",
            )

        assertEquals(
            """<div><div class="snippet-content" data-gdpr-encoded-content="%%%"></div></div>""",
            decodeConsentEmbeds(doc)("body").html(),
        )
    }
}
