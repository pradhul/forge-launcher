package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PinPageParserTest {
    @Test
    fun prefersListedOriginalOverOgImage() {
        val html = page(
            pinId = "555",
            og = "https://i.pinimg.com/736x/aa/bb/cc/thispin.jpg",
            extra = """
                {"id":"555","images":{
                  "orig":{"url":"https://i.pinimg.com/originals/aa/bb/cc/thispin.jpg","width":2360},
                  "736x":{"url":"https://i.pinimg.com/736x/aa/bb/cc/thispin.jpg","width":736}
                }}
            """.trimIndent()
        )
        val result = PinPageParser.parse(html, "https://www.pinterest.com/pin/555/")
        assertThat(result).isInstanceOf(PinPage.Image::class.java)
        assertThat((result as PinPage.Image).url)
            .isEqualTo("https://i.pinimg.com/originals/aa/bb/cc/thispin.jpg")
        assertThat(result.widthHint).isEqualTo(2360)
    }

    @Test
    fun fallsBackToOgImageWhenNoOriginalListed() {
        val html = page(
            pinId = "555",
            og = "https://i.pinimg.com/736x/aa/bb/cc/thispin.jpg",
            extra = ""
        )
        val result = PinPageParser.parse(html, "https://www.pinterest.com/pin/555/")
        assertThat((result as PinPage.Image).url)
            .isEqualTo("https://i.pinimg.com/736x/aa/bb/cc/thispin.jpg")
    }

    @Test
    fun doesNotPickRelatedPinsLargerOriginal() {
        val html = page(
            pinId = "555",
            og = "https://i.pinimg.com/736x/aa/bb/cc/thispin.jpg",
            extra = """
                {"id":"555","images":{"orig":{"url":"https://i.pinimg.com/originals/aa/bb/cc/thispin.jpg","width":1200}}}
                {"id":"999","images":{"orig":{"url":"https://i.pinimg.com/originals/dd/ee/ff/related.jpg","width":4000}}}
                <img src="https://i.pinimg.com/originals/dd/ee/ff/related.jpg"/>
            """.trimIndent()
        )
        val result = PinPageParser.parse(html, "https://www.pinterest.com/pin/555/")
        assertThat((result as PinPage.Image).url)
            .isEqualTo("https://i.pinimg.com/originals/aa/bb/cc/thispin.jpg")
        assertThat(result.url).doesNotContain("related")
    }

    @Test
    fun videoWithoutPicture() {
        val html = """
            <html><head>
            <meta property="og:type" content="video.other"/>
            </head><body>video pin</body></html>
        """.trimIndent()
        val result = PinPageParser.parse(html, "https://www.pinterest.com/pin/1/")
        assertThat(result).isEqualTo(PinPage.Error(WallpaperMessages.VIDEO))
    }

    @Test
    fun videoWithOgImageUsesThePicture() {
        val html = """
            <html><head>
            <meta property="og:type" content="video.other"/>
            <meta property="og:image" content="https://i.pinimg.com/736x/aa/bb/cc/still.jpg"/>
            </head></html>
        """.trimIndent()
        val result = PinPageParser.parse(html, "https://www.pinterest.com/pin/1/")
        assertThat((result as PinPage.Image).url).contains("still.jpg")
    }

    @Test
    fun privateOrRemovedCopy() {
        val html = "<html><title>Sorry! This pin is no longer available.</title></html>"
        val result = PinPageParser.parse(html, "https://www.pinterest.com/pin/1/")
        assertThat(result).isEqualTo(PinPage.Error(WallpaperMessages.UNAVAILABLE))
    }

    @Test
    fun http404() {
        val result = PinPageParser.parse("<html></html>", "https://www.pinterest.com/pin/1/", 404)
        assertThat(result).isEqualTo(PinPage.Error(WallpaperMessages.UNAVAILABLE))
    }

    @Test
    fun refused() {
        assertThat(PinPageParser.parse("no", "https://www.pinterest.com/pin/1/", 403))
            .isEqualTo(PinPage.Error(WallpaperMessages.REFUSED))
        assertThat(PinPageParser.parse("no", "https://www.pinterest.com/pin/1/", 429))
            .isEqualTo(PinPage.Error(WallpaperMessages.REFUSED))
    }

    @Test
    fun boardUrlEvenIfHtmlHasPins() {
        val html = page(
            pinId = "555",
            og = "https://i.pinimg.com/736x/aa/bb/cc/thispin.jpg",
            extra = ""
        )
        val result = PinPageParser.parse(html, "https://www.pinterest.com/alice/travel/")
        assertThat(result).isEqualTo(PinPage.Error(WallpaperMessages.BOARD))
    }

    @Test
    fun sentPathIsStillAPin() {
        val html = page(
            pinId = "555",
            og = "https://i.pinimg.com/736x/aa/bb/cc/thispin.jpg",
            extra = ""
        )
        val result = PinPageParser.parse(html, "https://www.pinterest.com/pin/555/sent/")
        assertThat(result).isInstanceOf(PinPage.Image::class.java)
    }

    private fun page(pinId: String, og: String, extra: String): String = """
        <html><head>
        <meta property="og:type" content="pinterestapp:pin"/>
        <meta property="og:image" content="$og"/>
        <meta property="og:url" content="https://www.pinterest.com/pin/$pinId/"/>
        </head><body>$extra</body></html>
    """.trimIndent()
}
