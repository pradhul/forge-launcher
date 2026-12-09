package com.sduduzog.slimlauncher.ui.home

import android.view.View
import com.google.common.truth.Truth.assertThat
import com.sduduzog.slimlauncher.wallpaper.DrawerBlurLogic
import org.junit.Test

class DrawerWindowLogicTest {

    @Test
    fun imeWaitsForOpenAnimationNotWindowFocus() {
        assertThat(
            DrawerWindowLogic.shouldRequestIme(true, true, animationSettled = false)
        ).isFalse()
        assertThat(
            DrawerWindowLogic.shouldRequestIme(true, true, animationSettled = true)
        ).isTrue()
        assertThat(
            DrawerWindowLogic.shouldRequestIme(true, false, animationSettled = true)
        ).isFalse()
        assertThat(
            DrawerWindowLogic.shouldRequestIme(false, true, animationSettled = true)
        ).isFalse()
    }

    @Test
    fun imeHidesWhenDrawerIsNotVisible() {
        assertThat(DrawerWindowLogic.shouldHideIme(drawerVisible = true)).isFalse()
        assertThat(DrawerWindowLogic.shouldHideIme(drawerVisible = false)).isTrue()
    }

    @Test
    fun openPathRendersFromCache() {
        assertThat(DrawerWindowLogic.shouldRefreshInstalledOnOpen()).isFalse()
        assertThat(DrawerWindowLogic.shouldRefreshBackdropOnOpen()).isFalse()
    }

    @Test
    fun overlayIsGoneWhenClosedAndVisibleWhileOpenOrClosing() {
        assertThat(DrawerWindowLogic.overlayViewVisible(true, false)).isTrue()
        assertThat(DrawerWindowLogic.overlayViewVisible(false, true)).isTrue()
        assertThat(DrawerWindowLogic.overlayViewVisible(false, false)).isFalse()
        assertThat(DrawerWindowLogic.overlayVisibility(true)).isEqualTo(View.VISIBLE)
        assertThat(DrawerWindowLogic.overlayVisibility(false)).isEqualTo(View.GONE)
    }

    @Test
    fun homeChromeHidesWhileDrawerOpen() {
        assertThat(DrawerWindowLogic.shouldHideHomeChrome(true)).isTrue()
        assertThat(DrawerWindowLogic.shouldHideHomeChrome(false)).isFalse()
        assertThat(
            DrawerWindowLogic.shouldHideHomeChrome(true, DrawerBlurLogic.BackdropMode.BITMAP)
        ).isFalse()
        assertThat(
            DrawerWindowLogic.shouldHideHomeChrome(true, DrawerBlurLogic.BackdropMode.LIVE_WINDOW)
        ).isTrue()
        assertThat(DrawerWindowLogic.homeChromeVisibility(true)).isEqualTo(View.VISIBLE)
        assertThat(DrawerWindowLogic.homeChromeVisibility(false)).isEqualTo(View.INVISIBLE)
    }

    @Test
    fun windowBlurOnlyWhileOpenInLiveModeAndSliderAboveZero() {
        val live = DrawerBlurLogic.BackdropMode.LIVE_WINDOW
        val bitmap = DrawerBlurLogic.BackdropMode.BITMAP
        val scrim = DrawerBlurLogic.BackdropMode.COLOR_SCRIM
        assertThat(DrawerWindowLogic.windowBlurPercent(true, live, false, scrim, 50)).isEqualTo(50)
        assertThat(DrawerWindowLogic.windowBlurPercent(true, live, false, scrim, 0)).isEqualTo(0)
        // Home at rest: never blurred, whatever the last open latched.
        assertThat(DrawerWindowLogic.windowBlurPercent(false, live, false, live, 80)).isEqualTo(0)
        // A prepared bitmap is the only backdrop: no window blur on top.
        assertThat(DrawerWindowLogic.windowBlurPercent(true, bitmap, false, scrim, 50)).isEqualTo(0)
        assertThat(DrawerWindowLogic.windowBlurPercent(true, scrim, false, scrim, 50)).isEqualTo(0)
        assertThat(DrawerWindowLogic.windowBlurPercent(false, scrim, true, live, 40)).isEqualTo(40)
        assertThat(DrawerWindowLogic.windowBlurPercent(false, scrim, false, scrim, 40, newsOpen = true, newsMode = live)).isEqualTo(40)
        assertThat(DrawerWindowLogic.windowBlurPercent(false, scrim, false, scrim, 40, newsOpen = true, newsMode = scrim)).isEqualTo(0)
        assertThat(DrawerWindowLogic.windowBlurPercent(true, live, false, scrim, 150)).isEqualTo(100)
    }

    @Test
    fun nestedScrollDoesNotConsumeSmallDownwardMoves() {
        assertThat(
            DrawerWindowLogic.shouldConsumeCloseScroll(30f, gridAtTop = true, accumulatedDown = 0f)
        ).isFalse()
        assertThat(
            DrawerWindowLogic.shouldConsumeCloseScroll(40f, gridAtTop = true, accumulatedDown = 50f)
        ).isTrue()
        assertThat(
            DrawerWindowLogic.shouldConsumeCloseScroll(200f, gridAtTop = false, accumulatedDown = 0f)
        ).isFalse()
    }
}
