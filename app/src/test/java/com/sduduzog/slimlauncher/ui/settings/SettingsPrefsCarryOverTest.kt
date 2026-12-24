package com.sduduzog.slimlauncher.ui.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.pradhul.forge.settings.SettingsLogic
import com.sduduzog.slimlauncher.icons.IconPreferences
import com.sduduzog.slimlauncher.icons.IconStyle
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class SettingsPrefsCarryOverTest {

    private fun prefs(): IconPreferences {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = context.getSharedPreferences("settings_carry_over", Context.MODE_PRIVATE)
        store.edit().clear().commit()
        return IconPreferences(store)
    }

    @Test
    fun emptyStoreKeepsExistingDefaults() {
        val prefs = prefs()
        assertThat(prefs.openKeyboardOnDrawer).isEqualTo(SettingsLogic.KEYBOARD_DEFAULT)
        assertThat(prefs.bingWallpaperEnabled).isEqualTo(SettingsLogic.BING_ENABLED_DEFAULT)
        assertThat(prefs.bingUnmeteredOnly).isEqualTo(SettingsLogic.BING_UNMETERED_DEFAULT)
        assertThat(prefs.wallpaperStyledIcons).isEqualTo(SettingsLogic.STYLED_ICONS_DEFAULT)
        assertThat(prefs.iconStyle.storageValue).isEqualTo(SettingsLogic.ICON_STYLE_DEFAULT)
        assertThat(prefs.wallpaperStyleStrength).isEqualTo(SettingsLogic.STYLE_STRENGTH_DEFAULT)
        assertThat(prefs.homeFadePercent).isEqualTo(SettingsLogic.HOME_FADE_DEFAULT)
        assertThat(prefs.drawerBlurPercent).isEqualTo(SettingsLogic.DRAWER_BLUR_DEFAULT)
        assertThat(prefs.bingUpdatedAtMillis).isEqualTo(0L)
        assertThat(prefs.iconsRestyledAtMillis).isEqualTo(0L)
    }

    @Test
    fun savedValuesCarryOverAndTimestampsStayAbsentUntilSet() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = context.getSharedPreferences("settings_saved", Context.MODE_PRIVATE)
        store.edit().clear()
            .putBoolean(IconPreferences.KEY_OPEN_KEYBOARD, false)
            .putBoolean(IconPreferences.KEY_BING_ENABLED, true)
            .putBoolean(IconPreferences.KEY_BING_UNMETERED, false)
            .putBoolean(IconPreferences.KEY_WALLPAPER_STYLED_ICONS, false)
            .putString(IconPreferences.KEY_ICON_STYLE, IconStyle.ARTISTIC.storageValue)
            .putFloat(IconPreferences.KEY_WALLPAPER_STYLE_STRENGTH, 0.4f)
            .putBoolean(IconPreferences.KEY_HOME_FADE_V44, true)
            .putInt(IconPreferences.KEY_HOME_FADE, 25)
            .putInt(IconPreferences.KEY_DRAWER_BLUR, 80)
            .commit()
        val prefs = IconPreferences(store)
        assertThat(prefs.openKeyboardOnDrawer).isFalse()
        assertThat(prefs.bingWallpaperEnabled).isTrue()
        assertThat(prefs.bingUnmeteredOnly).isFalse()
        assertThat(prefs.wallpaperStyledIcons).isFalse()
        assertThat(prefs.iconStyle).isEqualTo(IconStyle.ARTISTIC)
        assertThat(prefs.wallpaperStyleStrength).isEqualTo(0.4f)
        assertThat(prefs.homeFadePercent).isEqualTo(25)
        assertThat(prefs.drawerBlurPercent).isEqualTo(80)
        assertThat(prefs.bingUpdatedAtMillis).isEqualTo(0L)
        assertThat(prefs.iconsRestyledAtMillis).isEqualTo(0L)
        prefs.bingUpdatedAtMillis = 42L
        prefs.iconsRestyledAtMillis = 99L
        val reread = IconPreferences(store)
        assertThat(reread.bingUpdatedAtMillis).isEqualTo(42L)
        assertThat(reread.iconsRestyledAtMillis).isEqualTo(99L)
        assertThat(reread.openKeyboardOnDrawer).isFalse()
    }
}
