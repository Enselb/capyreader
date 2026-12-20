package com.jocmp.capy.accounts

import com.jocmp.capy.Feed
import com.jocmp.capy.articles.ArticleContent
import com.jocmp.capy.common.baseURL
import com.jocmp.capy.common.optionalURL
import okhttp3.OkHttpClient
import org.jsoup.Jsoup
import java.net.URI
import java.net.URL

class FaviconFinder(
    private val httpClient: OkHttpClient,
    private val faviconPolicy: FaviconPolicy,
    private val userAgent: () -> String = { "" },
    private val acceptLanguage: String = "",
) {
    suspend fun find(url: URL): String? {
        // Some sites refuse the page but still serve /favicon.ico
        val html = ArticleContent(httpClient, userAgent, acceptLanguage).fetch(url).getOrNull().orEmpty()

        return parse(html, baseURL = url.toString())
    }

    internal suspend fun parse(html: String, baseURL: String): String? {
        val iconURLs = mutableListOf<String>()

        val doc = Jsoup.parse(html, baseURL)

        // A mask-icon is a one-color silhouette
        doc.select("link[rel~=icon]:not([rel~=mask-icon])").forEach {
            iconURLs.add(it.attr("abs:href"))
        }

        iconURLs.add(URI(baseURL).resolve("/favicon.ico").toString())

        return iconURLs.firstOrNull { faviconPolicy.isValid(it) }
    }

    companion object {
        fun siteURL(feed: Feed): URL? {
            return optionalURL(feed.siteURL)?.baseURL() ?: optionalURL(feed.feedURL)?.baseURL()
        }
    }
}
