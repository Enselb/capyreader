package com.jocmp.mallet

import org.jsoup.nodes.Element
import java.util.Base64

private val DAILYMOTION_PATTERNS =
    listOf(
        Regex("//(?:www\\.)?dailymotion\\.com/(?:embed/)?video/([A-Za-z0-9]+)"),
        Regex("//geo\\.dailymotion\\.com/player(?:/[A-Za-z0-9]+)?\\.html\\?(?:.*?&)?video=([A-Za-z0-9]+)"),
        Regex("//dai\\.ly/([A-Za-z0-9]+)"),
    )

private val VIMEO_PATTERNS =
    listOf(
        Regex("//player\\.vimeo\\.com/video/(\\d+)"),
        Regex("//(?:www\\.)?vimeo\\.com/(\\d+)"),
    )

private val TIKTOK_PATTERNS =
    listOf(
        Regex("//(?:www\\.)?tiktok\\.com/player/v1/(\\d+)"),
        Regex("//(?:www\\.)?tiktok\\.com/embed(?:/v2)?/(\\d+)"),
        Regex("//(?:www\\.)?tiktok\\.com/@[^/]+/video/(\\d+)"),
    )

private val INSTAGRAM_PATTERN = Regex("//(?:www\\.)?instagram\\.com/(?:[^/]+/)?(p|reel|tv)/([A-Za-z0-9_-]+)")

private val TWEET_PATTERNS =
    listOf(
        Regex("//(?:www\\.|mobile\\.)?(?:twitter|x)\\.com/[^/]+/status(?:es)?/(\\d+)"),
        Regex("//platform\\.twitter\\.com/embed/Tweet\\.html\\?(?:.*?&)?id=(\\d+)"),
    )

private val BLUESKY_URI = Regex("^at://([^/]+)/app\\.bsky\\.feed\\.post/([A-Za-z0-9]+)")

private val BLUESKY_EMBED = Regex("//embed\\.bsky\\.app/embed/([^/]+)/app\\.bsky\\.feed\\.post/([A-Za-z0-9]+)")

private const val ENCODED_CONTENT_ATTR = "data-gdpr-encoded-content"

/**
 * A third-party embed from an iframe `src`, or null if the provider isn't known.
 * YouTube is handled separately by [getVideo].
 */
internal fun getEmbed(
    src: String?,
    ids: Set<String> = emptySet(),
): LinearEmbed? {
    src ?: return null

    DAILYMOTION_PATTERNS.firstMatch(src)?.let { id ->
        return LinearEmbed(
            ids = ids,
            provider = EmbedProvider.DAILYMOTION,
            embedUrl = "https://geo.dailymotion.com/player.html?video=$id",
            link = "https://www.dailymotion.com/video/$id",
        )
    }

    VIMEO_PATTERNS.firstMatch(src)?.let { id ->
        return LinearEmbed(
            ids = ids,
            provider = EmbedProvider.VIMEO,
            embedUrl = "https://player.vimeo.com/video/$id",
            link = "https://vimeo.com/$id",
        )
    }

    TIKTOK_PATTERNS.firstMatch(src)?.let { id -> return tiktokEmbed(id, ids) }

    instagramEmbed(src, ids)?.let { return it }

    TWEET_PATTERNS.firstMatch(src)?.let { id -> return tweetEmbed(id, ids) }

    BLUESKY_EMBED.find(src)?.let { match ->
        return blueskyEmbed(did = match.groupValues[1], rkey = match.groupValues[2], ids = ids)
    }

    return null
}

/**
 * The blockquote form of social embeds, which the provider's script turns into
 * an iframe in a browser. Reads the post from the attributes or the links inside.
 */
internal fun getBlockquoteEmbed(element: Element): LinearEmbed? {
    val ids = element.allIdsForEmbed()

    return when {
        element.hasClass("twitter-tweet") ->
            element
                .getElementsByTag("a")
                .asReversed()
                .firstNotNullOfOrNull { TWEET_PATTERNS.firstMatch(it.attr("abs:href").ifBlank { it.attr("href") }) }
                ?.let { tweetEmbed(it, ids) }

        element.hasClass("instagram-media") ->
            sequence {
                yield(element.attr("data-instgrm-permalink"))
                yieldAll(element.getElementsByTag("a").map { it.attr("href") })
            }.firstNotNullOfOrNull { instagramEmbed(it, ids) }

        element.hasClass("tiktok-embed") ->
            (
                element.attr("data-video-id").takeIf { it.all(Char::isDigit) && it.isNotEmpty() }
                    ?: TIKTOK_PATTERNS.firstMatch(element.attr("cite"))
                    ?: element.getElementsByTag("a").firstNotNullOfOrNull { TIKTOK_PATTERNS.firstMatch(it.attr("href")) }
            )?.let { tiktokEmbed(it, ids) }

        element.hasClass("bluesky-embed") ->
            BLUESKY_URI.find(element.attr("data-bluesky-uri"))?.let { match ->
                blueskyEmbed(did = match.groupValues[1], rkey = match.groupValues[2], ids = ids)
            }

        else -> null
    }
}

internal fun isEmbedBlockquote(element: Element): Boolean =
    element.tagName() == "blockquote" &&
        listOf("twitter-tweet", "instagram-media", "tiktok-embed", "bluesky-embed").any { element.hasClass(it) }

/**
 * Embed HTML hidden behind a cookie consent gate as base64, as huffingtonpost.fr does.
 * See `technotes/Native Reader.md`.
 */
internal fun Element.consentEncodedHtml(): String? {
    val value = attr(ENCODED_CONTENT_ATTR).ifBlank { return null }

    return try {
        String(Base64.getMimeDecoder().decode(value), Charsets.UTF_8).ifBlank { null }
    } catch (_: IllegalArgumentException) {
        null
    }
}

internal fun Element.hasConsentEncodedHtml(): Boolean = hasAttr(ENCODED_CONTENT_ATTR)

private fun tiktokEmbed(
    id: String,
    ids: Set<String>,
) = LinearEmbed(
    ids = ids,
    provider = EmbedProvider.TIKTOK,
    embedUrl = "https://www.tiktok.com/player/v1/$id",
    link = "https://www.tiktok.com/@/video/$id",
)

private fun tweetEmbed(
    id: String,
    ids: Set<String>,
) = LinearEmbed(
    ids = ids,
    provider = EmbedProvider.TWITTER,
    embedUrl = "https://platform.twitter.com/embed/Tweet.html?id=$id&dnt=true",
    link = "https://x.com/i/status/$id",
)

private fun instagramEmbed(
    src: String,
    ids: Set<String>,
): LinearEmbed? {
    val match = INSTAGRAM_PATTERN.find(src) ?: return null
    val (kind, code) = match.destructured

    return LinearEmbed(
        ids = ids,
        provider = EmbedProvider.INSTAGRAM,
        embedUrl = "https://www.instagram.com/$kind/$code/embed/captioned/",
        link = "https://www.instagram.com/$kind/$code/",
    )
}

private fun blueskyEmbed(
    did: String,
    rkey: String,
    ids: Set<String>,
) = LinearEmbed(
    ids = ids,
    provider = EmbedProvider.BLUESKY,
    embedUrl = "https://embed.bsky.app/embed/$did/app.bsky.feed.post/$rkey",
    link = "https://bsky.app/profile/$did/post/$rkey",
)

private fun List<Regex>.firstMatch(src: String): String? =
    firstNotNullOfOrNull { pattern ->
        pattern.find(src)?.groupValues?.get(1)?.ifBlank { null }
    }

private fun Element.allIdsForEmbed(): Set<String> =
    sequence {
        yield(this@allIdsForEmbed)
        yieldAll(getAllElements())
    }.take(100)
        .map { it.id() }
        .filterNot { it.isEmpty() }
        .toSet()
