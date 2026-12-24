package com.pradhul.forge.news

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

object NewsReadability {
    fun extract(url: String, html: String, fallback: FeedItem? = null): ArticleDoc {
        val doc = Jsoup.parse(html, url)
        doc.select("script, style, noscript, nav, footer, header, aside, form, iframe, svg").remove()
        val title = doc.selectFirst("meta[property=og:title]")?.attr("content")
            ?.ifBlank { null }
            ?: doc.title().ifBlank { fallback?.title.orEmpty() }
        val byline = doc.selectFirst("meta[name=author], meta[property=article:author], [rel=author], .author, .byline")
            ?.let { it.attr("content").ifBlank { it.text() } }
            ?.ifBlank { null }
            ?: fallback?.author
        val site = doc.selectFirst("meta[property=og:site_name]")?.attr("content")
            ?.ifBlank { null }
            ?: fallback?.sourceName
        val published = NewsLogic.parseDate(
            doc.selectFirst("meta[property=article:published_time], time[datetime]")
                ?.let { it.attr("content").ifBlank { it.attr("datetime") } }
        ).takeIf { it > 0L } ?: fallback?.publishedAtMs?.takeIf { it > 0L }
        val hero = HtmlText.ogImage(html)
            ?: doc.selectFirst("meta[property=og:image]")?.attr("content")
            ?: fallback?.imageUrl
        val root = pickRoot(doc.body())
        val blocks = ArrayList<ArticleBlock>()
        walk(root, blocks)
        if (blocks.isEmpty()) {
            root.select("p").forEach { p ->
                val text = p.text().trim()
                if (text.length > 40) blocks += ArticleBlock.Paragraph(text)
            }
        }
        val wordCount = blocks.sumOf { block ->
            when (block) {
                is ArticleBlock.Paragraph -> block.text.split(Regex("\\s+")).size
                is ArticleBlock.Heading -> block.text.split(Regex("\\s+")).size
                is ArticleBlock.Image -> 0
            }
        }
        val tags = doc.select("meta[property=article:tag], a[rel=tag]").mapNotNull {
            it.attr("content").ifBlank { it.text() }.trim().ifBlank { null }
        }.distinct().take(8)
        return ArticleDoc(
            url = url,
            title = HtmlText.strip(title).ifBlank { fallback?.title.orEmpty() },
            byline = byline?.let { HtmlText.strip(it) },
            siteName = site,
            publishedAtMs = published,
            heroImage = hero,
            blocks = mergeCaptions(blocks),
            wordCount = wordCount,
            extracted = wordCount > 0,
            tags = tags
        )
    }

    private fun pickRoot(body: Element): Element {
        val candidates = listOf(
            "article",
            "[role=main]",
            "main",
            ".article-body",
            ".story-body",
            ".article__content",
            "#content"
        )
        for (sel in candidates) {
            val el = body.selectFirst(sel)
            if (el != null && el.text().length > 120) return el
        }
        return body.select("p").maxByOrNull { it.parent()?.text()?.length ?: 0 }?.parent() ?: body
    }

    private fun walk(root: Element, blocks: ArrayList<ArticleBlock>) {
        for (child in root.children()) {
            val tag = child.tagName().lowercase()
            when (tag) {
                "h1", "h2", "h3" -> {
                    val text = child.text().trim()
                    if (text.length in 2..180) blocks += ArticleBlock.Heading(text)
                }
                "p" -> {
                    val text = child.text().trim()
                    if (text.length > 1) blocks += ArticleBlock.Paragraph(text)
                    child.select("img[src]").forEach { img ->
                        addImage(img, blocks)
                    }
                }
                "figure", "picture" -> {
                    val img = child.selectFirst("img[src]")
                    val caption = child.selectFirst("figcaption")?.text()?.trim()
                    if (img != null) {
                        val url = img.absUrl("src").ifBlank { img.attr("src") }
                        if (url.startsWith("http")) blocks += ArticleBlock.Image(url, caption?.ifBlank { null })
                    } else {
                        walk(child, blocks)
                    }
                }
                "img" -> addImage(child, blocks)
                "div", "section", "span", "blockquote", "ul", "ol", "li" -> walk(child, blocks)
            }
            if (blocks.size > 80) return
        }
    }

    private fun addImage(img: Element, blocks: ArrayList<ArticleBlock>) {
        val url = img.absUrl("src").ifBlank { img.attr("src") }
        if (!url.startsWith("http")) return
        val caption = img.attr("alt").ifBlank { img.attr("title") }.ifBlank { null }
        if (blocks.lastOrNull() is ArticleBlock.Image) return
        blocks += ArticleBlock.Image(url, caption)
    }

    private fun mergeCaptions(blocks: List<ArticleBlock>): List<ArticleBlock> {
        if (blocks.isEmpty()) return blocks
        val out = ArrayList<ArticleBlock>(blocks.size)
        var i = 0
        while (i < blocks.size) {
            val cur = blocks[i]
            if (cur is ArticleBlock.Image && cur.caption == null && i + 1 < blocks.size) {
                val next = blocks[i + 1]
                if (next is ArticleBlock.Paragraph && next.text.length < 120) {
                    out += cur.copy(caption = next.text)
                    i += 2
                    continue
                }
            }
            out += cur
            i++
        }
        return out
    }
}
