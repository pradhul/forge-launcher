package com.pradhul.forge.news

data class NewsSource(
    val id: String,
    val name: String,
    val language: String,
    val group: SourceGroup,
    val url: String,
    val defaultEnabled: Boolean,
    val builtIn: Boolean = true
)

enum class SourceGroup { ENGLISH, MALAYALAM, TECH, CUSTOM }

data class TopicChip(
    val id: String,
    val label: String,
    val sourceIds: List<String>,
    val googleQuery: String?,
    val builtIn: Boolean = true
)

data class FeedItem(
    val id: String,
    val sourceId: String,
    val sourceName: String,
    val title: String,
    val link: String,
    val summary: String,
    val imageUrl: String?,
    val publishedAtMs: Long,
    val author: String?,
    val savedAtMs: Long? = null
)

data class ArticleDoc(
    val url: String,
    val title: String,
    val byline: String?,
    val siteName: String?,
    val publishedAtMs: Long?,
    val heroImage: String?,
    val blocks: List<ArticleBlock>,
    val wordCount: Int,
    val extracted: Boolean,
    val tags: List<String> = emptyList()
)

sealed class ArticleBlock {
    data class Paragraph(val text: String) : ArticleBlock()
    data class Heading(val text: String) : ArticleBlock()
    data class Image(val url: String, val caption: String?) : ArticleBlock()
}

data class NewsSettings(
    val enabledSourceIds: Set<String>,
    val customSources: List<NewsSource> = emptyList(),
    val topics: List<String> = emptyList(),
    val mutedWords: List<String> = emptyList(),
    val textScale: Float = 1f,
    val selectedTopic: String = TopicId.ALL
)

data class FeedSnapshot(
    val items: List<FeedItem> = emptyList(),
    val lastRefreshMs: Long = 0L,
    val ogImages: Map<String, String> = emptyMap()
)

data class FeedUiState(
    val items: List<FeedItem> = emptyList(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val lastRefreshMs: Long = 0L
)

object TopicId {
    const val ALL = "all"
    const val INDIA = "india"
    const val KERALA = "kerala"
    const val TECH = "tech"
    const val MMA = "mma"
    const val MARKETS = "markets"
}

object SourceId {
    const val HINDU = "the-hindu"
    const val INDIAN_EXPRESS = "indian-express"
    const val TOI = "times-of-india"
    const val MANORAMA = "manorama"
    const val MATHRUBHUMI = "mathrubhumi"
    const val HACKER_NEWS = "hacker-news"
    const val VERGE = "the-verge"
}
