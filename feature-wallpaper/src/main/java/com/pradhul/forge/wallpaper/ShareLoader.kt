package com.pradhul.forge.wallpaper

sealed class ShareLoad {
    data class Picture(
        val bytes: ByteArray,
        val fromImageShare: Boolean
    ) : ShareLoad()
    data class Failed(val message: String) : ShareLoad()
}

fun interface UriBytes {
    fun read(uri: String): ByteArray?
}

fun interface ImageBytesDecoder {
    fun check(bytes: ByteArray): ImageCheck
}

data class ImageCheck(val ok: Boolean, val message: String = WallpaperMessages.UNREADABLE)

class ShareLoader(
    private val http: PinHttp,
    private val online: () -> Boolean,
    private val uriBytes: UriBytes,
    private val decoder: ImageBytesDecoder
) {
    fun load(payload: SharePayload): ShareLoad {
        return when (ShareIntentLogic.plan(payload)) {
            SharePlan.EMPTY -> ShareLoad.Failed(WallpaperMessages.EMPTY_SHARE)
            SharePlan.IMAGE -> loadImage(payload.imageUri!!)
            SharePlan.PIN -> loadPin(payload.text!!)
            SharePlan.IMAGE_THEN_PIN -> {
                when (val image = loadImage(payload.imageUri!!)) {
                    is ShareLoad.Picture -> image
                    is ShareLoad.Failed -> loadPin(payload.text!!)
                }
            }
        }
    }

    private fun loadImage(uri: String): ShareLoad {
        val bytes = try {
            uriBytes.read(uri)
        } catch (_: SecurityException) {
            return ShareLoad.Failed(WallpaperMessages.UNREADABLE)
        } catch (error: Exception) {
            val mapped = PinErrors.from(error)
            return ShareLoad.Failed(
                if (mapped == WallpaperMessages.FETCH_FAILED) WallpaperMessages.UNREADABLE else mapped
            )
        } ?: return ShareLoad.Failed(WallpaperMessages.UNREADABLE)
        if (ImageDecodeLogic.tooLarge(bytes.size.toLong())) {
            return ShareLoad.Failed(WallpaperMessages.TOO_LARGE)
        }
        val check = decoder.check(bytes)
        if (!check.ok) return ShareLoad.Failed(check.message)
        return ShareLoad.Picture(bytes, fromImageShare = true)
    }

    fun loadPin(text: String): ShareLoad {
        val link = PinterestLinks.extract(text)
            ?: return ShareLoad.Failed(WallpaperMessages.NO_PIN_LINK)
        if (link is PinterestLink.BoardOrFeed) {
            return ShareLoad.Failed(WallpaperMessages.BOARD)
        }
        if (!online()) return ShareLoad.Failed(WallpaperMessages.NO_INTERNET)
        val startUrl = when (link) {
            is PinterestLink.Pin -> link.url
            is PinterestLink.Short -> link.url
            is PinterestLink.BoardOrFeed -> return ShareLoad.Failed(WallpaperMessages.BOARD)
        }
        return try {
            fetchPin(startUrl)
        } catch (error: Throwable) {
            ShareLoad.Failed(PinErrors.from(error))
        }
    }

    private fun fetchPin(url: String): ShareLoad {
        val page = try {
            http.get(url, ACCEPT_HTML, ImageDecodeLogic.HTML_MAX_BYTES)
        } catch (error: HttpStatusException) {
            val html = error.body.toString(Charsets.UTF_8)
            if (html.isNotBlank()) {
                when (val parsed = PinPageParser.parse(html, error.url.ifBlank { url }, error.code)) {
                    is PinPage.Error -> return ShareLoad.Failed(parsed.message)
                    is PinPage.Image -> return downloadImage(parsed.url)
                }
            }
            return ShareLoad.Failed(PinErrors.forStatus(error.code))
        }
        val html = page.bytes.toString(Charsets.UTF_8)
        return when (val parsed = PinPageParser.parse(html, page.url, page.code)) {
            is PinPage.Error -> ShareLoad.Failed(parsed.message)
            is PinPage.Image -> downloadImage(parsed.url)
        }
    }

    private fun downloadImage(imageUrl: String): ShareLoad {
        when (val hop = PinterestRedirects.check(imageUrl)) {
            is PinterestRedirects.Hop.Reject -> return ShareLoad.Failed(hop.message)
            is PinterestRedirects.Hop.Next -> Unit
        }
        val image = http.get(imageUrl, ACCEPT_IMAGE, ImageDecodeLogic.MAX_BYTES)
        if (ImageDecodeLogic.tooLarge(image.bytes.size.toLong())) {
            return ShareLoad.Failed(WallpaperMessages.TOO_LARGE)
        }
        val type = image.contentType.orEmpty().lowercase()
        if (type.contains("text/html") || type.contains("text/plain")) {
            return ShareLoad.Failed(WallpaperMessages.UNREADABLE)
        }
        val check = decoder.check(image.bytes)
        if (!check.ok) return ShareLoad.Failed(check.message)
        return ShareLoad.Picture(image.bytes, fromImageShare = false)
    }

    companion object {
        const val ACCEPT_HTML = "text/html,application/xhtml+xml;q=0.9,*/*;q=0.5"
        const val ACCEPT_IMAGE = "image/jpeg,image/png,image/webp,image/*;q=0.8,*/*;q=0.4"
    }
}
