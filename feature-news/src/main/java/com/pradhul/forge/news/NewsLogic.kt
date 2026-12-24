package com.pradhul.forge.news

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object NewsLogic {
    fun googleNewsUrl(query: String, hl: String = "en-IN", gl: String = "IN", ceid: String = "IN:en"): String {
        val q = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        return "https://news.google.com/rss/search?q=$q&hl=$hl&gl=$gl&ceid=$ceid"
    }

    fun isStale(lastRefreshMs: Long, nowMs: Long, staleMs: Long = News.STALE_MS): Boolean {
        if (lastRefreshMs <= 0L) return true
        return nowMs - lastRefreshMs >= staleMs
    }

    fun normalizeTitle(title: String): String =
        title.lowercase(Locale.ROOT)
            .replace(Regex("[\\s\\u00A0]+"), " ")
            .replace(Regex("[\\p{Punct}&&[^\\p{L}]]+"), "")
            .trim()

    fun normalizeLink(link: String): String {
        var url = link.trim()
        val decoded = runCatching { URLDecoder.decode(url, StandardCharsets.UTF_8.name()) }.getOrDefault(url)
        val googleArticle = Regex("https://news\\.google\\.com/rss/articles/([^?]+)").find(url)
        if (googleArticle != null) {
            url = "https://news.google.com/rss/articles/${googleArticle.groupValues[1]}"
        }
        val qIndex = url.indexOf('?')
        if (qIndex > 0) {
            val base = url.substring(0, qIndex)
            val keep = url.substring(qIndex + 1).split('&').filterNot {
                val key = it.substringBefore('=').lowercase(Locale.ROOT)
                key.startsWith("utm_") || key in setOf("fbclid", "gclid", "ocid", "nsid")
            }
            url = if (keep.isEmpty()) base else "$base?${keep.joinToString("&")}"
        }
        return url.trimEnd('/').lowercase(Locale.ROOT).ifBlank { decoded.trimEnd('/').lowercase(Locale.ROOT) }
    }

    fun itemId(link: String, title: String): String = sha1("${normalizeLink(link)}|${normalizeTitle(title)}")

    fun dedupe(items: List<FeedItem>): List<FeedItem> {
        val seenLinks = HashSet<String>()
        val seenTitles = HashSet<String>()
        val out = ArrayList<FeedItem>(items.size)
        for (item in items.sortedByDescending { it.publishedAtMs }) {
            val link = normalizeLink(item.link)
            val title = normalizeTitle(item.title)
            if (link.isBlank() && title.isBlank()) continue
            if (link.isNotBlank() && !seenLinks.add(link)) continue
            if (title.isNotBlank() && !seenTitles.add(title)) continue
            out += item
        }
        return out
    }

    fun sortNewest(items: List<FeedItem>): List<FeedItem> =
        items.sortedWith(compareByDescending<FeedItem> { it.publishedAtMs }.thenBy { it.title })

    fun muted(item: FeedItem, words: List<String>): Boolean {
        if (words.isEmpty()) return false
        val hay = "${item.title} ${item.summary} ${item.sourceName}".lowercase(Locale.ROOT)
        return words.any { word ->
            val needle = word.trim().lowercase(Locale.ROOT)
            needle.isNotEmpty() && hay.contains(needle)
        }
    }

    fun filterMuted(items: List<FeedItem>, words: List<String>): List<FeedItem> =
        if (words.isEmpty()) items else items.filterNot { muted(it, words) }

    fun assemble(
        items: List<FeedItem>,
        mutedWords: List<String>,
        ogImages: Map<String, String> = emptyMap()
    ): List<FeedItem> {
        val withOg = items.map { item ->
            if (item.imageUrl.isNullOrBlank()) {
                val og = ogImages[item.link] ?: ogImages[normalizeLink(item.link)]
                if (og != null) item.copy(imageUrl = og) else item
            } else item
        }
        return sortNewest(dedupe(filterMuted(withOg, mutedWords)))
    }

    fun feedsForTopic(
        topicId: String,
        settings: NewsSettings,
        userTopicLabel: String? = null
    ): List<NewsSource> {
        val enabled = NewsCatalog.allSources(settings.customSources)
            .filter { it.id in settings.enabledSourceIds }
        val builtIn = NewsCatalog.topics.firstOrNull { it.id == topicId }
        if (topicId == TopicId.ALL || builtIn == null && userTopicLabel == null) {
            return enabled
        }
        if (builtIn != null) {
            val mapped = enabled.filter { it.id in builtIn.sourceIds }
            val extra = builtIn.googleQuery?.let {
                listOf(
                    NewsSource(
                        id = "gnews-$topicId",
                        name = builtIn.label,
                        language = "English",
                        group = SourceGroup.CUSTOM,
                        url = googleNewsUrl(it),
                        defaultEnabled = true,
                        builtIn = false
                    )
                )
            } ?: emptyList()
            return (mapped + extra).distinctBy { it.url }
        }
        val label = userTopicLabel ?: topicId
        return listOf(
            NewsSource(
                id = "gnews-user-$topicId",
                name = label,
                language = "English",
                group = SourceGroup.CUSTOM,
                url = googleNewsUrl(label),
                defaultEnabled = true,
                builtIn = false
            )
        )
    }

    fun shouldFallbackToWeb(doc: ArticleDoc?, minWords: Int = News.MIN_ARTICLE_WORDS): Boolean {
        if (doc == null || !doc.extracted) return true
        if (doc.wordCount < minWords) return true
        val textBlocks = doc.blocks.count { it is ArticleBlock.Paragraph || it is ArticleBlock.Heading }
        return textBlocks == 0
    }

    fun readMinutes(wordCount: Int): Int = (wordCount / 220).coerceAtLeast(1)

    fun relativeTime(thenMs: Long, nowMs: Long, locale: Locale = Locale.getDefault()): String {
        if (thenMs <= 0L) return ""
        val delta = (nowMs - thenMs).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(delta)
        val hours = TimeUnit.MILLISECONDS.toHours(delta)
        val days = TimeUnit.MILLISECONDS.toDays(delta)
        return when {
            minutes < 1 -> "just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> {
                val fmt = SimpleDateFormat("d MMM", locale)
                fmt.timeZone = TimeZone.getDefault()
                fmt.format(Date(thenMs))
            }
        }
    }

    fun dateSubtitle(nowMs: Long, locale: Locale = Locale.getDefault()): String {
        val language = locale.takeUnless { it.language.isNullOrBlank() || it == Locale.ROOT } ?: Locale.US
        return SimpleDateFormat("EEE, d MMM", language).format(Date(nowMs))
    }

    fun validateTopic(raw: String): String? {
        val name = raw.trim()
        if (name.isEmpty() || name.length > 40) return null
        return name
    }

    fun validateMute(raw: String): String? {
        val word = raw.trim()
        if (word.isEmpty() || word.length > 40) return null
        return word
    }

    fun clampTextScale(scale: Float): Float = scale.coerceIn(0.85f, 1.3f)

    fun parseDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            val fmt = SimpleDateFormat(pattern, Locale.US)
            fmt.isLenient = true
            if (pattern.contains("'Z'") || pattern.contains("XXX")) {
                fmt.timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = runCatching { fmt.parse(trimmed)?.time }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }

    fun sha1(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "N"
        if (parts.size == 1) return parts[0].take(2).uppercase(Locale.getDefault())
        return "${parts[0].first()}${parts[1].first()}".uppercase(Locale.getDefault())
    }

    fun avatarColors(name: String): Pair<Int, Int> {
        var hash = 0
        for (ch in name) hash = hash * 31 + ch.code
        val hues = intArrayOf(
            0xFF5B4B8A.toInt(), 0xFF3D6B6B.toInt(), 0xFF6B4A3D.toInt(),
            0xFF4A6B3D.toInt(), 0xFF6B3D5B.toInt(), 0xFF3D4A6B.toInt(),
            0xFF8A5B3D.toInt(), 0xFF3D6B54.toInt()
        )
        val a = hues[Math.floorMod(hash, hues.size)]
        val b = hues[Math.floorMod(hash / 7, hues.size)]
        return a to b
    }
}
