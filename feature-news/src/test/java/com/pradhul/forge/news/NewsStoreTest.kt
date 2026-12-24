package com.pradhul.forge.news

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NewsStoreTest {
    @Test
    fun settingsRoundTripCustomTopicsMuteAndScale() {
        val original = NewsSettings(
            enabledSourceIds = setOf(SourceId.HINDU, SourceId.MANORAMA),
            customSources = listOf(
                NewsSource("c1", "My Feed", "Custom", SourceGroup.CUSTOM, "https://ex.com/rss", true, false)
            ),
            topics = listOf("ISRO"),
            mutedWords = listOf("spoilers"),
            textScale = 1.15f,
            selectedTopic = TopicId.TECH
        )
        val parsed = NewsJson.settings(NewsJson.settings(original))
        assertThat(parsed.enabledSourceIds).containsExactly(SourceId.HINDU, SourceId.MANORAMA)
        assertThat(parsed.customSources[0].url).isEqualTo("https://ex.com/rss")
        assertThat(parsed.topics).containsExactly("ISRO")
        assertThat(parsed.mutedWords).containsExactly("spoilers")
        assertThat(parsed.textScale).isWithin(0.001f).of(1.15f)
        assertThat(parsed.selectedTopic).isEqualTo(TopicId.TECH)
    }

    @Test
    fun articleAndSavedPersist() {
        val persist = MemoryNewsPersist()
        val item = FeedItem("1", "s", "Hindu", "Title", "https://ex.com/a", "sum", null, 1L, "Ann", 9L)
        persist.saveSaved(listOf(item))
        assertThat(persist.loadSaved()[0].savedAtMs).isEqualTo(9L)
        val doc = ArticleDoc(
            url = item.link,
            title = "Title",
            byline = "Ann",
            siteName = "Hindu",
            publishedAtMs = 1L,
            heroImage = "https://img",
            blocks = listOf(ArticleBlock.Paragraph("Hello"), ArticleBlock.Heading("Sub")),
            wordCount = 1,
            extracted = true
        )
        persist.saveArticle(doc)
        assertThat(persist.loadArticle(item.link)?.blocks).hasSize(2)
    }

    @Test
    fun defaultSettingsEnableSpecifiedSources() {
        val defaults = NewsJson.settings(null as String?)
        assertThat(defaults.enabledSourceIds).containsExactly(
            SourceId.HINDU, SourceId.INDIAN_EXPRESS, SourceId.MANORAMA, SourceId.MATHRUBHUMI, SourceId.HACKER_NEWS
        )
        assertThat(defaults.enabledSourceIds).doesNotContain(SourceId.TOI)
        assertThat(defaults.enabledSourceIds).doesNotContain(SourceId.VERGE)
    }
}
