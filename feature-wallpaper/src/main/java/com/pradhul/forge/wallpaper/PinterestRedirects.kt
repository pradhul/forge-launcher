package com.pradhul.forge.wallpaper

import java.net.URI

object PinterestRedirects {
    const val MAX_HOPS = 8

    sealed class Hop {
        data class Next(val url: String) : Hop()
        data class Reject(val message: String) : Hop()
    }

    fun resolve(currentUrl: String, location: String?): Hop {
        if (location.isNullOrBlank()) {
            return Hop.Reject(WallpaperMessages.FETCH_FAILED)
        }
        val next = try {
            URI(currentUrl).resolve(location.trim()).toString()
        } catch (_: Exception) {
            return Hop.Reject(WallpaperMessages.FETCH_FAILED)
        }
        return check(next)
    }

    fun check(url: String): Hop {
        val parsed = try {
            URI(url)
        } catch (_: Exception) {
            return Hop.Reject(WallpaperMessages.FETCH_FAILED)
        }
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "https") {
            return Hop.Reject(WallpaperMessages.FETCH_FAILED)
        }
        val host = parsed.host
        if (!PinterestHosts.allowed(host)) {
            return Hop.Reject(WallpaperMessages.FETCH_FAILED)
        }
        return Hop.Next(parsed.toString())
    }
}
