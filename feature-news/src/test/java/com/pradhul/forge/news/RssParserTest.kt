package com.pradhul.forge.news

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RssParserTest {
    private val hindu = NewsCatalog.source(SourceId.HINDU)!!

    @Test
    fun mediaThumbnailAndEnclosure() {
        val xml = """
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel>
                <item>
                  <title>City flood watch</title>
                  <link>https://example.com/a</link>
                  <pubDate>Wed, 09 Dec 2026 10:00:00 GMT</pubDate>
                  <media:thumbnail url="https://img.example.com/thumb.jpg" />
                  <enclosure url="https://img.example.com/full.jpg" type="image/jpeg" />
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val items = RssParser.parse(xml, hindu)
        assertThat(items).hasSize(1)
        assertThat(items[0].imageUrl).isEqualTo("https://img.example.com/thumb.jpg")
        assertThat(items[0].title).isEqualTo("City flood watch")
    }

    @Test
    fun cdataHtmlDescriptionYieldsSummaryAndFirstImg() {
        val xml = """
            <rss version="2.0">
              <channel>
                <item>
                  <title><![CDATA[A <b>bold</b> headline]]></title>
                  <link>https://example.com/b</link>
                  <description><![CDATA[<p>First para with <img src="https://img.example.com/in.jpg" /> more text that should be stripped.</p>]]></description>
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val items = RssParser.parse(xml, hindu)
        assertThat(items[0].title).isEqualTo("A bold headline")
        assertThat(items[0].summary).contains("First para")
        assertThat(items[0].summary).doesNotContain("<p>")
        assertThat(items[0].imageUrl).isEqualTo("https://img.example.com/in.jpg")
    }

    @Test
    fun malayalamTextRoundTrips() {
        val xml = """
            <rss version="2.0">
              <channel>
                <item>
                  <title>കേരളത്തിൽ മഴ മുന്നറിയിപ്പ്</title>
                  <link>https://www.mathrubhumi.com/story-1</link>
                  <description>തിരുവനന്തപുരം: ഇന്ന് മുതൽ മൂന്ന് ദിവസം മഴ.</description>
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val items = RssParser.parse(xml, NewsCatalog.source(SourceId.MATHRUBHUMI)!!)
        assertThat(items[0].title).isEqualTo("കേരളത്തിൽ മഴ മുന്നറിയിപ്പ്")
        assertThat(items[0].summary).contains("തിരുവനന്തപുരം")
    }

    @Test
    fun atomFeedUsesAlternateLink() {
        val xml = """
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <title>Verge story</title>
                <link rel="alternate" href="https://www.theverge.com/a" />
                <published>2026-12-09T12:00:00Z</published>
                <summary>A gadget recap.</summary>
              </entry>
            </feed>
        """.trimIndent()
        val items = RssParser.parse(xml, NewsCatalog.source(SourceId.VERGE)!!)
        assertThat(items[0].link).isEqualTo("https://www.theverge.com/a")
        assertThat(items[0].publishedAtMs).isGreaterThan(0)
    }

    @Test
    fun looksLikeFeedDetectsRssAndHtml() {
        assertThat(RssParser.looksLikeFeed("<rss version=\"2.0\"></rss>")).isTrue()
        assertThat(RssParser.looksLikeFeed("<feed xmlns=\"http://www.w3.org/2005/Atom\"></feed>")).isTrue()
        assertThat(RssParser.looksLikeFeed("<!DOCTYPE html><html></html>")).isFalse()
    }
}
