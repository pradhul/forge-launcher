package com.pradhul.forge.wallpaper

object ImageDecodeLogic {
    const val MAX_BYTES = 12L * 1024L * 1024L
    const val MAX_EDGE = 4096
    const val HTML_MAX_BYTES = 2L * 1024L * 1024L

    fun sampleSize(width: Int, height: Int, maxEdge: Int = MAX_EDGE): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        var w = width
        var h = height
        while (w > maxEdge || h > maxEdge) {
            sample *= 2
            w /= 2
            h /= 2
        }
        return sample
    }

    fun tooLarge(byteCount: Long, limit: Long = MAX_BYTES): Boolean =
        byteCount > limit
}
