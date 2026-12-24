package com.sduduzog.slimlauncher.wallpaper

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HomeChromeLogicTest {

    private val screen = HomeChromeLogic.Layout(
        screenWidth = 8,
        screenHeight = 16,
        statusBar = HomeChromeLogic.RectN(0f, 0f, 1f, 0.12f),
        clock = HomeChromeLogic.RectN(0.2f, 0.12f, 0.8f, 0.28f),
        menu = HomeChromeLogic.RectN(0.85f, 0.12f, 1f, 0.2f),
        labels = listOf(
            HomeChromeLogic.RectN(0.05f, 0.72f, 0.45f, 0.82f),
            HomeChromeLogic.RectN(0.55f, 0.72f, 0.95f, 0.82f)
        ),
        pageIndicator = HomeChromeLogic.RectN(0.4f, 0.88f, 0.6f, 0.92f),
        navBar = HomeChromeLogic.RectN(0f, 0.92f, 1f, 1f)
    )

    @Test
    fun brightAreaUsesDarkText() {
        val pixels = fill(8, 16, 0xFFF2F2F2.toInt())
        val plan = HomeChromeLogic.plan(screen, pixels, hints = null, override = null)
        assertThat(plan.source).isEqualTo(HomeChromeLogic.Source.PIXELS)
        assertThat(plan.clock.color).isEqualTo(HomeChromeLogic.DARK_TEXT)
        assertThat(plan.clock.shadowColor).isEqualTo(HomeChromeLogic.DARK_SHADOW)
        assertThat(plan.lightSystemBarIcons).isTrue()
        assertThat(plan.clock.shadowStrength).isLessThan(0.5f)
    }

    @Test
    fun darkAreaUsesLightText() {
        val pixels = fill(8, 16, 0xFF101010.toInt())
        val plan = HomeChromeLogic.plan(screen, pixels, hints = null, override = null)
        assertThat(plan.clock.color).isEqualTo(HomeChromeLogic.LIGHT_TEXT)
        assertThat(plan.clock.shadowColor).isEqualTo(HomeChromeLogic.LIGHT_SHADOW)
        assertThat(plan.lightSystemBarIcons).isFalse()
    }

    @Test
    fun midToneGetsStrongerShadowThanUniformDark() {
        val mid = fill(8, 16, 0xFFC4C4C4.toInt())
        val dark = fill(8, 16, 0xFF101010.toInt())
        val midPlan = HomeChromeLogic.plan(screen, mid, null, null)
        val darkPlan = HomeChromeLogic.plan(screen, dark, null, null)
        assertThat(midPlan.clock.shadowStrength).isGreaterThan(darkPlan.clock.shadowStrength)
        assertThat(midPlan.clock.shadowStrength).isGreaterThan(0.5f)
    }

    @Test
    fun busyAreaGetsStrongerShadowThanFlat() {
        val busy = checkerboard(8, 16)
        val flat = fill(8, 16, 0xFF101010.toInt())
        val busyPlan = HomeChromeLogic.plan(screen, busy, null, null)
        val flatPlan = HomeChromeLogic.plan(screen, flat, null, null)
        assertThat(busyPlan.clock.shadowStrength).isGreaterThan(flatPlan.clock.shadowStrength)
    }

    @Test
    fun mixedWallpaperAdjustsClockAndLabelsSeparately() {
        val pixels = splitVertical(8, 16, 0xFF101010.toInt(), 0xFFF5F5F5.toInt())
        val plan = HomeChromeLogic.plan(screen, pixels, null, null)
        assertThat(plan.clock.color).isEqualTo(HomeChromeLogic.LIGHT_TEXT)
        assertThat(plan.labels).isNotEmpty()
        plan.labels.forEach { label ->
            assertThat(label.color).isEqualTo(HomeChromeLogic.DARK_TEXT)
        }
    }

    @Test
    fun noPixelAccessUsesWallpaperHints() {
        val hints = HomeChromeLogic.WallpaperHints(
            primary = 0xFFE8E0D0.toInt(),
            supportsDarkText = true
        )
        val plan = HomeChromeLogic.plan(screen, pixels = null, hints = hints, override = null)
        assertThat(plan.source).isEqualTo(HomeChromeLogic.Source.HINTS)
        assertThat(plan.clock.color).isEqualTo(HomeChromeLogic.DARK_TEXT)
        assertThat(plan.labels).hasSize(screen.labels.size)
        assertThat(plan.lightSystemBarIcons).isTrue()
    }

    @Test
    fun noColoursFallsBackToLightText() {
        val plan = HomeChromeLogic.plan(screen, pixels = null, hints = null, override = null)
        assertThat(plan.source).isEqualTo(HomeChromeLogic.Source.FALLBACK)
        assertThat(plan.clock.color).isEqualTo(HomeChromeLogic.LIGHT_TEXT)
        assertThat(plan.lightSystemBarIcons).isFalse()
    }

    @Test
    fun userOverrideWinsOverPixels() {
        val pixels = fill(8, 16, 0xFF101010.toInt())
        val override = HomeChromeLogic.Override(0xFF112233.toInt())
        val plan = HomeChromeLogic.plan(screen, pixels, hints = null, override = override)
        assertThat(plan.source).isEqualTo(HomeChromeLogic.Source.OVERRIDE)
        assertThat(plan.clock.color).isEqualTo(0xFF112233.toInt())
        assertThat(plan.menu.color).isEqualTo(0xFF112233.toInt())
        plan.labels.forEach { assertThat(it.color).isEqualTo(0xFF112233.toInt()) }
    }

    @Test
    fun iconPackThemeAndLegacyThemeCountAsOverride() {
        assertThat(HomeChromeLogic.shouldOverride(ThemeSource.FROM_ICON_PACK.id, 0)).isTrue()
        assertThat(HomeChromeLogic.shouldOverride(null, 3)).isTrue()
        assertThat(HomeChromeLogic.shouldOverride(null, 0)).isFalse()
        assertThat(HomeChromeLogic.shouldOverride(ThemeSource.FROM_WALLPAPER.id, 0)).isFalse()
    }

    @Test
    fun centerCropKeepsVisibleSlice() {
        val wide = HomeChromeLogic.visibleCrop(20, 10, 10, 10)
        assertThat(wide.width()).isEqualTo(10)
        assertThat(wide.left).isEqualTo(5)
        val tall = HomeChromeLogic.visibleCrop(10, 20, 10, 10)
        assertThat(tall.height()).isEqualTo(10)
        assertThat(tall.top).isEqualTo(5)
    }

    @Test
    fun cacheKeyChangesWithWallpaperAndLayout() {
        val a = HomeChromeLogic.cacheKey(
            HomeChromeLogic.wallpaperId(10, 20, 0xFF112233.toInt(), true),
            HomeChromeLogic.layoutSignature(screen),
            overrideColor = null
        )
        val b = HomeChromeLogic.cacheKey(
            HomeChromeLogic.wallpaperId(11, 20, 0xFF112233.toInt(), true),
            HomeChromeLogic.layoutSignature(screen),
            overrideColor = null
        )
        assertThat(a).isNotEqualTo(b)
        val shifted = screen.copy(
            clock = HomeChromeLogic.RectN(0.2f, 0.40f, 0.8f, 0.56f)
        )
        val c = HomeChromeLogic.cacheKey(
            HomeChromeLogic.wallpaperId(10, 20, 0xFF112233.toInt(), true),
            HomeChromeLogic.layoutSignature(shifted),
            overrideColor = null
        )
        assertThat(a).isNotEqualTo(c)
    }

    @Test
    fun emptyRectUnionDoesNotStretchToOrigin() {
        val clock = HomeChromeLogic.RectN(0.2f, 0.12f, 0.8f, 0.28f)
        val empty = HomeChromeLogic.RectN(0f, 0f, 0f, 0f)
        val union = clock.union(empty)
        assertThat(union).isEqualTo(clock)
    }

    private fun fill(w: Int, h: Int, color: Int): HomeChromeLogic.WallpaperPixels {
        return HomeChromeLogic.WallpaperPixels(IntArray(w * h) { color }, w, h)
    }

    private fun checkerboard(w: Int, h: Int): HomeChromeLogic.WallpaperPixels {
        val argb = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                argb[y * w + x] = if ((x + y) % 2 == 0) 0xFF050505.toInt() else 0xFFFAFAFA.toInt()
            }
        }
        return HomeChromeLogic.WallpaperPixels(argb, w, h)
    }

    private fun splitVertical(w: Int, h: Int, top: Int, bottom: Int): HomeChromeLogic.WallpaperPixels {
        val argb = IntArray(w * h)
        val mid = h / 2
        for (y in 0 until h) {
            val color = if (y < mid) top else bottom
            for (x in 0 until w) argb[y * w + x] = color
        }
        return HomeChromeLogic.WallpaperPixels(argb, w, h)
    }
}
