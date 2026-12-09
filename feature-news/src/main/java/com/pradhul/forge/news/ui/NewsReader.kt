package com.pradhul.forge.news.ui

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pradhul.forge.news.ArticleBlock
import com.pradhul.forge.news.ArticleDoc
import com.pradhul.forge.news.FeedItem
import com.pradhul.forge.news.NewsLogic
import com.pradhul.forge.news.NewsPalette
import com.pradhul.forge.news.NewsRepository

@Composable
internal fun NewsReader(
    item: FeedItem,
    palette: NewsPalette,
    repo: NewsRepository,
    textScale: Float,
    saved: Boolean,
    nowMs: Long,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onShowTextSize: () -> Unit
) {
    val context = LocalContext.current
    var doc by remember(item.id) { mutableStateOf<ArticleDoc?>(null) }
    var loading by remember(item.id) { mutableStateOf(true) }
    LaunchedEffect(item.id) {
        loading = true
        val loaded = repo.article(item)
        if (NewsLogic.shouldFallbackToWeb(loaded)) {
            openOriginal(context, item.link)
            onBack()
            return@LaunchedEffect
        }
        doc = loaded
        loading = false
    }
    val scale = textScale
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReaderIcon("‹", "Back", palette, onBack)
            Spacer(Modifier.weight(1f))
            ReaderIcon("Aa", "Text size", palette, onShowTextSize)
            ReaderIcon(if (saved) "★" else "☆", if (saved) "Unsave" else "Save", palette, onToggleSave)
            ReaderIcon("⤴", "Share", palette) { share(context, item) }
            ReaderIcon("↗", "Open original", palette) { openOriginal(context, item.link) }
        }
        if (loading || doc == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading article…", color = palette.muted.toCompose())
            }
            return
        }
        val article = doc!!
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            article.heroImage?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
            }
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text(
                    article.title.ifBlank { item.title },
                    color = palette.text.toCompose(),
                    fontSize = (26f * scale).sp,
                    lineHeight = (33f * scale).sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LetterAvatar(article.siteName ?: item.sourceName, 32.dp, 10.dp)
                    Spacer(Modifier.width(10.dp))
                    val by = article.byline?.let { "By $it" } ?: (article.siteName ?: item.sourceName)
                    val time = NewsLogic.relativeTime(article.publishedAtMs ?: item.publishedAtMs, nowMs)
                    val read = "${NewsLogic.readMinutes(article.wordCount)} min read"
                    Text(
                        listOf(by, time, read).filter { it.isNotBlank() }.joinToString(" · "),
                        color = palette.muted.toCompose(),
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(18.dp))
                article.blocks.forEach { block ->
                    when (block) {
                        is ArticleBlock.Paragraph -> Text(
                            block.text,
                            color = palette.text.toCompose().copy(alpha = 0.90f),
                            fontSize = (17.5f * scale).sp,
                            lineHeight = (17.5f * scale * 1.6f).sp,
                            modifier = Modifier.padding(bottom = 14.dp)
                        )
                        is ArticleBlock.Heading -> Text(
                            block.text,
                            color = palette.text.toCompose(),
                            fontSize = (20f * scale).sp,
                            lineHeight = (26f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
                        )
                        is ArticleBlock.Image -> {
                            AsyncImage(
                                model = block.url,
                                contentDescription = block.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .height(200.dp)
                            )
                            block.caption?.let {
                                Text(
                                    it,
                                    color = palette.muted.toCompose(),
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                                )
                            } ?: Spacer(Modifier.height(14.dp))
                        }
                    }
                }
                if (article.tags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        article.tags.take(5).forEach { tag ->
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.accent.toCompose().copy(alpha = 0.22f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(tag, color = palette.text.toCompose(), fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(palette.accent.toCompose())
                        .newsClickable(onClick = { openOriginal(context, item.link) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Open original article",
                        color = palette.onAccent.toCompose(),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderIcon(glyph: String, description: String, palette: NewsPalette, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .newsClickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(glyph, color = palette.text.toCompose(), fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

internal fun openOriginal(context: android.content.Context, url: String) {
    runCatching {
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
    }.recoverCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun share(context: android.content.Context, item: FeedItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.link}")
    }
    context.startActivity(Intent.createChooser(intent, "Share story").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
