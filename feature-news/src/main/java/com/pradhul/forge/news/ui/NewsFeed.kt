package com.pradhul.forge.news.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pradhul.forge.news.FeedItem
import com.pradhul.forge.news.FeedUiState
import com.pradhul.forge.news.NewsCatalog
import com.pradhul.forge.news.NewsLogic
import com.pradhul.forge.news.NewsPalette
import com.pradhul.forge.news.NewsSettings
import kotlinx.coroutines.launch

@Composable
internal fun NewsFeed(
    palette: NewsPalette,
    settings: NewsSettings,
    state: FeedUiState,
    nowMs: Long,
    savedIds: Set<String>,
    onClose: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSaved: () -> Unit,
    onSelectTopic: (String) -> Unit,
    onAddTopic: () -> Unit,
    onOpen: (FeedItem) -> Unit,
    onToggleSave: (FeedItem) -> Unit
) {
    val motion = NewsMotion.enabled()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var pull by remember { mutableFloatStateOf(0f) }
    val pullPx = with(density) { 72.dp.toPx() }
    val nested = remember(state.refreshing) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (available.y < 0 && pull > 0f) {
                    pull = (pull + available.y).coerceAtLeast(0f)
                    return androidx.compose.ui.geometry.Offset(0f, available.y)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (available.y > 0 && !state.refreshing) {
                    pull = (pull + available.y * 0.45f).coerceAtMost(pullPx * 1.4f)
                    return androidx.compose.ui.geometry.Offset(0f, available.y)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull > pullPx && !state.refreshing) {
                    onRefresh()
                }
                pull = 0f
                return Velocity.Zero
            }
        }
    }
    val indicator = animateFloatAsState(
        targetValue = if (state.refreshing) 1f else (pull / pullPx).coerceIn(0f, 1f),
        animationSpec = NewsMotion.tweenMs(NewsMotion.FAST_MS, motion),
        label = "pull"
    )
    Column(
        Modifier
            .fillMaxSize()
            .nestedScroll(nested)
    ) {
        FeedAppBar(
            palette = palette,
            nowMs = nowMs,
            onClose = onClose,
            onRefresh = onRefresh,
            onOpenSaved = onOpenSaved,
            onOpenSettings = onOpenSettings,
            refreshing = state.refreshing || state.loading
        )
        TopicRow(
            palette = palette,
            settings = settings,
            selected = settings.selectedTopic,
            onSelect = { id -> scope.launch { onSelectTopic(id) } },
            onAdd = onAddTopic
        )
        Box(Modifier.fillMaxSize()) {
            when {
                state.loading && state.items.isEmpty() -> SkeletonList(palette)
                state.items.isEmpty() -> EmptyFeed(palette, state.error, state.offline, onRefresh)
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.error != null) {
                        item {
                            Text(state.error, color = palette.muted.toCompose(), fontSize = 13.sp)
                        }
                    }
                    items(state.items, key = { it.id }) { item ->
                        StoryCard(
                            item = item,
                            palette = palette,
                            nowMs = nowMs,
                            saved = item.id in savedIds,
                            onOpen = { onOpen(item) },
                            onToggleSave = { onToggleSave(item) }
                        )
                    }
                }
            }
            PullOrb(palette, indicator.value, Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
        }
    }
}

@Composable
private fun FeedAppBar(
    palette: NewsPalette,
    nowMs: Long,
    onClose: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenSettings: () -> Unit,
    refreshing: Boolean
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "‹",
            color = palette.text.toCompose(),
            fontSize = 28.sp,
            modifier = Modifier
                .size(44.dp)
                .newsClickable(onClick = onClose)
                .semantics { contentDescription = "Back" }
                .padding(start = 8.dp, top = 4.dp)
        )
        Column(Modifier.weight(1f)) {
            Text("News", color = palette.text.toCompose(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
            Text(
                NewsLogic.dateSubtitle(nowMs),
                color = palette.text.toCompose().copy(alpha = 0.68f),
                fontSize = 13.sp
            )
        }
        IconHit("↻", "Refresh", palette, spinning = refreshing, onClick = onRefresh)
        IconHit(" bookmark ", "Saved stories", palette, glyph = "🔖", onClick = onOpenSaved)
        IconHit("⚙", "Settings", palette, onClick = onOpenSettings)
    }
}

@Composable
private fun IconHit(
    fallback: String,
    description: String,
    palette: NewsPalette,
    glyph: String = fallback,
    spinning: Boolean = false,
    onClick: () -> Unit
) {
    val motion = NewsMotion.enabled()
    val rot by animateFloatAsState(
        targetValue = if (spinning) 360f else 0f,
        animationSpec = NewsMotion.tweenMs(NewsMotion.SLOW_MS, motion),
        label = "spin"
    )
    Box(
        Modifier
            .size(44.dp)
            .newsClickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            glyph.trim(),
            color = palette.text.toCompose(),
            fontSize = 18.sp,
            modifier = Modifier.graphicsLayer { rotationZ = rot }
        )
    }
}

@Composable
private fun TopicRow(
    palette: NewsPalette,
    settings: NewsSettings,
    selected: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NewsCatalog.topics.forEach { chip ->
            TopicPill(chip.label, chip.id == selected, palette) { onSelect(chip.id) }
        }
        settings.topics.forEach { label ->
            val id = "user:${NewsLogic.sha1(label.lowercase()).take(8)}"
            TopicPill(label, id == selected, palette) { onSelect(id) }
        }
        Box(
            Modifier
                .size(32.dp)
                .dashedCircle(palette.muted.toCompose().copy(alpha = 0.7f))
                .newsClickable(onClick = onAdd)
                .semantics { contentDescription = "Add topic" },
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = palette.muted.toCompose(), fontSize = 16.sp)
        }
    }
}

@Composable
internal fun TopicPill(label: String, selected: Boolean, palette: NewsPalette, onClick: () -> Unit) {
    val bg = if (selected) palette.accent.toCompose() else palette.card.toCompose()
    val fg = if (selected) palette.onAccent.toCompose() else palette.text.toCompose()
    Box(
        Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(bg)
            .newsClickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun StoryCard(
    item: FeedItem,
    palette: NewsPalette,
    nowMs: Long,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit
) {
    val hasImage = !item.imageUrl.isNullOrBlank()
    FrostCard(palette, radius = if (hasImage) 24.dp else 22.dp, modifier = Modifier.fillMaxWidth().newsClickable(onClick = onOpen)) {
        Column {
            if (hasImage) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
            }
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LetterAvatar(item.sourceName, 20.dp, 6.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${item.sourceName} · ${NewsLogic.relativeTime(item.publishedAtMs, nowMs)}",
                        color = palette.muted.toCompose(),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (saved) "★" else "☆",
                        color = if (saved) palette.accent.toCompose() else palette.muted.toCompose(),
                        fontSize = 16.sp,
                        modifier = Modifier
                            .newsClickable(onClick = onToggleSave)
                            .semantics { contentDescription = if (saved) "Unsave" else "Save" }
                            .padding(4.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    item.title,
                    color = palette.text.toCompose(),
                    fontSize = if (hasImage) 18.sp else 16.5.sp,
                    lineHeight = if (hasImage) 24.sp else 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (hasImage && item.summary.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        item.summary,
                        color = palette.text.toCompose().copy(alpha = 0.70f),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PullOrb(palette: NewsPalette, amount: Float, modifier: Modifier) {
    if (amount <= 0.01f) return
    Box(
        modifier
            .size(44.dp)
            .graphicsLayer {
                alpha = amount
                scaleX = 0.7f + 0.3f * amount
                scaleY = 0.7f + 0.3f * amount
            }
            .clip(CircleShape)
            .background(palette.card.toCompose()),
        contentAlignment = Alignment.Center
    ) {
        Text("↻", color = palette.accent.toCompose(), fontSize = 18.sp)
    }
}

@Composable
private fun SkeletonList(palette: NewsPalette) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(4) {
            FrostCard(palette, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Box(Modifier.fillMaxWidth().height(140.dp).background(palette.muted.toCompose().copy(alpha = 0.12f)))
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.fillMaxWidth(0.4f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(palette.muted.toCompose().copy(alpha = 0.18f)))
                        Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).background(palette.muted.toCompose().copy(alpha = 0.22f)))
                        Box(Modifier.fillMaxWidth(0.7f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(palette.muted.toCompose().copy(alpha = 0.16f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFeed(palette: NewsPalette, error: String?, offline: Boolean, onRefresh: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            when {
                offline -> "You're offline"
                error != null -> error
                else -> "No stories yet"
            },
            color = palette.text.toCompose(),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (offline) "Showing saved cache when you have it." else "Pull to refresh, or check Sources in Settings.",
            color = palette.muted.toCompose(),
            fontSize = 14.sp
        )
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(palette.accent.toCompose())
                .newsClickable(onClick = onRefresh)
                .padding(horizontal = 22.dp, vertical = 10.dp)
        ) {
            Text("Try again", color = palette.onAccent.toCompose(), fontWeight = FontWeight.SemiBold)
        }
    }
}
