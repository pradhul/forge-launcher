package com.pradhul.forge.news

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NewsRepositoryTest {
    @Test
    fun refreshAssemblesAndMuteFilters() = runBlocking {
        val hindu = NewsCatalog.source(SourceId.HINDU)!!
        val xml = """
            <rss><channel>
              <item><title>ISRO launch</title><link>https://ex.com/1</link><pubDate>Wed, 09 Dec 2026 10:00:00 GMT</pubDate><description>ok</description></item>
              <item><title>Celebrity MMA bout</title><link>https://ex.com/2</link><pubDate>Wed, 09 Dec 2026 11:00:00 GMT</pubDate><description>fight</description></item>
            </channel></rss>
        """.trimIndent()
        val persist = MemoryNewsPersist(NewsSettings(setOf(SourceId.HINDU), mutedWords = listOf("mma")))
        val repo = NewsRepository(persist, MapNewsFetcher(mapOf(hindu.url to xml)), nowMs = { 1_700_000_000_000L })
        repo.refresh(true)
        assertThat(repo.feed.value.items.map { it.title }).containsExactly("ISRO launch")
        assertThat(persist.loadFeed().lastRefreshMs).isEqualTo(1_700_000_000_000L)
    }

    @Test
    fun addCustomFeedRejectsHtml() = runBlocking {
        val persist = MemoryNewsPersist()
        val repo = NewsRepository(
            persist,
            MapNewsFetcher(mapOf("https://ex.com/not" to "<!DOCTYPE html><html></html>")),
            nowMs = { 1L }
        )
        val result = repo.addCustomFeed("https://ex.com/not")
        assertThat(result.isFailure).isTrue()
    }
}
