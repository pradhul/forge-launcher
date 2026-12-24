package com.pradhul.forge.wallpaper

import android.graphics.Bitmap

fun interface WallpaperApplier {
    fun apply(bitmap: Bitmap, target: WallpaperTarget)
}

fun interface OverlayProvider {
    fun snapshot(): OverlaySnapshot
}

fun interface NetworkProbe {
    fun online(): Boolean
}

/**
 * Bindings from :app. The module does not import launcher classes.
 */
object WallpaperEntry {
    @Volatile
    var applier: WallpaperApplier = WallpaperApplier { _, _ ->
        error("wallpaper applier not bound")
    }

    @Volatile
    var overlay: OverlayProvider = OverlayProvider { OverlaySnapshot.empty() }

    @Volatile
    var network: NetworkProbe = NetworkProbe { true }

    @Volatile
    var http: PinHttp = OkHttpPinHttp()

    fun bind(
        applier: WallpaperApplier,
        overlay: OverlayProvider,
        network: NetworkProbe,
        http: PinHttp = OkHttpPinHttp()
    ) {
        this.applier = applier
        this.overlay = overlay
        this.network = network
        this.http = http
    }
}
