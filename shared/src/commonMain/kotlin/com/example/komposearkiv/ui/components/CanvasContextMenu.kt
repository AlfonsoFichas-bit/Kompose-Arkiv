package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.max
import kotlin.math.roundToInt

sealed interface CanvasContextTarget {
    data class ElementTarget(
        val objectId: Int,
        val element: EaElement,
        val compositeChildDiagram: EaDiagram?,
        val canBeComposite: Boolean,
    ) : CanvasContextTarget

    data class ConnectorTarget(
        val connector: EaConnector,
        val worldPos: Offset,
        val hasManualWaypoints: Boolean,
    ) : CanvasContextTarget

    data class EmptyCanvasTarget(
        val worldPos: Offset,
        val canTransformMda: Boolean,
        val hasClipboard: Boolean = false,
    ) : CanvasContextTarget
}

data class CanvasContextMenuState(
    val screenPos: Offset,
    val target: CanvasContextTarget,
)

/**
 * Fluent Design right-click context menu overlay for the diagram canvas, adapting to:
 * - **Element** (Composite sub-diagram open/create/unlink, Rename F2, Find in All Diagrams Ctrl+U, Z-Order, Delete)
 * - **Connector** (Add/Remove/Reset Bend Points, Reverse Ends, Rename F2, Delete)
 * - **Empty Canvas** (Auto-Layout TB/LR, MDA Transformation, Reset/Fit Camera, Grid & Minimap toggles, PNG/SVG export)
 */
@Composable
fun CanvasContextMenuOverlay(
    menuState: CanvasContextMenuState,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    showGrid: Boolean,
    showMinimap: Boolean,
    onDismiss: () -> Unit,
    // Element callbacks
    onOpenOrCreateComposite: (objectId: Int) -> Unit,
    onUnlinkComposite: (objectId: Int) -> Unit,
    onCopySelection: () -> Unit = {},
    onDuplicateSelection: () -> Unit = {},
    onRenameElement: (objectId: Int) -> Unit,
    onFindInDiagrams: (objectId: Int) -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onDeleteSelection: () -> Unit,
    // Connector callbacks
    onAddBendPointAt: (connectorId: Int, worldPos: Offset) -> Unit,
    onRemoveNearestBendPointAt: (connectorId: Int, worldPos: Offset) -> Unit,
    onResetBendPoints: (connectorId: Int) -> Unit,
    onReverseConnector: (connectorId: Int) -> Unit,
    onRenameConnector: (connectorId: Int) -> Unit,
    // Canvas callbacks
    onPasteNewAt: (worldPos: Offset) -> Unit = {},
    onPasteLinkAt: (worldPos: Offset) -> Unit = {},
    onAutoLayoutTb: () -> Unit,
    onAutoLayoutLr: () -> Unit,
    onTransformMda: () -> Unit,
    onResetCamera: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleMinimap: () -> Unit,
    onExportPng: () -> Unit,
    onExportSvg: () -> Unit,
) {
    val density = LocalDensity.current
    val menuWidthDp = 248.dp
    val menuWidthPx = with(density) { menuWidthDp.toPx() }
    val estMenuHeightPx = with(density) { 270.dp.toPx() }
    val clampedX = menuState.screenPos.x
        .coerceIn(8f, max(8f, canvasWidthPx - menuWidthPx - 12f))
        .roundToInt()
    val clampedY = menuState.screenPos.y
        .coerceIn(8f, max(8f, canvasHeightPx - estMenuHeightPx))
        .roundToInt()

    Surface(
        modifier = Modifier
            .offset { IntOffset(clampedX, clampedY) }
            .width(menuWidthDp),
        shape = RoundedCornerShape(7.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            when (val target = menuState.target) {
                is CanvasContextTarget.ElementTarget -> {
                    ContextMenuHeader(
                        title = str("ctx_header_element"),
                        subtitle = target.element.name.ifBlank { target.element.objectType },
                    )
                    if (target.compositeChildDiagram != null) {
                        ContextMenuItem(
                            iconGlyph = "∞",
                            label = str("composite_open_subdiagram", target.compositeChildDiagram.name),
                            accent = true,
                        ) {
                            onDismiss()
                            onOpenOrCreateComposite(target.objectId)
                        }
                        ContextMenuItem(
                            iconGlyph = "⊘",
                            label = str("composite_unlink_subdiagram"),
                        ) {
                            onDismiss()
                            onUnlinkComposite(target.objectId)
                        }
                        ContextMenuDivider()
                    } else if (target.canBeComposite) {
                        ContextMenuItem(
                            iconGlyph = "∞",
                            label = str("composite_create_subdiagram"),
                            accent = true,
                        ) {
                            onDismiss()
                            onOpenOrCreateComposite(target.objectId)
                        }
                        ContextMenuDivider()
                    }

                    ContextMenuItem(iconGlyph = "⎘", label = str("ctx_copy_ctrl_c")) {
                        onDismiss()
                        onCopySelection()
                    }
                    ContextMenuItem(iconGlyph = "⧉", label = str("ctx_duplicate_ctrl_d")) {
                        onDismiss()
                        onDuplicateSelection()
                    }
                    ContextMenuDivider()
                    ContextMenuItem(iconGlyph = "✎", label = str("ctx_rename_f2")) {
                        onDismiss()
                        onRenameElement(target.objectId)
                    }
                    ContextMenuItem(iconGlyph = "⌕", label = str("ctx_find_in_diagrams")) {
                        onDismiss()
                        onFindInDiagrams(target.objectId)
                    }
                    ContextMenuDivider()
                    ContextMenuItem(iconGlyph = "⤒", label = str("ctx_bring_to_front")) {
                        onDismiss()
                        onBringToFront()
                    }
                    ContextMenuItem(iconGlyph = "⤓", label = str("ctx_send_to_back")) {
                        onDismiss()
                        onSendToBack()
                    }
                    ContextMenuDivider()
                    ContextMenuItem(
                        iconGlyph = "✕",
                        label = str("ctx_delete_from_diagram"),
                        destructive = true,
                    ) {
                        onDismiss()
                        onDeleteSelection()
                    }
                }

                is CanvasContextTarget.ConnectorTarget -> {
                    val conn = target.connector
                    val isChenAttrStem = conn.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK
                    ContextMenuHeader(
                        title = str("ctx_header_connector"),
                        subtitle = conn.name.ifBlank { conn.connectorType },
                    )
                    if (!isChenAttrStem) {
                        ContextMenuItem(
                            iconGlyph = "◆",
                            label = str("ctx_add_bend_point"),
                            accent = true,
                        ) {
                            onDismiss()
                            onAddBendPointAt(conn.connectorId, target.worldPos)
                        }
                        if (target.hasManualWaypoints) {
                            ContextMenuItem(iconGlyph = "◇", label = str("ctx_remove_bend_point")) {
                                onDismiss()
                                onRemoveNearestBendPointAt(conn.connectorId, target.worldPos)
                            }
                            ContextMenuItem(iconGlyph = "↺", label = str("ctx_reset_bend_points")) {
                                onDismiss()
                                onResetBendPoints(conn.connectorId)
                            }
                        }
                        ContextMenuDivider()
                        ContextMenuItem(iconGlyph = "⇄", label = str("ctx_reverse_connector")) {
                            onDismiss()
                            onReverseConnector(conn.connectorId)
                        }
                        if (conn.connectorType != "NoteLink") {
                            ContextMenuItem(iconGlyph = "✎", label = str("ctx_rename_f2")) {
                                onDismiss()
                                onRenameConnector(conn.connectorId)
                            }
                        }
                        ContextMenuDivider()
                    }
                    ContextMenuItem(
                        iconGlyph = "✕",
                        label = str("ctx_delete_connector"),
                        destructive = true,
                    ) {
                        onDismiss()
                        onDeleteSelection()
                    }
                }

                is CanvasContextTarget.EmptyCanvasTarget -> {
                    ContextMenuHeader(title = str("ctx_header_canvas"), subtitle = null)
                    if (target.hasClipboard) {
                        ContextMenuItem(
                            iconGlyph = "⎘",
                            label = str("ctx_paste_new_ctrl_v"),
                            accent = true,
                        ) {
                            onDismiss()
                            onPasteNewAt(target.worldPos)
                        }
                        ContextMenuItem(
                            iconGlyph = "⛓",
                            label = str("ctx_paste_link_ctrl_shift_v"),
                        ) {
                            onDismiss()
                            onPasteLinkAt(target.worldPos)
                        }
                        ContextMenuDivider()
                    }
                    ContextMenuItem(iconGlyph = "⇣", label = str("ctx_autolayout_tb")) {
                        onDismiss()
                        onAutoLayoutTb()
                    }
                    ContextMenuItem(iconGlyph = "⇢", label = str("ctx_autolayout_lr")) {
                        onDismiss()
                        onAutoLayoutLr()
                    }
                    if (target.canTransformMda) {
                        ContextMenuItem(
                            iconGlyph = "⚡",
                            label = str("ribbon_transform_mda"),
                            accent = true,
                        ) {
                            onDismiss()
                            onTransformMda()
                        }
                    }
                    ContextMenuDivider()
                    ContextMenuItem(iconGlyph = "⌖", label = str("ctx_fit_or_reset_zoom")) {
                        onDismiss()
                        onResetCamera()
                    }
                    ContextMenuItem(
                        iconGlyph = if (showGrid) "✓" else " ",
                        label = str("ctx_toggle_grid"),
                    ) {
                        onDismiss()
                        onToggleGrid()
                    }
                    ContextMenuItem(
                        iconGlyph = if (showMinimap) "✓" else " ",
                        label = str("ctx_toggle_minimap"),
                    ) {
                        onDismiss()
                        onToggleMinimap()
                    }
                    ContextMenuDivider()
                    ContextMenuItem(iconGlyph = "▣", label = str("canvas_save_png")) {
                        onDismiss()
                        onExportPng()
                    }
                    ContextMenuItem(iconGlyph = "◈", label = str("canvas_save_svg")) {
                        onDismiss()
                        onExportSvg()
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuHeader(title: String, subtitle: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = ArkivColors.TextMuted,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.weight(1f))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.AccentBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)
}

@Composable
private fun ContextMenuDivider() {
    HorizontalDivider(
        color = ArkivColors.DividerHairline,
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun ContextMenuItem(
    iconGlyph: String,
    label: String,
    accent: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val fgColor = when {
        destructive -> ArkivColors.RedFlag
        accent -> ArkivColors.AccentBlue
        else -> ArkivColors.TextPrimary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (accent) ArkivColors.SelectionBlueSubtle else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = iconGlyph,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (destructive) ArkivColors.RedFlag else ArkivColors.AccentBlue,
            modifier = Modifier.width(14.dp),
        )
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Normal,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
