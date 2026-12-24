package com.pradhul.forge.news.ui

import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role

object NewsMotion {
    const val FAST_MS = 180
    const val MEDIUM_MS = 240
    const val SLOW_MS = 280
    const val PRESS_SCALE = 0.96f

    fun enabled(animatorDurationScale: Float): Boolean = animatorDurationScale > 0f

    fun springFloat(enabled: Boolean): AnimationSpec<Float> =
        if (enabled) spring(dampingRatio = 0.78f, stiffness = 800f) else snap()

    fun <T> tweenMs(base: Int, enabled: Boolean): FiniteAnimationSpec<T> =
        tween(if (enabled) base else 0)

    @Composable
    fun enabled(): Boolean {
        val context = LocalContext.current
        return remember(context) {
            val scale = runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                )
            }.getOrDefault(1f)
            enabled(scale)
        }
    }
}

@Composable
internal fun Modifier.newsClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val motion = NewsMotion.enabled()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && enabled && motion) NewsMotion.PRESS_SCALE else 1f,
        animationSpec = NewsMotion.springFloat(motion),
        label = "newsPress"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            role = role,
            interactionSource = interaction,
            indication = null,
            onClick = onClick
        )
}
