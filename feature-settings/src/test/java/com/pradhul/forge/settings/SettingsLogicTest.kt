package com.pradhul.forge.settings

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.TimeZone

class SettingsLogicTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    @Test
    fun wallpaperSummaryShowsBingAndFade() {
        assertThat(SettingsLogic.wallpaperSummary(true, 0))
            .isEqualTo("Daily Bing on · Home fade 0%")
        assertThat(SettingsLogic.wallpaperSummary(false, 40))
            .isEqualTo("Daily Bing off · Home fade 40%")
    }

    @Test
    fun iconsSummaryShowsStyleAndStyledFlag() {
        assertThat(SettingsLogic.iconsSummary("themed", true))
            .isEqualTo("Themed · Wallpaper-styled on")
        assertThat(SettingsLogic.iconsSummary("artistic", false))
            .isEqualTo("Artistic · Wallpaper-styled off")
    }

    @Test
    fun unknownStyleFallsBackToThemedLabel() {
        assertThat(SettingsLogic.iconsSummary("nope", true))
            .isEqualTo("Themed · Wallpaper-styled on")
        assertThat(SettingsLogic.resolveIconStyleId(null))
            .isEqualTo(SettingsLogic.ICON_STYLE_DEFAULT)
        assertThat(SettingsLogic.resolveIconStyleId("tinted")).isEqualTo("tinted")
    }

    @Test
    fun homeAppCountLabel() {
        assertThat(SettingsLogic.homeAppCountLabel(0)).isEqualTo("0 apps")
        assertThat(SettingsLogic.homeAppCountLabel(1)).isEqualTo("1 app")
        assertThat(SettingsLogic.homeAppCountLabel(12)).isEqualTo("12 apps")
    }

    @Test
    fun versionLabelUsesRealValues() {
        assertThat(SettingsLogic.versionLabel("1.0.0", 96)).isEqualTo("Version 1.0.0 (96)")
    }

    @Test
    fun sliderRangesMatchSavedPrefs() {
        assertThat(SettingsLogic.clampPercent(-4)).isEqualTo(0)
        assertThat(SettingsLogic.clampPercent(140)).isEqualTo(100)
        assertThat(SettingsLogic.HOME_FADE_DEFAULT).isEqualTo(0)
        assertThat(SettingsLogic.DRAWER_BLUR_DEFAULT).isEqualTo(50)
        assertThat(SettingsLogic.clampStrength(0.1f)).isEqualTo(0.2f)
        assertThat(SettingsLogic.clampStrength(1.4f)).isEqualTo(1f)
        assertThat(SettingsLogic.strengthToPercent(0.6f)).isEqualTo(60)
        assertThat(SettingsLogic.percentToStrength(60)).isEqualTo(0.6f)
        assertThat(SettingsLogic.STYLE_STRENGTH_DEFAULT).isEqualTo(0.7f)
    }

    @Test
    fun greyscaleStatusMapping() {
        assertThat(SettingsLogic.greyscalePill(GreyscaleDisplay.Off)).isEqualTo("Off")
        assertThat(SettingsLogic.greyscalePill(GreyscaleDisplay.On)).isEqualTo("On")
        assertThat(SettingsLogic.greyscalePill(GreyscaleDisplay.NeedsAccess)).isEqualTo("Needs access")
        assertThat(SettingsLogic.greyscalePill(GreyscaleDisplay.NeedsAndroid15))
            .isEqualTo("Needs Android 15")
        assertThat(SettingsLogic.greyscaleRowEnabled(GreyscaleDisplay.NeedsAndroid15)).isFalse()
        assertThat(SettingsLogic.greyscaleShowAllowAccess(GreyscaleDisplay.NeedsAccess)).isTrue()
        assertThat(SettingsLogic.greyscaleHint(GreyscaleDisplay.Off))
            .contains("Quick Tap")
        assertThat(SettingsLogic.greyscaleHint(GreyscaleDisplay.NeedsAccess))
            .contains("Do Not Disturb")
        assertThat(SettingsLogic.greyscaleHint(GreyscaleDisplay.NeedsAndroid15))
            .contains("Not available")
    }

    @Test
    fun bingTimestampHiddenUntilSaved() {
        val hidden = SettingsLogic.bingStatusLine(0L, null, 1_000L, utc)
        assertThat(hidden.text).isNull()
        assertThat(hidden.isError).isFalse()
    }

    @Test
    fun bingTimestampToday() {
        val now = 1_776_000_000_000L
        val at = now - 3_600_000L
        val line = SettingsLogic.bingStatusLine(at, "", now, utc)
        assertThat(line.isError).isFalse()
        assertThat(line.text).startsWith("Updated today,")
        assertThat(line.text).doesNotContain("Exception")
    }

    @Test
    fun restyleTimestampHiddenUntilSaved() {
        assertThat(SettingsLogic.restyleStatusLine(0L, 1_000L, utc)).isNull()
        val now = 1_776_000_000_000L
        val text = SettingsLogic.restyleStatusLine(now - 86_400_000L, now, utc)
        assertThat(text).startsWith("Last restyled yesterday,")
    }

    @Test
    fun bingErrorsArePlainWords() {
        assertThat(SettingsLogic.plainBingError("Unable to resolve host bing.com"))
            .isEqualTo("Couldn't update · No internet connection")
        assertThat(SettingsLogic.plainBingError("java.net.UnknownHostException: bing.com"))
            .isEqualTo("Couldn't update · No internet connection")
        assertThat(SettingsLogic.plainBingError("timeout"))
            .isEqualTo("Couldn't update · Timed out")
        assertThat(SettingsLogic.plainBingError("HTTP 503"))
            .isEqualTo("Couldn't update · Bing is unavailable")
        assertThat(SettingsLogic.plainBingError("Could not download Bing image"))
            .isEqualTo("Couldn't update · Couldn't download the photo")
        assertThat(SettingsLogic.plainBingError("weird boom"))
            .isEqualTo("Couldn't update · Something went wrong")
        assertThat(SettingsLogic.plainBingError("weird boom")).doesNotContain("boom")
        assertThat(SettingsLogic.plainBingError("")).isNull()
        assertThat(SettingsLogic.plainBingError(null)).isNull()
    }

    @Test
    fun bingErrorBeatsTimestamp() {
        val line = SettingsLogic.bingStatusLine(
            updatedAtMillis = 99L,
            lastError = "Unable to resolve host",
            nowMillis = 100L,
            timeZone = utc
        )
        assertThat(line.isError).isTrue()
        assertThat(line.text).isEqualTo("Couldn't update · No internet connection")
    }

    @Test
    fun restyleProgress() {
        assertThat(SettingsLogic.restyleProgressLabel(0, 64)).isEqualTo("0 of 64")
        assertThat(SettingsLogic.restyleCompletedCount(0)).isEqualTo(0)
        assertThat(SettingsLogic.restyleCompletedCount(27)).isEqualTo(27)
        assertThat(SettingsLogic.restyleProgressLabel(27, 64)).isEqualTo("27 of 64")
        assertThat(SettingsLogic.restyleProgressFraction(0, 64)).isEqualTo(0f)
        assertThat(SettingsLogic.restyleProgressFraction(27, 64)).isWithin(0.001f).of(27f / 64f)
        assertThat(SettingsLogic.restyleProgressFraction(0, 0)).isEqualTo(0f)
    }

    @Test
    fun bingChildrenStayUsableWhenDailyBingIsOff() {
        assertThat(
            SettingsLogic.bingChildEnabled(false, SettingsLogic.BING_REFRESH_INDEPENDENT)
        ).isTrue()
        assertThat(
            SettingsLogic.bingChildEnabled(false, SettingsLogic.BING_WIFI_INDEPENDENT)
        ).isTrue()
        assertThat(SettingsLogic.bingChildEnabled(false, false)).isFalse()
    }

    @Test
    fun restyleAndStrengthDisabledWhenStylingDoesNotApply() {
        assertThat(SettingsLogic.iconStylingApplies(false, "themed")).isFalse()
        assertThat(SettingsLogic.iconStylingApplies(true, "original")).isFalse()
        assertThat(SettingsLogic.iconStylingApplies(true, "themed")).isTrue()
        assertThat(SettingsLogic.strengthRowEnabled(false, "tinted")).isFalse()
        assertThat(SettingsLogic.strengthRowEnabled(true, "original")).isFalse()
        assertThat(SettingsLogic.strengthRowEnabled(true, "artistic")).isTrue()
        assertThat(SettingsLogic.restyleRowEnabled(false, "themed")).isFalse()
        assertThat(SettingsLogic.restyleRowEnabled(true, "original")).isFalse()
        assertThat(SettingsLogic.restyleRowEnabled(true, "themed")).isTrue()
        assertThat(SettingsLogic.restyleDisabledReason(false, "themed"))
            .isEqualTo("Turn on Wallpaper-styled icons first")
        assertThat(SettingsLogic.restyleDisabledReason(false, "original"))
            .isEqualTo("Turn on Wallpaper-styled icons first")
        assertThat(SettingsLogic.restyleDisabledReason(true, "original"))
            .isEqualTo("Not available with Original icons")
        assertThat(SettingsLogic.restyleDisabledReason(true, "themed")).isNull()
        assertThat(
            SettingsLogic.restyleStatusText(false, "themed", 99L, 100L)
        ).isEqualTo("Turn on Wallpaper-styled icons first")
    }

    @Test
    fun restyleTimestampOnlyAfterCompletedWallpaperRestyle() {
        assertThat(
            SettingsLogic.shouldRecordRestyleTimestamp(
                applyWhenDone = true,
                succeeded = 12,
                cancelled = false
            )
        ).isTrue()
        assertThat(
            SettingsLogic.shouldRecordRestyleTimestamp(
                applyWhenDone = false,
                succeeded = 12,
                cancelled = false
            )
        ).isFalse()
        assertThat(
            SettingsLogic.shouldRecordRestyleTimestamp(
                applyWhenDone = true,
                succeeded = 0,
                cancelled = false
            )
        ).isFalse()
        assertThat(
            SettingsLogic.shouldRecordRestyleTimestamp(
                applyWhenDone = true,
                succeeded = 12,
                cancelled = true
            )
        ).isFalse()
    }

    @Test
    fun lastQueuedIconStyleWins() {
        assertThat(SettingsLogic.shouldApplyQueuedStyle("themed", "themed")).isTrue()
        assertThat(SettingsLogic.shouldApplyQueuedStyle("themed", "original")).isFalse()
        assertThat(SettingsLogic.shouldApplyQueuedStyle("tinted", null)).isFalse()
    }

    @Test
    fun defaultsMatchExistingPreferenceDefaults() {
        assertThat(SettingsLogic.KEYBOARD_DEFAULT).isTrue()
        assertThat(SettingsLogic.BING_ENABLED_DEFAULT).isFalse()
        assertThat(SettingsLogic.BING_UNMETERED_DEFAULT).isTrue()
        assertThat(SettingsLogic.STYLED_ICONS_DEFAULT).isTrue()
        assertThat(SettingsLogic.ICON_STYLE_DEFAULT).isEqualTo("themed")
    }

    @Test
    fun overflowKeepsCurrentOrder() {
        assertThat(OverflowMenuLogic.destinations()).containsExactly(
            OverflowDestination.ApplyTheme,
            OverflowDestination.Icons,
            OverflowDestination.Wallpaper,
            OverflowDestination.Settings,
            OverflowDestination.About
        ).inOrder()
    }
}
