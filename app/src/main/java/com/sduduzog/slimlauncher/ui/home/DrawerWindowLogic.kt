package com.sduduzog.slimlauncher.ui.home

import android.view.View
import com.sduduzog.slimlauncher.wallpaper.DrawerBlurLogic
import com.sduduzog.slimlauncher.wallpaper.DrawerMotionLogic

/**
 * In-activity drawer overlay + IME rules.
 *
 * The drawer lives in the home activity window (softInputMode adjustResize).
 * There is no second Dialog/window. Overlay [View.GONE] when closed so a
 * full-screen ComposeView cannot eat home touches. IME is requested only
 * after the open animation, never awaited.
 */
object DrawerWindowLogic {
    fun shouldRequestIme(
        settingOn: Boolean,
        drawerVisible: Boolean,
        animationSettled: Boolean
    ): Boolean = settingOn && drawerVisible && animationSettled

    fun shouldHideIme(drawerVisible: Boolean): Boolean = !drawerVisible

    fun shouldRefreshInstalledOnOpen(): Boolean = false

    fun shouldRefreshBackdropOnOpen(): Boolean = false

    /**
     * Home icons/clock live in the same window as the drawer. A full-screen
     * blurred bitmap covers them; window blur and the colour scrim do not, so
     * hide home chrome for those modes.
     */
    fun shouldHideHomeChrome(
        drawerOpen: Boolean,
        mode: DrawerBlurLogic.BackdropMode = DrawerBlurLogic.BackdropMode.COLOR_SCRIM
    ): Boolean {
        return drawerOpen && mode != DrawerBlurLogic.BackdropMode.BITMAP
    }

    /**
     * Window blur radius percent for the home activity. Non-zero only while
     * the drawer (or widgets page) is open *and* its backdrop mode — latched
     * when it opened — is live window blur. Home at rest is always 0.
     */
    fun windowBlurPercent(
        drawerOpen: Boolean,
        drawerMode: DrawerBlurLogic.BackdropMode,
        widgetsOpen: Boolean,
        widgetsMode: DrawerBlurLogic.BackdropMode,
        percent: Int,
        newsOpen: Boolean = false,
        newsMode: DrawerBlurLogic.BackdropMode = DrawerBlurLogic.BackdropMode.COLOR_SCRIM
    ): Int {
        val clamped = DrawerBlurLogic.clampPercent(percent)
        if (clamped <= 0) return 0
        val live = DrawerBlurLogic.BackdropMode.LIVE_WINDOW
        val wants = (drawerOpen && drawerMode == live) ||
            (widgetsOpen && widgetsMode == live) ||
            (newsOpen && newsMode == live)
        return if (wants) clamped else 0
    }

    fun overlayViewVisible(drawerOpen: Boolean, closeAnimationPending: Boolean): Boolean {
        return drawerOpen || closeAnimationPending
    }

    fun overlayVisibility(visible: Boolean): Int {
        return if (visible) View.VISIBLE else View.GONE
    }

    fun homeChromeVisibility(visible: Boolean): Int {
        return if (visible) View.VISIBLE else View.INVISIBLE
    }

    fun shouldConsumeCloseScroll(
        availableY: Float,
        gridAtTop: Boolean,
        accumulatedDown: Float
    ): Boolean {
        if (!gridAtTop || availableY <= 0f) return false
        return accumulatedDown + availableY > DrawerMotionLogic.CLOSE_DISTANCE
    }
}
