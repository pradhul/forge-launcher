package com.sduduzog.slimlauncher.wallpaper

import com.sduduzog.slimlauncher.icons.ContrastPicker
import kotlin.math.sqrt

/**
 * Per-area light/dark + shadow for home chrome. No Android types so unit tests
 * can drive it with synthetic pixels.
 *
 * Pixel access: Forge's cached wallpaper (and any bitmap the app can legally
 * read). Otherwise [WallpaperHints] from WallpaperColors. No storage permission.
 */
object HomeChromeLogic {
    const val LIGHT_TEXT = 0xFFF7F7F7.toInt()
    const val DARK_TEXT = 0xFF111111.toInt()
    const val LIGHT_SHADOW = 0x99000000.toInt()
    const val DARK_SHADOW = 0x66FFFFFF.toInt()
    const val ANALYZE_MAX_EDGE = 96
    private const val BRIGHT = 0.58
    private const val DARK = 0.38

    enum class Source { PIXELS, HINTS, FALLBACK, OVERRIDE }

    data class RectN(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    ) {
        fun isEmpty(): Boolean = right <= left || bottom <= top

        fun union(other: RectN): RectN {
            if (isEmpty()) return other
            if (other.isEmpty()) return this
            return RectN(
                left = minOf(left, other.left),
                top = minOf(top, other.top),
                right = maxOf(right, other.right),
                bottom = maxOf(bottom, other.bottom)
            )
        }
    }

    data class WallpaperPixels(
        val argb: IntArray,
        val width: Int,
        val height: Int
    )

    data class WallpaperHints(
        val primary: Int? = null,
        val supportsDarkText: Boolean? = null
    )

    data class Override(val color: Int)

    data class Layout(
        val screenWidth: Int,
        val screenHeight: Int,
        val statusBar: RectN,
        val clock: RectN,
        val menu: RectN,
        val labels: List<RectN>,
        val pageIndicator: RectN,
        val navBar: RectN
    )

    data class Paint(
        val color: Int,
        val shadowColor: Int,
        val shadowStrength: Float
    )

    data class Plan(
        val clock: Paint,
        val menu: Paint,
        val labels: List<Paint>,
        val pageIndicator: Paint,
        val lightSystemBarIcons: Boolean,
        val source: Source
    )

    data class AreaStats(
        val meanLuminance: Double,
        val variance: Double,
        val sampleCount: Int
    ) {
        val busy: Double
            get() = (sqrt(variance.coerceAtLeast(0.0)) / 0.35).coerceIn(0.0, 1.0)
        val midTone: Boolean
            get() = meanLuminance in DARK..BRIGHT
    }

    fun shouldOverride(explicitThemeSourceId: String?, legacyThemeId: Int): Boolean {
        if (explicitThemeSourceId == ThemeSource.FROM_ICON_PACK.id) return true
        return legacyThemeId != 0
    }

    fun plan(
        layout: Layout,
        pixels: WallpaperPixels?,
        hints: WallpaperHints?,
        override: Override?
    ): Plan {
        if (override != null) {
            val paint = paintFromTextColor(override.color, strength = 0.35f)
            return Plan(
                clock = paint,
                menu = paint,
                labels = layout.labels.map { paint }.ifEmpty { listOf(paint) },
                pageIndicator = paint,
                lightSystemBarIcons = isDarkText(paint.color),
                source = Source.OVERRIDE
            )
        }
        val cropped = pixels?.let { downsample(it) }
        if (cropped != null) {
            return planFromPixels(layout, cropped)
        }
        if (hints != null && (hints.supportsDarkText != null || hints.primary != null)) {
            val paint = paintFromHints(hints)
            return Plan(
                clock = paint,
                menu = paint,
                labels = layout.labels.map { paint }.ifEmpty { listOf(paint) },
                pageIndicator = paint,
                lightSystemBarIcons = isDarkText(paint.color),
                source = Source.HINTS
            )
        }
        val fallback = paintForStats(AreaStats(meanLuminance = 0.22, variance = 0.02, sampleCount = 0))
        return Plan(
            clock = fallback,
            menu = fallback,
            labels = layout.labels.map { fallback }.ifEmpty { listOf(fallback) },
            pageIndicator = fallback,
            lightSystemBarIcons = false,
            source = Source.FALLBACK
        )
    }

    fun shadowRadiusPx(strength: Float, density: Float): Float {
        return (2.4f + 6.2f * strength.coerceIn(0f, 1f)) * density
    }

    fun shadowDyPx(density: Float): Float = 1.1f * density

    fun visibleCrop(srcW: Int, srcH: Int, viewW: Int, viewH: Int): IntRect {
        if (srcW <= 0 || srcH <= 0 || viewW <= 0 || viewH <= 0) {
            return IntRect(0, 0, srcW.coerceAtLeast(0), srcH.coerceAtLeast(0))
        }
        val srcAspect = srcW.toFloat() / srcH
        val viewAspect = viewW.toFloat() / viewH
        return if (srcAspect > viewAspect) {
            val cropW = (srcH * viewAspect).toInt().coerceAtLeast(1)
            val left = ((srcW - cropW) / 2).coerceAtLeast(0)
            IntRect(left, 0, (left + cropW).coerceAtMost(srcW), srcH)
        } else {
            val cropH = (srcW / viewAspect).toInt().coerceAtLeast(1)
            val top = ((srcH - cropH) / 2).coerceAtLeast(0)
            IntRect(0, top, srcW, (top + cropH).coerceAtMost(srcH))
        }
    }

    fun downsample(src: WallpaperPixels, maxEdge: Int = ANALYZE_MAX_EDGE): WallpaperPixels {
        val longest = maxOf(src.width, src.height)
        if (longest <= maxEdge || src.width <= 0 || src.height <= 0) return src
        val scale = maxEdge.toFloat() / longest
        val w = (src.width * scale).toInt().coerceAtLeast(1)
        val h = (src.height * scale).toInt().coerceAtLeast(1)
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val sy = y * src.height / h
            for (x in 0 until w) {
                val sx = x * src.width / w
                out[y * w + x] = src.argb[sy * src.width + sx]
            }
        }
        return WallpaperPixels(out, w, h)
    }

    fun sample(pixels: WallpaperPixels, crop: IntRect, area: RectN): AreaStats {
        if (area.isEmpty() || crop.width() <= 0 || crop.height() <= 0) {
            return AreaStats(0.5, 0.0, 0)
        }
        val x0 = crop.left + (area.left.coerceIn(0f, 1f) * crop.width()).toInt()
        val x1 = crop.left + (area.right.coerceIn(0f, 1f) * crop.width()).toInt()
        val y0 = crop.top + (area.top.coerceIn(0f, 1f) * crop.height()).toInt()
        val y1 = crop.top + (area.bottom.coerceIn(0f, 1f) * crop.height()).toInt()
        val left = x0.coerceIn(0, pixels.width - 1)
        val right = x1.coerceIn(left + 1, pixels.width)
        val top = y0.coerceIn(0, pixels.height - 1)
        val bottom = y1.coerceIn(top + 1, pixels.height)
        val stepX = ((right - left) / 24).coerceAtLeast(1)
        val stepY = ((bottom - top) / 24).coerceAtLeast(1)
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        var y = top
        while (y < bottom) {
            var x = left
            val row = y * pixels.width
            while (x < right) {
                val lum = ContrastPicker.relativeLuminance(pixels.argb[row + x] or 0xFF000000.toInt())
                sum += lum
                sumSq += lum * lum
                n++
                x += stepX
            }
            y += stepY
        }
        if (n == 0) return AreaStats(0.5, 0.0, 0)
        val mean = sum / n
        val variance = (sumSq / n - mean * mean).coerceAtLeast(0.0)
        return AreaStats(mean, variance, n)
    }

    fun paintForStats(stats: AreaStats): Paint {
        val darkText = when {
            stats.meanLuminance >= BRIGHT -> true
            stats.meanLuminance <= DARK -> false
            else -> stats.meanLuminance >= 0.48
        }
        val strength = (0.22f +
            (if (stats.midTone) 0.42f else 0f) +
            (0.40f * stats.busy.toFloat()))
            .coerceIn(0.2f, 1f)
        return if (darkText) {
            Paint(DARK_TEXT, DARK_SHADOW, strength)
        } else {
            Paint(LIGHT_TEXT, LIGHT_SHADOW, strength)
        }
    }

    fun wallpaperId(cacheBytes: Long, cacheMtime: Long, primary: Int?, darkTextHint: Boolean?): String {
        return "$cacheBytes:$cacheMtime:${primary ?: 0}:${darkTextHint == true}"
    }

    fun layoutSignature(layout: Layout): String {
        fun q(value: Float) = (value.coerceIn(0f, 1f) * 40f).toInt()
        fun r(rect: RectN) = "${q(rect.left)},${q(rect.top)},${q(rect.right)},${q(rect.bottom)}"
        return buildString {
            append(layout.screenWidth).append('x').append(layout.screenHeight)
            append('|').append(r(layout.statusBar))
            append('|').append(r(layout.clock))
            append('|').append(r(layout.menu))
            append('|').append(r(layout.pageIndicator))
            append('|').append(r(layout.navBar))
            layout.labels.forEach { append('|').append(r(it)) }
        }
    }

    fun cacheKey(wallpaperId: String, layoutKey: String, overrideColor: Int?): String {
        return "$wallpaperId|$layoutKey|${overrideColor ?: 0}"
    }

    data class IntRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        fun width(): Int = (right - left).coerceAtLeast(0)
        fun height(): Int = (bottom - top).coerceAtLeast(0)
    }

    private fun planFromPixels(layout: Layout, pixels: WallpaperPixels): Plan {
        val crop = visibleCrop(pixels.width, pixels.height, layout.screenWidth, layout.screenHeight)
        val clock = paintForStats(sample(pixels, crop, layout.clock.union(layout.menu)))
        val menu = paintForStats(sample(pixels, crop, layout.menu.ifEmpty(layout.clock)))
        val labels = layout.labels.map { paintForStats(sample(pixels, crop, it)) }
            .ifEmpty { listOf(clock) }
        val page = paintForStats(sample(pixels, crop, layout.pageIndicator.ifEmpty(layout.navBar)))
        val bars = sample(pixels, crop, layout.statusBar).blend(sample(pixels, crop, layout.navBar))
        val barPaint = paintForStats(bars)
        return Plan(
            clock = clock,
            menu = menu,
            labels = labels,
            pageIndicator = page,
            lightSystemBarIcons = isDarkText(barPaint.color),
            source = Source.PIXELS
        )
    }

    private fun paintFromHints(hints: WallpaperHints): Paint {
        val darkText = when {
            hints.supportsDarkText == true -> true
            hints.supportsDarkText == false -> false
            hints.primary != null -> {
                ContrastPicker.relativeLuminance(hints.primary or 0xFF000000.toInt()) >= BRIGHT
            }
            else -> false
        }
        return if (darkText) {
            Paint(DARK_TEXT, DARK_SHADOW, 0.38f)
        } else {
            Paint(LIGHT_TEXT, LIGHT_SHADOW, 0.38f)
        }
    }

    private fun paintFromTextColor(color: Int, strength: Float): Paint {
        val shadow = if (isDarkText(color)) LIGHT_SHADOW else DARK_SHADOW
        return Paint(color or 0xFF000000.toInt(), shadow, strength)
    }

    private fun isDarkText(color: Int): Boolean {
        return ContrastPicker.relativeLuminance(color or 0xFF000000.toInt()) < 0.5
    }

    private fun RectN.ifEmpty(fallback: RectN): RectN = if (isEmpty()) fallback else this

    private fun AreaStats.blend(other: AreaStats): AreaStats {
        val n = sampleCount + other.sampleCount
        if (n == 0) return this
        val mean = (meanLuminance * sampleCount + other.meanLuminance * other.sampleCount) / n
        val variance = (variance * sampleCount + other.variance * other.sampleCount) / n
        return AreaStats(mean, variance, n)
    }
}
