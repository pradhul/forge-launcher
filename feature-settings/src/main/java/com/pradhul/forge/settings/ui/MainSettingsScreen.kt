package com.pradhul.forge.settings.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.pradhul.forge.settings.GreyscaleDisplay
import com.pradhul.forge.settings.SettingsColors
import com.pradhul.forge.settings.SettingsLogic

data class MainSettingsState(
    val colors: SettingsColors = SettingsColors.FALLBACK,
    val wallpaperSummary: String = "",
    val iconsSummary: String = "",
    val homeAppCount: Int = 0,
    val openKeyboardOnDrawer: Boolean = SettingsLogic.KEYBOARD_DEFAULT,
    val drawerBlurPercent: Int = SettingsLogic.DRAWER_BLUR_DEFAULT,
    val greyscale: GreyscaleDisplay = GreyscaleDisplay.Off,
    val versionName: String = "1.0.0",
    val versionCode: Int = 0
)

@Composable
fun MainSettingsScreen(
    state: MainSettingsState,
    onBack: () -> Unit,
    onWallpaper: () -> Unit,
    onIcons: () -> Unit,
    onCustomiseApps: () -> Unit,
    onOpenKeyboardChange: (Boolean) -> Unit,
    onDrawerBlurChange: (Int) -> Unit,
    onNews: () -> Unit,
    onGreyscale: () -> Unit,
    onGreyscaleAllowAccess: () -> Unit,
    onAndroidSettings: () -> Unit,
    onDefaultHomeApp: () -> Unit,
    onAboutForge: () -> Unit,
    onCopyDebugLog: () -> Unit
) {
    val colors = state.colors
    SettingsScaffold(title = "Settings", colors = colors, onBack = onBack) {
        SettingsSection(title = "Appearance", colors = colors) {
            SettingsRow(
                colors = colors,
                title = "Wallpaper",
                description = state.wallpaperSummary,
                onClick = onWallpaper,
                leading = { LeadingIconTile(colors) { WallpaperGlyph(colors.accent.toCompose()) } },
                trailing = { Chevron(colors) }
            )
            SettingsDivider()
            SettingsRow(
                colors = colors,
                title = "Icons",
                description = state.iconsSummary,
                onClick = onIcons,
                leading = { LeadingIconTile(colors) { GridGlyph(colors.accent.toCompose()) } },
                trailing = { Chevron(colors) }
            )
        }
        SectionSpacer()
        SettingsSection(title = "Home & app drawer", colors = colors) {
            SettingsRow(
                colors = colors,
                title = "Customise apps",
                description = "Which apps appear on home",
                onClick = onCustomiseApps,
                contentDescription = "Customise apps, ${SettingsLogic.homeAppCountLabel(state.homeAppCount)}",
                leading = { LeadingIconTile(colors) { HomeGlyph(colors.accent.toCompose()) } },
                trailing = {
                    Text(
                        SettingsLogic.homeAppCountLabel(state.homeAppCount),
                        color = colors.text.toCompose().copy(alpha = 0.55f),
                        fontSize = 14.sp
                    )
                    Chevron(colors)
                }
            )
            SettingsDivider()
            SettingsSwitchRow(
                colors = colors,
                title = "Open keyboard when drawer opens",
                checked = state.openKeyboardOnDrawer,
                onCheckedChange = onOpenKeyboardChange
            )
            SettingsDivider()
            PercentSlider(
                colors = colors,
                label = "Drawer blur",
                percent = state.drawerBlurPercent,
                valueRange = SettingsLogic.DRAWER_BLUR_MIN.toFloat()..SettingsLogic.DRAWER_BLUR_MAX.toFloat(),
                onPercentChange = onDrawerBlurChange
            )
        }
        SectionSpacer()
        SettingsSection(title = "News", colors = colors) {
            SettingsRow(
                colors = colors,
                title = "News",
                description = "Sources & topics",
                onClick = onNews,
                leading = { LeadingIconTile(colors) { NewsGlyph(colors.accent.toCompose()) } },
                trailing = { Chevron(colors) }
            )
        }
        SectionSpacer()
        SettingsSection(title = "Display", colors = colors) {
            GreyscaleRow(
                colors = colors,
                status = state.greyscale,
                onToggle = onGreyscale,
                onAllowAccess = onGreyscaleAllowAccess
            )
        }
        SectionSpacer()
        SettingsSection(title = "Phone", colors = colors) {
            SettingsRow(
                colors = colors,
                title = "Android settings",
                onClick = onAndroidSettings,
                contentDescription = "Android settings, opens Android settings",
                leading = { LeadingIconTile(colors) { PhoneGlyph(colors.accent.toCompose()) } },
                trailing = { ExternalMark(colors) }
            )
            SettingsDivider()
            SettingsRow(
                colors = colors,
                title = "Default home app",
                onClick = onDefaultHomeApp,
                contentDescription = "Default home app, opens Android settings",
                leading = { LeadingIconTile(colors) { HomeGlyph(colors.accent.toCompose()) } },
                trailing = { ExternalMark(colors) }
            )
        }
        SectionSpacer()
        SettingsSection(title = "About", colors = colors) {
            SettingsRow(
                colors = colors,
                title = "About Forge",
                onClick = onAboutForge,
                leading = { LeadingIconTile(colors) { InfoGlyph(colors.accent.toCompose()) } },
                trailing = {
                    Text(
                        SettingsLogic.versionLabel(state.versionName, state.versionCode),
                        color = colors.text.toCompose().copy(alpha = 0.55f),
                        fontSize = 14.sp
                    )
                }
            )
            SettingsDivider()
            SettingsRow(
                colors = colors,
                title = "Copy debug log",
                onClick = onCopyDebugLog,
                leading = { LeadingIconTile(colors) { CopyGlyph(colors.accent.toCompose()) } }
            )
        }
    }
}
