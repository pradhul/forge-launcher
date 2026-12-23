package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OverlayLayoutTest {
    @Test
    fun bottomRowIsCells0to3LeftToRight() {
        val icons = listOf(
            OverlayIconSpec(0, "Phone", "p", "a", 0),
            OverlayIconSpec(2, "Maps", "m", "a", 0),
            OverlayIconSpec(5, "Above", "x", "a", 0)
        )
        val row = OverlayLayout.bottomRow(icons)
        assertThat(row.map { it?.label }).containsExactly("Phone", null, "Maps", null).inOrder()
    }
}
