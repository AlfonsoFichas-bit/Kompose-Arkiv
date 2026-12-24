package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.ElementStylePreset
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.workspace.RibbonActionAvailability

@Composable
internal fun LayoutRibbonTabContent(
    lang: AppLanguage,
    availability: RibbonActionAvailability,
    showMinimap: Boolean,
    diagramFontSpec: DiagramFontSpec,
    diagramTheme: DiagramVisualTheme,
    activeStylePreset: ElementStylePreset,
    routingMode: ConnectorRoutingMode,
    colorPalette: List<Pair<String, Int>>,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onSelectPointerClick: () -> Unit,
    onToggleMinimap: () -> Unit,
    onDiagramFontSpecChange: (DiagramFontSpec) -> Unit,
    onSelectDiagramTheme: (DiagramVisualTheme) -> Unit,
    onApplyStylePreset: (ElementStylePreset) -> Unit,
    onApplyFillColor: (Int) -> Unit,
    onApplyBorderColor: (Int) -> Unit,
    onApplyFontColor: (Int) -> Unit,
    onApplyBorderWidth: (Int) -> Unit,
    onAlignAction: (DiagramAlignmentAction) -> Unit,
    onSelectRoutingMode: (ConnectorRoutingMode) -> Unit,
    onAutoLayoutClick: (directionLr: Boolean) -> Unit,
) {
    var showPresetMenu by remember { mutableStateOf(false) }
    var showFillMenu by remember { mutableStateOf(false) }
    var showBorderMenu by remember { mutableStateOf(false) }
    var showFontMenu by remember { mutableStateOf(false) }
    var showRouteMenu by remember { mutableStateOf(false) }
    var showLayoutMenu by remember { mutableStateOf(false) }

    LaunchedEffect(availability) {
        if (!availability.canEditDiagramStyle) {
            showPresetMenu = false
            showFillMenu = false
            showBorderMenu = false
            showFontMenu = false
        }
        if (!availability.canChangeRoutingMode) showRouteMenu = false
        if (!availability.canAutoLayout) showLayoutMenu = false
    }

    RibbonIconButton(
        FluentRibbonIconKind.UndoArrow,
        enabled = availability.canUndo,
        onClick = onUndoClick,
    )
    RibbonIconButton(
        FluentRibbonIconKind.RedoArrow,
        enabled = availability.canRedo,
        onClick = onRedoClick,
    )
    RibbonPillButton(
        label = str("ribbon_select"),
        icon = FluentRibbonIconKind.SelectCursor,
        enabled = availability.canSelectPointer,
        onClick = onSelectPointerClick,
    )
    RibbonPillButton(
        label = str("ribbon_minimap"),
        icon = FluentRibbonIconKind.ZoomReset,
        highlighted = availability.canToggleMinimap && showMinimap,
        enabled = availability.canToggleMinimap,
        onClick = onToggleMinimap,
    )
    ToolbarVerticalDivider()

    // Microsoft Word-style Installed System Font & Point Size Picker
    FluentWordFontPicker(
        fontSpec = diagramFontSpec,
        onFontSpecChange = onDiagramFontSpecChange,
        compact = false,
        enabled = availability.canEditDiagramFont,
    )

    ToolbarVerticalDivider()

    // Global Unified Diagram Visual Theme ComboBox
    RibbonDiagramThemeComboBox(
        selectedTheme = diagramTheme,
        onSelectTheme = onSelectDiagramTheme,
        lang = lang,
        enabled = availability.hasActiveDiagram,
        compact = false,
    )

    ToolbarVerticalDivider()

    // Style Preset Dropdown
    val styleEnabled = availability.canEditDiagramStyle
    Box {
        Row(
            modifier = Modifier
                .height(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(
                    width = 1.dp,
                    color = if (styleEnabled) ArkivColors.ControlBorder else Color(0xFFE2E8F0),
                    shape = RoundedCornerShape(4.dp),
                )
                .background(if (styleEnabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
                .clickable(enabled = styleEnabled) { showPresetMenu = true }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (styleEnabled) activeStylePreset.swatchColor
                        else activeStylePreset.swatchColor.copy(alpha = 0.4f),
                    )
                    .border(
                        width = 1.dp,
                        color = if (styleEnabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
            Text(
                UmlTerminology.stylePresetLabel(activeStylePreset, lang),
                fontSize = 11.5.sp,
                color = if (styleEnabled) ArkivColors.TextPrimary else Color(0xFF94A3B8),
            )
            ChevronDownIcon(
                tint = if (styleEnabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
                modifier = Modifier.size(9.dp),
            )
        }
        DropdownMenu(
            expanded = styleEnabled && showPresetMenu,
            onDismissRequest = { showPresetMenu = false },
        ) {
            ElementStylePreset.entries.forEach { preset ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(preset.swatchColor)
                                    .border(1.dp, Color(0xFF475569), RoundedCornerShape(3.dp)),
                            )
                            Text(UmlTerminology.stylePresetLabel(preset, lang), fontSize = 12.sp)
                        }
                    },
                    onClick = {
                        showPresetMenu = false
                        onApplyStylePreset(preset)
                    },
                )
            }
        }
    }

    // Fill / Line / Font Color Pickers
    Box {
        RibbonColorSwatchButton(str("ribbon_fill"), Color(0xFFDBEAFE), enabled = styleEnabled) {
            showFillMenu = true
        }
        ColorDropdownMenu(styleEnabled && showFillMenu, { showFillMenu = false }, colorPalette, onApplyFillColor)
    }
    Box {
        RibbonColorSwatchButton(str("ribbon_border"), Color(0xFF0078D4), enabled = styleEnabled) {
            showBorderMenu = true
        }
        DropdownMenu(expanded = styleEnabled && showBorderMenu, onDismissRequest = { showBorderMenu = false }) {
            listOf(
                1 to str("ribbon_border_px", 1),
                2 to str("ribbon_border_px", 2),
                3 to str("ribbon_border_px", 3),
            ).forEach { (w, lbl) ->
                DropdownMenuItem(
                    text = { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                    onClick = {
                        showBorderMenu = false
                        onApplyBorderWidth(w)
                    },
                )
            }
            colorPalette.forEach { (name, rgb) ->
                DropdownMenuItem(
                    text = { ColorMenuRow(name, rgb) },
                    onClick = {
                        showBorderMenu = false
                        onApplyBorderColor(rgb)
                    },
                )
            }
        }
    }
    Box {
        RibbonColorSwatchButton(str("ribbon_text"), Color(0xFF1E293B), enabled = styleEnabled) {
            showFontMenu = true
        }
        ColorDropdownMenu(styleEnabled && showFontMenu, { showFontMenu = false }, colorPalette, onApplyFontColor)
    }

    ToolbarVerticalDivider()

    // Alignment & Sizing Tools (matching Stitch Layout tab)
    val alignEnabled = availability.canAlignElements
    AlignmentGlyphButton(str("align_left"), GlyphKind.AlignLeft, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignLeft) }
    AlignmentGlyphButton(str("align_center_h"), GlyphKind.AlignCenterH, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignCenterHorizontal) }
    AlignmentGlyphButton(str("align_right"), GlyphKind.AlignRight, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignRight) }
    AlignmentGlyphButton(str("align_top"), GlyphKind.AlignTop, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignTop) }
    AlignmentGlyphButton(str("align_middle_v"), GlyphKind.AlignMiddleV, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignMiddleVertical) }
    AlignmentGlyphButton(str("align_distribute_h"), GlyphKind.DistributeH, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.DistributeHorizontally) }
    AlignmentGlyphButton(str("align_distribute_v"), GlyphKind.DistributeV, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.DistributeVertically) }
    RibbonPillButton(
        label = str("ribbon_same_size"),
        icon = FluentRibbonIconKind.SameSizeBox,
        enabled = alignEnabled,
        onClick = { onAlignAction(DiagramAlignmentAction.MatchBothSizes) },
    )

    ToolbarVerticalDivider()

    // Routing Dropdown
    Box {
        val routeLabel = UmlTerminology.routingModeLabel(routingMode, lang)
        RibbonPillButton(
            label = "${str("ribbon_route_prefix")}: $routeLabel ▾",
            icon = FluentRibbonIconKind.RouteOrthogonal,
            enabled = availability.canChangeRoutingMode,
            onClick = { showRouteMenu = true },
        )
        DropdownMenu(
            expanded = availability.canChangeRoutingMode && showRouteMenu,
            onDismissRequest = { showRouteMenu = false },
        ) {
            ConnectorRoutingMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(UmlTerminology.routingModeLabel(mode, lang), fontSize = 12.sp) },
                    onClick = {
                        showRouteMenu = false
                        onSelectRoutingMode(mode)
                    },
                )
            }
        }
    }

    // Auto-Layout Dropdown
    Box {
        RibbonPrimaryButton(
            label = str("ribbon_auto_layout_menu"),
            icon = FluentRibbonIconKind.AutoLayoutTree,
            enabled = availability.canAutoLayout,
            onClick = { showLayoutMenu = true },
        )
        DropdownMenu(
            expanded = availability.canAutoLayout && showLayoutMenu,
            onDismissRequest = { showLayoutMenu = false },
        ) {
            DropdownMenuItem(
                text = { Text(str("ribbon_layout_top_down"), fontSize = 12.sp) },
                onClick = {
                    showLayoutMenu = false
                    onAutoLayoutClick(false)
                },
            )
            DropdownMenuItem(
                text = { Text(str("ribbon_layout_left_right"), fontSize = 12.sp) },
                onClick = {
                    showLayoutMenu = false
                    onAutoLayoutClick(true)
                },
            )
        }
    }
}
