package com.pradhul.forge.news.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pradhul.forge.news.FeedItem
import com.pradhul.forge.news.NewsBackHandler
import com.pradhul.forge.news.NewsPalette
import com.pradhul.forge.news.NewsRepository
import kotlinx.coroutines.launch

private enum class NewsScreen { Feed, Reader, Settings, Saved }

@Composable
internal fun NewsApp(
    palette: NewsPalette,
    repo: NewsRepository,
    onClose: () -> Unit,
    backHandler: NewsBackHandler
) {
    val settings by repo.settings.collectAsState()
    val feed by repo.feed.collectAsState()
    val saved by repo.saved.collectAsState()
    var screen by remember { mutableStateOf(NewsScreen.Feed) }
    var readerItem by remember { mutableStateOf<FeedItem?>(null) }
    var addingFeed by remember { mutableStateOf(false) }
    var addTopicSheet by remember { mutableStateOf(false) }
    val motion = NewsMotion.enabled()
    val scope = rememberCoroutineScope()
    val nowMs = repo.nowMs()

    LaunchedEffect(Unit) { repo.openAndRefresh() }

    fun goBack(): Boolean {
        return when {
            addingFeed -> {
                addingFeed = false
                true
            }
            addTopicSheet -> {
                addTopicSheet = false
                true
            }
            screen == NewsScreen.Reader || screen == NewsScreen.Settings || screen == NewsScreen.Saved -> {
                screen = NewsScreen.Feed
                readerItem = null
                true
            }
            else -> false
        }
    }
    backHandler.inner = { goBack() }

    NewsTheme(palette) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(palette.background.toCompose(), palette.backgroundEnd.toCompose())
                    )
                )
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                AnimatedContent(
                    targetState = screen,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (!motion) fadeIn() togetherWith fadeOut()
                        else (slideInHorizontally { it / 8 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 8 } + fadeOut())
                    },
                    label = "newsScreen"
                ) { current ->
                    when (current) {
                        NewsScreen.Feed -> NewsFeed(
                            palette = palette,
                            settings = settings,
                            state = feed,
                            nowMs = nowMs,
                            savedIds = saved.map { it.id }.toSet(),
                            onClose = onClose,
                            onRefresh = { scope.launch { repo.refresh(true) } },
                            onOpenSettings = { screen = NewsScreen.Settings },
                            onOpenSaved = { screen = NewsScreen.Saved },
                            onSelectTopic = { id -> scope.launch { repo.selectTopic(id) } },
                            onAddTopic = { addTopicSheet = true },
                            onOpen = { item ->
                                readerItem = item
                                screen = NewsScreen.Reader
                            },
                            onToggleSave = { repo.toggleSaved(it) }
                        )
                        NewsScreen.Reader -> {
                            val item = readerItem
                            if (item == null) {
                                screen = NewsScreen.Feed
                            } else {
                                NewsReader(
                                    item = item,
                                    palette = palette,
                                    repo = repo,
                                    textScale = settings.textScale,
                                    saved = repo.isSaved(item.id),
                                    nowMs = nowMs,
                                    onBack = { screen = NewsScreen.Feed; readerItem = null },
                                    onToggleSave = { repo.toggleSaved(item) },
                                    onShowTextSize = { screen = NewsScreen.Settings }
                                )
                            }
                        }
                        NewsScreen.Settings -> NewsSettingsScreen(
                            palette = palette,
                            settings = settings,
                            repo = repo,
                            onBack = { screen = NewsScreen.Feed },
                            addingFeed = addingFeed,
                            onAddingFeed = { addingFeed = it }
                        )
                        NewsScreen.Saved -> NewsSaved(
                            palette = palette,
                            items = saved,
                            nowMs = nowMs,
                            onBack = { screen = NewsScreen.Feed },
                            onOpen = { item ->
                                readerItem = item
                                screen = NewsScreen.Reader
                            },
                            onRemove = { repo.unsave(it.id) },
                            onBrowse = { screen = NewsScreen.Feed }
                        )
                    }
                }
            }
            if (addTopicSheet && screen == NewsScreen.Feed) {
                QuickAddSheet(
                    palette = palette,
                    title = "Add a topic",
                    placeholder = "e.g. ISRO",
                    onDismiss = { addTopicSheet = false },
                    onAdd = { value ->
                        repo.addTopic(value)
                        addTopicSheet = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun QuickAddSheet(
    palette: NewsPalette,
    title: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .newsClickable(onClick = onDismiss)
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(palette.popup.toCompose())
                .padding(20.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.muted.toCompose().copy(alpha = 0.4f))
            )
            Spacer(Modifier.height(16.dp))
            Text(title, color = palette.text.toCompose(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.card.toCompose())
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.text.toCompose(), fontSize = 15.sp),
                    cursorBrush = SolidColor(palette.accent.toCompose()),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty()) Text(placeholder, color = palette.muted.toCompose())
                            inner()
                        }
                    }
                )
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(palette.accent.toCompose())
                        .newsClickable(onClick = { if (value.isNotBlank()) onAdd(value) })
                        .padding(10.dp)
                ) {
                    Text("+", color = palette.onAccent.toCompose(), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
