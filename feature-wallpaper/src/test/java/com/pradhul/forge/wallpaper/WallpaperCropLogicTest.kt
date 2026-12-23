package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WallpaperCropLogicTest {
    @Test
    fun coverFillsTheView() {
        val crop = CropWindow.cover(1000, 2000, 1080, 2400)
        val min = CropWindow.minScale(1000, 2000, 1080, 2400)
        assertThat(crop.scale).isEqualTo(min)
        assertThat(min).isGreaterThan(1f)
        val scaledW = 1000 * crop.scale
        val scaledH = 2000 * crop.scale
        assertThat(scaledW).isAtLeast(1080f - 0.5f)
        assertThat(scaledH).isAtLeast(2400f - 0.5f)
        assertThat(crop.offsetX).isAtMost(0f)
        assertThat(crop.offsetY).isAtMost(0f)
        assertThat(crop.offsetX + scaledW).isAtLeast(1080f - 0.5f)
        assertThat(crop.offsetY + scaledH).isAtLeast(2400f - 0.5f)
    }

    @Test
    fun panCannotLeaveEmptyEdges() {
        val crop = CropWindow.cover(2000, 2000, 1000, 2000).pan(5000f, 5000f)
        assertThat(crop.offsetX).isAtMost(0f)
        assertThat(crop.offsetY).isAtMost(0f)
        assertThat(crop.offsetX + 2000 * crop.scale).isAtLeast(1000f)
        assertThat(crop.offsetY + 2000 * crop.scale).isAtLeast(2000f)
    }

    @Test
    fun zoomOutStopsAtCover() {
        val cover = CropWindow.cover(2000, 4000, 1000, 2000)
        val zoomedOut = cover.zoom(500f, 1000f, 0.1f)
        assertThat(zoomedOut.scale).isEqualTo(cover.minScale())
    }

    @Test
    fun sourceRectStaysInsideTheImage() {
        val crop = CropWindow.cover(800, 1200, 1080, 2400).pan(-40f, -80f)
        val rect = crop.sourceRect()
        assertThat(rect.left).isAtLeast(0)
        assertThat(rect.top).isAtLeast(0)
        assertThat(rect.left + rect.width).isAtMost(800)
        assertThat(rect.top + rect.height).isAtMost(1200)
        assertThat(rect.width).isGreaterThan(0)
        assertThat(rect.height).isGreaterThan(0)
    }

    @Test
    fun smallPictureNoteWhenUpscaling() {
        val small = CropWindow.cover(400, 800, 1080, 2400)
        assertThat(small.looksSoft()).isTrue()
        val large = CropWindow.cover(4000, 8000, 1080, 2400)
        assertThat(large.looksSoft()).isFalse()
        val zoomed = large.zoom(540f, 1200f, 8f)
        assertThat(zoomed.looksSoft()).isTrue()
    }
}
