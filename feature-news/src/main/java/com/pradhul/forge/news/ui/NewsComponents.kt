package com.pradhul.forge.news.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pradhul.forge.news.NewsLogic
import com.pradhul.forge.news.NewsPalette

@Composable
internal fun FrostCard(
    palette: NewsPalette,
    radius: Dp = 24.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(palette.card.toCompose())
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(radius))
    ) { content() }
}

@Composable
internal fun LetterAvatar(name: String, size: Dp, radius: Dp, modifier: Modifier = Modifier) {
    val initials = remember(name) { NewsLogic.initials(name) }
    val colors = remember(name) { NewsLogic.avatarColors(name) }
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    listOf(Color(colors.first), Color(colors.second))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials,
            color = Color.White,
            fontSize = (size.value * 0.38f).sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

internal fun Modifier.dashedCircle(color: Color, width: Dp = 1.5.dp): Modifier =
    drawBehind {
        drawCircle(
            color = color,
            style = Stroke(
                width = width.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        )
    }

internal fun Modifier.dashedRect(color: Color, radius: Dp, width: Dp = 1.5.dp): Modifier =
    drawBehind {
        drawRoundRect(
            color = color,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
            style = Stroke(
                width = width.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )
        )
    }
