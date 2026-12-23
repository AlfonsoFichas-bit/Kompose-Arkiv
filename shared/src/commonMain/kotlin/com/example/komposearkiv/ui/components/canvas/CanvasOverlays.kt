package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.ConnectorRouter
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.diagram.typography.SystemFontRegistry
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.roundToInt

@Composable
internal fun CanvasDiagramContextStrip(
    diagram: EaDiagram?,
    activeTool: ToolboxEntry?,
    marqueeSelectMode: Boolean,
    routingMode: ConnectorRoutingMode,
    lang: AppLanguage,
    onToggleMarqueeMode: (Boolean) -> Unit,
    onCycleRoutingMode: () -> Unit,
    onAutoLayoutClick: () -> Unit,
    onExportPngClick: () -> Unit,
    onExportSvgClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color.White)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = diagram?.name ?: str("canvas_no_active_diagram"),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = ArkivColors.TextPrimary,
        )
        if (diagram != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(ArkivColors.SelectionBlueSubtle)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = UmlTerminology.diagramTypeShortBadge(diagram.diagramType, lang),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.AccentBlue,
                )
            }
        }
        if (activeTool != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFECFDF5))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = str("canvas_active_tool_prefix", activeTool.label),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF047857),
                )
            }
        } else if (marqueeSelectMode) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(ArkivColors.SelectionBlueSubtle)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = str("canvas_box_multiselect_active"),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = ArkivColors.AccentBlue,
                )
            }
        }

        Spacer(Modifier.weight(1f))

        CanvasHeaderPill(
            label = str("canvas_box_select"),
            highlighted = marqueeSelectMode,
            onClick = { onToggleMarqueeMode(!marqueeSelectMode) },
        )
        CanvasHeaderPill(
            label = "${str("ribbon_route_prefix")}: ${UmlTerminology.routingModeLabel(routingMode, lang)}",
            onClick = onCycleRoutingMode,
        )
        CanvasHeaderPill(label = str("canvas_auto_layout"), onClick = onAutoLayoutClick)
        CanvasHeaderPill(label = str("canvas_save_png"), highlighted = true, onClick = onExportPngClick)
        CanvasHeaderPill(label = str("canvas_save_svg"), highlighted = true, onClick = onExportSvgClick)
    }

    HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)
}

@Composable
private fun CanvasHeaderPill(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (highlighted) ArkivColors.SelectionBlue else ArkivColors.SurfaceSubtle)
            .border(
                1.dp,
                if (highlighted) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (highlighted) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
        )
    }
}

/**
 * Live drop footprint preview when dragging elements from the Toolbox or Project Browser onto the canvas.
 */
internal fun DrawScope.drawCanvasDropFootprintPreview(
    activeDragPayload: CanvasDragPayload?,
    diagram: EaDiagram?,
    dragWindowPosPx: Offset,
    canvasBoundsInWindow: Rect,
    viewport: ViewportState,
) {
    if (activeDragPayload == null || diagram == null) return

    val dropWorld = computeDropWorldPosition(dragWindowPosPx, canvasBoundsInWindow, viewport)
    val footprintWorld = dropWorld?.let { computeDropWorldFootprint(activeDragPayload, it) }
    val canDropFootprint = when (activeDragPayload) {
        is CanvasDragPayload.ToolboxNode -> true
        is CanvasDragPayload.RepositoryElement ->
            UmlToolboxCatalog.isObjectTypeAllowedInDiagram(diagram.diagramType, activeDragPayload.element.objectType)
        is CanvasDragPayload.RepositoryDiagram -> false
    }
    if (footprintWorld != null && canDropFootprint) {
        val topLeftScreen = viewport.worldToScreen(footprintWorld.topLeft)
        val bottomRightScreen = viewport.worldToScreen(footprintWorld.bottomRight)
        val previewSize = Size(
            (bottomRightScreen.x - topLeftScreen.x).coerceAtLeast(16f),
            (bottomRightScreen.y - topLeftScreen.y).coerceAtLeast(16f),
        )
        drawRoundRect(
            color = ArkivColors.AccentBlue.copy(alpha = 0.09f),
            topLeft = topLeftScreen,
            size = previewSize,
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = ArkivColors.AccentBlue,
            topLeft = topLeftScreen,
            size = previewSize,
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(
                width = 1.75f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f),
            ),
        )
    }
}

/**
 * Screen-space inline `BasicTextField` overlay for double-click or `F2` renaming of diagram elements and connectors.
 */
@Composable
internal fun CanvasInlineRenameOverlay(
    state: CanvasInteractionState,
    snapshot: DiagramRenderSnapshot,
    routingMode: ConnectorRoutingMode,
    lifelineIds: Set<Int>,
    diagramFontSpec: DiagramFontSpec,
    canvasFocusRequester: FocusRequester,
    onCommitEdit: () -> Unit,
) {
    val activeEditId = state.editingObjectId
    val activeConnEditId = state.editingConnectorId
    if (activeEditId == null && activeConnEditId == null) return

    val density = LocalDensity.current
    val editPlacement = activeEditId?.let { id -> snapshot.diagramObjects.firstOrNull { it.objectId == id } }
    val editElement = activeEditId?.let { snapshot.elementsById[it] }
    val editConnector = activeConnEditId?.let { cid -> snapshot.connectors.firstOrNull { it.connectorId == cid } }
    val focusKey = activeEditId ?: (-(activeConnEditId ?: 1))
    val focusRequester = remember(focusKey) { FocusRequester() }
    LaunchedEffect(focusKey) {
        focusRequester.requestFocus()
    }
    val commitEdit = {
        onCommitEdit()
        runCatching { canvasFocusRequester.requestFocus() }
        Unit
    }
    val cancelEdit = {
        state.cancelInlineEdit()
        runCatching { canvasFocusRequester.requestFocus() }
        Unit
    }
    val connectorMidWorld = remember(editConnector, snapshot.diagramObjects, routingMode, lifelineIds, snapshot.elementsById) {
        if (editConnector == null) {
            null
        } else {
            val srcRect = snapshot.diagramObjects.firstOrNull { it.objectId == editConnector.startObjectId }?.toRect()
            val dstRect = snapshot.diagramObjects.firstOrNull { it.objectId == editConnector.endObjectId }?.toRect()
            if (srcRect != null && dstRect != null) {
                val pts = ConnectorRouter.computeWaypoints(
                    source = srcRect,
                    target = dstRect,
                    mode = routingMode,
                    connector = editConnector,
                    isLifelinePair = editConnector.startObjectId in lifelineIds && editConnector.endObjectId in lifelineIds,
                    sourceType = snapshot.elementsById[editConnector.startObjectId]?.objectType,
                    targetType = snapshot.elementsById[editConnector.endObjectId]?.objectType,
                )
                ConnectorRouter.connectorMidpoint(pts)
            } else {
                Offset(160f, 120f)
            }
        }
    }
    val widthDp = with(density) {
        if (activeConnEditId != null) {
            168.dp
        } else if (editElement?.objectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION) {
            136.dp
        } else {
            val worldWidth = ((editPlacement?.rectRight ?: 200) - (editPlacement?.rectLeft ?: 40)).toFloat()
            (worldWidth * state.localViewport.zoom).toDp().coerceIn(140.dp, 320.dp)
        }
    }
    val inlineFontFamily = remember(diagramFontSpec.familyName) {
        SystemFontRegistry.resolveFontFamily(diagramFontSpec.familyName, bold = true)
    }

    Box(
        modifier = Modifier
            .offset {
                val vp = state.localViewport
                if (connectorMidWorld != null) {
                    val screenMid = vp.worldToScreen(connectorMidWorld)
                    IntOffset(
                        (screenMid.x - with(density) { 84.dp.toPx() }).roundToInt().coerceAtLeast(4),
                        (screenMid.y - with(density) { 16.dp.toPx() }).roundToInt().coerceAtLeast(4),
                    )
                } else {
                    val worldLeft = when (editElement?.objectType) {
                        ChenErGeometry.OBJ_CHEN_ATTRIBUTE ->
                            (((editPlacement?.rectLeft ?: 60) + (editPlacement?.rectRight ?: 88)) * 0.5f - 65f)
                        ChenErGeometry.OBJ_CHEN_SPECIALIZATION ->
                            ((editPlacement?.rectRight ?: 120) + 4).toFloat()
                        else -> (editPlacement?.rectLeft ?: 60).toFloat()
                    }
                    val worldTop = when (editElement?.objectType) {
                        "Actor" -> ((editPlacement?.rectBottom ?: 160) - 24).toFloat()
                        "UseCase", ChenErGeometry.OBJ_CHEN_ENTITY, ChenErGeometry.OBJ_CHEN_RELATIONSHIP ->
                            (((editPlacement?.rectTop ?: 60) + (editPlacement?.rectBottom ?: 140)) * 0.5f - 14f)
                        ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> ((editPlacement?.rectTop ?: 60) - 28).toFloat()
                        ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> ((editPlacement?.rectTop ?: 60) - 8).toFloat()
                        else -> (editPlacement?.rectTop ?: 60).toFloat() + 4f
                    }
                    val screenPt = vp.worldToScreen(Offset(worldLeft, worldTop))
                    IntOffset(
                        screenPt.x.roundToInt() + 4,
                        screenPt.y.roundToInt(),
                    )
                }
            }
            .width(widthDp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White)
            .border(1.5.dp, ArkivColors.AccentBlue, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        if (state.editingField.text.isEmpty() && activeConnEditId != null) {
            Text(
                text = str("canvas_conn_label_placeholder"),
                fontSize = 12.sp,
                color = ArkivColors.TextMuted,
            )
        }
        BasicTextField(
            value = state.editingField,
            onValueChange = { state.editingField = it },
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 12.5.sp,
                fontFamily = inlineFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            ),
            cursorBrush = SolidColor(ArkivColors.AccentBlue),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .desktopTextFieldDeleteSupport(
                    value = state.editingField,
                    onValueChange = { state.editingField = it },
                    onEnter = commitEdit,
                    onEscape = cancelEdit,
                ),
        )
    }
}
