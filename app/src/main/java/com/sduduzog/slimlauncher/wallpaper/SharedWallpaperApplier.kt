package com.sduduzog.slimlauncher.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import com.pradhul.forge.wallpaper.WallpaperApplyLogic
import com.pradhul.forge.wallpaper.WallpaperTarget
import com.sduduzog.slimlauncher.data.BaseDao
import com.sduduzog.slimlauncher.icons.AppIconResolver
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Applies a cropped share-preview bitmap. Home/Both write Forge's cached
 * copy (the same file Bing uses) so v44 per-area chrome still works.
 * Lock-only does not touch that copy.
 */
object SharedWallpaperApplier {
    fun apply(
        context: Context,
        snapshotter: WallpaperSnapshotter,
        monitor: WallpaperThemeMonitor,
        bitmap: Bitmap,
        target: WallpaperTarget
    ) {
        val color = BingWallpaperApplier.ensureFullColor(bitmap)
        val saveCopy = WallpaperApplyLogic.saveForgeCopy(target)
        if (saveCopy) {
            WallpaperBitmapStore.saveTo(context, color)
            snapshotter.invalidate()
        }
        val manager = WallpaperManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            var flags = 0
            if (target.setsHome) flags = flags or WallpaperManager.FLAG_SYSTEM
            if (target.setsLock) flags = flags or WallpaperManager.FLAG_LOCK
            manager.setBitmap(color, null, true, flags)
        } else {
            @Suppress("DEPRECATION")
            manager.setBitmap(color)
        }
        if (saveCopy) {
            monitor.refreshFromSystem()
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SharedWallpaperBindings {
    fun baseDao(): BaseDao
    fun iconResolver(): AppIconResolver
    fun snapshotter(): WallpaperSnapshotter
    fun themeMonitor(): WallpaperThemeMonitor
}
