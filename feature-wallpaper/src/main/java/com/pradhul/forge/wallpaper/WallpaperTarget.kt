package com.pradhul.forge.wallpaper

enum class WallpaperTarget {
    HOME,
    LOCK,
    BOTH;

    val setsHome: Boolean get() = this == HOME || this == BOTH
    val setsLock: Boolean get() = this == LOCK || this == BOTH
}

object WallpaperApplyLogic {
    const val FLAG_SYSTEM = 1
    const val FLAG_LOCK = 2
    const val FLAGS_API = 24

    fun flags(target: WallpaperTarget, api: Int): Int {
        if (api < FLAGS_API) return 0
        var flags = 0
        if (target.setsHome) flags = flags or FLAG_SYSTEM
        if (target.setsLock) flags = flags or FLAG_LOCK
        return flags
    }

    /** Forge's cached copy drives home light/dark text. Lock-only must not write it. */
    fun saveForgeCopy(target: WallpaperTarget): Boolean = target.setsHome
}
