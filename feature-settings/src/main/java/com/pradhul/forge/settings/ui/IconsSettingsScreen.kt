package com.pradhul.forge.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pradhul.forge.settings.IconStyleOption
import com.pradhul.forge.settings.SettingsColors
import com.pradhul.forge.settings.SettingsLogic

data class IconsSettingsState(
    val colors: SettingsColors = SettingsColors.FALLBACK,
    val styleId: String = SettingsLogic.ICON_STYLE_DEFAULT,
    val styledIcons: Boolean = SettingsLogic.STYLED_ICONS_DEFAULT,
    val strengthPercent: Int = SettingsLogic.strengthToPercent(SettingsLogic.STYLE_STRENGTH_DEFAULT),
    val restyleStatus: String? = null,
    val restyling: Boolean = false,
    val restyleCurrent: Int = 0,
    val restyleTotal: Int = 0
)

@Composable
fun IconsSettingsScreen(
    state: IconsSettingsState,
    onBack: () -> Unit,
    onStyleChange: (String) -> Unit,
    onStyledIconsChange: (Boolean) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onRestyleNow: () -> Unit,
    onCancelRestyle: () -> Unit
) {
    val colors = state.colors
    val strengthEnabled = SettingsLogic.strengthRowEnabled(state.styledIcons, state.styleId)
    val restyleEnabled = SettingsLogic.restyleRowEnabled(state.styledIcons, state.styleId)
    SettingsScaffold(title = "Icons", colors = colors, onBack = onBack) {
        Text(
            "ICON STYLE",
            color = colors.accent.toCompose(),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
        )
        IconStylePicker(
            colors = colors,
            selectedId = state.styleId,
            onSelect = onStyleChange
        )
        SectionSpacer()
        SettingsSection(title = "Wallpaper styling", colors = colors) {
            SettingsSwitchRow(
                colors = colors,
                title = "Wallpaper-styled icons",
                description = "Recolour icons to match the wallpaper",
                checked = state.styledIcons,
                onCheckedChange = onStyledIconsChange
            )
            DependentPanel(colors) {
                PercentSlider(
                    colors = colors,
                    label = "Style strength",
                    percent = state.strengthPercent,
                    valueRange = 20f..100f,
                    enabled = strengthEnabled,
                    compact = true,
                    onPercentChange = onStrengthChange
                )
                SettingsDivider(inset = true)
                if (state.restyling) {
                    RestyleProgressRow(
                        colors = colors,
                        current = state.restyleCurrent,
                        total = state.restyleTotal,
                        onCancel = onCancelRestyle
                    )
                } else {
                    StatusActionRow(
                        colors = colors,
                        title = "Restyle icons now",
                        status = if (!restyleEnabled) {
                            SettingsLogic.restyleDisabledReason(state.styledIcons, state.styleId)
                        } else {
                            state.restyleStatus
                        },
                        isError = false,
                        enabled = restyleEnabled,
                        icon = { SparkleGlyph(colors.accent.toCompose()) },
                        onClick = onRestyleNow
                    )
                }
            }
        }
    }
}

@Composable
private fun IconStylePicker(
    colors: SettingsColors,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    val options = SettingsLogic.iconStyleOptions()
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconStyleTile(colors, options[0], selectedId == options[0].id, Modifier.weight(1f)) {
                onSelect(options[0].id)
            }
            IconStyleTile(colors, options[1], selectedId == options[1].id, Modifier.weight(1f)) {
                onSelect(options[1].id)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconStyleTile(colors, options[2], selectedId == options[2].id, Modifier.weight(1f)) {
                onSelect(options[2].id)
            }
            IconStyleTile(colors, options[3], selectedId == options[3].id, Modifier.weight(1f)) {
                onSelect(options[3].id)
            }
        }
    }
}

@Composable
private fun IconStyleTile(
    colors: SettingsColors,
    option: IconStyleOption,
    selected: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val borderWidth = if (selected) 2.dp else 1.dp
    val borderColor = if (selected) colors.accent.toCompose() else Color.White.copy(alpha = 0.10f)
    val fill = if (selected) colors.accent.toCompose().copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f)
    Column(
        modifier
            .heightIn(min = 148.dp)
            .clip(shape)
            .background(fill)
            .border(borderWidth, borderColor, shape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect
            )
            .padding(12.dp)
    ) {
        StylePreview(option.id)
        Spacer(Modifier.size(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                option.label,
                color = colors.text.toCompose(),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            RadioMark(colors, selected)
        }
        Text(
            option.description,
            color = colors.text.toCompose().copy(alpha = 0.74f),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun RadioMark(colors: SettingsColors, selected: Boolean) {
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(
                2.dp,
                if (selected) colors.accent.toCompose() else Color.White.copy(alpha = 0.35f),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(colors.accent.toCompose())
            )
        }
    }
}

@Composable
private fun StylePreview(styleId: String) {
    val glyphs = listOf("A", "♪", "✉")
    val fills = when (styleId) {
        "tinted" -> listOf(Color(0xFF8B6DFF), Color(0xFF5FAF7A), Color(0xFFD08A4A))
        "original" -> listOf(Color(0xFF2E9B57), Color(0xFFE24B4B), Color(0xFF3B7BDE))
        "artistic" -> listOf(Color(0xFF8E9DCF), Color(0xFFB7C4E8), Color(0xFFD4B48A))
        else -> listOf(Color(0xFFC8B6FF), Color(0xFFC8B6FF), Color(0xFFC8B6FF))
    }
    val glyphColor = when (styleId) {
        "original" -> Color.White
        "tinted" -> Color.White
        "artistic" -> Color(0xFF2A2440)
        else -> Color(0xFF3A2A68)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        glyphs.forEachIndexed { index, glyph ->
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(fills[index]),
                contentAlignment = Alignment.Center
            ) {
                Text(glyph, color = glyphColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
