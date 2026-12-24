package com.pradhul.forge.habits.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pradhul.forge.habits.Habit
import com.pradhul.forge.habits.HabitLogic
import com.pradhul.forge.habits.HabitPalette
import com.pradhul.forge.habits.HabitRepository
import com.pradhul.forge.habits.HabitSnapshot
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Page { Habits, Stats }

data class EditorState(
    val id: String?,
    val name: String,
    val emoji: String
)

@Composable
fun HabitsApp(
    palette: HabitPalette,
    repo: HabitRepository,
    onClose: () -> Unit
) {
    val snapshot by repo.state.collectAsState()
    var page by remember { mutableStateOf(Page.Habits) }
    var weekMode by remember { mutableStateOf(true) }
    var editor by remember { mutableStateOf<EditorState?>(null) }
    var menu by remember { mutableStateOf<RowMenu?>(null) }
    var confirm by remember { mutableStateOf<String?>(null) }
    val today = repo.today()
    val motion = HabitMotion.enabled()

    HabitsTheme(palette) {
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
                    targetState = page,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        if (!motion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else if (targetState == Page.Stats) {
                            (slideInHorizontally(tween(HabitMotion.MEDIUM_MS)) { it / 6 } +
                                fadeIn(tween(HabitMotion.MEDIUM_MS))) togetherWith
                                (slideOutHorizontally(tween(HabitMotion.FAST_MS)) { -it / 6 } +
                                    fadeOut(tween(HabitMotion.FAST_MS)))
                        } else {
                            (slideInHorizontally(tween(HabitMotion.MEDIUM_MS)) { -it / 6 } +
                                fadeIn(tween(HabitMotion.MEDIUM_MS))) togetherWith
                                (slideOutHorizontally(tween(HabitMotion.FAST_MS)) { it / 6 } +
                                    fadeOut(tween(HabitMotion.FAST_MS)))
                        }.using(SizeTransform(clip = false))
                    },
                    label = "habitsPage"
                ) { current ->
                    if (current == Page.Habits) {
                        ManageScreen(
                            snapshot = snapshot,
                            palette = palette,
                            onClose = onClose,
                            onNew = { editor = EditorState(null, "", HabitLogic.DEFAULT_EMOJI) },
                            onMenu = { menu = it },
                            onMove = { id, delta -> repo.move(id, delta) }
                        )
                    } else {
                        StatsScreen(
                            snapshot = snapshot,
                            today = today,
                            zone = repo.zone,
                            palette = palette,
                            weekMode = weekMode,
                            onClose = onClose,
                            onWeekMode = { weekMode = it }
                        )
                    }
                }
                BottomTabs(
                    statsSelected = page == Page.Stats,
                    palette = palette,
                    onHabits = { page = Page.Habits },
                    onStats = { page = Page.Stats }
                )
            }
            menu?.let { current ->
                FrostedRowMenu(
                    menu = current,
                    palette = palette,
                    onEdit = {
                        val habit = snapshot.habits.firstOrNull { it.id == current.habitId }
                        menu = null
                        if (habit != null) editor = EditorState(habit.id, habit.name, habit.emoji)
                    },
                    onDelete = {
                        confirm = current.habitId
                        menu = null
                    },
                    onDismiss = { menu = null }
                )
            }
            editor?.let { state ->
                EditSheet(
                    state = state,
                    palette = palette,
                    onName = { editor = state.copy(name = it.take(HabitLogic.NAME_MAX)) },
                    onEmoji = { editor = state.copy(emoji = it) },
                    onSave = {
                        val ok = if (state.id == null) repo.add(state.name, state.emoji)
                        else repo.edit(state.id, state.name, state.emoji)
                        if (ok != null) editor = null
                    },
                    onDelete = { confirm = state.id },
                    onDismiss = { editor = null }
                )
            }
            confirm?.let { id ->
                ConfirmDelete(
                    palette = palette,
                    onConfirm = {
                        repo.delete(id)
                        confirm = null
                        editor = null
                    },
                    onDismiss = { confirm = null }
                )
            }
        }
    }
}

@Composable
internal fun ManageScreen(
    snapshot: HabitSnapshot,
    palette: HabitPalette,
    onClose: () -> Unit,
    onNew: () -> Unit,
    onMenu: (RowMenu) -> Unit,
    onMove: (String, Int) -> Unit
) {
    val habits = snapshot.activeHabits()
    val motion = HabitMotion.enabled()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Habits", palette, onClose)
            Text(
                if (habits.isEmpty()) "No habits yet · every habit repeats daily"
                else "${habits.size} habit${if (habits.size == 1) "" else "s"} · every habit repeats daily",
                color = palette.muted.toCompose(),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (habits.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            "Tap + New habit to start tracking your day.",
                            color = palette.muted.toCompose(),
                            fontSize = 15.sp,
                            modifier = Modifier
                                .padding(24.dp)
                                .semantics { contentDescription = "empty" }
                        )
                    }
                } else {
                    items(habits, key = { it.id }) { habit ->
                        ManageRow(
                            habit = habit,
                            palette = palette,
                            modifier = Modifier.animateItem(
                                fadeInSpec = HabitMotion.fadeSpec(motion),
                                fadeOutSpec = HabitMotion.fadeSpec(motion),
                                placementSpec = HabitMotion.placementSpec(motion)
                            ),
                            onMenu = onMenu,
                            onMove = { onMove(habit.id, it) }
                        )
                    }
                    item(key = "hint") {
                        Text(
                            "Tap ⋮ to edit or delete · hold ⋮⋮ to drag and reorder",
                            color = palette.muted.toCompose(),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                        )
                    }
                }
            }
        }
        Text(
            "+  New habit",
            color = palette.onAccent.toCompose(),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 12.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(palette.accent.toCompose())
                .habitClickable(onClick = onNew)
                .semantics { contentDescription = "New habit" }
                .padding(horizontal = 18.dp, vertical = 14.dp)
        )
    }
}

@Composable
private fun ManageRow(
    habit: Habit,
    palette: HabitPalette,
    modifier: Modifier = Modifier,
    onMenu: (RowMenu) -> Unit,
    onMove: (Int) -> Unit
) {
    val motion = HabitMotion.enabled()
    val view = LocalView.current
    var dragging by remember { mutableStateOf(false) }
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = HabitMotion.springFloat(motion),
        label = "lift"
    )
    var acc by remember { mutableFloatStateOf(0f) }
    val rowHPx = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }
    val menuAnchor = remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    Row(
        modifier
            .graphicsLayer {
                scaleX = 1f + 0.03f * lift
                scaleY = 1f + 0.03f * lift
            }
            .shadow((10 * lift).dp, RoundedCornerShape(22.dp), clip = false)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card.toCompose())
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .pointerInput(habit.id) {
                    detectDragGestures(
                        onDragStart = {
                            acc = 0f
                            dragging = true
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        },
                        onDragEnd = {
                            acc = 0f
                            dragging = false
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        onDragCancel = {
                            acc = 0f
                            dragging = false
                        },
                        onDrag = { _, amount ->
                            acc += amount.y
                            if (acc > rowHPx) {
                                onMove(1)
                                acc = 0f
                            } else if (acc < -rowHPx) {
                                onMove(-1)
                                acc = 0f
                            }
                        }
                    )
                }
                .padding(4.dp)
        ) {
            DragHandle(palette.muted.toCompose())
        }
        Spacer(Modifier.width(8.dp))
        EmojiBadge(habit.emoji, palette)
        Spacer(Modifier.width(12.dp))
        Text(
            habit.name,
            color = palette.text.toCompose(),
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            "⋮",
            color = palette.muted.toCompose(),
            fontSize = 22.sp,
            modifier = Modifier
                .onGloballyPositioned { menuAnchor.value = it.positionInRoot() }
                .habitClickable {
                    onMenu(RowMenu(habit.id, menuAnchor.value.x, menuAnchor.value.y + 20f))
                }
                .semantics { contentDescription = "Menu ${habit.name}" }
                .padding(8.dp)
        )
    }
}

@Composable
internal fun EditSheet(
    state: EditorState,
    palette: HabitPalette,
    onName: (String) -> Unit,
    onEmoji: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val canSave = HabitLogic.canSave(state.name)
    val motion = HabitMotion.enabled()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val isNew = state.id == null
    val sheetOffset = remember { Animatable(if (motion) 160f else 0f) }
    val scrim = remember { Animatable(if (motion) 0f else 0.45f) }
    LaunchedEffect(Unit) {
        if (motion) {
            coroutineScope {
                launch { sheetOffset.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 700f)) }
                launch { scrim.animateTo(0.45f, tween(HabitMotion.MEDIUM_MS)) }
            }
        }
    }
    LaunchedEffect(state.id) {
        if (isNew) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val saveBg by animateColorAsState(
        targetValue = if (canSave) palette.accent.toCompose() else palette.muted.toCompose().copy(alpha = 0.2f),
        animationSpec = HabitMotion.tweenMs(HabitMotion.FAST_MS, motion),
        label = "saveBg"
    )
    val saveFg by animateColorAsState(
        targetValue = if (canSave) palette.onAccent.toCompose() else palette.muted.toCompose(),
        animationSpec = HabitMotion.tweenMs(HabitMotion.FAST_MS, motion),
        label = "saveFg"
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrim.value))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                )
                .semantics { contentDescription = "Dismiss editor" }
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .heightIn(max = maxHeight)
                .graphicsLayer { translationY = sheetOffset.value }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(palette.popup.toCompose())
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.muted.toCompose().copy(alpha = 0.4f))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                if (isNew) "New habit" else "Edit habit",
                color = palette.text.toCompose(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            Text("Name", color = palette.muted.toCompose(), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            TextField(
                value = state.name,
                onValueChange = onName,
                singleLine = true,
                leadingIcon = { Text(state.emoji, fontSize = 20.sp) },
                trailingIcon = {
                    Text(
                        "${state.name.length}/${HabitLogic.NAME_MAX}",
                        color = palette.muted.toCompose(),
                        fontSize = 12.sp
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canSave) onSave() else keyboard?.hide()
                    }
                ),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = palette.text.toCompose(),
                    unfocusedTextColor = palette.text.toCompose(),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = palette.accent.toCompose(),
                    focusedIndicatorColor = palette.accent.toCompose(),
                    unfocusedIndicatorColor = palette.accent.toCompose().copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .semantics { contentDescription = "Habit name" }
            )
            Spacer(Modifier.height(16.dp))
            Text("Emoji", color = palette.muted.toCompose(), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitLogic.EMOJIS.chunked(6).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { emoji ->
                            EmojiChoice(
                                emoji = emoji,
                                selected = emoji == state.emoji,
                                palette = palette,
                                modifier = Modifier.weight(1f),
                                onClick = { onEmoji(emoji) }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.id != null) {
                    Text(
                        "Delete",
                        color = Color(0xFFFF8A9A),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, Color(0xFFFF8A9A).copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                            .habitClickable(onClick = onDelete)
                            .padding(horizontal = 28.dp, vertical = 12.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Save",
                    color = saveFg,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(saveBg)
                        .habitClickable(enabled = canSave, onClick = onSave)
                        .semantics { contentDescription = "Save habit" }
                        .padding(horizontal = 32.dp, vertical = 12.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun EmojiChoice(
    emoji: String,
    selected: Boolean,
    palette: HabitPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val motion = HabitMotion.enabled()
    val selectedFrac by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = HabitMotion.popFloat(motion),
        label = "emojiSel"
    )
    Box(
        modifier
            .height(48.dp)
            .graphicsLayer {
                val pop = 1f + 0.08f * selectedFrac
                scaleX = pop
                scaleY = pop
            }
            .clip(RoundedCornerShape(14.dp))
            .background(palette.accent.toCompose().copy(alpha = 0.12f + 0.16f * selectedFrac))
            .then(
                if (selectedFrac > 0.01f) Modifier.border(
                    (1.5f * selectedFrac).dp,
                    palette.accent.toCompose().copy(alpha = selectedFrac),
                    RoundedCornerShape(14.dp)
                ) else Modifier
            )
            .habitClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 22.sp)
    }
}


@Composable
internal fun TopBar(title: String, palette: HabitPalette, onClose: () -> Unit) {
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
                .habitClickable(onClick = onClose)
                .semantics { contentDescription = "Back" }
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
        Text(title, color = palette.text.toCompose(), fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
