package com.sduduzog.slimlauncher.wallpaper

import kotlin.math.roundToInt

object LauncherFadeLogic {
    const val DEFAULT_HOME_FADE = 0
    const val LEGACY_DEFAULT_HOME_FADE = 100
    const val DEFAULT_DRAWER_BLUR = DrawerBlurLogic.DEFAULT_BLUR_PERCENT
    const val MAX_BLUR_DP = DrawerBlurLogic.MAX_BLUR_DP

    fun clampPercent(value: Int): Int = value.coerceIn(0, 100)

    /**
     * v44: the old default of 100 was a full-strength tint. Treat an unset or
     * still-100 value as 0 once, then keep whatever the user sets afterwards.
     */
    fun resolveHomeFade(stored: Int?, migrated: Boolean): HomeFadeResolution {
        if (migrated) {
            return HomeFadeResolution(percent = clampPercent(stored ?: DEFAULT_HOME_FADE))
        }
        val current = stored ?: LEGACY_DEFAULT_HOME_FADE
        val next = if (current == LEGACY_DEFAULT_HOME_FADE) DEFAULT_HOME_FADE else clampPercent(current)
        return HomeFadeResolution(percent = next, writePercent = next, markMigrated = true)
    }

    data class HomeFadeResolution(
        val percent: Int,
        val writePercent: Int? = null,
        val markMigrated: Boolean = false
    )

    data class ScrimPlacement(
        val visible: Boolean,
        val topExtendPx: Int,
        val bottomExtendPx: Int
    )

    fun scrimPlacement(fadePercent: Int, statusBarPx: Int, navBarPx: Int): ScrimPlacement {
        if (clampPercent(fadePercent) <= 0) {
            return ScrimPlacement(visible = false, topExtendPx = 0, bottomExtendPx = 0)
        }
        return ScrimPlacement(
            visible = true,
            topExtendPx = statusBarPx.coerceAtLeast(0),
            bottomExtendPx = navBarPx.coerceAtLeast(0)
        )
    }

    fun scaleAlpha(baseAlpha: Int, percent: Int): Int {
        val scaled = baseAlpha * clampPercent(percent) / 100f
        return scaled.roundToInt().coerceIn(0, 255)
    }

    fun blurRadiusDp(percent: Int): Float {
        return DrawerBlurLogic.blurRadiusPx(percent, density = 1f)
    }
}

data class ChromeFadePrefs(
    val homeFadePercent: Int = LauncherFadeLogic.DEFAULT_HOME_FADE,
    val drawerBlurPercent: Int = LauncherFadeLogic.DEFAULT_DRAWER_BLUR
)
