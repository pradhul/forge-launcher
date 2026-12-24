package com.pradhul.forge.news

import android.content.Context
import java.io.File

class FileNewsPersist(context: Context) : NewsPersist {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val articleDir = File(context.applicationContext.filesDir, "news-articles").also { it.mkdirs() }

    override fun loadSettings(): NewsSettings = NewsJson.settings(prefs.getString(KEY_SETTINGS, null))

    override fun saveSettings(settings: NewsSettings) {
        prefs.edit().putString(KEY_SETTINGS, NewsJson.settings(settings)).apply()
    }

    override fun loadFeed(): FeedSnapshot = NewsJson.feed(prefs.getString(KEY_FEED, null))

    override fun saveFeed(snapshot: FeedSnapshot) {
        prefs.edit().putString(KEY_FEED, NewsJson.feed(snapshot)).apply()
    }

    override fun loadSaved(): List<FeedItem> = NewsJson.saved(prefs.getString(KEY_SAVED, null))

    override fun saveSaved(items: List<FeedItem>) {
        prefs.edit().putString(KEY_SAVED, NewsJson.saved(items)).apply()
    }

    override fun loadArticle(url: String): ArticleDoc? {
        val file = File(articleDir, NewsLogic.sha1(url) + ".json")
        if (!file.exists()) return null
        return runCatching { NewsJson.article(file.readText()) }.getOrNull()
    }

    override fun saveArticle(doc: ArticleDoc) {
        val file = File(articleDir, NewsLogic.sha1(doc.url) + ".json")
        runCatching { file.writeText(NewsJson.article(doc)) }
    }

    override fun deleteArticle(url: String) {
        File(articleDir, NewsLogic.sha1(url) + ".json").delete()
    }

    companion object {
        const val PREFS = "forge_news"
        const val KEY_SETTINGS = "settings"
        const val KEY_FEED = "feed"
        const val KEY_SAVED = "saved"
    }
}
