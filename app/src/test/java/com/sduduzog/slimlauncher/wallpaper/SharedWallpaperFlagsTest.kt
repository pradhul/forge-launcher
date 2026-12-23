package com.sduduzog.slimlauncher.wallpaper

import android.app.WallpaperManager
import android.os.Build
import com.google.common.truth.Truth.assertThat
import com.pradhul.forge.wallpaper.WallpaperApplyLogic
import com.pradhul.forge.wallpaper.WallpaperTarget
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class SharedWallpaperFlagsTest {
    @Test
    fun featureFlagsMatchWallpaperManager() {
        assertThat(WallpaperApplyLogic.FLAG_SYSTEM).isEqualTo(WallpaperManager.FLAG_SYSTEM)
        assertThat(WallpaperApplyLogic.FLAG_LOCK).isEqualTo(WallpaperManager.FLAG_LOCK)
        assertThat(WallpaperApplyLogic.flags(WallpaperTarget.BOTH, 29))
            .isEqualTo(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        assertThat(WallpaperApplyLogic.saveForgeCopy(WallpaperTarget.LOCK)).isFalse()
        assertThat(WallpaperApplyLogic.saveForgeCopy(WallpaperTarget.HOME)).isTrue()
    }
}
