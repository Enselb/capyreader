package com.jocmp.mallet

import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmbedsTest {
    private val baseUrl = "https://example.com"

    private fun flatten(body: String) = Mallet.flatten("<html><body>$body</body></html>", baseUrl).getOrThrow().elements

    private fun singleEmbed(body: String): LinearEmbed {
        val result = flatten(body)

        assertEquals(1, result.size, "Expected one item: $result")

        return result[0] as LinearEmbed
    }

    @Test
    fun `dailymotion embed iframe`() {
        val embed = singleEmbed("""<iframe src="https://www.dailymotion.com/embed/video/x8abc12"></iframe>""")

        assertEquals(EmbedProvider.DAILYMOTION, embed.provider)
        assertEquals("https://geo.dailymotion.com/player.html?video=x8abc12", embed.embedUrl)
        assertEquals("https://www.dailymotion.com/video/x8abc12", embed.link)
    }

    @Test
    fun `dailymotion geo player iframe`() {
        val embed = singleEmbed("""<iframe src="https://geo.dailymotion.com/player/xtv3w.html?video=x8abc12&mute=true"></iframe>""")

        assertEquals("https://www.dailymotion.com/video/x8abc12", embed.link)
    }

    @Test
    fun `vimeo iframe`() {
        val embed = singleEmbed("""<iframe src="https://player.vimeo.com/video/12345?h=abc"></iframe>""")

        assertEquals(EmbedProvider.VIMEO, embed.provider)
        assertEquals("https://player.vimeo.com/video/12345", embed.embedUrl)
    }

    @Test
    fun `tiktok player iframe`() {
        val embed = singleEmbed("""<iframe src="https://www.tiktok.com/player/v1/7716127905541000470"></iframe>""")

        assertEquals(EmbedProvider.TIKTOK, embed.provider)
        assertEquals("https://www.tiktok.com/player/v1/7716127905541000470", embed.embedUrl)
    }

    @Test
    fun `tweet blockquote`() {
        val embed =
            singleEmbed(
                """
                <blockquote class="twitter-tweet" data-dnt="true">
                  <p lang="fr">Bonjour <a href="https://t.co/abc">pic.twitter.com/abc</a></p>
                  &mdash; Grogneur (@Grogneur)
                  <a href="https://x.com/Grogneur/status/2124830299599335590?ref_src=twsrc%5Etfw">November 23, 2026</a>
                </blockquote>
                <script async src="https://platform.x.com/widgets.js"></script>
                """.trimIndent(),
            )

        assertEquals(EmbedProvider.TWITTER, embed.provider)
        assertEquals("https://platform.twitter.com/embed/Tweet.html?id=2124830299599335590&dnt=true", embed.embedUrl)
        assertEquals("https://x.com/i/status/2124830299599335590", embed.link)
    }

    @Test
    fun `instagram blockquote`() {
        val embed =
            singleEmbed(
                """
                <blockquote class="instagram-media" data-instgrm-permalink="https://www.instagram.com/reel/DAbc_12-x/?utm_source=ig_embed">
                  <a href="https://www.instagram.com/reel/DAbc_12-x/?utm_source=ig_embed">View this post on Instagram</a>
                </blockquote>
                """.trimIndent(),
            )

        assertEquals(EmbedProvider.INSTAGRAM, embed.provider)
        assertEquals("https://www.instagram.com/reel/DAbc_12-x/embed/captioned/", embed.embedUrl)
    }

    @Test
    fun `instagram blockquote without permalink attribute uses its links`() {
        val embed =
            singleEmbed(
                """<blockquote class="instagram-media"><a href="https://www.instagram.com/p/C1x2y3/">Voir</a></blockquote>""",
            )

        assertEquals("https://www.instagram.com/p/C1x2y3/", embed.link)
    }

    @Test
    fun `tiktok blockquote`() {
        val embed =
            singleEmbed(
                """
                <blockquote class="tiktok-embed" cite="https://www.tiktok.com/@someone/video/7316127905541000470" data-video-id="7316127905541000470">
                  <section><a href="https://www.tiktok.com/@someone">@someone</a></section>
                </blockquote>
                """.trimIndent(),
            )

        assertEquals(EmbedProvider.TIKTOK, embed.provider)
        assertEquals("https://www.tiktok.com/player/v1/7316127905541000470", embed.embedUrl)
    }

    @Test
    fun `bluesky blockquote`() {
        val embed =
            singleEmbed(
                """
                <blockquote class="bluesky-embed" data-bluesky-uri="at://did:plc:abc123/app.bsky.feed.post/3kxyz" data-bluesky-cid="bafy">
                  <p>Hello</p>
                </blockquote>
                """.trimIndent(),
            )

        assertEquals(EmbedProvider.BLUESKY, embed.provider)
        assertEquals("https://embed.bsky.app/embed/did:plc:abc123/app.bsky.feed.post/3kxyz", embed.embedUrl)
    }

    @Test
    fun `tweet blockquote without a status link stays a quote`() {
        val result = flatten("""<blockquote class="twitter-tweet"><p>Just text</p></blockquote>""")

        assertTrue(result.single() is LinearBlockQuote, "Expected a quote: $result")
    }

    @Test
    fun `tweet inside figure`() {
        val embed =
            singleEmbed(
                """<figure><blockquote class="twitter-tweet"><a href="https://twitter.com/a/status/42">x</a></blockquote></figure>""",
            )

        assertEquals("https://x.com/i/status/42", embed.link)
    }

    @Test
    fun `consent gated embed is decoded and its notice dropped`() {
        // Shape of huffingtonpost.fr embeds
        val iframe =
            """<div style="max-width: 56vh;"><iframe src="https://www.tiktok.com/player/v1/7716127905541000470"></iframe></div>"""
        val encoded = Base64.getEncoder().encodeToString(iframe.toByteArray())

        val result =
            flatten(
                """
                <p>Avant</p>
                <div class="gdpr-snippet-container">
                  <div class="snippet-content" data-gdpr-encoded-content="$encoded"></div>
                  <div class="fallback-consent">
                    <p>La lecture de ce contenu est susceptible d'entraîner un dépôt de cookies.</p>
                    <button class="accept-gdpr">Lire la Vidéo</button>
                  </div>
                </div>
                <p>Après</p>
                """.trimIndent(),
            )

        assertEquals(3, result.size, "Expected text, embed, text: $result")
        assertEquals(EmbedProvider.TIKTOK, (result[1] as LinearEmbed).provider)
        assertTrue(result.none { it is LinearText && it.text.contains("cookies") })
    }
}
