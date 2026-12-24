package com.sduduzog.slimlauncher.ui.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.sduduzog.slimlauncher.icons.PackTheme

@Composable
fun ForgeTheme(
    theme: PackTheme = PackTheme.STOCK,
    translucent: Boolean = false,
    drawerScrim: Boolean = false,
    content: @Composable () -> Unit
) {
    val bgAlpha = when {
        drawerScrim -> 0f
        translucent -> 0.60f
        else -> 1f
    }
    val endAlpha = when {
        drawerScrim -> 0f
        translucent -> 0.40f
        else -> 1f
    }
    val background = Color(theme.background).copy(alpha = bgAlpha)
    val backgroundEnd = Color(theme.backgroundEnd).copy(alpha = endAlpha)
    val foreground = Color(theme.onBackground)
    val accent = Color(theme.accent)
    val onAccent = Color(theme.onAccent)
    val luminance =
        (0.299f * Color(theme.background).red) +
            (0.587f * Color(theme.background).green) +
            (0.114f * Color(theme.background).blue)
    val colors = remember(theme, translucent, drawerScrim) {
        val scheme = if (luminance < 0.5f) {
            darkColorScheme(
                background = background,
                surface = background,
                onBackground = foreground,
                onSurface = foreground,
                primary = accent,
                onPrimary = onAccent,
                outline = foreground.copy(alpha = 0.5f),
                secondary = accent,
                onSecondary = onAccent
            )
        } else {
            lightColorScheme(
                background = background,
                surface = background,
                onBackground = foreground,
                onSurface = foreground,
                primary = accent,
                onPrimary = onAccent,
                outline = foreground.copy(alpha = 0.5f),
                secondary = accent,
                onSecondary = onAccent
            )
        }
        scheme
    }
    MaterialTheme(colorScheme = colors, typography = MaterialTheme.typography) {
        CompositionLocalProvider(LocalContentColor provides foreground) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!drawerScrim) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(background, backgroundEnd)))
                    )
                }
                content()
            }
        }
    }
}
