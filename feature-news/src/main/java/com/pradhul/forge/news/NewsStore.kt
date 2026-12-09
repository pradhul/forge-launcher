package com.pradhul.forge.news

import org.json.JSONArray
import org.json.JSONObject

interface NewsPersist {
    fun loadSettings(): NewsSettings
    fun saveSettings(settings: NewsSettings)
    fun loadFeed(): FeedSnapshot
    fun saveFeed(snapshot: FeedSnapshot)
    fun loadSaved(): List<FeedItem>
    fun saveSaved(items: List<FeedItem>)
    fun loadArticle(url: String): ArticleDoc?
    fun saveArticle(doc: ArticleDoc)
    fun deleteArticle(url: String)
}

object NewsJson {
    fun settings(raw: String?): NewsSettings {
        if (raw.isNullOrBlank()) {
            return NewsSettings(enabledSourceIds = NewsCatalog.defaultEnabledIds())
        }
        return try {
            val obj = JSONObject(raw)
            val enabled = jsonStringSet(obj.optJSONArray("enabled"))
            NewsSettings(
                enabledSourceIds = enabled.ifEmpty { NewsCatalog.defaultEnabledIds() },
                customSources = jsonSources(obj.optJSONArray("custom")),
                topics = jsonStringList(obj.optJSONArray("topics")),
                mutedWords = jsonStringList(obj.optJSONArray("muted")),
                textScale = NewsLogic.clampTextScale(obj.optDouble("textScale", 1.0).toFloat()),
                selectedTopic = obj.optString("topic", TopicId.ALL).ifBlank { TopicId.ALL }
            )
        } catch (_: Exception) {
            NewsSettings(enabledSourceIds = NewsCatalog.defaultEnabledIds())
        }
    }

    fun settings(settings: NewsSettings): String {
        val custom = JSONArray()
        settings.customSources.forEach { custom.put(sourceObj(it)) }
        return JSONObject()
            .put("enabled", JSONArray(settings.enabledSourceIds.toList()))
            .put("custom", custom)
            .put("topics", JSONArray(settings.topics))
            .put("muted", JSONArray(settings.mutedWords))
            .put("textScale", settings.textScale.toDouble())
            .put("topic", settings.selectedTopic)
            .toString()
    }

    fun feed(raw: String?): FeedSnapshot {
        if (raw.isNullOrBlank()) return FeedSnapshot()
        return try {
            val obj = JSONObject(raw)
            val items = jsonItems(obj.optJSONArray("items"))
            val og = HashMap<String, String>()
            val ogObj = obj.optJSONObject("og") ?: JSONObject()
            ogObj.keys().forEach { key -> og[key] = ogObj.optString(key) }
            FeedSnapshot(
                items = items,
                lastRefreshMs = obj.optLong("lastRefreshMs"),
                ogImages = og
            )
        } catch (_: Exception) {
            FeedSnapshot()
        }
    }

    fun feed(snapshot: FeedSnapshot): String {
        val items = JSONArray()
        snapshot.items.forEach { items.put(itemObj(it)) }
        val og = JSONObject()
        snapshot.ogImages.forEach { (k, v) -> og.put(k, v) }
        return JSONObject()
            .put("items", items)
            .put("lastRefreshMs", snapshot.lastRefreshMs)
            .put("og", og)
            .toString()
    }

    fun saved(raw: String?): List<FeedItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            jsonItems(JSONArray(raw))
        } catch (_: Exception) {
            try {
                jsonItems(JSONObject(raw).optJSONArray("items"))
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    fun saved(items: List<FeedItem>): String {
        val arr = JSONArray()
        items.forEach { arr.put(itemObj(it)) }
        return arr.toString()
    }

    fun article(raw: String?): ArticleDoc? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val blocks = ArrayList<ArticleBlock>()
            val arr = obj.optJSONArray("blocks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val b = arr.getJSONObject(i)
                when (b.optString("type")) {
                    "p" -> blocks += ArticleBlock.Paragraph(b.optString("text"))
                    "h" -> blocks += ArticleBlock.Heading(b.optString("text"))
                    "img" -> blocks += ArticleBlock.Image(b.optString("url"), b.optString("caption").ifBlank { null })
                }
            }
            ArticleDoc(
                url = obj.getString("url"),
                title = obj.optString("title"),
                byline = obj.optString("byline").ifBlank { null },
                siteName = obj.optString("siteName").ifBlank { null },
                publishedAtMs = obj.optLong("publishedAtMs").takeIf { it > 0L },
                heroImage = obj.optString("heroImage").ifBlank { null },
                blocks = blocks,
                wordCount = obj.optInt("wordCount"),
                extracted = obj.optBoolean("extracted", true),
                tags = jsonStringList(obj.optJSONArray("tags"))
            )
        } catch (_: Exception) {
            null
        }
    }

    fun article(doc: ArticleDoc): String {
        val blocks = JSONArray()
        doc.blocks.forEach { block ->
            when (block) {
                is ArticleBlock.Paragraph -> blocks.put(JSONObject().put("type", "p").put("text", block.text))
                is ArticleBlock.Heading -> blocks.put(JSONObject().put("type", "h").put("text", block.text))
                is ArticleBlock.Image -> blocks.put(
                    JSONObject().put("type", "img").put("url", block.url).put("caption", block.caption ?: "")
                )
            }
        }
        return JSONObject()
            .put("url", doc.url)
            .put("title", doc.title)
            .put("byline", doc.byline ?: "")
            .put("siteName", doc.siteName ?: "")
            .put("publishedAtMs", doc.publishedAtMs ?: 0L)
            .put("heroImage", doc.heroImage ?: "")
            .put("blocks", blocks)
            .put("wordCount", doc.wordCount)
            .put("extracted", doc.extracted)
            .put("tags", JSONArray(doc.tags))
            .toString()
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { arr.getString(it) }
    }

    private fun jsonStringSet(arr: JSONArray?): Set<String> = jsonStringList(arr).toSet()

    private fun jsonSources(arr: JSONArray?): List<NewsSource> {
        if (arr == null) return emptyList()
        val out = ArrayList<NewsSource>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += NewsSource(
                id = o.getString("id"),
                name = o.optString("name"),
                language = o.optString("language", "Custom"),
                group = SourceGroup.CUSTOM,
                url = o.getString("url"),
                defaultEnabled = true,
                builtIn = false
            )
        }
        return out
    }

    private fun sourceObj(source: NewsSource) = JSONObject()
        .put("id", source.id)
        .put("name", source.name)
        .put("language", source.language)
        .put("url", source.url)

    private fun jsonItems(arr: JSONArray?): List<FeedItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<FeedItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += FeedItem(
                id = o.optString("id"),
                sourceId = o.optString("sourceId"),
                sourceName = o.optString("sourceName"),
                title = o.optString("title"),
                link = o.optString("link"),
                summary = o.optString("summary"),
                imageUrl = o.optString("imageUrl").ifBlank { null },
                publishedAtMs = o.optLong("publishedAtMs"),
                author = o.optString("author").ifBlank { null },
                savedAtMs = o.optLong("savedAtMs").takeIf { it > 0L }
            )
        }
        return out
    }

    private fun itemObj(item: FeedItem) = JSONObject()
        .put("id", item.id)
        .put("sourceId", item.sourceId)
        .put("sourceName", item.sourceName)
        .put("title", item.title)
        .put("link", item.link)
        .put("summary", item.summary)
        .put("imageUrl", item.imageUrl ?: "")
        .put("publishedAtMs", item.publishedAtMs)
        .put("author", item.author ?: "")
        .put("savedAtMs", item.savedAtMs ?: 0L)
}

class MemoryNewsPersist(
    settings: NewsSettings = NewsSettings(NewsCatalog.defaultEnabledIds())
) : NewsPersist {
    var settingsRaw: String = NewsJson.settings(settings)
    var feedRaw: String = NewsJson.feed(FeedSnapshot())
    var savedRaw: String = "[]"
    val articles = HashMap<String, String>()

    override fun loadSettings(): NewsSettings = NewsJson.settings(settingsRaw)
    override fun saveSettings(settings: NewsSettings) {
        settingsRaw = NewsJson.settings(settings)
    }

    override fun loadFeed(): FeedSnapshot = NewsJson.feed(feedRaw)
    override fun saveFeed(snapshot: FeedSnapshot) {
        feedRaw = NewsJson.feed(snapshot)
    }

    override fun loadSaved(): List<FeedItem> = NewsJson.saved(savedRaw)
    override fun saveSaved(items: List<FeedItem>) {
        savedRaw = NewsJson.saved(items)
    }

    override fun loadArticle(url: String): ArticleDoc? = NewsJson.article(articles[NewsLogic.sha1(url)])
    override fun saveArticle(doc: ArticleDoc) {
        articles[NewsLogic.sha1(doc.url)] = NewsJson.article(doc)
    }

    override fun deleteArticle(url: String) {
        articles.remove(NewsLogic.sha1(url))
    }
}
