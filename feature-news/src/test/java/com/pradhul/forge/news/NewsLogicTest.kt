package com.pradhul.forge.news

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.concurrent.TimeUnit

class NewsLogicTest {
    @Test
    fun googleNewsUrlEncodesQuery() {
        assertThat(NewsLogic.googleNewsUrl("ISRO launch")).isEqualTo(
            "https://news.google.com/rss/search?q=ISRO+launch&hl=en-IN&gl=IN&ceid=IN:en"
        )
        assertThat(NewsLogic.googleNewsUrl("MMA")).contains("q=MMA")
    }

    @Test
    fun dedupeByLinkAndNormalizedTitleKeepsNewest() {
        val older = item("a", "Hello World!", "https://ex.com/x?utm_source=rss", 1_000L)
        val newerSameTitle = item("b", "hello  world", "https://ex.com/other", 2_000L)
        val sameLink = item("c", "Different", "https://ex.com/x", 3_000L)
        val unique = item("d", "Unique", "https://ex.com/y", 4_000L)
        val out = NewsLogic.assemble(listOf(older, newerSameTitle, sameLink, unique), emptyList())
        assertThat(out.map { it.id }).containsExactly("d", "c", "b").inOrder()
        assertThat(out.map { it.id }).doesNotContain("a")
    }

    @Test
    fun muteIsCaseInsensitiveOnTitleAndSummary() {
        val keep = item("k", "Kerala rains", "https://ex.com/1", 1, "weather")
        val drop = item("d", "Big MMA fight", "https://ex.com/2", 2, "octagon")
        val out = NewsLogic.filterMuted(listOf(keep, drop), listOf("mma"))
        assertThat(out.map { it.id }).containsExactly("k")
        assertThat(NewsLogic.muted(drop, listOf("FIGHT"))).isTrue()
    }

    @Test
    fun staleAfterThirtyMinutes() {
        val t = 1_000_000L
        assertThat(NewsLogic.isStale(0, t)).isTrue()
        assertThat(NewsLogic.isStale(t, t + TimeUnit.MINUTES.toMillis(29))).isFalse()
        assertThat(NewsLogic.isStale(t, t + TimeUnit.MINUTES.toMillis(30))).isTrue()
        assertThat(NewsLogic.isStale(t, t + TimeUnit.HOURS.toMillis(2))).isTrue()
    }

    @Test
    fun readabilityFallbackWhenShortOrMissing() {
        val shortDoc = ArticleDoc("u", "t", null, null, null, null, listOf(ArticleBlock.Paragraph("too short")), 3, true)
        val longDoc = ArticleDoc(
            "u", "t", null, null, null, null,
            listOf(ArticleBlock.Paragraph(List(90) { "word" }.joinToString(" "))),
            90,
            true
        )
        assertThat(NewsLogic.shouldFallbackToWeb(null)).isTrue()
        assertThat(NewsLogic.shouldFallbackToWeb(shortDoc)).isTrue()
        assertThat(NewsLogic.shouldFallbackToWeb(longDoc.copy(extracted = false))).isTrue()
        assertThat(NewsLogic.shouldFallbackToWeb(longDoc)).isFalse()
    }

    @Test
    fun feedsForAllUsesEnabledSourcesOnly() {
        val settings = NewsSettings(enabledSourceIds = setOf(SourceId.HINDU, SourceId.HACKER_NEWS))
        val feeds = NewsLogic.feedsForTopic(TopicId.ALL, settings)
        assertThat(feeds.map { it.id }).containsExactly(SourceId.HINDU, SourceId.HACKER_NEWS)
        val india = NewsLogic.feedsForTopic(TopicId.INDIA, settings)
        assertThat(india.map { it.id }).contains(SourceId.HINDU)
        assertThat(india.any { it.url.contains("news.google.com") }).isTrue()
    }

    private fun item(
        id: String,
        title: String,
        link: String,
        at: Long,
        summary: String = ""
    ) = FeedItem(id, "s", "Source", title, link, summary, null, at, null)
}
