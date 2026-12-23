package com.sduduzog.slimlauncher.wallpaper

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.sduduzog.slimlauncher.icons.IconPreferences
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class LauncherFadeLogicTest {

    @Test
    fun homeFadeScalesClockAndDockAlphas() {
        val seed = 0xFF102030.toInt()
        assertThat(WallpaperThemeLogic.homeClockScrim(seed, 100) ushr 24)
            .isEqualTo(WallpaperThemeLogic.HOME_CLOCK_ALPHA)
        assertThat(WallpaperThemeLogic.homeDockScrim(seed, 100) ushr 24)
            .isEqualTo(WallpaperThemeLogic.HOME_DOCK_ALPHA)
        assertThat(WallpaperThemeLogic.homeClockScrim(seed, 0) ushr 24).isEqualTo(0)
        assertThat(WallpaperThemeLogic.homeClockScrim(seed, 50) ushr 24)
            .isEqualTo(LauncherFadeLogic.scaleAlpha(WallpaperThemeLogic.HOME_CLOCK_ALPHA, 50))
        assertThat(LauncherFadeLogic.scaleAlpha(WallpaperThemeLogic.HOME_CLOCK_ALPHA, 50))
            .isGreaterThan(0)
    }

    @Test
    fun homeFadeDefaultIsZero() {
        assertThat(LauncherFadeLogic.DEFAULT_HOME_FADE).isEqualTo(0)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = context.getSharedPreferences("home_fade_default_test", Context.MODE_PRIVATE)
        store.edit().clear().commit()
        val prefs = IconPreferences(store)
        assertThat(prefs.homeFadePercent).isEqualTo(0)
    }

    @Test
    fun oldSavedHundredBecomesZeroOnce() {
        val absent = LauncherFadeLogic.resolveHomeFade(stored = null, migrated = false)
        assertThat(absent.percent).isEqualTo(0)
        assertThat(absent.markMigrated).isTrue()
        val hundred = LauncherFadeLogic.resolveHomeFade(stored = 100, migrated = false)
        assertThat(hundred.percent).isEqualTo(0)
        assertThat(hundred.writePercent).isEqualTo(0)
        val custom = LauncherFadeLogic.resolveHomeFade(stored = 40, migrated = false)
        assertThat(custom.percent).isEqualTo(40)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = context.getSharedPreferences("home_fade_migrate_test", Context.MODE_PRIVATE)
        store.edit().clear().putInt(IconPreferences.KEY_HOME_FADE, 100).commit()
        val prefs = IconPreferences(store)
        assertThat(prefs.homeFadePercent).isEqualTo(0)
        assertThat(store.getBoolean(IconPreferences.KEY_HOME_FADE_V44, false)).isTrue()
    }

    @Test
    fun laterUserChoiceIsKept() {
        val after = LauncherFadeLogic.resolveHomeFade(stored = 100, migrated = true)
        assertThat(after.percent).isEqualTo(100)
        assertThat(after.markMigrated).isFalse()

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = context.getSharedPreferences("home_fade_keep_test", Context.MODE_PRIVATE)
        store.edit().clear().commit()
        val prefs = IconPreferences(store)
        assertThat(prefs.homeFadePercent).isEqualTo(0)
        prefs.homeFadePercent = 100
        assertThat(IconPreferences(store).homeFadePercent).isEqualTo(100)
        prefs.homeFadePercent = 35
        assertThat(IconPreferences(store).homeFadePercent).isEqualTo(35)
    }

    @Test
    fun scrimPlacementHiddenWhenFadeOffAndExtendsWhenOn() {
        val off = LauncherFadeLogic.scrimPlacement(0, 80, 48)
        assertThat(off.visible).isFalse()
        val on = LauncherFadeLogic.scrimPlacement(40, 80, 48)
        assertThat(on.visible).isTrue()
        assertThat(on.topExtendPx).isEqualTo(80)
        assertThat(on.bottomExtendPx).isEqualTo(48)
    }

    @Test
    fun homeFadePersists() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = context.getSharedPreferences("home_fade_pref_test", Context.MODE_PRIVATE)
        store.edit().clear().commit()
        val prefs = IconPreferences(store)
        assertThat(prefs.homeFadePercent).isEqualTo(LauncherFadeLogic.DEFAULT_HOME_FADE)
        prefs.homeFadePercent = 35
        assertThat(IconPreferences(store).homeFadePercent).isEqualTo(35)
    }
}
