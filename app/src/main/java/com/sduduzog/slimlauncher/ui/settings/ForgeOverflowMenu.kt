package com.sduduzog.slimlauncher.ui.settings

import com.pradhul.forge.settings.OverflowDestination
import com.pradhul.forge.settings.OverflowMenuLogic
import com.sduduzog.slimlauncher.R

enum class OverflowTarget {
    ApplyThemeNow,
    IconsScreen,
    WallpaperScreen,
    MainSettings,
    AboutDialog
}

data class OverflowMenuEntry(
    val destination: OverflowDestination,
    val target: OverflowTarget,
    val titleRes: Int,
    val descriptionRes: Int
)

object ForgeOverflowMenu {
    fun entries(): List<OverflowMenuEntry> {
        return OverflowMenuLogic.destinations().map { dest ->
            when (dest) {
                OverflowDestination.ApplyTheme -> OverflowMenuEntry(
                    dest,
                    OverflowTarget.ApplyThemeNow,
                    R.string.menu_apply_theme,
                    R.string.menu_apply_theme_desc
                )
                OverflowDestination.Icons -> OverflowMenuEntry(
                    dest,
                    OverflowTarget.IconsScreen,
                    R.string.menu_icon_packs,
                    R.string.menu_icon_packs_desc
                )
                OverflowDestination.Wallpaper -> OverflowMenuEntry(
                    dest,
                    OverflowTarget.WallpaperScreen,
                    R.string.menu_wallpaper_theme,
                    R.string.menu_wallpaper_theme_desc
                )
                OverflowDestination.Settings -> OverflowMenuEntry(
                    dest,
                    OverflowTarget.MainSettings,
                    R.string.menu_launcher_settings,
                    R.string.menu_launcher_settings_desc
                )
                OverflowDestination.About -> OverflowMenuEntry(
                    dest,
                    OverflowTarget.AboutDialog,
                    R.string.menu_about,
                    R.string.menu_about_desc
                )
            }
        }
    }
}
