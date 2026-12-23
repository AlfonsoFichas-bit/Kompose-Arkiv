package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.canvas.encodeElementColor
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind

@Composable
internal fun rememberRibbonColorPalette(lang: AppLanguage): List<Pair<String, Int>> = remember(lang) {
    listOf(
        lang.str("color_default") to -1,
        lang.str("color_white") to encodeElementColor(Color(0xFFFFFFFF)),
        lang.str("color_ice_blue") to encodeElementColor(Color(0xFFEFF6FF)),
        lang.str("color_fluent_sky") to encodeElementColor(Color(0xFFDBEAFE)),
        lang.str("color_mint_emerald") to encodeElementColor(Color(0xFFECFDF5)),
        lang.str("color_warm_amber") to encodeElementColor(Color(0xFFFFFBEB)),
        lang.str("color_soft_lavender") to encodeElementColor(Color(0xFFF5F3FF)),
        lang.str("color_rose_tint") to encodeElementColor(Color(0xFFFFF1F2)),
        lang.str("color_fluent_blue") to encodeElementColor(Color(0xFF0078D4)),
        lang.str("color_deep_navy") to encodeElementColor(Color(0xFF1E3A8A)),
        lang.str("color_forest_green") to encodeElementColor(Color(0xFF047857)),
        lang.str("color_slate_charcoal") to encodeElementColor(Color(0xFF1E293B)),
    )
}

@Composable
internal fun ColorDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    palette: List<Pair<String, Int>>,
    onPick: (Int) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        palette.forEach { (name, rgb) ->
            DropdownMenuItem(
                text = { ColorMenuRow(name, rgb) },
                onClick = {
                    onDismiss()
                    onPick(rgb)
                },
            )
        }
    }
}

@Composable
internal fun ColorMenuRow(name: String, rgb: Int) {
    val swatch = if (rgb < 0) Color.White else Color(0xFF000000 or (rgb.toLong() and 0x00FFFFFFL))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(swatch)
                .border(1.dp, Color(0xFF64748B), RoundedCornerShape(3.dp)),
        )
        Text(name, fontSize = 12.sp)
    }
}

@Composable
internal fun RibbonPrimaryButton(
    label: String,
    icon: FluentRibbonIconKind? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bgColor = if (enabled) ArkivColors.AccentBlue else Color(0xFFE2E8F0)
    val fgColor = if (enabled) Color.White else Color(0xFF94A3B8)
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (!enabled) Modifier.border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                else Modifier,
            )
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            FluentRibbonIcon(kind = icon, tint = fgColor, modifier = Modifier.size(13.5.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
        )
    }
}

@Composable
internal fun RibbonColorSwatchButton(
    label: String,
    swatch: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = if (enabled) ArkivColors.PaneBorder else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(4.dp),
            )
            .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (enabled) swatch else swatch.copy(alpha = 0.35f))
                .border(
                    width = 1.dp,
                    color = if (enabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
                    shape = RoundedCornerShape(2.dp),
                ),
        )
        Text(
            label,
            fontSize = 11.5.sp,
            color = if (enabled) ArkivColors.TextPrimary else Color(0xFF94A3B8),
        )
        ChevronDownIcon(
            tint = if (enabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
            modifier = Modifier.size(8.dp),
        )
    }
}

internal enum class GlyphKind {
    AlignLeft,
    AlignCenterH,
    AlignRight,
    AlignTop,
    AlignMiddleV,
    DistributeH,
    DistributeV,
}

@Composable
internal fun AlignmentGlyphButton(
    tooltip: String,
    kind: GlyphKind,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = if (enabled) ArkivColors.PaneBorder else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(4.dp),
            )
            .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val w = size.width
                val h = size.height
                val c = if (enabled) Color(0xFF334155) else Color(0xFFCBD5E1)
                val accent = if (enabled) ArkivColors.AccentBlue else Color(0xFF94A3B8)
                when (kind) {
                    GlyphKind.AlignLeft -> {
                        drawLine(accent, Offset(1.5f, 1f), Offset(1.5f, h - 1f), 1.6f)
                        drawRect(c, Offset(3.5f, 2.5f), Size(w * 0.68f, 3.5f))
                        drawRect(c, Offset(3.5f, 8f), Size(w * 0.45f, 3.5f))
                    }
                    GlyphKind.AlignCenterH -> {
                        drawLine(accent, Offset(w * 0.5f, 1f), Offset(w * 0.5f, h - 1f), 1.4f)
                        drawRect(c, Offset(w * 0.15f, 2.5f), Size(w * 0.7f, 3.5f))
                        drawRect(c, Offset(w * 0.28f, 8f), Size(w * 0.44f, 3.5f))
                    }
                    GlyphKind.AlignRight -> {
                        drawLine(accent, Offset(w - 1.5f, 1f), Offset(w - 1.5f, h - 1f), 1.6f)
                        drawRect(c, Offset(w * 0.2f, 2.5f), Size(w * 0.65f, 3.5f))
                        drawRect(c, Offset(w * 0.42f, 8f), Size(w * 0.43f, 3.5f))
                    }
                    GlyphKind.AlignTop -> {
                        drawLine(accent, Offset(1f, 1.5f), Offset(w - 1f, 1.5f), 1.6f)
                        drawRect(c, Offset(2.5f, 3.5f), Size(3.5f, h * 0.65f))
                        drawRect(c, Offset(8f, 3.5f), Size(3.5f, h * 0.42f))
                    }
                    GlyphKind.AlignMiddleV -> {
                        drawLine(accent, Offset(1f, h * 0.5f), Offset(w - 1f, h * 0.5f), 1.4f)
                        drawRect(c, Offset(2.5f, h * 0.16f), Size(3.5f, h * 0.68f))
                        drawRect(c, Offset(8f, h * 0.28f), Size(3.5f, h * 0.44f))
                    }
                    GlyphKind.DistributeH -> {
                        drawLine(accent, Offset(1f, 1f), Offset(1f, h - 1f), 1.3f)
                        drawLine(accent, Offset(w - 1f, 1f), Offset(w - 1f, h - 1f), 1.3f)
                        drawRect(c, Offset(3.5f, 3f), Size(2.5f, h - 6f))
                        drawRect(c, Offset(w - 6f, 3f), Size(2.5f, h - 6f))
                    }
                    GlyphKind.DistributeV -> {
                        drawLine(accent, Offset(1f, 1f), Offset(w - 1f, 1f), 1.3f)
                        drawLine(accent, Offset(1f, h - 1f), Offset(w - 1f, h - 1f), 1.3f)
                        drawRect(c, Offset(3f, 3.5f), Size(w - 6f, 2.5f))
                        drawRect(c, Offset(3f, h - 6f), Size(w - 6f, 2.5f))
                    }
                }
            }
            Text(
                tooltip,
                fontSize = 10.5.sp,
                color = if (enabled) ArkivColors.TextSecondary else Color(0xFF94A3B8),
            )
        }
    }
}

@Composable
internal fun RibbonIconButton(
    icon: FluentRibbonIconKind,
    tint: Color = Color(0xFF334155),
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = if (enabled) ArkivColors.PaneBorder else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(4.dp),
            )
            .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FluentRibbonIcon(
            kind = icon,
            tint = if (enabled) tint else Color(0xFFCBD5E1),
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
internal fun RibbonPillButton(
    label: String,
    icon: FluentRibbonIconKind? = null,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val activeHighlight = enabled && highlighted
    val contentColor = when {
        !enabled -> Color(0xFF94A3B8)
        activeHighlight -> ArkivColors.AccentBlue
        else -> ArkivColors.TextPrimary
    }
    val iconColor = when {
        !enabled -> Color(0xFFCBD5E1)
        activeHighlight -> ArkivColors.AccentBlue
        else -> Color(0xFF334155)
    }
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = when {
                    !enabled -> Color(0xFFE2E8F0)
                    activeHighlight -> ArkivColors.AccentBlue
                    else -> ArkivColors.PaneBorder
                },
                shape = RoundedCornerShape(4.dp),
            )
            .background(
                when {
                    !enabled -> Color(0xFFF1F5F9)
                    activeHighlight -> ArkivColors.SelectionBlueSubtle
                    else -> ArkivColors.SurfaceSubtle
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            FluentRibbonIcon(kind = icon, tint = iconColor, modifier = Modifier.size(13.5.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (activeHighlight) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
        )
    }
}

@Composable
internal fun ToolbarVerticalDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .width(1.dp)
            .height(18.dp)
            .background(ArkivColors.ToolbarDivider),
    )
}
