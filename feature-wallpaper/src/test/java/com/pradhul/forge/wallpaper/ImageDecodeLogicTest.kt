package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ImageDecodeLogicTest {
    @Test
    fun sampleSizeHalvesUntilMaxEdge() {
        assertThat(ImageDecodeLogic.sampleSize(400, 400, 4096)).isEqualTo(1)
        assertThat(ImageDecodeLogic.sampleSize(8192, 4096, 4096)).isEqualTo(2)
        assertThat(ImageDecodeLogic.sampleSize(20000, 10000, 4096)).isAtLeast(4)
    }

    @Test
    fun tooLargeUsesByteCap() {
        assertThat(ImageDecodeLogic.tooLarge(ImageDecodeLogic.MAX_BYTES)).isFalse()
        assertThat(ImageDecodeLogic.tooLarge(ImageDecodeLogic.MAX_BYTES + 1)).isTrue()
    }
}
