package com.pradhul.forge.news.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pradhul.forge.news.FeedItem
import com.pradhul.forge.news.NewsLogic
import com.pradhul.forge.news.NewsPalette
import kotlin.math.roundToInt

@Composable
internal fun NewsSaved(
    palette: NewsPalette,
    items: List<FeedItem>,
    nowMs: Long,
    onBack: () -> Unit,
    onOpen: (FeedItem) -> Unit,
    onRemove: (FeedItem) -> Unit,
    onBrowse: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹",
                color = palette.text.toCompose(),
                fontSize = 28.sp,
                modifier = Modifier.size(44.dp).newsClickable(onClick = onBack).padding(start = 8.dp, top = 4.dp)
            )
            Column {
                Text("Saved", color = palette.text.toCompose(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                Text(
                    "${items.size} saved · newest first",
                    color = palette.text.toCompose().copy(alpha = 0.68f),
                    fontSize = 13.sp
                )
            }
        }
        if (items.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Nothing saved yet", color = palette.text.toCompose(), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("Bookmark a story to read it offline.", color = palette.muted.toCompose(), fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.accent.toCompose())
                        .newsClickable(onClick = onBrowse)
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    Text("Browse News", color = palette.onAccent.toCompose(), fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    SavedRow(item, palette, nowMs, onOpen = { onOpen(item) }, onRemove = { onRemove(item) })
                }
            }
        }
    }
}

@Composable
private fun SavedRow(
    item: FeedItem,
    palette: NewsPalette,
    nowMs: Long,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    val density = LocalDensity.current
    val dismiss = with(density) { 96.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    val offset by animateFloatAsState(drag, label = "swipe")
    Box {
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.danger.toCompose().copy(alpha = 0.85f)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text("Remove", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.padding(end = 16.dp))
        }
        FrostCard(
            palette,
            radius = 22.dp,
            modifier = Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                .pointerInput(item.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (drag < -dismiss) onRemove()
                            drag = 0f
                        },
                        onHorizontalDrag = { _, dx ->
                            drag = (drag + dx).coerceAtMost(0f)
                        }
                    )
                }
                .newsClickable(onClick = onOpen)
        ) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LetterAvatar(item.sourceName, 18.dp, 5.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(item.sourceName, color = palette.muted.toCompose(), fontSize = 12.sp, maxLines = 1)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        item.title,
                        color = palette.text.toCompose(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Saved ${NewsLogic.relativeTime(item.savedAtMs ?: nowMs, nowMs)}",
                            color = palette.muted.toCompose(),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text("★", color = palette.accent.toCompose(), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
