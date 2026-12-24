package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ShareLoaderTest {
    private val okDecoder = ImageBytesDecoder { bytes ->
        if (bytes.isEmpty()) ImageCheck(false, WallpaperMessages.UNREADABLE)
        else ImageCheck(true)
    }

    @Test
    fun imageShareDoesNotFetch() {
        val http = RecordingHttp()
        val loader = ShareLoader(
            http = http,
            online = { true },
            uriBytes = UriBytes { "jpeg".toByteArray() },
            decoder = okDecoder
        )
        val result = loader.load(
            SharePayload("content://media/1", "https://www.pinterest.com/pin/1/", "image/jpeg")
        )
        assertThat(result).isInstanceOf(ShareLoad.Picture::class.java)
        assertThat((result as ShareLoad.Picture).fromImageShare).isTrue()
        assertThat(http.urls).isEmpty()
    }

    @Test
    fun fallsBackToPinWhenImageUnreadable() {
        val html = """
            <html><head>
            <meta property="og:image" content="https://i.pinimg.com/736x/aa/bb/cc/pin.jpg"/>
            <meta property="og:type" content="pinterestapp:pin"/>
            </head></html>
        """.trimIndent()
        val http = RecordingHttp(
            "https://www.pinterest.com/pin/1/" to html.toByteArray(),
            "https://i.pinimg.com/736x/aa/bb/cc/pin.jpg" to "jpeg-bytes".toByteArray()
        )
        val loader = ShareLoader(
            http = http,
            online = { true },
            uriBytes = UriBytes { ByteArray(0) },
            decoder = okDecoder
        )
        val result = loader.load(
            SharePayload("content://media/1", "https://www.pinterest.com/pin/1/", "image/jpeg")
        )
        assertThat(result).isInstanceOf(ShareLoad.Picture::class.java)
        assertThat((result as ShareLoad.Picture).fromImageShare).isFalse()
        assertThat(http.urls).contains("https://www.pinterest.com/pin/1/")
    }

    @Test
    fun textWithoutPinLink() {
        val loader = loader()
        val result = loader.load(SharePayload(null, "hello from a friend", "text/plain"))
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.NO_PIN_LINK))
    }

    @Test
    fun boardLink() {
        val loader = loader()
        val result = loader.load(
            SharePayload(null, "https://www.pinterest.com/alice/travel/", "text/plain")
        )
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.BOARD))
    }

    @Test
    fun noInternet() {
        val loader = ShareLoader(
            http = RecordingHttp(),
            online = { false },
            uriBytes = UriBytes { null },
            decoder = okDecoder
        )
        val result = loader.load(
            SharePayload(null, "https://www.pinterest.com/pin/1/", "text/plain")
        )
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.NO_INTERNET))
    }

    @Test
    fun refusedByPinterest() {
        val http = RecordingHttp()
        http.errors["https://www.pinterest.com/pin/1/"] = HttpStatusException(403)
        val loader = ShareLoader(
            http = http,
            online = { true },
            uriBytes = UriBytes { null },
            decoder = okDecoder
        )
        val result = loader.load(SharePayload(null, "https://www.pinterest.com/pin/1/", "text/plain"))
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.REFUSED))
    }

    @Test
    fun removedPin() {
        val http = RecordingHttp()
        http.errors["https://www.pinterest.com/pin/1/"] = HttpStatusException(404)
        val loader = ShareLoader(
            http = http,
            online = { true },
            uriBytes = UriBytes { null },
            decoder = okDecoder
        )
        val result = loader.load(SharePayload(null, "https://www.pinterest.com/pin/1/", "text/plain"))
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.UNAVAILABLE))
    }

    @Test
    fun unreadableImageShare() {
        val loader = ShareLoader(
            http = RecordingHttp(),
            online = { true },
            uriBytes = UriBytes { byteArrayOf(1, 2, 3) },
            decoder = ImageBytesDecoder { ImageCheck(false, WallpaperMessages.UNREADABLE) }
        )
        val result = loader.load(SharePayload("content://x", null, "image/png"))
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.UNREADABLE))
    }

    @Test
    fun hugeImage() {
        val huge = ByteArray(100)
        val loader = ShareLoader(
            http = RecordingHttp(),
            online = { true },
            uriBytes = UriBytes { huge },
            decoder = ImageBytesDecoder { ImageCheck(false, WallpaperMessages.TOO_LARGE) }
        )
        val result = loader.load(SharePayload("content://x", null, "image/jpeg"))
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.TOO_LARGE))
    }

    @Test
    fun emptyShare() {
        val result = loader().load(SharePayload(null, null, null))
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.EMPTY_SHARE))
    }

    @Test
    fun videoPin() {
        val html = """
            <html><head><meta property="og:type" content="video.other"/></head></html>
        """.trimIndent()
        val http = RecordingHttp("https://www.pinterest.com/pin/1/" to html.toByteArray())
        val loader = ShareLoader(
            http = http,
            online = { true },
            uriBytes = UriBytes { null },
            decoder = okDecoder
        )
        val result = loader.load(SharePayload(null, "https://www.pinterest.com/pin/1/", "text/plain"))
        assertThat(result).isEqualTo(ShareLoad.Failed(WallpaperMessages.VIDEO))
    }

    private fun loader() = ShareLoader(
        http = RecordingHttp(),
        online = { true },
        uriBytes = UriBytes { null },
        decoder = okDecoder
    )

    private class RecordingHttp(
        vararg pages: Pair<String, ByteArray>
    ) : PinHttp {
        val urls = mutableListOf<String>()
        val bodies = pages.toMap().toMutableMap()
        val errors = mutableMapOf<String, Exception>()

        override fun get(url: String, accept: String, maxBytes: Long): PinHttpResult {
            urls += url
            errors[url]?.let { throw it }
            val bytes = bodies[url] ?: error(WallpaperMessages.FETCH_FAILED)
            val type = if (accept.contains("image")) "image/jpeg" else "text/html"
            return PinHttpResult(200, url, bytes, type)
        }
    }
}
