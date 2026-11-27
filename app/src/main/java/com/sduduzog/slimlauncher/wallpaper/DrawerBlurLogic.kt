package com.sduduzog.slimlauncher.wallpaper

import android.graphics.Bitmap
import kotlin.math.roundToInt

/**
 * Drawer blur without a second window.
 *
 * One path per drawer open, latched when it opens ([modeForOpen]):
 * 1. Cached wallpaper bitmap, pre-blurred with BoxBlur (stable layer).
 * 2. FLAG_BLUR_BEHIND on the home activity while the drawer is open
 *    (API 31+, isCrossWindowBlurEnabled) when there is no bitmap. Home
 *    chrome is hidden. Radius is 0 whenever the drawer is closed.
 * 3. WallpaperColors / dynamic-palette tinted frosted scrim.
 */
object DrawerBlurLogic {
    const val DEFAULT_BLUR_PERCENT = 50
    const val MAX_BLUR_DP = 24f
    const val MAX_BLUR_BEHIND_DP = 40f
    const val DOWNSAMPLE_MAX_EDGE = 96
    const val MIN_TINT = 0.08f
    const val MAX_TINT = 0.36f
    const val MIN_FALLBACK_SCRIM = 0.18f
    const val MAX_FALLBACK_SCRIM = 0.55f
    const val WINDOW_BLUR_SDK = 31
    const val ANIM_MS = 90

    enum class BackdropMode { LIVE_WINDOW, BITMAP, COLOR_SCRIM }

    fun clampPercent(value: Int): Int = value.coerceIn(0, 100)

    fun tintAlpha(blurPercent: Int): Float {
        val t = clampPercent(blurPercent) / 100f
        return MIN_TINT + (MAX_TINT - MIN_TINT) * t
    }

    fun tintArgb(seed: Int, blurPercent: Int): Int {
        val alpha = (tintAlpha(blurPercent) * 255f).roundToInt().coerceIn(0, 255)
        return (seed and 0x00FFFFFF) or (alpha shl 24)
    }

    fun blurRadiusPx(percent: Int, density: Float): Float {
        return MAX_BLUR_DP * density.coerceAtLeast(0.5f) * clampPercent(percent) / 100f
    }

    fun sampleBlurRadius(percent: Int): Int {
        return ((DOWNSAMPLE_MAX_EDGE / 8f) * clampPercent(percent) / 100f).roundToInt()
            .coerceAtLeast(if (percent > 0) 1 else 0)
    }

    fun downsampleSize(width: Int, height: Int, maxEdge: Int = DOWNSAMPLE_MAX_EDGE): Pair<Int, Int> {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val longest = maxOf(w, h).toFloat()
        if (longest <= maxEdge) return w to h
        val scale = maxEdge / longest
        return (w * scale).toInt().coerceAtLeast(1) to (h * scale).toInt().coerceAtLeast(1)
    }

    fun shouldUseWindowBlur(sdkInt: Int, crossWindowEnabled: Boolean): Boolean {
        return sdkInt >= WINDOW_BLUR_SDK && crossWindowEnabled
    }

    fun windowBlurRadiusPx(percent: Int, density: Float, crossWindowEnabled: Boolean, sdkInt: Int): Int {
        if (!shouldUseWindowBlur(sdkInt, crossWindowEnabled)) return 0
        return blurRadiusPx(percent, density).roundToInt().coerceAtLeast(if (percent > 0) 1 else 0)
    }

    fun needsBitmapFallback(sdkInt: Int, crossWindowEnabled: Boolean): Boolean {
        return !shouldUseWindowBlur(sdkInt, crossWindowEnabled)
    }

    fun blurBehindRadiusPx(percent: Int, density: Float, crossWindowEnabled: Boolean, sdkInt: Int): Int {
        if (!shouldUseWindowBlur(sdkInt, crossWindowEnabled)) return 0
        val clamped = clampPercent(percent)
        if (clamped <= 0) return 0
        return (MAX_BLUR_BEHIND_DP * density.coerceAtLeast(0.5f) * clamped / 100f)
            .roundToInt()
            .coerceAtLeast(1)
    }

    fun fallbackScrimAlpha(blurPercent: Int): Float {
        val t = clampPercent(blurPercent) / 100f
        return MIN_FALLBACK_SCRIM + (MAX_FALLBACK_SCRIM - MIN_FALLBACK_SCRIM) * t
    }

    fun fallbackScrimArgb(seed: Int, blurPercent: Int): Int {
        val alpha = (fallbackScrimAlpha(blurPercent) * 255f).roundToInt().coerceIn(0, 255)
        return (seed and 0x00FFFFFF) or (alpha shl 24)
    }

    fun backdropMode(
        sdkInt: Int,
        crossWindowEnabled: Boolean,
        hasBitmap: Boolean
    ): BackdropMode {
        if (shouldUseWindowBlur(sdkInt, crossWindowEnabled)) return BackdropMode.LIVE_WINDOW
        if (hasBitmap) return BackdropMode.BITMAP
        return BackdropMode.COLOR_SCRIM
    }

    /**
     * The one backdrop used for a whole drawer open, chosen when it opens and
     * kept until it closes. A prepared wallpaper bitmap wins (stable, no
     * window relayout); live window blur only when there is no bitmap.
     */
    fun modeForOpen(sdkInt: Int, crossWindowEnabled: Boolean, hasBitmap: Boolean, percent: Int): BackdropMode {
        if (clampPercent(percent) <= 0) return BackdropMode.COLOR_SCRIM
        if (hasBitmap) return BackdropMode.BITMAP
        if (shouldUseWindowBlur(sdkInt, crossWindowEnabled)) return BackdropMode.LIVE_WINDOW
        return BackdropMode.COLOR_SCRIM
    }

    /** True when [DrawerBlurWindow] must touch the window: only on a real change. */
    fun needsWindowUpdate(lastRadius: Int?, nextRadius: Int, force: Boolean = false): Boolean {
        return force || lastRadius != nextRadius
    }

    fun shouldApplyComposeBlur(hasPreblurredBitmap: Boolean): Boolean {
        return !hasPreblurredBitmap
    }

    fun shouldDrawBitmapBackdrop(mode: BackdropMode, hasBitmap: Boolean, percent: Int): Boolean {
        if (!hasBitmap || clampPercent(percent) <= 0) return false
        // Exactly one blur source per open: live window blur draws no bitmap
        // on top (that was a double blur), and the colour scrim has none.
        return mode == BackdropMode.BITMAP
    }

    /** Scrim over the backdrop: light tint over real blur, stronger frost without it. */
    fun scrimArgbFor(mode: BackdropMode, seed: Int, blurPercent: Int): Int {
        return if (mode == BackdropMode.COLOR_SCRIM && clampPercent(blurPercent) > 0) {
            fallbackScrimArgb(seed, blurPercent)
        } else {
            tintArgb(seed, blurPercent)
        }
    }

    /**
     * Keep the last prepared wallpaper while the incoming snapshot is null
     * or while the open/close animation is running, so Compose never swaps
     * between unblurred, missing, and blurred layers mid-fade.
     */
    fun pickStableBackdrop(
        incoming: Bitmap?,
        held: Bitmap?,
        animating: Boolean
    ): Bitmap? {
        if (incoming == null) return held
        if (held == null || !animating) return incoming
        return held
    }

    fun isBackdropAnimating(progress: Float): Boolean = progress > 0f && progress < 1f
}

object DrawerMotionLogic {
    const val ANIM_MS = DrawerBlurLogic.ANIM_MS
    const val OPEN_DISTANCE = 64f
    const val CLOSE_DISTANCE = 36f

    fun shouldOpenFromHomeSwipe(upDistance: Float, velocityX: Float, velocityY: Float): Boolean {
        return upDistance > OPEN_DISTANCE && kotlin.math.abs(velocityY) > kotlin.math.abs(velocityX)
    }

    fun shouldCloseFromDrawerSwipe(downDistance: Float, gridAtTop: Boolean): Boolean {
        return gridAtTop && downDistance > CLOSE_DISTANCE
    }

    fun backClosesDrawerOnly(drawerOpen: Boolean): Boolean = drawerOpen
}
