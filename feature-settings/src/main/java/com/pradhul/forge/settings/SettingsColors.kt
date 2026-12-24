package com.pradhul.forge.settings

data class SettingsColors(
    val background: Int,
    val backgroundEnd: Int,
    val card: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val onAccent: Int,
    val error: Int = 0xFFFFB4AB.toInt()
) {
    companion object {
        val FALLBACK = SettingsColors(
            background = 0xFF1A1028.toInt(),
            backgroundEnd = 0xFF120818.toInt(),
            onAccent = 0xFF2A1248.toInt(),
            card = 0xE62A1A3C.toInt(),
            text = 0xFFF7F0FF.toInt(),
            muted = 0xB3F7F0FF.toInt(),
            accent = 0xFFD7C6FF.toInt()
        )
    }
}
