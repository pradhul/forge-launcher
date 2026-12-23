package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PinterestRedirectsTest {
    @Test
    fun followsHttpsPinItToPin() {
        val hop = PinterestRedirects.resolve(
            "https://pin.it/AbC123",
            "https://www.pinterest.com/pin/555/sent/"
        )
        assertThat(hop).isEqualTo(
            PinterestRedirects.Hop.Next("https://www.pinterest.com/pin/555/sent/")
        )
    }

    @Test
    fun resolvesRelativeLocationOnPinterest() {
        val hop = PinterestRedirects.resolve(
            "https://pin.it/AbC123",
            "/pin/555/sent/"
        )
        assertThat(hop).isInstanceOf(PinterestRedirects.Hop.Next::class.java)
        assertThat((hop as PinterestRedirects.Hop.Next).url)
            .isEqualTo("https://pin.it/pin/555/sent/")
    }

    @Test
    fun rejectsRedirectOffPinterest() {
        val hop = PinterestRedirects.resolve(
            "https://pin.it/AbC123",
            "https://evil.example/pin/555"
        )
        assertThat(hop).isEqualTo(PinterestRedirects.Hop.Reject(WallpaperMessages.FETCH_FAILED))
    }

    @Test
    fun rejectsLookalikeRedirectHost() {
        val hop = PinterestRedirects.check("https://pinterest.com.evil.com/pin/1")
        assertThat(hop).isEqualTo(PinterestRedirects.Hop.Reject(WallpaperMessages.FETCH_FAILED))
    }

    @Test
    fun rejectsHttp() {
        val hop = PinterestRedirects.check("http://www.pinterest.com/pin/1")
        assertThat(hop).isEqualTo(PinterestRedirects.Hop.Reject(WallpaperMessages.FETCH_FAILED))
    }

    @Test
    fun rejectsMissingLocation() {
        val hop = PinterestRedirects.resolve("https://pin.it/x", null)
        assertThat(hop).isEqualTo(PinterestRedirects.Hop.Reject(WallpaperMessages.FETCH_FAILED))
    }
}
