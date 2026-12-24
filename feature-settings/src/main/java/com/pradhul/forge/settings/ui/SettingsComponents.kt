package com.pradhul.forge.settings.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pradhul.forge.settings.GreyscaleDisplay
import com.pradhul.forge.settings.SettingsColors
import com.pradhul.forge.settings.SettingsLogic

internal fun Int.toCompose(): Color = Color(this)

@Composable
fun SettingsScaffold(
    title: String,
    colors: SettingsColors,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val text = colors.text.toCompose()
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.background.toCompose(), colors.backgroundEnd.toCompose())
                )
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Back"
                        }
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", color = text, fontSize = 28.sp)
                }
                Text(
                    title,
                    color = text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                content = content
            )
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    colors: SettingsColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            title.uppercase(),
            color = colors.accent.toCompose(),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
        )
        SettingsGroup(colors, content = content)
    }
}

@Composable
fun SettingsGroup(
    colors: SettingsColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card.toCompose())
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
    ) {
        content()
    }
}

@Composable
fun SettingsDivider(inset: Boolean = false) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = if (inset) 16.dp else 16.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = if (inset) 0.07f else 0.08f))
    )
}

@Composable
fun LeadingIconTile(colors: SettingsColors, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.accent.toCompose().copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun SettingsRow(
    colors: SettingsColors,
    title: String,
    description: String? = null,
    descriptionColor: Color? = null,
    compact: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    role: Role = Role.Button,
    contentDescription: String = title,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null
) {
    val alpha = if (enabled) 1f else 0.45f
    val minHeight = if (compact) 56.dp else 60.dp
    val clickable = onClick != null && enabled
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .alpha(alpha)
            .then(
                if (clickable) {
                    Modifier
                        .semantics {
                            this.role = role
                            this.contentDescription = contentDescription
                        }
                        .clickable(onClick = onClick!!)
                } else {
                    Modifier.semantics { this.contentDescription = contentDescription }
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = colors.text.toCompose(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            if (!description.isNullOrBlank()) {
                Text(
                    description,
                    color = descriptionColor ?: colors.text.toCompose().copy(alpha = 0.74f),
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun SettingsSwitchRow(
    colors: SettingsColors,
    title: String,
    description: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    compact: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
    leading: @Composable (() -> Unit)? = null
) {
    val alpha = if (enabled) 1f else 0.45f
    val minHeight = if (compact) 56.dp else 60.dp
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .alpha(alpha)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.text.toCompose(), fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (!description.isNullOrBlank()) {
                Text(
                    description,
                    color = colors.text.toCompose().copy(alpha = 0.74f),
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            modifier = Modifier.size(width = 52.dp, height = 32.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent.toCompose(),
                checkedTrackColor = colors.accent.toCompose(),
                uncheckedThumbColor = Color.White.copy(alpha = 0.92f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun DependentPanel(
    colors: SettingsColors,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x420A0812))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp)),
        content = content
    )
}

@Composable
fun PercentSlider(
    colors: SettingsColors,
    label: String,
    description: String? = null,
    percent: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    compact: Boolean = false,
    onPercentChange: (Int) -> Unit
) {
    val alpha = if (enabled) 1f else 0.45f
    Column(
        Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 40.dp else 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, color = colors.text.toCompose(), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (!description.isNullOrBlank()) {
                    Text(
                        description,
                        color = colors.text.toCompose().copy(alpha = 0.74f),
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accent.toCompose().copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "${SettingsLogic.clampPercent(percent)}%",
                    color = colors.accent.toCompose(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Slider(
            value = percent.toFloat(),
            onValueChange = { onPercentChange(it.toInt()) },
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "$label, $percent percent" },
            colors = SliderDefaults.colors(
                thumbColor = colors.accent.toCompose(),
                activeTrackColor = colors.accent.toCompose(),
                inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                disabledThumbColor = colors.accent.toCompose().copy(alpha = 0.4f),
                disabledActiveTrackColor = colors.accent.toCompose().copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
fun StatusActionRow(
    colors: SettingsColors,
    title: String,
    status: String?,
    isError: Boolean,
    enabled: Boolean = true,
    compact: Boolean = true,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    retry: Boolean = false
) {
    SettingsRow(
        colors = colors,
        title = title,
        description = status,
        descriptionColor = if (isError) colors.error.toCompose() else null,
        compact = compact,
        enabled = enabled,
        onClick = onClick,
        contentDescription = if (retry) "$title, retry" else title,
        trailing = {
            if (retry) {
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, colors.accent.toCompose().copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Retry",
                        color = colors.accent.toCompose(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Box(
                    Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) { icon() }
            }
        }
    )
}

@Composable
fun RestyleProgressRow(
    colors: SettingsColors,
    current: Int,
    total: Int,
    onCancel: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Restyle icons now",
                    color = colors.text.toCompose(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "Restyling icons…",
                    color = colors.text.toCompose().copy(alpha = 0.74f),
                    fontSize = 13.5.sp
                )
            }
            Text(
                SettingsLogic.restyleProgressLabel(current, total),
                color = colors.text.toCompose().copy(alpha = 0.74f),
                fontSize = 13.5.sp,
                modifier = Modifier.padding(end = 8.dp)
            )
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Cancel"
                    }
                    .clickable(onClick = onCancel),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Cancel",
                    color = colors.accent.toCompose(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        LinearProgressIndicator(
            progress = { SettingsLogic.restyleProgressFraction(current, total) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = colors.accent.toCompose(),
            trackColor = Color.White.copy(alpha = 0.18f)
        )
    }
}

@Composable
fun GreyscaleRow(
    colors: SettingsColors,
    status: GreyscaleDisplay,
    onToggle: () -> Unit,
    onAllowAccess: () -> Unit
) {
    val enabled = SettingsLogic.greyscaleRowEnabled(status)
    val showAllow = SettingsLogic.greyscaleShowAllowAccess(status)
    val pill = SettingsLogic.greyscalePill(status)
    val hint = SettingsLogic.greyscaleHint(status)
    Column(Modifier.fillMaxWidth()) {
        SettingsRow(
            colors = colors,
            title = "Greyscale",
            description = hint,
            enabled = enabled,
            onClick = if (enabled && !showAllow) onToggle else if (enabled) onToggle else null,
            contentDescription = "Greyscale, $pill",
            leading = { LeadingIconTile(colors) { ContrastGlyph(colors.accent.toCompose()) } },
            trailing = { GreyscalePill(colors, status, pill) }
        )
        if (showAllow) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accent.toCompose())
                        .semantics {
                            role = Role.Button
                            contentDescription = "Allow access"
                        }
                        .clickable(onClick = onAllowAccess)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Allow access",
                        color = colors.onAccent.toCompose(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun GreyscalePill(colors: SettingsColors, status: GreyscaleDisplay, label: String) {
    val (fill, fg) = when (status) {
        GreyscaleDisplay.On -> colors.accent.toCompose().copy(alpha = 0.20f) to colors.accent.toCompose()
        GreyscaleDisplay.NeedsAccess -> Color(0x29FFD88A) to Color(0xFFFFD88A)
        GreyscaleDisplay.NeedsAndroid15 -> Color.White.copy(alpha = 0.10f) to Color.White.copy(alpha = 0.82f)
        GreyscaleDisplay.Off -> Color.White.copy(alpha = 0.10f) to Color.White.copy(alpha = 0.85f)
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Chevron(colors: SettingsColors) {
    Text("›", color = colors.text.toCompose().copy(alpha = 0.45f), fontSize = 22.sp)
}

@Composable
fun ExternalMark(colors: SettingsColors) {
    Text("↗", color = colors.text.toCompose().copy(alpha = 0.45f), fontSize = 16.sp)
}

@Composable
fun HintLine(colors: SettingsColors, text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        ShareGlyph(colors.accent.toCompose(), 18.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            color = colors.text.toCompose().copy(alpha = 0.78f),
            fontSize = 13.5.sp
        )
    }
}

@Composable
fun WallpaperGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = size.toPx() * 0.09f, cap = StrokeCap.Round)
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(size.toPx() * 0.18f),
            style = stroke
        )
        val path = Path().apply {
            moveTo(size.toPx() * 0.18f, size.toPx() * 0.72f)
            lineTo(size.toPx() * 0.42f, size.toPx() * 0.46f)
            lineTo(size.toPx() * 0.62f, size.toPx() * 0.62f)
            lineTo(size.toPx() * 0.82f, size.toPx() * 0.40f)
        }
        drawPath(path, color = color, style = stroke)
        drawCircle(
            color = color,
            radius = size.toPx() * 0.08f,
            center = Offset(size.toPx() * 0.70f, size.toPx() * 0.32f)
        )
    }
}

@Composable
fun GridGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val gap = size.toPx() * 0.12f
        val cell = (size.toPx() - gap * 4) / 3f
        for (r in 0..2) {
            for (c in 0..2) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(gap + c * (cell + gap), gap + r * (cell + gap)),
                    size = androidx.compose.ui.geometry.Size(cell, cell),
                    cornerRadius = CornerRadius(cell * 0.25f)
                )
            }
        }
    }
}

@Composable
fun HomeGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = size.toPx() * 0.09f, cap = StrokeCap.Round)
        val path = Path().apply {
            moveTo(size.toPx() * 0.18f, size.toPx() * 0.52f)
            lineTo(size.toPx() * 0.50f, size.toPx() * 0.22f)
            lineTo(size.toPx() * 0.82f, size.toPx() * 0.52f)
            lineTo(size.toPx() * 0.82f, size.toPx() * 0.82f)
            lineTo(size.toPx() * 0.18f, size.toPx() * 0.82f)
            close()
        }
        drawPath(path, color = color, style = stroke)
    }
}

@Composable
fun NewsGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = size.toPx() * 0.09f, cap = StrokeCap.Round)
        drawRoundRect(color = color, cornerRadius = CornerRadius(size.toPx() * 0.16f), style = stroke)
        drawLine(
            color,
            Offset(size.toPx() * 0.28f, size.toPx() * 0.36f),
            Offset(size.toPx() * 0.72f, size.toPx() * 0.36f),
            strokeWidth = size.toPx() * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color,
            Offset(size.toPx() * 0.28f, size.toPx() * 0.52f),
            Offset(size.toPx() * 0.62f, size.toPx() * 0.52f),
            strokeWidth = size.toPx() * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color,
            Offset(size.toPx() * 0.28f, size.toPx() * 0.68f),
            Offset(size.toPx() * 0.54f, size.toPx() * 0.68f),
            strokeWidth = size.toPx() * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ContrastGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        drawCircle(color = color, style = Stroke(width = size.toPx() * 0.09f))
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            size = androidx.compose.ui.geometry.Size(size.toPx() * 0.72f, size.toPx() * 0.72f),
            topLeft = Offset(size.toPx() * 0.14f, size.toPx() * 0.14f)
        )
    }
}

@Composable
fun PhoneGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(size.toPx() * 0.18f),
            style = Stroke(width = size.toPx() * 0.09f)
        )
        drawLine(
            color,
            Offset(size.toPx() * 0.38f, size.toPx() * 0.78f),
            Offset(size.toPx() * 0.62f, size.toPx() * 0.78f),
            strokeWidth = size.toPx() * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun InfoGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        drawCircle(color = color, style = Stroke(width = size.toPx() * 0.09f))
        drawCircle(
            color = color,
            radius = size.toPx() * 0.06f,
            center = Offset(size.toPx() * 0.5f, size.toPx() * 0.32f)
        )
        drawLine(
            color,
            Offset(size.toPx() * 0.5f, size.toPx() * 0.46f),
            Offset(size.toPx() * 0.5f, size.toPx() * 0.70f),
            strokeWidth = size.toPx() * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CopyGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = size.toPx() * 0.09f, cap = StrokeCap.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(size.toPx() * 0.28f, size.toPx() * 0.18f),
            size = androidx.compose.ui.geometry.Size(size.toPx() * 0.52f, size.toPx() * 0.64f),
            cornerRadius = CornerRadius(size.toPx() * 0.12f),
            style = stroke
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(size.toPx() * 0.16f, size.toPx() * 0.32f),
            size = androidx.compose.ui.geometry.Size(size.toPx() * 0.52f, size.toPx() * 0.64f),
            cornerRadius = CornerRadius(size.toPx() * 0.12f),
            style = stroke
        )
    }
}

@Composable
fun PaletteGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        drawCircle(color = color, style = Stroke(width = size.toPx() * 0.09f))
        drawCircle(
            color = color,
            radius = size.toPx() * 0.08f,
            center = Offset(size.toPx() * 0.38f, size.toPx() * 0.40f)
        )
        drawCircle(
            color = color,
            radius = size.toPx() * 0.08f,
            center = Offset(size.toPx() * 0.58f, size.toPx() * 0.34f)
        )
        drawCircle(
            color = color,
            radius = size.toPx() * 0.08f,
            center = Offset(size.toPx() * 0.64f, size.toPx() * 0.54f)
        )
    }
}

@Composable
fun ShareGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = size.toPx() * 0.09f, cap = StrokeCap.Round)
        drawCircle(color = color, radius = size.toPx() * 0.12f, center = Offset(size.toPx() * 0.28f, size.toPx() * 0.50f))
        drawCircle(color = color, radius = size.toPx() * 0.12f, center = Offset(size.toPx() * 0.72f, size.toPx() * 0.28f))
        drawCircle(color = color, radius = size.toPx() * 0.12f, center = Offset(size.toPx() * 0.72f, size.toPx() * 0.72f))
        drawLine(
            color,
            Offset(size.toPx() * 0.38f, size.toPx() * 0.46f),
            Offset(size.toPx() * 0.62f, size.toPx() * 0.32f),
            strokeWidth = size.toPx() * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color,
            Offset(size.toPx() * 0.38f, size.toPx() * 0.54f),
            Offset(size.toPx() * 0.62f, size.toPx() * 0.68f),
            strokeWidth = size.toPx() * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun RefreshGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        drawArc(
            color = color,
            startAngle = 40f,
            sweepAngle = 260f,
            useCenter = false,
            style = Stroke(width = size.toPx() * 0.09f, cap = StrokeCap.Round),
            size = androidx.compose.ui.geometry.Size(size.toPx() * 0.70f, size.toPx() * 0.70f),
            topLeft = Offset(size.toPx() * 0.15f, size.toPx() * 0.15f)
        )
    }
}

@Composable
fun SparkleGlyph(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val cx = size.toPx() / 2f
        val cy = size.toPx() / 2f
        drawLine(color, Offset(cx, size.toPx() * 0.12f), Offset(cx, size.toPx() * 0.88f), strokeWidth = size.toPx() * 0.09f, cap = StrokeCap.Round)
        drawLine(color, Offset(size.toPx() * 0.18f, cy), Offset(size.toPx() * 0.82f, cy), strokeWidth = size.toPx() * 0.09f, cap = StrokeCap.Round)
        drawLine(
            color,
            Offset(size.toPx() * 0.28f, size.toPx() * 0.28f),
            Offset(size.toPx() * 0.72f, size.toPx() * 0.72f),
            strokeWidth = size.toPx() * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color,
            Offset(size.toPx() * 0.72f, size.toPx() * 0.28f),
            Offset(size.toPx() * 0.28f, size.toPx() * 0.72f),
            strokeWidth = size.toPx() * 0.08f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PlusImageGlyph(color: Color, size: Dp = 22.dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        WallpaperGlyph(color, size)
    }
}

@Suppress("UnusedReceiverParameter")
@Composable
fun SectionSpacer() {
    Spacer(Modifier.height(22.dp))
}
