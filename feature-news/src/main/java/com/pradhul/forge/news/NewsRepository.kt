package com.pradhul.forge.news

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class NewsRepository(
    private val persist: NewsPersist,
    private val fetcher: NewsFetcher,
    var nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private val _settings = MutableStateFlow(persist.loadSettings())
    val settings: StateFlow<NewsSettings> = _settings

    private val _feed = MutableStateFlow(FeedUiState())
    val feed: StateFlow<FeedUiState> = _feed

    private val _saved = MutableStateFlow(persist.loadSaved())
    val saved: StateFlow<List<FeedItem>> = _saved

    private var cache = persist.loadFeed()

    init {
        val assembled = NewsLogic.assemble(cache.items, _settings.value.mutedWords, cache.ogImages)
        _feed.value = FeedUiState(
            items = assembled,
            lastRefreshMs = cache.lastRefreshMs,
            offline = assembled.isNotEmpty() && cache.lastRefreshMs > 0L
        )
    }

    fun snapshotSettings(): NewsSettings = _settings.value

    suspend fun openAndRefresh() {
        val stale = NewsLogic.isStale(cache.lastRefreshMs, nowMs())
        if (stale) refresh(force = false) else {
            _feed.value = _feed.value.copy(
                items = NewsLogic.assemble(cache.items, _settings.value.mutedWords, cache.ogImages),
                lastRefreshMs = cache.lastRefreshMs
            )
        }
    }

    suspend fun refresh(force: Boolean = true) = withContext(Dispatchers.IO) {
        val settings = _settings.value
        val current = _feed.value
        _feed.value = current.copy(
            loading = current.items.isEmpty(),
            refreshing = current.items.isNotEmpty(),
            error = null
        )
        try {
            val sources = NewsLogic.feedsForTopic(settings.selectedTopic, settings, userTopicLabel(settings.selectedTopic))
            if (sources.isEmpty()) {
                _feed.value = FeedUiState(
                    items = emptyList(),
                    lastRefreshMs = nowMs(),
                    error = "Turn on a source in Settings"
                )
                return@withContext
            }
            val fetched = fetchSources(sources)
            val merged = NewsLogic.assemble(fetched, settings.mutedWords, cache.ogImages)
            cache = cache.copy(items = merged, lastRefreshMs = nowMs())
            persist.saveFeed(cache)
            _feed.value = FeedUiState(items = merged, lastRefreshMs = cache.lastRefreshMs)
            fillOgImages(merged)
        } catch (e: Exception) {
            val assembled = NewsLogic.assemble(cache.items, settings.mutedWords, cache.ogImages)
            _feed.value = FeedUiState(
                items = assembled,
                lastRefreshMs = cache.lastRefreshMs,
                error = if (assembled.isEmpty()) (e.message ?: "Couldn't update") else "Couldn't update",
                offline = assembled.isNotEmpty()
            )
        }
    }

    suspend fun selectTopic(id: String) {
        commitSettings(_settings.value.copy(selectedTopic = id))
        refresh(force = true)
    }

    fun setEnabled(sourceId: String, enabled: Boolean) {
        val cur = _settings.value
        val next = if (enabled) cur.enabledSourceIds + sourceId else cur.enabledSourceIds - sourceId
        commitSettings(cur.copy(enabledSourceIds = next))
    }

    fun addTopic(raw: String): String? {
        val name = NewsLogic.validateTopic(raw) ?: return null
        val cur = _settings.value
        if (cur.topics.any { it.equals(name, ignoreCase = true) }) return name
        if (NewsCatalog.topics.any { it.label.equals(name, ignoreCase = true) }) return name
        commitSettings(cur.copy(topics = cur.topics + name))
        return name
    }

    fun removeTopic(name: String) {
        val cur = _settings.value
        val nextTopic = if (cur.selectedTopic == topicIdForUser(name)) TopicId.ALL else cur.selectedTopic
        commitSettings(cur.copy(topics = cur.topics.filterNot { it.equals(name, ignoreCase = true) }, selectedTopic = nextTopic))
    }

    fun addMuted(raw: String): String? {
        val word = NewsLogic.validateMute(raw) ?: return null
        val cur = _settings.value
        if (cur.mutedWords.any { it.equals(word, ignoreCase = true) }) return word
        commitSettings(cur.copy(mutedWords = cur.mutedWords + word))
        _feed.value = _feed.value.copy(
            items = NewsLogic.assemble(cache.items, _settings.value.mutedWords, cache.ogImages)
        )
        return word
    }

    fun removeMuted(word: String) {
        commitSettings(_settings.value.copy(mutedWords = _settings.value.mutedWords.filterNot { it.equals(word, ignoreCase = true) }))
        _feed.value = _feed.value.copy(
            items = NewsLogic.assemble(cache.items, _settings.value.mutedWords, cache.ogImages)
        )
    }

    fun setTextScale(scale: Float) {
        commitSettings(_settings.value.copy(textScale = NewsLogic.clampTextScale(scale)))
    }

    suspend fun addCustomFeed(url: String): Result<NewsSource> = withContext(Dispatchers.IO) {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Enter a full http(s) URL"))
        }
        try {
            val xml = fetcher.get(clean)
            if (!RssParser.looksLikeFeed(xml)) {
                return@withContext Result.failure(IllegalArgumentException("That URL is not an RSS or Atom feed"))
            }
            val temp = NewsSource("custom-${NewsLogic.sha1(clean).take(10)}", "Feed", "Custom", SourceGroup.CUSTOM, clean, true, false)
            val items = RssParser.parse(xml, temp)
            val name = items.firstOrNull()?.sourceName?.takeIf { it.isNotBlank() && it != "Feed" }
                ?: hostName(clean)
            val source = temp.copy(name = name)
            val parsed = RssParser.parse(xml, source)
            if (parsed.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Feed has no stories"))
            }
            val cur = _settings.value
            val existing = cur.customSources.filterNot { it.url == clean } + source
            commitSettings(cur.copy(customSources = existing, enabledSourceIds = cur.enabledSourceIds + source.id))
            Result.success(source)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Couldn't load that feed"))
        }
    }

    fun removeCustom(id: String) {
        val cur = _settings.value
        commitSettings(
            cur.copy(
                customSources = cur.customSources.filterNot { it.id == id },
                enabledSourceIds = cur.enabledSourceIds - id
            )
        )
    }

    fun isSaved(id: String): Boolean = _saved.value.any { it.id == id }

    fun toggleSaved(item: FeedItem) {
        val cur = _saved.value
        val next = if (cur.any { it.id == item.id }) {
            persist.deleteArticle(item.link)
            cur.filterNot { it.id == item.id }
        } else {
            listOf(item.copy(savedAtMs = nowMs())) + cur
        }
        persist.saveSaved(next)
        _saved.value = next
    }

    fun unsave(id: String) {
        val item = _saved.value.firstOrNull { it.id == id } ?: return
        persist.deleteArticle(item.link)
        val next = _saved.value.filterNot { it.id == id }
        persist.saveSaved(next)
        _saved.value = next
    }

    suspend fun article(item: FeedItem): ArticleDoc = withContext(Dispatchers.IO) {
        persist.loadArticle(item.link)?.let { return@withContext it }
        try {
            val html = fetcher.get(item.link)
            val doc = NewsReadability.extract(item.link, html, item)
            persist.saveArticle(doc)
            if (_saved.value.any { it.id == item.id }) persist.saveArticle(doc)
            doc
        } catch (_: Exception) {
            ArticleDoc(
                url = item.link,
                title = item.title,
                byline = item.author,
                siteName = item.sourceName,
                publishedAtMs = item.publishedAtMs.takeIf { it > 0L },
                heroImage = item.imageUrl,
                blocks = if (item.summary.isNotBlank()) listOf(ArticleBlock.Paragraph(item.summary)) else emptyList(),
                wordCount = item.summary.split(Regex("\\s+")).size,
                extracted = false
            )
        }
    }

    fun userTopicId(label: String): String = topicIdForUser(label)

    private fun userTopicLabel(id: String): String? {
        if (!id.startsWith("user:")) return null
        return _settings.value.topics.firstOrNull { topicIdForUser(it) == id }
    }

    private fun topicIdForUser(label: String) = "user:${NewsLogic.sha1(label.lowercase()).take(8)}"

    private suspend fun fetchSources(sources: List<NewsSource>): List<FeedItem> = coroutineScope {
        val gate = Semaphore(4)
        sources.map { source ->
            async {
                gate.withPermit {
                    runCatching {
                        val xml = fetcher.get(source.url)
                        RssParser.parse(xml, source)
                    }.getOrDefault(emptyList())
                }
            }
        }.awaitAll().flatten()
    }

    private suspend fun fillOgImages(items: List<FeedItem>) = coroutineScope {
        val missing = items.filter { it.imageUrl.isNullOrBlank() }.take(12)
        if (missing.isEmpty()) return@coroutineScope
        val gate = Semaphore(News.OG_CONCURRENCY)
        val found = HashMap<String, String>()
        missing.map { item ->
            async {
                gate.withPermit {
                    runCatching {
                        val html = fetcher.get(item.link)
                        HtmlText.ogImage(html)?.let { url -> found[item.link] = url }
                    }
                }
            }
        }.awaitAll()
        if (found.isEmpty()) return@coroutineScope
        cache = cache.copy(ogImages = cache.ogImages + found)
        persist.saveFeed(cache)
        _feed.value = _feed.value.copy(
            items = NewsLogic.assemble(cache.items, _settings.value.mutedWords, cache.ogImages)
        )
    }

    private fun commitSettings(next: NewsSettings) {
        persist.saveSettings(next)
        _settings.value = next
    }

    private fun hostName(url: String): String =
        runCatching { java.net.URI(url).host?.removePrefix("www.") }.getOrNull() ?: "Custom feed"

    companion object {
        @Volatile
        private var instance: NewsRepository? = null

        fun get(context: Context): NewsRepository {
            instance?.let { return it }
            synchronized(this) {
                instance?.let { return it }
                return NewsRepository(
                    FileNewsPersist(context.applicationContext),
                    OkHttpNewsFetcher()
                ).also { instance = it }
            }
        }

        fun resetForTests() {
            instance = null
        }
    }
}
