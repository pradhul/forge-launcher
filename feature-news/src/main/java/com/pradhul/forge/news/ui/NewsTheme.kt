package com.pradhul.forge.news.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.pradhul.forge.news.NewsPalette

val LocalNewsPalette = staticCompositionLocalOf { NewsPalette.FALLBACK }

fun Int.toCompose(): Color = Color(this)

@Composable
fun NewsTheme(palette: NewsPalette, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNewsPalette provides palette, content = content)
}
