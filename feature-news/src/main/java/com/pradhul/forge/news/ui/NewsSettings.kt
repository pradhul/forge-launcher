package com.pradhul.forge.news.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pradhul.forge.news.NewsCatalog
import com.pradhul.forge.news.NewsPalette
import com.pradhul.forge.news.NewsRepository
import com.pradhul.forge.news.NewsSettings
import com.pradhul.forge.news.SourceGroup
import com.pradhul.forge.news.NewsSource
import kotlinx.coroutines.launch

@Composable
internal fun NewsSettingsScreen(
    palette: NewsPalette,
    settings: NewsSettings,
    repo: NewsRepository,
    onBack: () -> Unit,
    addingFeed: Boolean,
    onAddingFeed: (Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var topicInput by remember { mutableStateOf("") }
    var muteInput by remember { mutableStateOf("") }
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
            Text("Sources & topics", color = palette.text.toCompose(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SectionHeader("Sources", palette)
            SourceGroupCard("English", SourceGroup.ENGLISH, palette, settings, repo)
            SourceGroupCard("Malayalam", SourceGroup.MALAYALAM, palette, settings, repo)
            SourceGroupCard("Tech", SourceGroup.TECH, palette, settings, repo)
            if (settings.customSources.isNotEmpty()) {
                SourceGroupCard("Custom", SourceGroup.CUSTOM, palette, settings, repo, custom = settings.customSources)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .dashedRect(palette.muted.toCompose().copy(alpha = 0.55f), 26.dp)
                    .newsClickable(onClick = { onAddingFeed(true) }),
                contentAlignment = Alignment.Center
            ) {
                Text("Add RSS feed", color = palette.text.toCompose(), fontWeight = FontWeight.Medium)
            }

            SectionHeader("Topics", palette)
            Text(
                "Keyword topics appear as chips on the News page.",
                color = palette.muted.toCompose(),
                fontSize = 13.sp
            )
            ChipWrap(settings.topics, palette, olive = true) { repo.removeTopic(it) }
            AddRow(
                value = topicInput,
                onValue = { topicInput = it },
                placeholder = "Add a topic, e.g. \"ISRO\"",
                palette = palette,
                onSubmit = {
                    repo.addTopic(topicInput)
                    topicInput = ""
                }
            )

            SectionHeader("Muted words", palette)
            Text(
                "Stories with these words are hidden from your feed.",
                color = palette.muted.toCompose(),
                fontSize = 13.sp
            )
            ChipWrap(settings.mutedWords, palette, olive = false) { repo.removeMuted(it) }
            AddRow(
                value = muteInput,
                onValue = { muteInput = it },
                placeholder = "Mute a word",
                palette = palette,
                onSubmit = {
                    repo.addMuted(muteInput)
                    muteInput = ""
                }
            )

            SectionHeader("Text size", palette)
            Text("A preview of the article headline", color = palette.text.toCompose(), fontSize = (18f * settings.textScale).sp, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A", color = palette.muted.toCompose(), fontSize = 13.sp)
                Slider(
                    value = settings.textScale,
                    onValueChange = { repo.setTextScale(it) },
                    valueRange = 0.85f..1.3f,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent.toCompose(),
                        activeTrackColor = palette.accent.toCompose()
                    )
                )
                Text("A", color = palette.text.toCompose(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (addingFeed) {
        AddFeedSheet(palette, repo, onDismiss = { onAddingFeed(false) }, scope)
    }
}

@Composable
private fun SectionHeader(title: String, palette: NewsPalette) {
    Text(
        title.uppercase(),
        color = palette.accent.toCompose(),
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp
    )
}

@Composable
private fun SourceGroupCard(
    title: String,
    group: SourceGroup,
    palette: NewsPalette,
    settings: NewsSettings,
    repo: NewsRepository,
    custom: List<NewsSource> = emptyList()
) {
    val rows = if (group == SourceGroup.CUSTOM) custom else NewsCatalog.sources.filter { it.group == group }
    FrostCard(palette, radius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 6.dp)) {
            Text(title, color = palette.muted.toCompose(), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            rows.forEach { source ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LetterAvatar(source.name, 32.dp, 8.dp)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(source.name, color = palette.text.toCompose(), fontSize = 16.sp)
                        Text(source.language, color = palette.muted.toCompose(), fontSize = 12.sp)
                    }
                    if (!source.builtIn) {
                        Text(
                            "Remove",
                            color = palette.danger.toCompose(),
                            fontSize = 12.sp,
                            modifier = Modifier
                                .newsClickable(onClick = { repo.removeCustom(source.id) })
                                .padding(end = 8.dp)
                        )
                    }
                    Switch(
                        checked = source.id in settings.enabledSourceIds,
                        onCheckedChange = { repo.setEnabled(source.id, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent.toCompose(),
                            checkedTrackColor = palette.accent.toCompose()
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipWrap(items: List<String>, palette: NewsPalette, olive: Boolean, onRemove: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { label ->
                    val bg = if (olive) Color(0xFF3D4A2A).copy(alpha = 0.85f) else palette.card.toCompose()
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, color = palette.text.toCompose(), fontSize = 13.sp)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "×",
                            color = palette.muted.toCompose(),
                            modifier = Modifier.newsClickable(onClick = { onRemove(label) }).semantics {
                                contentDescription = "Remove $label"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRow(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    palette: NewsPalette,
    onSubmit: () -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card.toCompose())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = TextStyle(color = palette.text.toCompose(), fontSize = 15.sp),
            cursorBrush = SolidColor(palette.accent.toCompose()),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                onSubmit()
                keyboard?.hide()
            }),
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(placeholder, color = palette.muted.toCompose(), fontSize = 15.sp)
                    inner()
                }
            }
        )
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.accent.toCompose())
                .newsClickable(onClick = onSubmit),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = palette.onAccent.toCompose(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AddFeedSheet(
    palette: NewsPalette,
    repo: NewsRepository,
    onDismiss: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    var url by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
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
                .heightIn(max = maxHeight)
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
            Spacer(Modifier.size(16.dp))
            Text("Add RSS feed", color = palette.text.toCompose(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.card.toCompose())
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = url,
                    onValueChange = { url = it; error = null },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.text.toCompose(), fontSize = 15.sp),
                    cursorBrush = SolidColor(palette.accent.toCompose()),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (url.isEmpty()) Text("https://example.com/feed.xml", color = palette.muted.toCompose())
                            inner()
                        }
                    }
                )
                Text(
                    "Paste",
                    color = palette.accent.toCompose(),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.newsClickable(onClick = {
                        val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val text = clip.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        if (!text.isNullOrBlank()) url = text.trim()
                    }).padding(start = 8.dp)
                )
            }
            error?.let {
                Text(it, color = palette.danger.toCompose(), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.size(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Cancel",
                    color = palette.muted.toCompose(),
                    modifier = Modifier.newsClickable(onClick = onDismiss).padding(12.dp)
                )
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.accent.toCompose())
                        .newsClickable(enabled = !busy && url.isNotBlank(), onClick = {
                            busy = true
                            keyboard?.hide()
                            scope.launch {
                                val result = repo.addCustomFeed(url)
                                busy = false
                                result.onSuccess { onDismiss() }
                                    .onFailure { error = it.message }
                            }
                        })
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(if (busy) "Checking…" else "Add feed", color = palette.onAccent.toCompose(), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
