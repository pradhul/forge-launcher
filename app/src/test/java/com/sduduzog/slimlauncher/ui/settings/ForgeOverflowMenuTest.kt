package com.sduduzog.slimlauncher.ui.settings

import com.google.common.truth.Truth.assertThat
import com.pradhul.forge.settings.OverflowDestination
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class ForgeOverflowMenuTest {

    @Test
    fun keepsCurrentOrderAndMapsToNewScreens() {
        val entries = ForgeOverflowMenu.entries()
        assertThat(entries.map { it.destination }).containsExactly(
            OverflowDestination.ApplyTheme,
            OverflowDestination.Icons,
            OverflowDestination.Wallpaper,
            OverflowDestination.Settings,
            OverflowDestination.About
        ).inOrder()
        assertThat(entries.map { it.target }).containsExactly(
            OverflowTarget.ApplyThemeNow,
            OverflowTarget.IconsScreen,
            OverflowTarget.WallpaperScreen,
            OverflowTarget.MainSettings,
            OverflowTarget.AboutDialog
        ).inOrder()
    }

    @Test
    fun settingsScreensAreNotDuplicated() {
        val screens = ForgeOverflowMenu.entries().map { it.target }
        assertThat(screens).containsNoDuplicates()
    }
}
