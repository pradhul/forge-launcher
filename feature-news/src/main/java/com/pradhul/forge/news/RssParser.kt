package com.pradhul.forge.news

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

object RssParser {
    fun parse(xml: String, source: NewsSource): List<FeedItem> {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml.trim().removePrefix("\uFEFF")))
        var event = parser.eventType
        var inItem = false
        var isAtom = false
        val items = ArrayList<FeedItem>()
        var title = ""
        var link = ""
        var summary = ""
        var rawHtml = ""
        var image: String? = null
        var published = ""
        var author: String? = null
        var atomRel: String? = null
        while (event != XmlPullParser.END_DOCUMENT) {
            val name = parser.name?.substringAfterLast(':')
            when (event) {
                XmlPullParser.START_TAG -> {
                    when {
                        name.equals("feed", true) -> isAtom = true
                        name.equals("item", true) || name.equals("entry", true) -> {
                            inItem = true
                            title = ""; link = ""; summary = ""; rawHtml = ""
                            image = null; published = ""; author = null; atomRel = null
                        }
                        inItem && name.equals("title", true) -> title = readText(parser)
                        inItem && name.equals("link", true) -> {
                            val href = parser.getAttributeValue(null, "href")
                            val rel = parser.getAttributeValue(null, "rel")
                            if (!href.isNullOrBlank()) {
                                if (rel.isNullOrBlank() || rel == "alternate" || link.isBlank()) {
                                    link = href
                                    atomRel = rel
                                }
                            } else {
                                val text = readText(parser)
                                if (text.isNotBlank()) link = text
                            }
                        }
                        inItem && (name.equals("description", true) ||
                            name.equals("summary", true) ||
                            name.equals("encoded", true) ||
                            name.equals("content", true)
                            ) -> {
                            val html = readText(parser)
                            rawHtml += html
                            if (summary.isBlank() || name.equals("encoded", true) || name.equals("content", true)) {
                                summary = HtmlText.strip(html)
                            }
                            if (image == null) image = HtmlText.firstImg(html)
                        }
                        inItem && name.equals("pubDate", true) -> published = readText(parser)
                        inItem && (name.equals("published", true) || name.equals("updated", true) || name.equals("date", true)) -> {
                            if (published.isBlank() || name.equals("published", true)) published = readText(parser)
                        }
                        inItem && (name.equals("creator", true) || name.equals("author", true) || name.equals("name", true)) -> {
                            val text = readText(parser)
                            if (text.isNotBlank() && author == null) author = text
                        }
                        inItem && name.equals("enclosure", true) -> {
                            val url = attr(parser, "url")
                            val type = attr(parser, "type").orEmpty()
                            if (image == null && !url.isNullOrBlank() && (type.startsWith("image") || looksLikeImage(url))) {
                                image = url
                            }
                        }
                        inItem && (name.equals("content", true) || name.equals("thumbnail", true)) -> {
                            val url = attr(parser, "url")
                            val medium = attr(parser, "medium")
                            if (image == null && !url.isNullOrBlank() && (medium == null || medium == "image" || looksLikeImage(url))) {
                                image = url
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (inItem && (name.equals("item", true) || name.equals("entry", true))) {
                        inItem = false
                        val cleanTitle = HtmlText.strip(title).ifBlank { title.trim() }
                        val cleanLink = link.trim()
                        if (cleanTitle.isNotBlank() && cleanLink.isNotBlank()) {
                            items += FeedItem(
                                id = NewsLogic.itemId(cleanLink, cleanTitle),
                                sourceId = source.id,
                                sourceName = source.name,
                                title = cleanTitle,
                                link = cleanLink,
                                summary = summary,
                                imageUrl = image ?: HtmlText.firstImg(rawHtml),
                                publishedAtMs = NewsLogic.parseDate(published),
                                author = author
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
        return items
    }

    fun looksLikeFeed(xml: String): Boolean {
        val head = xml.take(800).lowercase()
        return "<rss" in head || "<feed" in head || "<rdf:rdf" in head
    }

    private fun looksLikeImage(url: String): Boolean {
        val lower = url.lowercase()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ||
            lower.endsWith(".webp") || lower.endsWith(".gif") || "image" in lower
    }

    private fun attr(parser: XmlPullParser, name: String): String? {
        parser.getAttributeValue(null, name)?.let { return it }
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i).equals(name, ignoreCase = true)) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun readText(parser: XmlPullParser): String {
        var result = ""
        if (parser.next() == XmlPullParser.TEXT) {
            result = parser.text ?: ""
            parser.next()
        }
        return result.trim()
    }
}
