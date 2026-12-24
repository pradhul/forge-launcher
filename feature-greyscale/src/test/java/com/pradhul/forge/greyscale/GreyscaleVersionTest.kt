package com.pradhul.forge.greyscale

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GreyscaleVersionTest {
    @Test
    fun versionIs101() {
        assertThat(Greyscale.VERSION).isEqualTo("1.0.1")
        assertThat(BuildConfig.GREYSCALE_VERSION).isEqualTo("1.0.1")
        assertThat(Greyscale.MIN_SDK).isEqualTo(35)
    }
}
