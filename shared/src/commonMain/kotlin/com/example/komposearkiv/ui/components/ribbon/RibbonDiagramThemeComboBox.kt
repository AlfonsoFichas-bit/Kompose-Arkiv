package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.theme.DiagramThemePalette
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon

/**
 * Fluent Ribbon ComboBox for switching the unified [DiagramVisualTheme] across all UML,
 * Physical ERD (Crow's Foot), and Conceptual Chen ER diagrams (live canvas + PNG/SVG exports).
 */
@Composable
internal fun RibbonDiagramThemeComboBox(
    selectedTheme: DiagramVisualTheme,
    onSelectTheme: (DiagramVisualTheme) -> Unit,
    lang: AppLanguage,
    enabled: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) {
        if (!enabled) expanded = false
    }

    val themeLabel = UmlTerminology.diagramThemeLabel(selectedTheme, lang)
    val displayLabel = if (compact) {
        themeLabel
    } else {
        "${str("ribbon_theme_prefix")}: $themeLabel"
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .testTag("ribbon_diagram_theme_combobox")
                .height(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(
                    width = 1.dp,
                    color = if (enabled) ArkivColors.ControlBorder else Color(0xFFE2E8F0),
                    shape = RoundedCornerShape(4.dp),
                )
                .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DiagramThemeSwatchGlyph(
                palette = selectedTheme.palette,
                enabled = enabled,
                glyphSize = 13.dp,
            )
            Text(
                text = displayLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) ArkivColors.TextPrimary else Color(0xFF94A3B8),
            )
            ChevronDownIcon(
                tint = if (enabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
                modifier = Modifier.size(9.dp),
            )
        }

        DropdownMenu(
            expanded = enabled && expanded,
            onDismissRequest = { expanded = false },
        ) {
            DiagramVisualTheme.entries.forEach { theme ->
                val isSelected = theme == selectedTheme
                DropdownMenuItem(
                    modifier = Modifier
                        .testTag("ribbon_diagram_theme_item_${theme.name}")
                        .widthIn(min = 270.dp, max = 340.dp),
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            DiagramThemeSwatchGlyph(
                                palette = theme.palette,
                                enabled = true,
                                glyphSize = 18.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = UmlTerminology.diagramThemeLabel(theme, lang),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
                                )
                                Text(
                                    text = UmlTerminology.diagramThemeDescription(theme, lang),
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = ArkivColors.TextMuted,
                                )
                            }
                            if (isSelected) {
                                Spacer(Modifier.size(2.dp))
                                Text(
                                    text = "✓",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArkivColors.AccentBlue,
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectTheme(theme)
                    },
                )
            }
        }
    }
}

/**
 * Miniature UML/ER classifier preview swatch showing the theme's header fill, body fill,
 * compartment divider, and border stroke at a glance.
 */
@Composable
private fun DiagramThemeSwatchGlyph(
    palette: DiagramThemePalette,
    enabled: Boolean,
    glyphSize: Dp,
) {
    val alpha = if (enabled) 1f else 0.42f
    Canvas(modifier = Modifier.size(glyphSize)) {
        val w = size.width
        val h = size.height
        val headerH = h * 0.42f
        val corner = CornerRadius(2.2f, 2.2f)

        drawRoundRect(
            color = palette.nodeFill.copy(alpha = alpha),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = palette.headerFill.copy(alpha = alpha),
            topLeft = Offset.Zero,
            size = Size(w, headerH),
            cornerRadius = corner,
        )
        drawRect(
            color = palette.headerFill.copy(alpha = alpha),
            topLeft = Offset(0f, headerH * 0.5f),
            size = Size(w, headerH * 0.5f),
        )
        drawLine(
            color = palette.borderStroke.copy(alpha = alpha),
            start = Offset(0.5f, headerH),
            end = Offset(w - 0.5f, headerH),
            strokeWidth = 1.15f,
        )
        drawRoundRect(
            color = palette.borderStroke.copy(alpha = alpha),
            topLeft = Offset(0.6f, 0.6f),
            size = Size(w - 1.2f, h - 1.2f),
            cornerRadius = corner,
            style = Stroke(width = 1.35f),
        )
    }
}
