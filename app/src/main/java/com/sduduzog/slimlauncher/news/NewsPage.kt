package com.sduduzog.slimlauncher.news

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.pradhul.forge.news.NewsBackHandler
import com.pradhul.forge.news.NewsEntry
import com.pradhul.forge.news.NewsRepository
import com.pradhul.forge.news.NewsThemeHolder
import com.sduduzog.slimlauncher.icons.PackTheme
import com.sduduzog.slimlauncher.widgets.PageSwipeLogic

/**
 * News overlay (swipe right from home). Compose page from :feature-news;
 * horizontal swipe left returns home.
 */
class NewsPage(
    activity: Activity,
    private val container: FrameLayout,
    private val onCloseRequested: () -> Unit
) {
    private val density = activity.resources.displayMetrics.density
    private val frame = PageFrame(activity)
    private val backdrop = ImageView(activity).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
    private val scrim = View(activity)
    private val compose = ComposeView(activity)
    val backHandler = NewsBackHandler()
    private val repo: NewsRepository = NewsEntry.repository(activity)
    private var palette by mutableStateOf(NewsThemeHolder.palette)

    init {
        container.removeAllViews()
        container.addView(frame, FrameLayout.LayoutParams(MATCH, MATCH))
        frame.addView(backdrop, FrameLayout.LayoutParams(MATCH, MATCH))
        frame.addView(scrim, FrameLayout.LayoutParams(MATCH, MATCH))
        compose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        frame.addView(compose, FrameLayout.LayoutParams(MATCH, MATCH))
        compose.setContent {
            NewsEntry.Page(
                palette = palette,
                repo = repo,
                onClose = onCloseRequested,
                backHandler = backHandler
            )
        }
    }

    fun applyTheme(theme: PackTheme, blurredWallpaper: Bitmap?) {
        val next = NewsBridge.palette(theme)
        NewsThemeHolder.palette = next
        palette = next
        backdrop.setImageBitmap(blurredWallpaper)
        backdrop.visibility = if (blurredWallpaper != null) View.VISIBLE else View.GONE
        scrim.setBackgroundColor(
            (theme.background and 0x00FFFFFF) or ((if (blurredWallpaper != null) 0x66 else 0xB3) shl 24)
        )
    }

    fun handleBack(): Boolean = backHandler.onBack()

    fun destroy() {
        container.removeAllViews()
    }

    private inner class PageFrame(context: android.content.Context) : FrameLayout(context) {
        private var downX = 0f
        private var downY = 0f
        private var stolen = false

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX; downY = ev.rawY; stolen = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (PageSwipeLogic.returnsHomeFromNews(ev.rawX - downX, ev.rawY - downY, density)) {
                        stolen = true
                        onCloseRequested()
                        return true
                    }
                }
            }
            return false
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                downX = event.rawX; downY = event.rawY
                return true
            }
            if (!stolen && event.actionMasked == MotionEvent.ACTION_MOVE &&
                PageSwipeLogic.returnsHomeFromNews(event.rawX - downX, event.rawY - downY, density)
            ) {
                stolen = true
                onCloseRequested()
            }
            return true
        }
    }

    companion object {
        private const val MATCH = FrameLayout.LayoutParams.MATCH_PARENT
    }
}
