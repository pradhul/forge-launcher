package com.pradhul.forge.wallpaper

sealed class PinPage {
    data class Image(val url: String, val widthHint: Int, val source: String) : PinPage()
    data class Error(val message: String) : PinPage()
}

object PinPageParser {
    private val META = Regex(
        """<meta\s+[^>]*?(?:property|name)\s*=\s*["']([^"']+)["'][^>]*?content\s*=\s*["']([^"']+)["'][^>]*?/?>""",
        RegexOption.IGNORE_CASE
    )
    private val META_CONTENT_FIRST = Regex(
        """<meta\s+[^>]*?content\s*=\s*["']([^"']+)["'][^>]*?(?:property|name)\s*=\s*["']([^"']+)["'][^>]*?/?>""",
        RegexOption.IGNORE_CASE
    )
    private val PINIMG = Regex(
        """https://(?:[a-z0-9-]+\.)*pinimg\.com/[^"'\\\s<>]+""",
        RegexOption.IGNORE_CASE
    )
    private val JSON_WIDTH = Regex(
        """"width"\s*:\s*(\d+)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(html: String, pageUrl: String, httpCode: Int = 200): PinPage {
        if (httpCode == 404 || httpCode == 410) {
            return PinPage.Error(WallpaperMessages.UNAVAILABLE)
        }
        if (httpCode == 401 || httpCode == 403 || httpCode == 429) {
            return PinPage.Error(WallpaperMessages.REFUSED)
        }
        if (httpCode !in 200..299) {
            return PinPage.Error(WallpaperMessages.FETCH_FAILED)
        }
        when (val kind = PinterestLinks.classify(pageUrl)) {
            is PinterestLink.BoardOrFeed -> return PinPage.Error(WallpaperMessages.BOARD)
            else -> Unit
        }
        val pinId = PinterestLinks.pinId(URIPath(pageUrl))
            ?: ogUrlPinId(html)
        val metas = metaMap(html)
        val ogImage = metas["og:image"]?.takeIf { it.startsWith("https://", true) }
        val ogType = metas["og:type"].orEmpty().lowercase()
        val resolvedId = pinId
            ?: metas["og:url"]?.let { PinterestLinks.pinId(URIPath(it)) }

        if (looksGone(html) && ogImage == null) {
            return PinPage.Error(WallpaperMessages.UNAVAILABLE)
        }

        val listed = listedImages(html, resolvedId, ogImage)
        val best = listed.maxByOrNull { it.second }
        if (best != null) {
            return PinPage.Image(best.first, best.second, best.third)
        }

        val video = ogType.contains("video")
        if (video) return PinPage.Error(WallpaperMessages.VIDEO)
        if (looksGone(html)) return PinPage.Error(WallpaperMessages.UNAVAILABLE)
        return PinPage.Error(WallpaperMessages.FETCH_FAILED)
    }

    /** Images that belong to this pin, with a width hint for picking the largest. */
    internal fun listedImages(
        html: String,
        pinId: String?,
        ogImage: String?
    ): List<Triple<String, Int, String>> {
        val out = ArrayList<Triple<String, Int, String>>()
        if (ogImage != null && isPinImageUrl(ogImage)) {
            out += Triple(ogImage, sizeRank(ogImage, 0), "og:image")
        }
        if (!pinId.isNullOrBlank()) {
            for ((url, width) in imagesNearPinId(html, pinId)) {
                if (!isPinImageUrl(url)) continue
                out += Triple(url, sizeRank(url, width), "pin:$pinId")
            }
        }
        val filtered = out
            .filter { PinterestHosts.allowed(hostOf(it.first)) }
            .distinctBy { it.first }
        if (ogImage != null) {
            val own = filtered.filter { it.third == "og:image" || samePinFile(ogImage, it.first) }
            if (own.isNotEmpty()) return own
        }
        return filtered
    }

    private fun imagesNearPinId(html: String, pinId: String): List<Pair<String, Int>> {
        val idPattern = Regex(
            """["']id["']\s*:\s*["']?${Regex.escape(pinId)}["']?"""
        )
        val match = idPattern.find(html) ?: return emptyList()
        val start = match.range.first
        val rest = html.substring(start, minOf(html.length, start + 24_000))
        val otherId = Regex("""["']id["']\s*:\s*["']?([0-9A-Za-z_-]+)["']?""")
            .findAll(rest)
            .drop(1)
            .firstOrNull { it.groupValues[1] != pinId }
        val slice = if (otherId != null) rest.substring(0, otherId.range.first) else rest
        val found = mutableListOf<Pair<String, Int>>()
        for (urlMatch in PINIMG.findAll(slice)) {
            val url = stripTrailing(urlMatch.value)
            val around = slice.substring(
                maxOf(0, urlMatch.range.first - 80),
                minOf(slice.length, urlMatch.range.last + 80)
            )
            val width = JSON_WIDTH.find(around)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            found += url to width
        }
        return found
    }

    private fun metaMap(html: String): Map<String, String> {
        val map = HashMap<String, String>()
        for (match in META.findAll(html)) {
            map[match.groupValues[1].lowercase()] = match.groupValues[2]
        }
        for (match in META_CONTENT_FIRST.findAll(html)) {
            map.putIfAbsent(match.groupValues[2].lowercase(), match.groupValues[1])
        }
        return map
    }

    private fun ogUrlPinId(html: String): String? {
        val metas = metaMap(html)
        val ogUrl = metas["og:url"] ?: return null
        return PinterestLinks.pinId(URIPath(ogUrl))
    }

    private fun looksGone(html: String): Boolean {
        val lower = html.lowercase()
        return listOf(
            "pin not found",
            "this pin is unavailable",
            "this pin is no longer available",
            "sorry! this pin",
            "page not found",
            "couldn't find that page",
            "couldn’t find that page"
        ).any { it in lower }
    }

    fun sizeRank(url: String, jsonWidth: Int): Int {
        if (jsonWidth > 0) return jsonWidth
        if (url.contains("/originals/", ignoreCase = true)) return 100_000
        val folder = Regex("/(\\d+)x/", RegexOption.IGNORE_CASE).find(url)
        return folder?.groupValues?.get(1)?.toIntOrNull() ?: 1
    }

    fun isPinImageUrl(url: String): Boolean {
        if (!url.startsWith("https://", true)) return false
        val host = hostOf(url) ?: return false
        return PinterestHosts.suffixMatch(host, "pinimg.com") ||
            PinterestHosts.allowed(host)
    }

    fun samePinFile(a: String, b: String): Boolean {
        return fileKey(a) != null && fileKey(a) == fileKey(b)
    }

    private fun fileKey(url: String): String? {
        val path = URIPath(url).lowercase()
        val marker = Regex("/(?:originals|\\d+x)/(.+)$").find(path) ?: return null
        return marker.groupValues[1]
    }

    private fun stripTrailing(url: String): String =
        url.trimEnd('\\', '"', '\'', ')', ',', ']')

    private fun hostOf(url: String): String? = try {
        java.net.URI(url).host
    } catch (_: Exception) {
        null
    }

    private fun URIPath(url: String): String = try {
        java.net.URI(url).path.orEmpty()
    } catch (_: Exception) {
        url
    }
}
