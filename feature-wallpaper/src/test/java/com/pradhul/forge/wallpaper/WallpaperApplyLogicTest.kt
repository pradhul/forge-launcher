package com.pradhul.forge.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WallpaperApplyLogicTest {
    @Test
    fun bothIsDefaultHomeAndLock() {
        assertThat(WallpaperTarget.BOTH.setsHome).isTrue()
        assertThat(WallpaperTarget.BOTH.setsLock).isTrue()
        assertThat(WallpaperApplyLogic.saveForgeCopy(WallpaperTarget.BOTH)).isTrue()
        assertThat(WallpaperApplyLogic.flags(WallpaperTarget.BOTH, 29))
            .isEqualTo(WallpaperApplyLogic.FLAG_SYSTEM or WallpaperApplyLogic.FLAG_LOCK)
    }

    @Test
    fun homeSavesForgeCopy() {
        assertThat(WallpaperApplyLogic.saveForgeCopy(WallpaperTarget.HOME)).isTrue()
        assertThat(WallpaperApplyLogic.flags(WallpaperTarget.HOME, 29))
            .isEqualTo(WallpaperApplyLogic.FLAG_SYSTEM)
        assertThat(WallpaperTarget.HOME.setsLock).isFalse()
    }

    @Test
    fun lockDoesNotSaveForgeCopy() {
        assertThat(WallpaperApplyLogic.saveForgeCopy(WallpaperTarget.LOCK)).isFalse()
        assertThat(WallpaperApplyLogic.flags(WallpaperTarget.LOCK, 29))
            .isEqualTo(WallpaperApplyLogic.FLAG_LOCK)
        assertThat(WallpaperTarget.LOCK.setsHome).isFalse()
    }

    @Test
    fun preNHasNoSeparateFlags() {
        assertThat(WallpaperApplyLogic.flags(WallpaperTarget.BOTH, 23)).isEqualTo(0)
        assertThat(WallpaperApplyLogic.flags(WallpaperTarget.LOCK, 23)).isEqualTo(0)
    }
}
