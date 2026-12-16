/*
 * Copyright (c) 2026 DuckDuckGo / Lumina Space Edition
 *
 * Real Dynamic News Feed Engine powered by Google News RSS + OG Image extraction
 */

package com.duckduckgo.app.browser.newtab

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

data class LuminaNewsItem(
    val title: String,
    val source: String,
    val link: String,
    val imageUrl: String? = null,
)

@Singleton
class LuminaNewsFeedRepository @Inject constructor() {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private var cachedNews: List<LuminaNewsItem>? = null
    private var lastFetchTime = 0L
    private val cacheDuration = TimeUnit.MINUTES.toMillis(15)

    private val imgSrcPattern = Pattern.compile("<img[^>]+src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
    private val ogImagePattern = Pattern.compile(
        "<meta[^>]+(?:property=[\"']og:image[\"']|name=[\"']twitter:image[\"'])[^>]+content=[\"']([^\"']+)[\"']",
        Pattern.CASE_INSENSITIVE,
    )
    private val ogImageReversePattern = Pattern.compile(
        "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+(?:property=[\"']og:image[\"']|name=[\"']twitter:image[\"'])",
        Pattern.CASE_INSENSITIVE,
    )

    suspend fun fetchTopNews(topic: String? = null): List<LuminaNewsItem> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (topic.isNullOrEmpty()) {
            cachedNews?.let {
                if (now - lastFetchTime < cacheDuration && it.isNotEmpty()) {
                    return@withContext it
                }
            }
        }

        try {
            val queryTopic = if (topic.isNullOrEmpty()) "top stories india world" else topic
            val bingUrl = "https://www.bing.com/news/search?q=${java.net.URLEncoder.encode(queryTopic, "UTF-8")}&format=rss"
            val bbcUrl = when {
                topic?.contains("Tech", true) == true || topic?.contains("AI", true) == true ->
                    "https://feeds.bbci.co.uk/news/technology/rss.xml"
                topic?.contains("World", true) == true ->
                    "https://feeds.bbci.co.uk/news/world/rss.xml"
                else ->
                    "https://feeds.bbci.co.uk/news/rss.xml"
            }

            val parsed = fetchAndParseRss(bingUrl).ifEmpty { fetchAndParseRss(bbcUrl) }
            if (parsed.isNotEmpty()) {
                val enriched = enrichThumbnails(parsed.take(6))
                if (topic.isNullOrEmpty()) {
                    cachedNews = enriched
                    lastFetchTime = now
                }
                return@withContext enriched
            }
        } catch (_: Exception) {
            // Fallback gracefully on network error or offline mode
        }

        return@withContext cachedNews ?: getFallbackNews()
    }

    private fun fetchAndParseRss(url: String): List<LuminaNewsItem> {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val xmlContent = response.body?.string().orEmpty()
                if (xmlContent.isEmpty()) return emptyList()
                parseRss(xmlContent)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun enrichThumbnails(items: List<LuminaNewsItem>): List<LuminaNewsItem> = coroutineScope {
        items.map { item ->
            async(Dispatchers.IO) {
                if (!item.imageUrl.isNullOrBlank()) return@async item
                val ogUrl = withTimeoutOrNull(2200L) { fetchOgImage(item.link) }
                item.copy(imageUrl = ogUrl)
            }
        }.awaitAll()
    }

    private fun fetchOgImage(articleUrl: String): String? {
        return try {
            val req = Request.Builder()
                .url(articleUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.source()?.let { src ->
                    src.request(32768)
                    src.buffer.clone().readUtf8()
                }.orEmpty()
                val m1 = ogImagePattern.matcher(body)
                if (m1.find()) return m1.group(1)
                val m2 = ogImageReversePattern.matcher(body)
                if (m2.find()) return m2.group(1)
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseRss(xml: String): List<LuminaNewsItem> {
        val result = mutableListOf<LuminaNewsItem>()
        val parser = Xml.newPullParser()
        try {
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        } catch (_: Exception) {}
        parser.setInput(StringReader(xml))

        var eventType = parser.eventType
        var inItem = false
        var currentTitle = ""
        var currentLink = ""
        var currentSource = ""
        var currentImage: String? = null

        while (eventType != XmlPullParser.END_DOCUMENT && result.size < 10) {
            val tagName = parser.name
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (tagName.equals("item", ignoreCase = true)) {
                        inItem = true
                        currentTitle = ""
                        currentLink = ""
                        currentSource = ""
                        currentImage = null
                    } else if (inItem) {
                        when (tagName.lowercase()) {
                            "title" -> currentTitle = parser.nextText().trim()
                            "link" -> currentLink = parser.nextText().trim()
                            "source", "news:source" -> currentSource = parser.nextText().trim()
                            "news:image" -> {
                                val u = parser.nextText().trim()
                                if (u.startsWith("http") && currentImage == null) {
                                    currentImage = u
                                }
                            }
                            "media:content", "media:thumbnail", "enclosure", "thumbnail" -> {
                                val u = parser.getAttributeValue(null, "url")
                                if (!u.isNullOrBlank() && currentImage == null) {
                                    currentImage = u
                                }
                            }
                            "description" -> {
                                val desc = parser.nextText()
                                if (currentImage == null) {
                                    val m = imgSrcPattern.matcher(desc)
                                    if (m.find()) currentImage = m.group(1)
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (tagName.equals("item", ignoreCase = true)) {
                        if (currentTitle.isNotBlank() && currentLink.isNotBlank()) {
                            var cleanTitle = currentTitle
                            var cleanSource = currentSource
                            if (cleanSource.isBlank() && currentTitle.contains(" - ")) {
                                val split = currentTitle.lastIndexOf(" - ")
                                cleanTitle = currentTitle.substring(0, split).trim()
                                cleanSource = currentTitle.substring(split + 3).trim()
                            }
                            if (cleanSource.isBlank()) {
                                cleanSource = "Google News"
                            }
                            result.add(
                                LuminaNewsItem(
                                    title = cleanTitle,
                                    source = "$cleanSource · Top Story",
                                    link = currentLink,
                                    imageUrl = currentImage,
                                ),
                            )
                        }
                        inItem = false
                    }
                }
            }
            eventType = parser.next()
        }
        return result
    }

    private fun getFallbackNews(): List<LuminaNewsItem> = listOf(
        LuminaNewsItem(
            title = "Global Technology Leaders Announce Next-Gen AI Safety Standards",
            source = "Reuters · Technology · 2h",
            link = "https://duckduckgo.com/?q=AI+Safety+Standards+Global+Tech",
        ),
        LuminaNewsItem(
            title = "Zero-Knowledge Encryption Engine Activated for Modern Web Standards",
            source = "TechCrunch · Security · 3h",
            link = "https://duckduckgo.com/?q=Zero-Knowledge+Encryption+Web+Standards",
        ),
    )
}
