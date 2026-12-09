package com.pradhul.forge.news

object HtmlText {
    private val TAG = Regex("(?is)<[^>]+>")
    private val IMG = Regex("(?is)<img[^>]+src\\s*=\\s*['\"]([^'\"]+)['\"]")
    private val WHITESPACE = Regex("[\\s\\u00A0]+")
    private val ENTITIES = mapOf(
        "&amp;" to "&",
        "&lt;" to "<",
        "&gt;" to ">",
        "&quot;" to "\"",
        "&#39;" to "'",
        "&apos;" to "'",
        "&nbsp;" to " ",
        "&#160;" to " "
    )

    fun strip(html: String?): String {
        if (html.isNullOrBlank()) return ""
        var text = html.replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
        text = text.replace(Regex("(?is)<br\\s*/?>"), "\n")
        text = text.replace(Regex("(?is)</p>"), "\n")
        text = TAG.replace(text, " ")
        for ((k, v) in ENTITIES) text = text.replace(k, v)
        text = Regex("&#x([0-9a-fA-F]+);").replace(text) { mr ->
            mr.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
        }
        text = Regex("&#([0-9]+);").replace(text) { mr ->
            mr.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
        }
        return WHITESPACE.replace(text, " ").trim()
    }

    fun firstImg(html: String?): String? {
        if (html.isNullOrBlank()) return null
        return IMG.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.startsWith("http") }
    }

    fun ogImage(html: String?): String? {
        if (html.isNullOrBlank()) return null
        val patterns = listOf(
            Regex("(?is)<meta[^>]+property\\s*=\\s*['\"]og:image['\"][^>]+content\\s*=\\s*['\"]([^'\"]+)['\"]"),
            Regex("(?is)<meta[^>]+content\\s*=\\s*['\"]([^'\"]+)['\"][^>]+property\\s*=\\s*['\"]og:image['\"]"),
            Regex("(?is)<meta[^>]+name\\s*=\\s*['\"]twitter:image['\"][^>]+content\\s*=\\s*['\"]([^'\"]+)['\"]")
        )
        for (pattern in patterns) {
            val url = pattern.find(html)?.groupValues?.getOrNull(1)?.trim()
            if (!url.isNullOrBlank()) return url
        }
        return null
    }
}
