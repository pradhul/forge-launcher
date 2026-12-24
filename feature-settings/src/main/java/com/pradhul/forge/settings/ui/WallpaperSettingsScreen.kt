package com.pradhul.forge.settings.ui

import androidx.compose.runtime.Composable
import com.pradhul.forge.settings.SettingsColors
import com.pradhul.forge.settings.SettingsLogic
import com.pradhul.forge.settings.StatusLine

data class WallpaperSettingsState(
    val colors: SettingsColors = SettingsColors.FALLBACK,
    val bingEnabled: Boolean = SettingsLogic.BING_ENABLED_DEFAULT,
    val unmeteredOnly: Boolean = SettingsLogic.BING_UNMETERED_DEFAULT,
    val homeFadePercent: Int = SettingsLogic.HOME_FADE_DEFAULT,
    val bingStatus: StatusLine = StatusLine.HIDDEN
)

@Composable
fun WallpaperSettingsScreen(
    state: WallpaperSettingsState,
    onBack: () -> Unit,
    onChoosePhoto: () -> Unit,
    onBingEnabled: (Boolean) -> Unit,
    onUnmeteredOnly: (Boolean) -> Unit,
    onRefreshBing: () -> Unit,
    onApplyTheme: () -> Unit,
    onHomeFadeChange: (Int) -> Unit
) {
    val colors = state.colors
    val wifiEnabled = SettingsLogic.bingChildEnabled(
        state.bingEnabled,
        SettingsLogic.BING_WIFI_INDEPENDENT
    )
    val refreshEnabled = SettingsLogic.bingChildEnabled(
        state.bingEnabled,
        SettingsLogic.BING_REFRESH_INDEPENDENT
    )
    SettingsScaffold(title = "Wallpaper", colors = colors, onBack = onBack) {
        SettingsSection(title = "Wallpaper image", colors = colors) {
            SettingsRow(
                colors = colors,
                title = "Choose a photo",
                onClick = onChoosePhoto,
                leading = { LeadingIconTile(colors) { PlusImageGlyph(colors.accent.toCompose()) } },
                trailing = { Chevron(colors) }
            )
            SettingsDivider()
            HintLine(
                colors = colors,
                text = "You can share a Pinterest pin or any picture to Forge to use it as your wallpaper."
            )
        }
        SectionSpacer()
        SettingsSection(title = "Daily Bing wallpaper", colors = colors) {
            SettingsSwitchRow(
                colors = colors,
                title = "Daily Bing wallpaper",
                description = "Set Bing's photo of the day automatically",
                checked = state.bingEnabled,
                onCheckedChange = onBingEnabled
            )
            DependentPanel(colors) {
                SettingsSwitchRow(
                    colors = colors,
                    title = "Wi-Fi only",
                    description = "Download the daily photo only on Wi-Fi",
                    checked = state.unmeteredOnly,
                    enabled = wifiEnabled,
                    compact = true,
                    onCheckedChange = onUnmeteredOnly
                )
                SettingsDivider(inset = true)
                StatusActionRow(
                    colors = colors,
                    title = "Refresh today's Bing photo",
                    status = if (state.bingStatus.isError) {
                        state.bingStatus.text
                    } else {
                        state.bingStatus.text
                    },
                    isError = state.bingStatus.isError,
                    enabled = refreshEnabled,
                    icon = { RefreshGlyph(colors.accent.toCompose()) },
                    onClick = onRefreshBing,
                    retry = state.bingStatus.isError
                )
            }
        }
        SectionSpacer()
        SettingsSection(title = "Theme & home", colors = colors) {
            SettingsRow(
                colors = colors,
                title = "Apply theme from wallpaper",
                description = "Restyle the launcher colours now",
                onClick = onApplyTheme,
                leading = { LeadingIconTile(colors) { PaletteGlyph(colors.accent.toCompose()) } }
            )
            SettingsDivider()
            PercentSlider(
                colors = colors,
                label = "Home fade",
                description = "How strongly the home tint sits on the wallpaper",
                percent = state.homeFadePercent,
                valueRange = SettingsLogic.HOME_FADE_MIN.toFloat()..SettingsLogic.HOME_FADE_MAX.toFloat(),
                onPercentChange = onHomeFadeChange
            )
        }
    }
}
