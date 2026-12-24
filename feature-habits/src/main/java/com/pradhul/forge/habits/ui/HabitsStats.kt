package com.pradhul.forge.habits.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pradhul.forge.habits.DayDot
import com.pradhul.forge.habits.DotState
import com.pradhul.forge.habits.HabitLogic
import com.pradhul.forge.habits.HabitPalette
import com.pradhul.forge.habits.HabitSnapshot
import com.pradhul.forge.habits.HabitWeekRow
import com.pradhul.forge.habits.MonthBarDay
import com.pradhul.forge.habits.MonthHabitStat
import com.pradhul.forge.habits.MonthStats
import com.pradhul.forge.habits.WeekStats
import java.util.TimeZone
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val StatCol = 32.dp
private val DayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
internal fun StatsScreen(
    snapshot: HabitSnapshot,
    today: String,
    zone: TimeZone,
    palette: HabitPalette,
    weekMode: Boolean,
    onClose: () -> Unit,
    onWeekMode: (Boolean) -> Unit
) {
    val weeks = remember(snapshot, today, zone) { HabitLogic.weekPages(snapshot, today, zone) }
    val month = remember(snapshot, today, zone) { HabitLogic.monthStats(snapshot, today, zone) }
    val motion = HabitMotion.enabled()
    Column(Modifier.fillMaxSize()) {
        TopBar("Statistics", palette, onClose)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                WeekMonthToggle(weekMode, palette, onWeekMode)
            }
            AnimatedContent(
                targetState = weekMode,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (!motion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (targetState) {
                        (slideInHorizontally(tween(HabitMotion.MEDIUM_MS)) { -it / 8 } +
                            fadeIn(tween(HabitMotion.MEDIUM_MS))) togetherWith
                            (slideOutHorizontally(tween(HabitMotion.FAST_MS)) { it / 8 } +
                                fadeOut(tween(HabitMotion.FAST_MS)))
                    } else {
                        (slideInHorizontally(tween(HabitMotion.MEDIUM_MS)) { it / 8 } +
                            fadeIn(tween(HabitMotion.MEDIUM_MS))) togetherWith
                            (slideOutHorizontally(tween(HabitMotion.FAST_MS)) { -it / 8 } +
                                fadeOut(tween(HabitMotion.FAST_MS)))
                    }
                },
                label = "weekMonth"
            ) { weekSelected ->
                if (weekSelected) {
                    WeekPager(weeks, palette)
                } else {
                    MonthPane(month, palette)
                }
            }
        }
    }
}

@Composable
private fun WeekPager(weeks: List<WeekStats>, palette: HabitPalette) {
    val motion = HabitMotion.enabled()
    val pagerState = rememberPagerState(initialPage = 0) { weeks.size.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()
    fun goTo(page: Int) {
        val target = page.coerceIn(0, weeks.lastIndex)
        scope.launch {
            if (motion) pagerState.animateScrollToPage(target, animationSpec = tween(HabitMotion.MEDIUM_MS))
            else pagerState.scrollToPage(target)
        }
    }
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 0
    ) { page ->
        val week = weeks[page]
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WeekCard(
                week = week,
                palette = palette,
                canGoOlder = page < weeks.lastIndex,
                canGoNewer = page > 0,
                onOlder = { goTo(page + 1) },
                onNewer = { goTo(page - 1) }
            )
            WeekGrid(week, palette)
            WeekPageDots(count = weeks.size, selected = pagerState.currentPage, palette = palette)
            Text(
                "Swipe for earlier weeks · up to 3 weeks back",
                color = palette.muted.toCompose(),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun MonthPane(month: MonthStats, palette: HabitPalette) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MonthSummaryCard(month, palette)
        MonthBarCard(month, palette)
        MonthByHabitCard(month, palette)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun WeekMonthToggle(weekMode: Boolean, palette: HabitPalette, onWeekMode: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card.toCompose())
            .padding(4.dp)
    ) {
        Segment("✓  Week", weekMode, palette, Modifier.weight(1f)) { onWeekMode(true) }
        Segment("Month", !weekMode, palette, Modifier.weight(1f)) { onWeekMode(false) }
    }
}

@Composable
private fun Segment(label: String, selected: Boolean, palette: HabitPalette, modifier: Modifier, onClick: () -> Unit) {
    val motion = HabitMotion.enabled()
    val bg by animateColorAsState(
        targetValue = if (selected) palette.accent.toCompose().copy(alpha = 0.35f) else Color.Transparent,
        animationSpec = HabitMotion.tweenMs(HabitMotion.FAST_MS, motion),
        label = "segBg"
    )
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .habitClickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) palette.text.toCompose() else palette.muted.toCompose(),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun WeekCard(
    week: WeekStats,
    palette: HabitPalette,
    canGoOlder: Boolean,
    canGoNewer: Boolean,
    onOlder: () -> Unit,
    onNewer: () -> Unit
) {
    SummaryCard(
        percent = week.percent,
        dateLine = week.headline,
        palette = palette,
        points = week.points,
        comparisonLabel = week.comparisonLabel,
        currentStreak = week.currentStreak,
        bestStreak = week.bestStreak,
        dateLeading = {
            Chevron("‹", enabled = canGoNewer, palette = palette, description = "Later week", onClick = onNewer)
        },
        dateTrailing = {
            Chevron("›", enabled = canGoOlder, palette = palette, description = "Earlier week", onClick = onOlder)
        }
    )
}

@Composable
private fun MonthSummaryCard(month: MonthStats, palette: HabitPalette) {
    SummaryCard(
        percent = month.percent,
        dateLine = month.headline,
        palette = palette,
        points = null,
        comparisonLabel = null,
        currentStreak = month.currentStreak,
        bestStreak = month.bestStreak
    )
}

@Composable
private fun SummaryCard(
    percent: Int?,
    dateLine: String,
    palette: HabitPalette,
    points: Int?,
    comparisonLabel: String?,
    currentStreak: Int,
    bestStreak: Int,
    dateLeading: @Composable RowScope.() -> Unit = {},
    dateTrailing: @Composable RowScope.() -> Unit = {}
) {
    val motion = HabitMotion.enabled()
    val percentTarget = percent ?: 0
    val shownPercent by animateIntAsState(
        targetValue = percentTarget,
        animationSpec = if (motion) tween(HabitMotion.MEDIUM_MS) else snap(),
        label = "summaryPct"
    )
    val shownCurrent by animateIntAsState(
        targetValue = currentStreak,
        animationSpec = if (motion) tween(HabitMotion.MEDIUM_MS) else snap(),
        label = "currentStreak"
    )
    val shownBest by animateIntAsState(
        targetValue = bestStreak,
        animationSpec = if (motion) tween(HabitMotion.MEDIUM_MS) else snap(),
        label = "bestStreak"
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card.toCompose())
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                percent?.let { "$shownPercent%" } ?: "—",
                color = palette.text.toCompose(),
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (points != null) {
                val up = points >= 0
                val bg = if (up) palette.success.toCompose() else palette.danger.toCompose()
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${if (up) "▲" else "▼"} ${abs(points)} pts",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    comparisonLabel?.let {
                        Text(it, color = palette.muted.toCompose(), fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dateLeading()
            Text(
                dateLine,
                color = palette.muted.toCompose(),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            dateTrailing()
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Text("🔥  $shownCurrent days", color = palette.text.toCompose(), fontWeight = FontWeight.SemiBold)
                Text("Current streak", color = palette.muted.toCompose(), fontSize = 12.sp)
            }
            Column(Modifier.weight(1f)) {
                Text("🏆  $shownBest days", color = palette.text.toCompose(), fontWeight = FontWeight.SemiBold)
                Text("Best streak", color = palette.muted.toCompose(), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun Chevron(
    glyph: String,
    enabled: Boolean,
    palette: HabitPalette,
    description: String,
    onClick: () -> Unit
) {
    Text(
        glyph,
        color = palette.text.toCompose().copy(alpha = if (enabled) 1f else 0.28f),
        fontSize = 22.sp,
        modifier = Modifier
            .habitClickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun WeekGrid(week: WeekStats, palette: HabitPalette) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card.toCompose())
            .padding(16.dp)
    ) {
        WeekTableRow(
            name = { Spacer(Modifier.fillMaxWidth()) },
            day = { index ->
                Text(
                    DayLetters[index],
                    color = palette.muted.toCompose(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            },
            percent = {
                Text(
                    "%",
                    color = palette.muted.toCompose(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        )
        Spacer(Modifier.height(4.dp))
        week.rows.forEachIndexed { rowIndex, row ->
            WeekGridRow(row, palette, rowIndex)
        }
        if (week.rows.isEmpty()) {
            Text("No habits this week", color = palette.muted.toCompose(), fontSize = 14.sp)
        }
    }
}

@Composable
private fun WeekTableRow(
    name: @Composable RowScope.() -> Unit,
    day: @Composable (Int) -> Unit,
    percent: @Composable () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            content = name
        )
        (0..6).forEach { index ->
            Box(
                Modifier.width(StatCol).height(28.dp),
                contentAlignment = Alignment.Center
            ) { day(index) }
        }
        Box(
            Modifier.width(StatCol).height(28.dp),
            contentAlignment = Alignment.Center
        ) { percent() }
    }
}

@Composable
private fun WeekGridRow(row: HabitWeekRow, palette: HabitPalette, rowIndex: Int) {
    WeekTableRow(
        name = {
            Text(row.emoji, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                row.name,
                color = palette.text.toCompose(),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        },
        day = { col ->
            val dot = row.dots.getOrNull(col)
            if (dot != null) StaggerDot(dot, palette, index = rowIndex * 7 + col)
        },
        percent = {
            Text(
                "${row.percent}%",
                color = palette.muted.toCompose(),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    )
}

@Composable
private fun StaggerDot(dot: DayDot, palette: HabitPalette, index: Int) {
    val motion = HabitMotion.enabled()
    val appear = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(index, motion, dot.state) {
        if (motion) {
            appear.snapTo(0f)
            delay(HabitMotion.staggerDelayMs(index, true).toLong())
            appear.animateTo(1f, tween(HabitMotion.FAST_MS))
        } else {
            appear.snapTo(1f)
        }
    }
    val fill = when (dot.state) {
        DotState.DONE, DotState.TODAY_DONE -> palette.accent.toCompose()
        DotState.MISSED, DotState.TODAY_MISSED -> Color.Transparent
        DotState.EMPTY -> palette.muted.toCompose().copy(alpha = 0.10f)
        DotState.FUTURE -> palette.muted.toCompose().copy(alpha = 0.22f)
    }
    val border = when (dot.state) {
        DotState.TODAY_DONE, DotState.TODAY_MISSED -> palette.text.toCompose()
        DotState.MISSED -> palette.accent.toCompose().copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    Box(
        Modifier
            .size(14.dp)
            .graphicsLayer {
                scaleX = 0.65f + 0.35f * appear.value
                scaleY = 0.65f + 0.35f * appear.value
                alpha = appear.value
            }
            .clip(CircleShape)
            .background(fill)
            .then(if (border.alpha > 0f) Modifier.border(1.2.dp, border, CircleShape) else Modifier)
    )
}

@Composable
private fun WeekPageDots(count: Int, selected: Int, palette: HabitPalette) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (index == selected) 7.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (index == selected) palette.accent.toCompose()
                        else palette.muted.toCompose().copy(alpha = 0.35f)
                    )
            )
        }
    }
}

@Composable
private fun MonthBarCard(month: MonthStats, palette: HabitPalette) {
    val motion = HabitMotion.enabled()
    var growthTarget by remember(month.title) { mutableFloatStateOf(if (motion) 0f else 1f) }
    LaunchedEffect(month.title, motion) {
        growthTarget = 1f
    }
    val growth by animateFloatAsState(
        targetValue = growthTarget,
        animationSpec = if (motion) tween(HabitMotion.SLOW_MS) else snap(),
        label = "bars"
    )
    val accent = palette.accent.toCompose()
    val muted = palette.muted.toCompose()
    val text = palette.text.toCompose()
    val ticks = HabitLogic.yAxisTicks(month.habitScale)
    val axisDays = HabitLogic.monthAxisDays(month.days.size)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card.toCompose())
            .padding(16.dp)
    ) {
        Text(month.title, color = text, fontWeight = FontWeight.Bold)
        Text("Habits done each day", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.fillMaxWidth().height(168.dp)) {
            val left = 22.dp.toPx()
            val bottom = 22.dp.toPx()
            val top = 8.dp.toPx()
            val plotW = size.width - left
            val plotH = size.height - bottom - top
            val yMax = month.habitScale.coerceAtLeast(1).toFloat()
            val labelPaint = android.graphics.Paint().apply {
                color = muted.copy(alpha = 0.7f).toArgb()
                textSize = 9.sp.toPx()
                textAlign = android.graphics.Paint.Align.RIGHT
                isAntiAlias = true
            }
            ticks.forEach { tick ->
                val y = top + plotH * (1f - tick / yMax)
                drawLine(
                    color = muted.copy(alpha = 0.18f),
                    start = Offset(left, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    "$tick",
                    left - 4.dp.toPx(),
                    y + 3.dp.toPx(),
                    labelPaint
                )
            }
            val slot = plotW / month.days.size.coerceAtLeast(1)
            val barW = (slot * 0.62f).coerceAtLeast(2.dp.toPx())
            month.days.forEachIndexed { index, day ->
                val x = left + slot * index + (slot - barW) / 2f
                if (day.future) {
                    drawRoundRect(
                        color = muted.copy(alpha = 0.12f),
                        topLeft = Offset(x, top + plotH - 3.dp.toPx()),
                        size = Size(barW, 3.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                } else {
                    val h = (day.done / yMax) * plotH * growth
                    val y = top + plotH - h
                    val color = if (day.today) accent else accent.copy(alpha = 0.72f)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(barW, h.coerceAtLeast(if (day.done > 0) 2.dp.toPx() else 0f)),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                    if (day.today) {
                        drawRoundRect(
                            color = text,
                            topLeft = Offset(x, y),
                            size = Size(barW, h.coerceAtLeast(2.dp.toPx())),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 22.dp)) {
            month.days.forEach { day ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (day.dayOfMonth in axisDays) {
                        Text(
                            "${day.dayOfMonth}",
                            color = if (day.today) palette.text.toCompose() else palette.muted.toCompose(),
                            fontSize = 10.sp,
                            fontWeight = if (day.today) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthByHabitCard(month: MonthStats, palette: HabitPalette) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card.toCompose())
            .padding(16.dp)
    ) {
        Text("This month, by habit", color = palette.text.toCompose(), fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        month.byHabit.forEach { row ->
            MonthHabitRow(row, palette)
            Spacer(Modifier.height(12.dp))
        }
        if (month.byHabit.isEmpty()) {
            Text("No habits this month", color = palette.muted.toCompose(), fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            "Totals are days so far this month, or days since the habit was added.",
            color = palette.muted.toCompose(),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun MonthHabitRow(row: MonthHabitStat, palette: HabitPalette) {
    val motion = HabitMotion.enabled()
    val fraction = if (row.total <= 0) 0f else row.done.toFloat() / row.total
    val width by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (motion) tween(HabitMotion.MEDIUM_MS) else snap(),
        label = "habitBar"
    )
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(row.emoji, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                row.name,
                color = palette.text.toCompose(),
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${row.done} / ${row.total} days",
                color = palette.muted.toCompose(),
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(palette.muted.toCompose().copy(alpha = 0.18f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(width.coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.accent.toCompose())
            )
        }
    }
}
