package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WallpaperVersionTest {
    @Test
    fun versionIs100() {
        assertThat(Wallpaper.VERSION).isEqualTo("1.0.0")
        assertThat(BuildConfig.WALLPAPER_VERSION).isEqualTo("1.0.0")
    }
}
