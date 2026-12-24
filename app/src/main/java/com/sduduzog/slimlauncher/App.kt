package com.sduduzog.slimlauncher

import android.app.Application
import com.pradhul.forge.news.NewsEntry
import com.pradhul.forge.wallpaper.NetworkStatus
import com.pradhul.forge.wallpaper.OverlayApp
import com.pradhul.forge.wallpaper.OverlayIconSpec
import com.pradhul.forge.wallpaper.OverlayLayout
import com.pradhul.forge.wallpaper.OverlaySnapshot
import com.pradhul.forge.wallpaper.ShareClock
import com.pradhul.forge.wallpaper.WallpaperEntry
import com.sduduzog.slimlauncher.diag.DebugLogStore
import com.sduduzog.slimlauncher.diag.ForgeStrictMode
import com.sduduzog.slimlauncher.diag.MainThreadStallWatchdog
import com.sduduzog.slimlauncher.icons.IconPreferences
import com.sduduzog.slimlauncher.market.MarketKinds
import com.sduduzog.slimlauncher.market.MarketQuoteScheduler
import com.sduduzog.slimlauncher.wallpaper.BingWallpaperScheduler
import com.sduduzog.slimlauncher.wallpaper.SharedWallpaperApplier
import com.sduduzog.slimlauncher.wallpaper.SharedWallpaperBindings
import com.sduduzog.slimlauncher.widgets.WidgetStore
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {

    @Inject
    lateinit var iconPreferences: IconPreferences

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            ForgeStrictMode.install()
        }
        super.onCreate()
        DebugLogStore.dumpStartup(this)
        MainThreadStallWatchdog.start(this)
        if (iconPreferences.bingWallpaperEnabled) {
            BingWallpaperScheduler.sync(this, iconPreferences)
        }
        val marketPlaced = WidgetStore(this).load().any { MarketKinds.isBuiltin(it.kind) }
        MarketQuoteScheduler.sync(this, marketPlaced)
        NewsEntry.schedule(this)
        bindSharedWallpaper()
    }

    private fun bindSharedWallpaper() {
        WallpaperEntry.bind(
            applier = { bitmap, target ->
                val bindings = EntryPointAccessors.fromApplication(
                    this,
                    SharedWallpaperBindings::class.java
                )
                SharedWallpaperApplier.apply(
                    context = this,
                    snapshotter = bindings.snapshotter(),
                    monitor = bindings.themeMonitor(),
                    bitmap = bitmap,
                    target = target
                )
            },
            overlay = {
                val bindings = EntryPointAccessors.fromApplication(
                    this,
                    SharedWallpaperBindings::class.java
                )
                val specs = bindings.baseDao().getAppsSync().map { app ->
                    OverlayIconSpec(
                        cell = app.sortingIndex,
                        label = app.appNickname ?: app.appName,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        userSerial = app.userSerial
                    )
                }
                val apps = OverlayLayout.bottomRow(specs).map { spec ->
                    if (spec == null) OverlayApp("")
                    else OverlayApp(
                        label = spec.label,
                        icon = runCatching {
                            bindings.iconResolver().resolveBitmap(
                                spec.packageName,
                                spec.activityName,
                                spec.userSerial
                            )
                        }.getOrNull()
                    )
                }
                OverlaySnapshot(
                    time = ShareClock.time(),
                    date = ShareClock.date(),
                    apps = apps
                )
            },
            network = { NetworkStatus.online(this) }
        )
    }
}
