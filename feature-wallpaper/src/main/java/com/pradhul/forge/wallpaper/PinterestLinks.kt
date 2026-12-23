package com.pradhul.forge.wallpaper

import java.net.URI

sealed class PinterestLink {
    data class Pin(val url: String, val pinId: String) : PinterestLink()
    data class Short(val url: String) : PinterestLink()
    data class BoardOrFeed(val url: String) : PinterestLink()
}

object PinterestLinks {
    private val URL_IN_TEXT = Regex(
        """(?:https?://|www\.)[^\s<>"'\\]+|pin\.it/[^\s<>"'\\]+""",
        RegexOption.IGNORE_CASE
    )

    fun extract(text: String?): PinterestLink? {
        if (text.isNullOrBlank()) return null
        val found = mutableListOf<PinterestLink>()
        for (match in URL_IN_TEXT.findAll(text)) {
            val raw = match.value.trimEnd('.', ',', ')', ']', ';', '”', '"', '\'')
            classify(normalize(raw))?.let { found += it }
        }
        return found.firstOrNull { it is PinterestLink.Pin }
            ?: found.firstOrNull { it is PinterestLink.Short }
            ?: found.firstOrNull()
    }

    fun classify(url: String): PinterestLink? {
        val parsed = try {
            URI(url)
        } catch (_: Exception) {
            return null
        }
        val host = parsed.host ?: return null
        if (!PinterestHosts.allowed(host)) return null
        val path = parsed.path.orEmpty()
        if (PinterestHosts.suffixMatch(host.lowercase(), "pin.it")) {
            return PinterestLink.Short(url)
        }
        pinId(path)?.let { return PinterestLink.Pin(url, it) }
        if (PinterestHosts.suffixMatch(host.lowercase(), "pinimg.com")) return null
        return PinterestLink.BoardOrFeed(url)
    }

    fun pinId(path: String): String? {
        val parts = path.split('/').filter { it.isNotEmpty() }
        val index = parts.indexOfFirst { it.equals("pin", ignoreCase = true) }
        if (index < 0 || index + 1 >= parts.size) return null
        val id = parts[index + 1]
        if (id.isBlank() || id.equals("sent", ignoreCase = true)) return null
        return id
    }

    private fun normalize(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("www.", ignoreCase = true) -> "https://$trimmed"
            trimmed.startsWith("pin.it", ignoreCase = true) -> "https://$trimmed"
            else -> trimmed
        }
    }
}
