package com.sduduzog.slimlauncher.news

import com.pradhul.forge.news.NewsPalette
import com.sduduzog.slimlauncher.icons.PackTheme

object NewsBridge {
    fun palette(theme: PackTheme): NewsPalette = NewsPalette(
        background = theme.background,
        backgroundEnd = theme.backgroundEnd,
        onBackground = theme.onBackground,
        accent = theme.accent,
        onAccent = theme.onAccent,
        darkSurface = theme.darkSurface
    )
}
