package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.SpatialHitTester
import com.example.komposearkiv.diagram.canvas.TextMeasureCache
import com.example.komposearkiv.diagram.canvas.UmlDiagramRenderer
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.theme.ArkivColors

@Composable
fun UmlCanvasPane(
    diagram: EaDiagram?,
    snapshot: DiagramRenderSnapshot,
    selectedObjectIds: Set<Int>,
    selectedConnectorId: Int?,
    activeTool: ToolboxEntry?,
    marqueeSelectMode: Boolean = false,
    onToggleMarqueeMode: (Boolean) -> Unit = {},
    showGrid: Boolean = true,
    routingMode: ConnectorRoutingMode,
    diagramFontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT,
    diagramTheme: DiagramVisualTheme = DiagramVisualTheme.DEFAULT,
    viewport: ViewportState,
    onViewportChange: (ViewportState) -> Unit,
    onSelectObjects: (Set<Int>) -> Unit,
    onSelectConnector: (Int?) -> Unit,
    onPlaceNodeAt: (ToolboxEntry.NodeTool, Offset) -> Unit,
    onCreateConnector: (ToolboxEntry.ConnectorTool, Int, Int) -> Unit,
    onQuicklinkConnect: (sourceId: Int, targetId: Int, QuicklinkSuggestion) -> Unit = { _, _, _ -> },
    onQuicklinkCreateAndConnect: (sourceId: Int, worldPos: Offset, QuicklinkSuggestion) -> Unit = { _, _, _ -> },
    onCommitMove: (List<EaDiagramObject>, Offset) -> Unit,
    onCommitResize: (EaDiagramObject, EaDiagramObject) -> Unit = { _, _ -> },
    onRenameElement: (Int, String, String) -> Unit,
    onRenameConnector: (Int, String, String) -> Unit = { _, _, _ -> },
    onCycleRoutingMode: () -> Unit,
    onAutoLayoutClick: () -> Unit,
    onAutoLayoutLrClick: () -> Unit = {},
    onExportPngClick: () -> Unit,
    onExportSvgClick: () -> Unit = {},
    onInlineEditingChange: (Boolean) -> Unit = {},
    onCanvasFocusChange: (Boolean) -> Unit = {},
    onDeleteSelection: () -> Unit = {},
    showMinimap: Boolean = true,
    onToggleGrid: () -> Unit = {},
    onToggleMinimap: () -> Unit = {},
    onResetZoomClick: () -> Unit = {},
    canTransformMda: Boolean = false,
    onTransformMdaClick: () -> Unit = {},
    compositeObjectIds: Set<Int> = emptySet(),
    allDiagrams: List<EaDiagram> = emptyList(),
    onOpenOrCreateComposite: (Int) -> Unit = {},
    onUnlinkComposite: (Int) -> Unit = {},
    onFindInDiagrams: (Int) -> Unit = {},
    onBringToFront: () -> Unit = {},
    onSendToBack: () -> Unit = {},
    onUpdateConnectorWaypoints: (connectorId: Int, waypoints: List<Offset>, statusKey: String) -> Unit = { _, _, _ -> },
    onResetConnectorWaypoints: (Int) -> Unit = {},
    onReverseConnector: (Int) -> Unit = {},
    hasClipboard: Boolean = false,
    onCopySelection: () -> Unit = {},
    onDuplicateSelection: () -> Unit = {},
    onPasteNewAt: (Offset) -> Unit = {},
    onPasteLinkAt: (Offset) -> Unit = {},
    activeDragPayload: CanvasDragPayload? = null,
    dragWindowPosPx: Offset = Offset.Zero,
    onCanvasBoundsInWindowChange: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val textMeasurer = rememberTextMeasurer()
    val textCache = remember { TextMeasureCache() }
    val hitTester = remember { SpatialHitTester() }
    val canvasFocusRequester = remember { FocusRequester() }
    val state = rememberCanvasInteractionState(
        viewport = viewport,
        onInlineEditingChange = onInlineEditingChange,
    )

    LaunchedEffect(snapshot.diagramObjects, snapshot.elementsById) {
        hitTester.rebuild(snapshot.diagramObjects, snapshot.elementsById)
    }
    remember(snapshot.diagramObjects, snapshot.elementsById) {
        hitTester.rebuild(snapshot.diagramObjects, snapshot.elementsById)
    }

    LaunchedEffect(diagram?.diagramId) {
        if (diagram != null) {
            runCatching { canvasFocusRequester.requestFocus() }
        }
    }

    val lifelineIds = remember(snapshot.elementsById) {
        snapshot.elementsById.values.filter { it.objectType == "Lifeline" }.map { it.objectId }.toSet()
    }

    val startInlineRename: (Int) -> Unit = { objId ->
        state.startInlineRename(snapshot, objId)
    }
    val startInlineConnectorRename: (Int) -> Unit = { connId ->
        state.startInlineConnectorRename(snapshot, connId)
    }
    val commitInlineEditIfActive: () -> Unit = {
        state.commitInlineEditIfActive(snapshot, onRenameElement, onRenameConnector)
    }

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = ArkivColors.SurfaceWhite,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Diagram Context Strip
            CanvasDiagramContextStrip(
                diagram = diagram,
                activeTool = activeTool,
                marqueeSelectMode = marqueeSelectMode,
                routingMode = routingMode,
                lang = lang,
                onToggleMarqueeMode = onToggleMarqueeMode,
                onCycleRoutingMode = onCycleRoutingMode,
                onAutoLayoutClick = onAutoLayoutClick,
                onExportPngClick = onExportPngClick,
                onExportSvgClick = onExportSvgClick,
            )

            // Main Native Compose Canvas & Floating Overlays
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(diagramTheme.palette.canvasBackground)
                    .onGloballyPositioned { coords ->
                        val bounds = coords.boundsInWindow()
                        state.localCanvasBoundsInWindow = bounds
                        onCanvasBoundsInWindowChange(bounds)
                    }
                    .clipToBounds(),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .canvasGestureAndKeyController(
                            state = state,
                            canvasFocusRequester = canvasFocusRequester,
                            hitTester = hitTester,
                            diagram = diagram,
                            snapshot = snapshot,
                            selectedObjectIds = selectedObjectIds,
                            selectedConnectorId = selectedConnectorId,
                            activeTool = activeTool,
                            marqueeSelectMode = marqueeSelectMode,
                            routingMode = routingMode,
                            lifelineIds = lifelineIds,
                            compositeObjectIds = compositeObjectIds,
                            allDiagrams = allDiagrams,
                            canTransformMda = canTransformMda,
                            hasClipboard = hasClipboard,
                            lang = lang,
                            onCanvasFocusChange = onCanvasFocusChange,
                            onDeleteSelection = onDeleteSelection,
                            onViewportChange = onViewportChange,
                            onSelectObjects = onSelectObjects,
                            onSelectConnector = onSelectConnector,
                            onPlaceNodeAt = onPlaceNodeAt,
                            onCreateConnector = onCreateConnector,
                            onCommitMove = onCommitMove,
                            onCommitResize = onCommitResize,
                            onOpenOrCreateComposite = onOpenOrCreateComposite,
                            onUpdateConnectorWaypoints = onUpdateConnectorWaypoints,
                            onCommitInlineEdit = commitInlineEditIfActive,
                            onStartInlineRename = startInlineRename,
                            onStartInlineConnectorRename = startInlineConnectorRename,
                        ),
                ) {
                    val vp = state.localViewport
                    if (showGrid) {
                        UmlDiagramRenderer.drawGrid(this, vp, theme = diagramTheme)
                    }
                    val visibleWorld = vp.visibleWorldRect(size.width, size.height)
                    val visible = hitTester.queryVisible(visibleWorld)
                    UmlDiagramRenderer.renderDiagram(
                        drawScope = this,
                        snapshot = snapshot,
                        visibleObjects = visible,
                        viewport = vp,
                        textMeasurer = textMeasurer,
                        textCache = textCache,
                        selectedObjectIds = selectedObjectIds,
                        selectedConnectorId = selectedConnectorId,
                        dragDeltaWorld = state.dragDeltaWorld,
                        resizingObjectId = state.resizingObject?.objectId,
                        activeResizeHandle = state.activeResizeHandle,
                        resizeDeltaWorld = state.resizeDeltaWorld,
                        routingMode = routingMode,
                        fontSpec = diagramFontSpec,
                        theme = diagramTheme,
                        pendingConnectionStart = state.pendingConnStartWorld,
                        pendingConnectionEnd = state.pendingConnEndWorld,
                        marqueeWorldRect = state.activeMarqueeWorldRect,
                        compositeObjectIds = compositeObjectIds,
                        alignmentGuides = state.activeAlignmentGuides,
                        draggingWaypointsConnectorId = state.draggingWaypointConnId,
                        draggingWaypointsOverride = state.draggingWaypointsList,
                        activeWaypointIndex = state.activeWaypointIdx,
                    )

                    drawCanvasDropFootprintPreview(
                        activeDragPayload = activeDragPayload,
                        diagram = diagram,
                        dragWindowPosPx = dragWindowPosPx,
                        canvasBoundsInWindow = state.localCanvasBoundsInWindow,
                        viewport = vp,
                    )
                }

                // Quicklink Picker Popup
                val activeMenu = state.quicklinkMenu
                if (activeMenu != null) {
                    val targetName = activeMenu.targetId?.let { tid ->
                        snapshot.elementsById[tid]?.name
                    }
                    QuicklinkPopupMenu(
                        dropScreenPos = activeMenu.dropScreenPos,
                        isConnectingExistingTarget = activeMenu.targetId != null,
                        targetElementName = targetName,
                        suggestions = activeMenu.suggestions,
                        canvasWidthPx = state.localCanvasBoundsInWindow.width,
                        canvasHeightPx = state.localCanvasBoundsInWindow.height,
                        onSelectSuggestion = { suggestion ->
                            if (activeMenu.targetId != null) {
                                onQuicklinkConnect(activeMenu.sourceId, activeMenu.targetId, suggestion)
                            } else {
                                onQuicklinkCreateAndConnect(activeMenu.sourceId, activeMenu.dropWorldPos, suggestion)
                            }
                            state.quicklinkMenu = null
                        },
                    )
                }

                // Inline Text Editor Overlay (double-click or F2 rename on Element or Connector)
                CanvasInlineRenameOverlay(
                    state = state,
                    snapshot = snapshot,
                    routingMode = routingMode,
                    lifelineIds = lifelineIds,
                    diagramFontSpec = diagramFontSpec,
                    canvasFocusRequester = canvasFocusRequester,
                    onCommitEdit = commitInlineEditIfActive,
                )

                // Pan & Zoom Floating Minimap (bottom-right)
                if (showMinimap && diagram != null) {
                    CanvasMinimapOverlay(
                        snapshot = snapshot,
                        selectedObjectIds = selectedObjectIds,
                        viewport = state.localViewport,
                        canvasWidthPx = state.localCanvasBoundsInWindow.width,
                        canvasHeightPx = state.localCanvasBoundsInWindow.height,
                        onViewportChange = { nextVp ->
                            state.localViewport = nextVp
                            onViewportChange(nextVp)
                        },
                        onHide = onToggleMinimap,
                        diagramTheme = diagramTheme,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                    )
                }

                // Right-Click Contextual Menu Overlay
                val activeCtxMenu = state.contextMenuState
                if (activeCtxMenu != null) {
                    CanvasContextMenuOverlay(
                        menuState = activeCtxMenu,
                        canvasWidthPx = state.localCanvasBoundsInWindow.width,
                        canvasHeightPx = state.localCanvasBoundsInWindow.height,
                        showGrid = showGrid,
                        showMinimap = showMinimap,
                        onDismiss = { state.contextMenuState = null },
                        onOpenOrCreateComposite = onOpenOrCreateComposite,
                        onUnlinkComposite = onUnlinkComposite,
                        onCopySelection = onCopySelection,
                        onDuplicateSelection = onDuplicateSelection,
                        onRenameElement = { objId -> startInlineRename(objId) },
                        onFindInDiagrams = onFindInDiagrams,
                        onBringToFront = onBringToFront,
                        onSendToBack = onSendToBack,
                        onDeleteSelection = onDeleteSelection,
                        onAddBendPointAt = { connId, worldPos ->
                            val conn = snapshot.connectors.firstOrNull { it.connectorId == connId }
                            if (conn != null) {
                                val existingManual = ConnectorWaypointCodec.decodeWaypoints(conn.styleEx)
                                val fullPts = computeConnectorFullPolyline(conn, snapshot, routingMode, lifelineIds)
                                val (updatedPts, _) = ConnectorWaypointCodec.insertWaypointAtNearestSegment(
                                    existingManual = existingManual,
                                    fullPolyline = fullPts,
                                    worldPos = worldPos,
                                )
                                onUpdateConnectorWaypoints(connId, updatedPts, "ws_status_waypoint_added")
                            }
                        },
                        onRemoveNearestBendPointAt = { connId, worldPos ->
                            val conn = snapshot.connectors.firstOrNull { it.connectorId == connId }
                            if (conn != null) {
                                val existingManual = ConnectorWaypointCodec.decodeWaypoints(conn.styleEx)
                                val updatedPts = ConnectorWaypointCodec.removeNearestWaypoint(existingManual, worldPos)
                                onUpdateConnectorWaypoints(connId, updatedPts, "ws_status_waypoint_removed")
                            }
                        },
                        onResetBendPoints = onResetConnectorWaypoints,
                        onReverseConnector = onReverseConnector,
                        onRenameConnector = { connId -> startInlineConnectorRename(connId) },
                        onPasteNewAt = onPasteNewAt,
                        onPasteLinkAt = onPasteLinkAt,
                        onAutoLayoutTb = onAutoLayoutClick,
                        onAutoLayoutLr = onAutoLayoutLrClick,
                        onTransformMda = onTransformMdaClick,
                        onResetCamera = onResetZoomClick,
                        onToggleGrid = onToggleGrid,
                        onToggleMinimap = onToggleMinimap,
                        onExportPng = onExportPngClick,
                        onExportSvg = onExportSvgClick,
                    )
                }
            }
        }
    }
}
