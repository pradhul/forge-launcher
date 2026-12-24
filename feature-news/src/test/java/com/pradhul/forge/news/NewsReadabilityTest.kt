package com.pradhul.forge.news

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NewsReadabilityTest {
    @Test
    fun extractsParagraphsHeadingsAndImages() {
        val html = """
            <html><head>
              <meta property="og:title" content="Launch day" />
              <meta property="og:image" content="https://img.example.com/hero.jpg" />
              <meta name="author" content="Ravi" />
            </head><body>
              <article>
                <h2>What happened</h2>
                <p>${"word ".repeat(40)}</p>
                <figure>
                  <img src="https://img.example.com/rocket.jpg" />
                  <figcaption>The rocket lifts off</figcaption>
                </figure>
                <p>${"more ".repeat(50)}</p>
              </article>
            </body></html>
        """.trimIndent()
        val doc = NewsReadability.extract("https://example.com/story", html)
        assertThat(doc.title).isEqualTo("Launch day")
        assertThat(doc.byline).isEqualTo("Ravi")
        assertThat(doc.heroImage).isEqualTo("https://img.example.com/hero.jpg")
        assertThat(doc.blocks.any { it is ArticleBlock.Heading && it.text == "What happened" }).isTrue()
        assertThat(doc.blocks.any { it is ArticleBlock.Image && it.caption == "The rocket lifts off" }).isTrue()
        assertThat(doc.wordCount).isGreaterThan(80)
        assertThat(NewsLogic.shouldFallbackToWeb(doc)).isFalse()
    }

    @Test
    fun shortPageFallsBack() {
        val html = "<html><body><p>Hi</p></body></html>"
        val doc = NewsReadability.extract("https://example.com/tiny", html)
        assertThat(NewsLogic.shouldFallbackToWeb(doc)).isTrue()
    }
}
