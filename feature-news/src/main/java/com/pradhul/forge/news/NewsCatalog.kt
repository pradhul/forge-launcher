package com.pradhul.forge.news

object NewsCatalog {
    val sources: List<NewsSource> = listOf(
        NewsSource(
            id = SourceId.HINDU,
            name = "The Hindu",
            language = "English",
            group = SourceGroup.ENGLISH,
            url = "https://www.thehindu.com/news/feeder/default.rss",
            defaultEnabled = true
        ),
        NewsSource(
            id = SourceId.INDIAN_EXPRESS,
            name = "Indian Express",
            language = "English",
            group = SourceGroup.ENGLISH,
            url = "https://indianexpress.com/feed/",
            defaultEnabled = true
        ),
        NewsSource(
            id = SourceId.TOI,
            name = "Times of India",
            language = "English",
            group = SourceGroup.ENGLISH,
            url = "https://timesofindia.indiatimes.com/rssfeedstopstories.cms",
            defaultEnabled = false
        ),
        NewsSource(
            id = SourceId.MANORAMA,
            name = "Manorama",
            language = "Malayalam",
            group = SourceGroup.MALAYALAM,
            // First-party RSS 404s; Google News site-search is a live RSS of Manorama stories.
            url = "https://news.google.com/rss/search?q=site:manoramaonline.com&hl=ml&gl=IN&ceid=IN:ml",
            defaultEnabled = true
        ),
        NewsSource(
            id = SourceId.MATHRUBHUMI,
            name = "Mathrubhumi",
            language = "Malayalam",
            group = SourceGroup.MALAYALAM,
            url = "https://www.mathrubhumi.com/sitemaps/mathrubhumi/rss",
            defaultEnabled = true
        ),
        NewsSource(
            id = SourceId.HACKER_NEWS,
            name = "Hacker News",
            language = "English",
            group = SourceGroup.TECH,
            url = "https://hnrss.org/frontpage",
            defaultEnabled = true
        ),
        NewsSource(
            id = SourceId.VERGE,
            name = "The Verge",
            language = "English",
            group = SourceGroup.TECH,
            url = "https://www.theverge.com/rss/index.xml",
            defaultEnabled = false
        )
    )

    val topics: List<TopicChip> = listOf(
        TopicChip(TopicId.ALL, "All", emptyList(), null),
        TopicChip(
            TopicId.INDIA,
            "India",
            listOf(SourceId.HINDU, SourceId.INDIAN_EXPRESS, SourceId.TOI),
            "India"
        ),
        TopicChip(
            TopicId.KERALA,
            "Kerala",
            listOf(SourceId.MANORAMA, SourceId.MATHRUBHUMI),
            "Kerala"
        ),
        TopicChip(
            TopicId.TECH,
            "Tech",
            listOf(SourceId.HACKER_NEWS, SourceId.VERGE),
            "technology"
        ),
        TopicChip(TopicId.MMA, "MMA", emptyList(), "MMA"),
        TopicChip(TopicId.MARKETS, "Markets", emptyList(), "stock markets India")
    )

    fun defaultEnabledIds(): Set<String> =
        sources.filter { it.defaultEnabled }.map { it.id }.toSet()

    fun source(id: String, custom: List<NewsSource> = emptyList()): NewsSource? =
        (sources + custom).firstOrNull { it.id == id }

    fun allSources(custom: List<NewsSource>): List<NewsSource> = sources + custom
}
