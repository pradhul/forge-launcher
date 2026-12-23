package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PinterestLinksTest {
    @Test
    fun extractsPinFromSurroundingWords() {
        val text = "Look at this https://www.pinterest.com/pin/123456789/ sent from Pinterest"
        val link = PinterestLinks.extract(text)
        assertThat(link).isInstanceOf(PinterestLink.Pin::class.java)
        assertThat((link as PinterestLink.Pin).pinId).isEqualTo("123456789")
    }

    @Test
    fun extractsCountryAndSubdomainPins() {
        assertThat(
            (PinterestLinks.extract("https://in.pinterest.com/pin/42/") as PinterestLink.Pin).pinId
        ).isEqualTo("42")
        assertThat(
            (PinterestLinks.extract("https://pinterest.co.uk/pin/99/sent/") as PinterestLink.Pin).pinId
        ).isEqualTo("99")
        assertThat(
            (PinterestLinks.extract("https://pinterest.com.au/pin/abc-def-1") as PinterestLink.Pin).pinId
        ).isEqualTo("abc-def-1")
    }

    @Test
    fun extractsBarePinIt() {
        val link = PinterestLinks.extract("sent pin.it/AbC123x from the app")
        assertThat(link).isInstanceOf(PinterestLink.Short::class.java)
        assertThat((link as PinterestLink.Short).url).isEqualTo("https://pin.it/AbC123x")
    }

    @Test
    fun prefersPinOverBoardInSameText() {
        val text = "board https://www.pinterest.com/alice/travel/ and pin https://www.pinterest.com/pin/7/"
        val link = PinterestLinks.extract(text)
        assertThat(link).isInstanceOf(PinterestLink.Pin::class.java)
        assertThat((link as PinterestLink.Pin).pinId).isEqualTo("7")
    }

    @Test
    fun boardOrFeedWithoutPin() {
        assertThat(PinterestLinks.extract("https://www.pinterest.com/alice/travel/"))
            .isInstanceOf(PinterestLink.BoardOrFeed::class.java)
        assertThat(PinterestLinks.extract("https://www.pinterest.com/search/pins/?q=cats"))
            .isInstanceOf(PinterestLink.BoardOrFeed::class.java)
    }

    @Test
    fun noLink() {
        assertThat(PinterestLinks.extract("just a caption")).isNull()
        assertThat(PinterestLinks.extract("https://example.com/pin/1")).isNull()
        assertThat(PinterestLinks.extract(null)).isNull()
    }
}
