package com.pradhul.forge.wallpaper

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val Scrim = Color(0xE61C1C1E)
private val Track = Color(0xFF111113)
private val OnDark = Color.White
private val OnLight = Color(0xFF111113)
private val SoftNote = Color(0xFFE8E8EA)
private val Chrome = Color.White.copy(alpha = 0.82f)

@Composable
internal fun ShareWallpaperScreen(
    ui: ShareUi,
    session: ShareSession,
    onClose: () -> Unit,
    onSetDone: () -> Unit,
    onSetFail: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (ui) {
            is ShareUi.Loading -> LoadingLayer()
            is ShareUi.Failed -> ErrorLayer(ui.message)
            is ShareUi.Ready -> ReadyLayer(
                ready = ui,
                session = session,
                onSet = { session.setWallpaper(onSetDone, onSetFail) }
            )
        }
        TopBar(onClose = onClose)
    }
}

@Composable
private fun ReadyLayer(
    ready: ShareUi.Ready,
    session: ShareSession,
    onSet: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        CropCanvas(
            bitmap = ready.bitmap,
            crop = ready.crop,
            onCrop = session::updateCrop,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Spacer(Modifier.height(64.dp))
            OverlayClock(ready.overlay)
            Spacer(Modifier.weight(1f))
            if (ready.crop.looksSoft()) {
                Text(
                    text = stringResource(R.string.wallpaper_soft),
                    color = SoftNote,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 8.dp),
                    style = TextStyle(
                        shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1f), 6f)
                    )
                )
            }
            ControlCard(
                target = ready.target,
                setting = ready.setting,
                onTarget = session::setTarget,
                onSet = onSet
            )
            OverlayDock(ready.overlay)
        }
    }
}

@Composable
private fun CropCanvas(
    bitmap: Bitmap,
    crop: CropWindow,
    onCrop: ((CropWindow) -> CropWindow) -> Unit,
    modifier: Modifier = Modifier
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    Canvas(
        modifier = modifier
            .onSizeChanged { size ->
                onCrop { current -> current.withView(size.width, size.height) }
            }
            .pointerInput(bitmap) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    onCrop { current ->
                        current.zoom(centroid.x, centroid.y, zoom).pan(pan.x, pan.y)
                    }
                }
            }
    ) {
        if (crop.viewWidth <= 1 || crop.viewHeight <= 1) return@Canvas
        val dstW = (bitmap.width * crop.scale).roundToInt().coerceAtLeast(1)
        val dstH = (bitmap.height * crop.scale).roundToInt().coerceAtLeast(1)
        drawImage(
            image = image,
            dstOffset = IntOffset(crop.offsetX.roundToInt(), crop.offsetY.roundToInt()),
            dstSize = IntSize(dstW, dstH)
        )
    }
}

@Composable
private fun TopBar(onClose: () -> Unit) {
    val closeLabel = stringResource(R.string.wallpaper_close)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .shadow(8.dp, RoundedCornerShape(50))
            .background(Scrim, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .semantics { contentDescription = closeLabel }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("×", color = OnDark, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
        Text(
            text = stringResource(R.string.wallpaper_preview_title),
            color = OnDark,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(36.dp))
    }
}

@Composable
private fun OverlayClock(overlay: OverlaySnapshot) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = overlay.time.ifBlank { ShareClock.time() },
            color = Chrome,
            fontSize = 52.sp,
            fontWeight = FontWeight.Normal,
            style = TextStyle(
                shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 10f)
            )
        )
        Text(
            text = overlay.date.ifBlank { ShareClock.date() },
            color = Chrome.copy(alpha = 0.78f),
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 4.dp),
            style = TextStyle(
                shadow = Shadow(Color.Black.copy(alpha = 0.4f), Offset(0f, 1f), 6f)
            )
        )
    }
}

@Composable
private fun ControlCard(
    target: WallpaperTarget,
    setting: Boolean,
    onTarget: (WallpaperTarget) -> Unit,
    onSet: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .shadow(12.dp, RoundedCornerShape(28.dp))
            .background(Scrim, RoundedCornerShape(28.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.wallpaper_drag_hint),
            color = OnDark.copy(alpha = 0.78f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Track, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TargetChip(
                label = stringResource(R.string.wallpaper_home),
                selected = target == WallpaperTarget.HOME,
                modifier = Modifier.weight(1f)
            ) { onTarget(WallpaperTarget.HOME) }
            TargetChip(
                label = stringResource(R.string.wallpaper_lock),
                selected = target == WallpaperTarget.LOCK,
                modifier = Modifier.weight(1f)
            ) { onTarget(WallpaperTarget.LOCK) }
            TargetChip(
                label = stringResource(R.string.wallpaper_both),
                selected = target == WallpaperTarget.BOTH,
                modifier = Modifier.weight(1f)
            ) { onTarget(WallpaperTarget.BOTH) }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(OnDark, RoundedCornerShape(50))
                .clickable(enabled = !setting, onClick = onSet),
            contentAlignment = Alignment.Center
        ) {
            if (setting) {
                CircularProgressIndicator(
                    color = OnLight,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = stringResource(R.string.wallpaper_set),
                    color = OnLight,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun TargetChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .background(
                if (selected) OnDark else Color.Transparent,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) OnLight else OnDark,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun OverlayDock(overlay: OverlaySnapshot) {
    val density = LocalDensity.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top
    ) {
        overlay.apps.take(OverlayLayout.COLUMNS).forEach { app ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val icon = app.icon as? Bitmap
                if (icon != null) {
                    val image = remember(icon) { icon.asImageBitmap() }
                    val sizePx = with(density) { 56.dp.roundToPx() }
                    Canvas(Modifier.size(56.dp)) {
                        drawImage(
                            image = image,
                            dstSize = IntSize(sizePx, sizePx),
                            alpha = 0.7f
                        )
                    }
                } else {
                    Spacer(Modifier.size(56.dp))
                }
                Text(
                    text = app.label,
                    color = Chrome.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun LoadingLayer() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = OnDark, strokeWidth = 2.5.dp)
            Text(
                text = stringResource(R.string.wallpaper_loading),
                color = OnDark.copy(alpha = 0.85f),
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun ErrorLayer(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = OnDark,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            style = TextStyle(
                shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 1f), 6f)
            )
        )
    }
}
