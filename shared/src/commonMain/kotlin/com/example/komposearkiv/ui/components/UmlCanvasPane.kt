package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isAltPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.AlignmentGuideLine
import com.example.komposearkiv.diagram.canvas.ConnectorRouter
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec
import com.example.komposearkiv.diagram.canvas.ResizeHandle
import com.example.komposearkiv.diagram.canvas.SmartAlignmentGuides
import com.example.komposearkiv.diagram.canvas.SpatialHitTester
import com.example.komposearkiv.diagram.canvas.TextMeasureCache
import com.example.komposearkiv.diagram.canvas.UmlDiagramRenderer
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.applyResizeDelta
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.QuicklinkCatalog
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.diagram.typography.SystemFontRegistry
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.roundToInt
import kotlin.time.TimeSource

@OptIn(ExperimentalComposeUiApi::class)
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
    var localCanvasBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val textCache = remember { TextMeasureCache() }
    val hitTester = remember { SpatialHitTester() }
    val canvasFocusRequester = remember { FocusRequester() }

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

    // Isolated high-FPS viewport state so mouse panning only redraws Canvas without recomposing the App shell
    var panningCamera by remember { mutableStateOf(false) }
    var spaceHeldForPan by remember { mutableStateOf(false) }
    var localViewport by remember { mutableStateOf(viewport) }

    LaunchedEffect(viewport) {
        if (!panningCamera) {
            localViewport = viewport
        }
    }

    // Isolated drag, resize, bend-point, smart-alignment & marquee state
    var dragDeltaWorld by remember { mutableStateOf(Offset.Zero) }
    var draggingObjects by remember { mutableStateOf<List<EaDiagramObject>>(emptyList()) }
    var activeAlignmentGuides by remember { mutableStateOf<List<AlignmentGuideLine>>(emptyList()) }
    var resizingObject by remember { mutableStateOf<EaDiagramObject?>(null) }
    var activeResizeHandle by remember { mutableStateOf<ResizeHandle?>(null) }
    var resizeDeltaWorld by remember { mutableStateOf(Offset.Zero) }
    var marqueeStartWorld by remember { mutableStateOf<Offset?>(null) }
    var marqueeCurrentWorld by remember { mutableStateOf<Offset?>(null) }

    // Manual connector bend-point dragging state
    var draggingWaypointConnId by remember { mutableStateOf<Int?>(null) }
    var draggingWaypointsList by remember { mutableStateOf<List<Offset>?>(null) }
    var activeWaypointIdx by remember { mutableStateOf<Int?>(null) }
    var insertedNewWaypointDuringDrag by remember { mutableStateOf(false) }

    // Pending connector / Quicklink rubber-band & floating picker
    var pendingConnSourceId by remember { mutableStateOf<Int?>(null) }
    var pendingConnStartWorld by remember { mutableStateOf<Offset?>(null) }
    var pendingConnEndWorld by remember { mutableStateOf<Offset?>(null) }
    var draggingQuicklink by remember { mutableStateOf(false) }

    data class QuicklinkMenuState(
        val sourceId: Int,
        val targetId: Int?,
        val dropWorldPos: Offset,
        val dropScreenPos: Offset,
        val suggestions: List<QuicklinkSuggestion>,
    )
    var quicklinkMenu by remember { mutableStateOf<QuicklinkMenuState?>(null) }
    var contextMenuState by remember { mutableStateOf<CanvasContextMenuState?>(null) }

    // Inline text editing overlay state (double-click or F2 on elements and connectors)
    var editingObjectId by remember { mutableStateOf<Int?>(null) }
    var editingConnectorId by remember { mutableStateOf<Int?>(null) }
    var editingField by remember { mutableStateOf(TextFieldValue("")) }

    LaunchedEffect(editingObjectId, editingConnectorId) {
        onInlineEditingChange(editingObjectId != null || editingConnectorId != null)
    }

    val startInlineRename: (Int) -> Unit = { objId ->
        val el = snapshot.elementsById[objId]
        if (el != null) {
            editingConnectorId = null
            editingObjectId = el.objectId
            editingField = TextFieldValue(
                text = el.name,
                selection = TextRange(0, el.name.length),
            )
        }
    }

    val startInlineConnectorRename: (Int) -> Unit = { connId ->
        val conn = snapshot.connectors.firstOrNull { it.connectorId == connId }
        if (conn != null) {
            editingObjectId = null
            editingConnectorId = conn.connectorId
            editingField = TextFieldValue(
                text = conn.name,
                selection = TextRange(0, conn.name.length),
            )
        }
    }

    val commitInlineEditIfActive: () -> Unit = {
        val activeId = editingObjectId
        if (activeId != null) {
            val editEl = snapshot.elementsById[activeId]
            val original = editEl?.name ?: ""
            val trimmed = editingField.text.trim()
            val allowBlank = editEl?.objectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
            if ((allowBlank || trimmed.isNotEmpty()) && trimmed != original) {
                onRenameElement(activeId, original, trimmed)
            }
            editingObjectId = null
        }
        val activeConnId = editingConnectorId
        if (activeConnId != null) {
            val original = snapshot.connectors.firstOrNull { it.connectorId == activeConnId }?.name ?: ""
            val trimmed = editingField.text.trim()
            if (trimmed != original) {
                onRenameConnector(activeConnId, original, trimmed)
            }
            editingConnectorId = null
        }
    }

    // Updated-state holders so pointerInput(Unit) NEVER cancels or restarts mid-gesture
    val currentDiagram by rememberUpdatedState(diagram)
    val currentSnapshot by rememberUpdatedState(snapshot)
    val currentSelectedIds by rememberUpdatedState(selectedObjectIds)
    val currentSelectedConnectorId by rememberUpdatedState(selectedConnectorId)
    val currentActiveTool by rememberUpdatedState(activeTool)
    val currentMarqueeMode by rememberUpdatedState(marqueeSelectMode)
    val currentRoutingMode by rememberUpdatedState(routingMode)
    val currentLifelineIds by rememberUpdatedState(lifelineIds)
    val currentCompositeObjectIds by rememberUpdatedState(compositeObjectIds)
    val currentAllDiagrams by rememberUpdatedState(allDiagrams)
    val currentCanTransformMda by rememberUpdatedState(canTransformMda)
    val currentHasClipboard by rememberUpdatedState(hasClipboard)
    val currentOnViewportChange by rememberUpdatedState(onViewportChange)
    val currentOnSelectObjects by rememberUpdatedState(onSelectObjects)
    val currentOnSelectConnector by rememberUpdatedState(onSelectConnector)
    val currentOnPlaceNodeAt by rememberUpdatedState(onPlaceNodeAt)
    val currentOnCreateConnector by rememberUpdatedState(onCreateConnector)
    val currentOnCommitMove by rememberUpdatedState(onCommitMove)
    val currentOnCommitResize by rememberUpdatedState(onCommitResize)
    val currentOnOpenOrCreateComposite by rememberUpdatedState(onOpenOrCreateComposite)
    val currentOnUpdateConnectorWaypoints by rememberUpdatedState(onUpdateConnectorWaypoints)
    val currentCommitInlineEdit by rememberUpdatedState(commitInlineEditIfActive)
    val currentStartInlineRename by rememberUpdatedState(startInlineRename)
    val currentStartInlineConnectorRename by rememberUpdatedState(startInlineConnectorRename)
    val currentLanguage by rememberUpdatedState(lang)

    val canvasCursor = when {
        panningCamera || spaceHeldForPan -> PointerIcon.Hand
        activeTool != null || marqueeSelectMode -> PointerIcon.Crosshair
        else -> PointerIcon.Default
    }

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = ArkivColors.SurfaceWhite,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Diagram Context Strip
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

            // Main Native Compose Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(ArkivColors.CanvasBackground)
                    .onGloballyPositioned { coords ->
                        val bounds = coords.boundsInWindow()
                        localCanvasBoundsInWindow = bounds
                        onCanvasBoundsInWindowChange(bounds)
                    }
                    .clipToBounds(),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerHoverIcon(canvasCursor)
                        .focusRequester(canvasFocusRequester)
                        .onFocusChanged { focusState ->
                            if (!focusState.isFocused) {
                                spaceHeldForPan = false
                            }
                            onCanvasFocusChange(focusState.isFocused)
                        }
                        .focusable()
                        .onKeyEvent { keyEvent ->
                            if (editingObjectId != null || editingConnectorId != null) return@onKeyEvent false
                            when (keyEvent.key) {
                                Key.Spacebar -> {
                                    spaceHeldForPan = keyEvent.type == KeyEventType.KeyDown
                                    true
                                }
                                Key.Delete -> {
                                    if (keyEvent.type == KeyEventType.KeyDown) {
                                        onDeleteSelection()
                                    }
                                    true
                                }
                                Key.F2 -> {
                                    if (keyEvent.type == KeyEventType.KeyDown) {
                                        when {
                                            selectedObjectIds.size == 1 -> {
                                                startInlineRename(selectedObjectIds.first())
                                                true
                                            }
                                            selectedConnectorId != null -> {
                                                startInlineConnectorRename(selectedConnectorId)
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                                Key.Escape -> {
                                    if (keyEvent.type == KeyEventType.KeyDown && (quicklinkMenu != null || contextMenuState != null)) {
                                        quicklinkMenu = null
                                        contextMenuState = null
                                        true
                                    } else {
                                        false
                                    }
                                }
                                else -> false
                            }
                        }
                        .onPointerEvent(PointerEventType.Scroll) { event ->
                            val change = event.changes.firstOrNull() ?: return@onPointerEvent
                            val deltaY = change.scrollDelta.y
                            if (deltaY != 0f) {
                                val factor = (1f - deltaY * 0.10f).coerceIn(0.82f, 1.22f)
                                val nextVp = localViewport.zoomAt(change.position, factor)
                                localViewport = nextVp
                                currentOnViewportChange(nextVp)
                            }
                        }
                        .pointerInput(Unit) {
                            var lastTapMark: TimeSource.Monotonic.ValueTimeMark? = null
                            var lastTapObjectId: Int? = null
                            var lastTapConnectorId: Int? = null
                            var lastTapScreenPos = Offset.Zero

                            awaitEachGesture {
                                var pressEvent: PointerEvent
                                do {
                                    pressEvent = awaitPointerEvent()
                                } while (pressEvent.changes.none { it.pressed })

                                val downChange = pressEvent.changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
                                val pointerId = downChange.id
                                val startScreenPos = downChange.position
                                val wasSecondaryPress = pressEvent.buttons.isSecondaryPressed
                                val isDedicatedPan = pressEvent.buttons.isTertiaryPressed ||
                                    wasSecondaryPress ||
                                    spaceHeldForPan
                                val isPrimaryPress = pressEvent.buttons.isPrimaryPressed || !isDedicatedPan
                                val isShift = pressEvent.keyboardModifiers.isShiftPressed

                                if (!wasSecondaryPress) {
                                    contextMenuState = null
                                }
                                currentCommitInlineEdit()
                                runCatching { canvasFocusRequester.requestFocus() }

                                val startVp = localViewport
                                var lastScreenPos = startScreenPos
                                var dragStarted = false
                                val dragThresholdPx = 3.5f

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                            ?: event.changes.firstOrNull()
                                            ?: break

                                        lastScreenPos = change.position
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }

                                        val totalScreenDelta = change.position - startScreenPos
                                        if (!dragStarted && totalScreenDelta.getDistance() >= dragThresholdPx) {
                                            dragStarted = true
                                            quicklinkMenu = null
                                            contextMenuState = null
                                            val snap = currentSnapshot
                                            val selIds = currentSelectedIds
                                            val selConnId = currentSelectedConnectorId
                                            val tool = currentActiveTool
                                            val worldStart = startVp.screenToWorld(startScreenPos)

                                            if (isDedicatedPan) {
                                                panningCamera = true
                                                draggingObjects = emptyList()
                                                resizingObject = null
                                                activeResizeHandle = null
                                            } else {
                                                // 1. Check active connector manual bend-point diamond handles or segment `+` handles first
                                                val selConn = selConnId?.let { cid ->
                                                    snap.connectors.firstOrNull { it.connectorId == cid }
                                                }?.takeIf { it.connectorType != ChenErGeometry.CONN_CHEN_ATTR_LINK }
                                                val selConnManualPts = selConn?.let { ConnectorWaypointCodec.decodeWaypoints(it.styleEx) }.orEmpty()
                                                val hitBendIdx = if (selConn != null && selConnManualPts.isNotEmpty()) {
                                                    ConnectorWaypointCodec.hitTestBendPoint(worldStart, selConnManualPts, 12f / startVp.zoom)
                                                } else {
                                                    null
                                                }
                                                val selConnFullPts = if (selConn != null && hitBendIdx == null) {
                                                    computeConnectorFullPolyline(selConn, snap, currentRoutingMode, currentLifelineIds)
                                                } else {
                                                    emptyList()
                                                }
                                                val hitMidSegIdx = if (selConn != null && hitBendIdx == null && selConnFullPts.size >= 2) {
                                                    ConnectorWaypointCodec.hitTestSegmentMidpoint(worldStart, selConnFullPts, 11f / startVp.zoom)
                                                } else {
                                                    null
                                                }

                                                val singleSelected = if (selIds.size == 1) {
                                                    snap.diagramObjects.firstOrNull { it.objectId == selIds.first() }
                                                } else {
                                                    null
                                                }
                                                val handleHit = singleSelected?.let {
                                                    hitTester.hitTestHandle(worldStart, it, handleRadiusWorld = 12f / startVp.zoom)
                                                }
                                                val quicklinkHit = singleSelected?.let {
                                                    hitTester.hitTestQuicklinkHandle(worldStart, it, handleRadiusWorld = 14f / startVp.zoom)
                                                } ?: false
                                                val hitObj = hitTester.hitTestObject(worldStart)

                                                when {
                                                    selConn != null && hitBendIdx != null -> {
                                                        draggingWaypointConnId = selConn.connectorId
                                                        draggingWaypointsList = selConnManualPts
                                                        activeWaypointIdx = hitBendIdx
                                                        insertedNewWaypointDuringDrag = false
                                                        panningCamera = false
                                                        draggingObjects = emptyList()
                                                        resizingObject = null
                                                        activeResizeHandle = null
                                                    }
                                                    selConn != null && hitMidSegIdx != null -> {
                                                        val (updatedPts, newIdx) = ConnectorWaypointCodec.insertWaypointOnSegment(
                                                            existingManual = selConnManualPts,
                                                            fullPolyline = selConnFullPts,
                                                            segmentIndex = hitMidSegIdx,
                                                            newPoint = worldStart,
                                                        )
                                                        draggingWaypointConnId = selConn.connectorId
                                                        draggingWaypointsList = updatedPts
                                                        activeWaypointIdx = newIdx
                                                        insertedNewWaypointDuringDrag = true
                                                        panningCamera = false
                                                        draggingObjects = emptyList()
                                                        resizingObject = null
                                                        activeResizeHandle = null
                                                    }
                                                    quicklinkHit && singleSelected != null -> {
                                                        draggingQuicklink = true
                                                        pendingConnSourceId = singleSelected.objectId
                                                        pendingConnStartWorld = singleSelected.toRect().center
                                                        pendingConnEndWorld = worldStart
                                                        panningCamera = false
                                                        draggingObjects = emptyList()
                                                        resizingObject = null
                                                        activeResizeHandle = null
                                                    }
                                                    tool is ToolboxEntry.ConnectorTool && hitObj != null -> {
                                                        pendingConnSourceId = hitObj.objectId
                                                        pendingConnStartWorld = hitObj.toRect().center
                                                        pendingConnEndWorld = worldStart
                                                        panningCamera = false
                                                        draggingObjects = emptyList()
                                                        resizingObject = null
                                                        activeResizeHandle = null
                                                    }
                                                    handleHit != null && singleSelected != null -> {
                                                        resizingObject = singleSelected
                                                        activeResizeHandle = handleHit
                                                        resizeDeltaWorld = Offset.Zero
                                                        draggingObjects = emptyList()
                                                        panningCamera = false
                                                    }
                                                    hitObj != null && !currentMarqueeMode -> {
                                                        val nextSelected = if (hitObj.objectId in selIds) {
                                                            selIds
                                                        } else {
                                                            setOf(hitObj.objectId)
                                                        }
                                                        currentOnSelectObjects(nextSelected)
                                                        currentOnSelectConnector(null)
                                                        val attachedPinIds = ChenErGeometry.collectAttachedAttributeIds(
                                                            parentObjectIds = nextSelected,
                                                            connectors = snap.connectors,
                                                            elementsById = snap.elementsById,
                                                        )
                                                        val moveGroupIds = nextSelected + attachedPinIds
                                                        draggingObjects = snap.diagramObjects.filter { it.objectId in moveGroupIds }
                                                        dragDeltaWorld = Offset.Zero
                                                        resizingObject = null
                                                        activeResizeHandle = null
                                                        panningCamera = false
                                                    }
                                                    currentMarqueeMode || isShift -> {
                                                        marqueeStartWorld = worldStart
                                                        marqueeCurrentWorld = worldStart
                                                        panningCamera = false
                                                        draggingObjects = emptyList()
                                                        resizingObject = null
                                                        activeResizeHandle = null
                                                    }
                                                    else -> {
                                                        panningCamera = true
                                                        draggingObjects = emptyList()
                                                        resizingObject = null
                                                        activeResizeHandle = null
                                                    }
                                                }
                                            }
                                        }

                                        if (dragStarted) {
                                            change.consume()
                                            when {
                                                draggingWaypointConnId != null && activeWaypointIdx != null && draggingWaypointsList != null -> {
                                                    val worldNow = localViewport.screenToWorld(change.position)
                                                    val editIdx = activeWaypointIdx!!
                                                    draggingWaypointsList = draggingWaypointsList!!.mapIndexed { idx, pt ->
                                                        if (idx == editIdx) worldNow else pt
                                                    }
                                                }
                                                pendingConnSourceId != null -> {
                                                    pendingConnEndWorld = localViewport.screenToWorld(change.position)
                                                }
                                                resizingObject != null -> {
                                                    resizeDeltaWorld = Offset(
                                                        totalScreenDelta.x / startVp.zoom,
                                                        totalScreenDelta.y / startVp.zoom,
                                                    )
                                                }
                                                draggingObjects.isNotEmpty() -> {
                                                    val rawDelta = Offset(
                                                        totalScreenDelta.x / startVp.zoom,
                                                        totalScreenDelta.y / startVp.zoom,
                                                    )
                                                    if (event.keyboardModifiers.isAltPressed) {
                                                        dragDeltaWorld = rawDelta
                                                        activeAlignmentGuides = emptyList()
                                                    } else {
                                                        val snapResult = SmartAlignmentGuides.computeSnap(
                                                            draggingObjects = draggingObjects,
                                                            allObjects = currentSnapshot.diagramObjects,
                                                            elementsById = currentSnapshot.elementsById,
                                                            rawDeltaWorld = rawDelta,
                                                            thresholdWorld = SmartAlignmentGuides.DEFAULT_THRESHOLD_SCREEN_PX / startVp.zoom,
                                                        )
                                                        dragDeltaWorld = snapResult.snappedDeltaWorld
                                                        activeAlignmentGuides = snapResult.guides
                                                    }
                                                }
                                                marqueeStartWorld != null -> {
                                                    marqueeCurrentWorld = localViewport.screenToWorld(change.position)
                                                }
                                                panningCamera -> {
                                                    localViewport = startVp.copy(
                                                        panX = startVp.panX + totalScreenDelta.x,
                                                        panY = startVp.panY + totalScreenDelta.y,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (dragStarted) {
                                        val wpConnId = draggingWaypointConnId
                                        val wpList = draggingWaypointsList
                                        if (wpConnId != null && wpList != null) {
                                            val statusKey = if (insertedNewWaypointDuringDrag) {
                                                "ws_status_waypoint_added"
                                            } else {
                                                "ws_status_waypoint_moved"
                                            }
                                            currentOnUpdateConnectorWaypoints(wpConnId, wpList, statusKey)
                                        }

                                        val snap = currentSnapshot
                                        val connTool = currentActiveTool as? ToolboxEntry.ConnectorTool
                                        val srcId = pendingConnSourceId
                                        val endWorld = pendingConnEndWorld
                                        if (draggingQuicklink && srcId != null && endWorld != null) {
                                            val srcType = snap.elementsById[srcId]?.objectType ?: "Class"
                                            val targetObj = hitTester.hitTestObject(endWorld)
                                            val targetId = if (targetObj != null && targetObj.objectId != srcId) targetObj.objectId else null
                                            val targetType = targetId?.let { snap.elementsById[it]?.objectType }
                                            val suggestions = QuicklinkCatalog.suggestionsFor(
                                                diagramType = currentDiagram?.diagramType ?: "Logical",
                                                sourceObjectType = srcType,
                                                targetObjectType = targetType,
                                                language = currentLanguage,
                                            )
                                            if (suggestions.isNotEmpty()) {
                                                quicklinkMenu = QuicklinkMenuState(
                                                    sourceId = srcId,
                                                    targetId = targetId,
                                                    dropWorldPos = endWorld,
                                                    dropScreenPos = localViewport.worldToScreen(endWorld),
                                                    suggestions = suggestions,
                                                )
                                            }
                                        } else if (connTool != null && srcId != null && endWorld != null) {
                                            val targetObj = hitTester.hitTestObject(endWorld)
                                            if (targetObj != null) {
                                                currentOnCreateConnector(connTool, srcId, targetObj.objectId)
                                            }
                                        }
                                        val mStart = marqueeStartWorld
                                        val mEnd = marqueeCurrentWorld
                                        if (mStart != null && mEnd != null) {
                                            val hits = hitTester.queryMarquee(Rect(mStart, mEnd))
                                            currentOnSelectObjects(hits.map { it.objectId }.toSet())
                                            currentOnSelectConnector(null)
                                        }
                                        val rObj = resizingObject
                                        val rHandle = activeResizeHandle
                                        if (rObj != null && rHandle != null && resizeDeltaWorld != Offset.Zero) {
                                            val newRect = applyResizeDelta(rObj.toRect(), rHandle, resizeDeltaWorld)
                                            val updated = rObj.copy(
                                                rectLeft = newRect.left.roundToInt(),
                                                rectTop = newRect.top.roundToInt(),
                                                rectRight = newRect.right.roundToInt(),
                                                rectBottom = newRect.bottom.roundToInt(),
                                            )
                                            currentOnCommitResize(rObj, updated)
                                        }
                                        if (draggingObjects.isNotEmpty() && dragDeltaWorld != Offset.Zero) {
                                            currentOnCommitMove(draggingObjects, dragDeltaWorld)
                                        }
                                        if (panningCamera) {
                                            currentOnViewportChange(localViewport)
                                        }
                                    } else if (wasSecondaryPress && currentDiagram != null) {
                                        // Stationary right-click tap -> open contextual menu (while right-drag still pans!)
                                        quicklinkMenu = null
                                        val snap = currentSnapshot
                                        val selIds = currentSelectedIds
                                        val worldPos = localViewport.screenToWorld(lastScreenPos)
                                        val hitObj = hitTester.hitTestObject(worldPos)
                                        val hitEl = hitObj?.let { snap.elementsById[it.objectId] }
                                        if (hitObj != null && hitEl != null) {
                                            val nextSelected = if (hitObj.objectId in selIds) selIds else setOf(hitObj.objectId)
                                            currentOnSelectObjects(nextSelected)
                                            currentOnSelectConnector(null)
                                            val childDiag = currentAllDiagrams.firstOrNull { it.parentId == hitObj.objectId }
                                            contextMenuState = CanvasContextMenuState(
                                                screenPos = lastScreenPos,
                                                target = CanvasContextTarget.ElementTarget(
                                                    objectId = hitObj.objectId,
                                                    element = hitEl,
                                                    compositeChildDiagram = childDiag,
                                                    canBeComposite = ModelNavigationService.isCompositeCapable(hitEl.objectType),
                                                ),
                                            )
                                        } else {
                                            val rectMap = snap.diagramObjects.associate { it.objectId to it.toRect() }
                                            val hitConn = hitTester.hitTestConnector(
                                                worldPos = worldPos,
                                                connectors = snap.connectors,
                                                rectByObjectId = rectMap,
                                                routingMode = currentRoutingMode,
                                                lifelineIds = currentLifelineIds,
                                                elementsById = snap.elementsById,
                                            )
                                            if (hitConn != null) {
                                                currentOnSelectObjects(emptySet())
                                                currentOnSelectConnector(hitConn.connectorId)
                                                contextMenuState = CanvasContextMenuState(
                                                    screenPos = lastScreenPos,
                                                    target = CanvasContextTarget.ConnectorTarget(
                                                        connector = hitConn,
                                                        worldPos = worldPos,
                                                        hasManualWaypoints = ConnectorWaypointCodec.hasManualWaypoints(hitConn),
                                                    ),
                                                )
                                            } else {
                                                contextMenuState = CanvasContextMenuState(
                                                    screenPos = lastScreenPos,
                                                    target = CanvasContextTarget.EmptyCanvasTarget(
                                                        worldPos = worldPos,
                                                        canTransformMda = currentCanTransformMda,
                                                        hasClipboard = currentHasClipboard,
                                                    ),
                                                )
                                            }
                                        }
                                    } else if (isPrimaryPress && !isDedicatedPan) {
                                        // Clean instant tap / double-tap with zero 300ms delay
                                        quicklinkMenu = null
                                        contextMenuState = null
                                        val snap = currentSnapshot
                                        val selIds = currentSelectedIds
                                        val selConnId = currentSelectedConnectorId
                                        val tool = currentActiveTool
                                        val worldPos = localViewport.screenToWorld(lastScreenPos)

                                        // Check tap on selected connector's bend point (double-tap removes) or `+` segment handle (tap splits)
                                        val selConn = selConnId?.let { cid ->
                                            snap.connectors.firstOrNull { it.connectorId == cid }
                                        }?.takeIf { it.connectorType != ChenErGeometry.CONN_CHEN_ATTR_LINK }
                                        val selManualPts = selConn?.let { ConnectorWaypointCodec.decodeWaypoints(it.styleEx) }.orEmpty()
                                        val tappedBendIdx = if (selConn != null && selManualPts.isNotEmpty()) {
                                            ConnectorWaypointCodec.hitTestBendPoint(worldPos, selManualPts, 12f / localViewport.zoom)
                                        } else {
                                            null
                                        }
                                        val selFullPts = if (selConn != null && tappedBendIdx == null) {
                                            computeConnectorFullPolyline(selConn, snap, currentRoutingMode, currentLifelineIds)
                                        } else {
                                            emptyList()
                                        }
                                        val tappedMidSegIdx = if (selConn != null && tappedBendIdx == null && selFullPts.size >= 2) {
                                            ConnectorWaypointCodec.hitTestSegmentMidpoint(worldPos, selFullPts, 11f / localViewport.zoom)
                                        } else {
                                            null
                                        }

                                        if (tool is ToolboxEntry.NodeTool) {
                                            currentOnPlaceNodeAt(tool, worldPos)
                                            lastTapMark = null
                                            lastTapObjectId = null
                                            lastTapConnectorId = null
                                        } else if (selConn != null && tappedBendIdx != null) {
                                            val prevMark = lastTapMark
                                            val isDoubleClickBend = prevMark != null &&
                                                lastTapConnectorId == selConn.connectorId &&
                                                prevMark.elapsedNow().inWholeMilliseconds <= 380L &&
                                                (lastScreenPos - lastTapScreenPos).getDistance() <= 16f
                                            if (isDoubleClickBend) {
                                                lastTapMark = null
                                                lastTapConnectorId = null
                                                val remaining = selManualPts.filterIndexed { idx, _ -> idx != tappedBendIdx }
                                                currentOnUpdateConnectorWaypoints(
                                                    selConn.connectorId,
                                                    remaining,
                                                    "ws_status_waypoint_removed",
                                                )
                                            } else {
                                                lastTapMark = TimeSource.Monotonic.markNow()
                                                lastTapConnectorId = selConn.connectorId
                                                lastTapScreenPos = lastScreenPos
                                            }
                                        } else if (selConn != null && tappedMidSegIdx != null) {
                                            val (updatedPts, _) = ConnectorWaypointCodec.insertWaypointOnSegment(
                                                existingManual = selManualPts,
                                                fullPolyline = selFullPts,
                                                segmentIndex = tappedMidSegIdx,
                                                newPoint = worldPos,
                                            )
                                            lastTapMark = null
                                            lastTapConnectorId = null
                                            currentOnUpdateConnectorWaypoints(
                                                selConn.connectorId,
                                                updatedPts,
                                                "ws_status_waypoint_added",
                                            )
                                        } else {
                                            val hitObj = hitTester.hitTestObject(worldPos)
                                            if (hitObj != null) {
                                                lastTapConnectorId = null
                                                val prevMark = lastTapMark
                                                val isDoubleClick = prevMark != null &&
                                                    lastTapObjectId == hitObj.objectId &&
                                                    prevMark.elapsedNow().inWholeMilliseconds <= 380L &&
                                                    (lastScreenPos - lastTapScreenPos).getDistance() <= 14f

                                                if (isDoubleClick) {
                                                    lastTapMark = null
                                                    lastTapObjectId = null
                                                    currentOnSelectObjects(setOf(hitObj.objectId))
                                                    currentOnSelectConnector(null)
                                                    if (hitObj.objectId in currentCompositeObjectIds) {
                                                        currentOnOpenOrCreateComposite(hitObj.objectId)
                                                    } else {
                                                        currentStartInlineRename(hitObj.objectId)
                                                    }
                                                } else {
                                                    lastTapMark = TimeSource.Monotonic.markNow()
                                                    lastTapObjectId = hitObj.objectId
                                                    lastTapScreenPos = lastScreenPos
                                                    if (isShift) {
                                                        val toggled = if (hitObj.objectId in selIds) {
                                                            selIds - hitObj.objectId
                                                        } else {
                                                            selIds + hitObj.objectId
                                                        }
                                                        currentOnSelectObjects(toggled)
                                                    } else {
                                                        currentOnSelectObjects(setOf(hitObj.objectId))
                                                    }
                                                    currentOnSelectConnector(null)
                                                }
                                            } else {
                                                lastTapObjectId = null
                                                val rectMap = snap.diagramObjects.associate { it.objectId to it.toRect() }
                                                val hitConn = hitTester.hitTestConnector(
                                                    worldPos = worldPos,
                                                    connectors = snap.connectors,
                                                    rectByObjectId = rectMap,
                                                    routingMode = currentRoutingMode,
                                                    lifelineIds = currentLifelineIds,
                                                    elementsById = snap.elementsById,
                                                )
                                                currentOnSelectObjects(emptySet())
                                                currentOnSelectConnector(hitConn?.connectorId)
                                                if (hitConn != null) {
                                                    val prevMark = lastTapMark
                                                    val isDoubleClickConn = prevMark != null &&
                                                        lastTapConnectorId == hitConn.connectorId &&
                                                        prevMark.elapsedNow().inWholeMilliseconds <= 380L &&
                                                        (lastScreenPos - lastTapScreenPos).getDistance() <= 16f
                                                    if (isDoubleClickConn) {
                                                        lastTapMark = null
                                                        lastTapConnectorId = null
                                                        currentStartInlineConnectorRename(hitConn.connectorId)
                                                    } else {
                                                        lastTapMark = TimeSource.Monotonic.markNow()
                                                        lastTapConnectorId = hitConn.connectorId
                                                        lastTapScreenPos = lastScreenPos
                                                    }
                                                } else {
                                                    lastTapMark = null
                                                    lastTapConnectorId = null
                                                }
                                            }
                                        }
                                    }
                                } finally {
                                    dragDeltaWorld = Offset.Zero
                                    draggingObjects = emptyList()
                                    activeAlignmentGuides = emptyList()
                                    resizingObject = null
                                    activeResizeHandle = null
                                    resizeDeltaWorld = Offset.Zero
                                    panningCamera = false
                                    marqueeStartWorld = null
                                    marqueeCurrentWorld = null
                                    draggingQuicklink = false
                                    pendingConnSourceId = null
                                    pendingConnStartWorld = null
                                    pendingConnEndWorld = null
                                    draggingWaypointConnId = null
                                    draggingWaypointsList = null
                                    activeWaypointIdx = null
                                    insertedNewWaypointDuringDrag = false
                                }
                            }
                        },
                ) {
                    val vp = localViewport
                    if (showGrid) {
                        UmlDiagramRenderer.drawGrid(this, vp)
                    }
                    val visibleWorld = vp.visibleWorldRect(size.width, size.height)
                    val visible = hitTester.queryVisible(visibleWorld)
                    val activeMarquee = if (marqueeStartWorld != null && marqueeCurrentWorld != null) {
                        Rect(marqueeStartWorld!!, marqueeCurrentWorld!!)
                    } else {
                        null
                    }
                    UmlDiagramRenderer.renderDiagram(
                        drawScope = this,
                        snapshot = snapshot,
                        visibleObjects = visible,
                        viewport = vp,
                        textMeasurer = textMeasurer,
                        textCache = textCache,
                        selectedObjectIds = selectedObjectIds,
                        selectedConnectorId = selectedConnectorId,
                        dragDeltaWorld = dragDeltaWorld,
                        resizingObjectId = resizingObject?.objectId,
                        activeResizeHandle = activeResizeHandle,
                        resizeDeltaWorld = resizeDeltaWorld,
                        routingMode = routingMode,
                        fontSpec = diagramFontSpec,
                        pendingConnectionStart = pendingConnStartWorld,
                        pendingConnectionEnd = pendingConnEndWorld,
                        marqueeWorldRect = activeMarquee,
                        compositeObjectIds = compositeObjectIds,
                        alignmentGuides = activeAlignmentGuides,
                        draggingWaypointsConnectorId = draggingWaypointConnId,
                        draggingWaypointsOverride = draggingWaypointsList,
                        activeWaypointIndex = activeWaypointIdx,
                    )

                    // Live drop footprint preview when dragging from Toolbox or Project Browser
                    if (activeDragPayload != null && diagram != null) {
                        val dropWorld = computeDropWorldPosition(dragWindowPosPx, localCanvasBoundsInWindow, vp)
                        val footprintWorld = dropWorld?.let { computeDropWorldFootprint(activeDragPayload, it) }
                        val canDropFootprint = when (activeDragPayload) {
                            is CanvasDragPayload.ToolboxNode -> true
                            is CanvasDragPayload.RepositoryElement ->
                                UmlToolboxCatalog.isObjectTypeAllowedInDiagram(diagram.diagramType, activeDragPayload.element.objectType)
                            is CanvasDragPayload.RepositoryDiagram -> false
                        }
                        if (footprintWorld != null && canDropFootprint) {
                            val topLeftScreen = vp.worldToScreen(footprintWorld.topLeft)
                            val bottomRightScreen = vp.worldToScreen(footprintWorld.bottomRight)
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
                }

                // Quicklink Picker Popup
                val activeMenu = quicklinkMenu
                if (activeMenu != null) {
                    val targetName = activeMenu.targetId?.let { tid ->
                        snapshot.elementsById[tid]?.name
                    }
                    QuicklinkPopupMenu(
                        dropScreenPos = activeMenu.dropScreenPos,
                        isConnectingExistingTarget = activeMenu.targetId != null,
                        targetElementName = targetName,
                        suggestions = activeMenu.suggestions,
                        canvasWidthPx = localCanvasBoundsInWindow.width,
                        canvasHeightPx = localCanvasBoundsInWindow.height,
                        onSelectSuggestion = { suggestion ->
                            if (activeMenu.targetId != null) {
                                onQuicklinkConnect(activeMenu.sourceId, activeMenu.targetId, suggestion)
                            } else {
                                onQuicklinkCreateAndConnect(activeMenu.sourceId, activeMenu.dropWorldPos, suggestion)
                            }
                            quicklinkMenu = null
                        },
                    )
                }

                // Inline Text Editor Overlay (double-click or F2 rename on Element or Connector)
                val activeEditId = editingObjectId
                val activeConnEditId = editingConnectorId
                if (activeEditId != null || activeConnEditId != null) {
                    val editPlacement = activeEditId?.let { id -> snapshot.diagramObjects.firstOrNull { it.objectId == id } }
                    val editElement = activeEditId?.let { snapshot.elementsById[it] }
                    val editConnector = activeConnEditId?.let { cid -> snapshot.connectors.firstOrNull { it.connectorId == cid } }
                    val focusKey = activeEditId ?: (-(activeConnEditId ?: 1))
                    val focusRequester = remember(focusKey) { FocusRequester() }
                    LaunchedEffect(focusKey) {
                        focusRequester.requestFocus()
                    }
                    val commitEdit = {
                        commitInlineEditIfActive()
                        runCatching { canvasFocusRequester.requestFocus() }
                        Unit
                    }
                    val cancelEdit = {
                        editingObjectId = null
                        editingConnectorId = null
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
                            (worldWidth * localViewport.zoom).toDp().coerceIn(140.dp, 320.dp)
                        }
                    }
                    val inlineFontFamily = remember(diagramFontSpec.familyName) {
                        SystemFontRegistry.resolveFontFamily(diagramFontSpec.familyName, bold = true)
                    }
                    Box(
                        modifier = Modifier
                            .offset {
                                val vp = localViewport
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
                        if (editingField.text.isEmpty() && activeConnEditId != null) {
                            Text(
                                text = str("canvas_conn_label_placeholder"),
                                fontSize = 12.sp,
                                color = ArkivColors.TextMuted,
                            )
                        }
                        BasicTextField(
                            value = editingField,
                            onValueChange = { editingField = it },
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
                                    value = editingField,
                                    onValueChange = { editingField = it },
                                    onEnter = commitEdit,
                                    onEscape = cancelEdit,
                                ),
                        )
                    }
                }

                // Pan & Zoom Floating Minimap (bottom-right)
                if (showMinimap && diagram != null) {
                    CanvasMinimapOverlay(
                        snapshot = snapshot,
                        selectedObjectIds = selectedObjectIds,
                        viewport = localViewport,
                        canvasWidthPx = localCanvasBoundsInWindow.width,
                        canvasHeightPx = localCanvasBoundsInWindow.height,
                        onViewportChange = { nextVp ->
                            localViewport = nextVp
                            onViewportChange(nextVp)
                        },
                        onHide = onToggleMinimap,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                    )
                }

                // Right-Click Contextual Menu Overlay
                val activeCtxMenu = contextMenuState
                if (activeCtxMenu != null) {
                    CanvasContextMenuOverlay(
                        menuState = activeCtxMenu,
                        canvasWidthPx = localCanvasBoundsInWindow.width,
                        canvasHeightPx = localCanvasBoundsInWindow.height,
                        showGrid = showGrid,
                        showMinimap = showMinimap,
                        onDismiss = { contextMenuState = null },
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

private fun computeConnectorFullPolyline(
    connector: EaConnector,
    snapshot: DiagramRenderSnapshot,
    routingMode: ConnectorRoutingMode,
    lifelineIds: Set<Int>,
): List<Offset> {
    val srcRect = snapshot.diagramObjects.firstOrNull { it.objectId == connector.startObjectId }?.toRect()
        ?: return emptyList()
    val dstRect = snapshot.diagramObjects.firstOrNull { it.objectId == connector.endObjectId }?.toRect()
        ?: return emptyList()
    val parallelSpecs = ConnectorWaypointCodec.computeParallelSpecs(snapshot.connectors, lifelineIds)
    val spec = parallelSpecs[connector.connectorId] ?: ParallelConnectorSpec.SINGLE
    val srcType = snapshot.elementsById[connector.startObjectId]?.objectType
    val dstType = snapshot.elementsById[connector.endObjectId]?.objectType
    val isChen = srcType in ChenErGeometry.CHEN_OBJECT_TYPES ||
        dstType in ChenErGeometry.CHEN_OBJECT_TYPES ||
        connector.connectorType in ChenErGeometry.CHEN_CONNECTOR_TYPES
    return if (isChen) {
        ChenErGeometry.computeWaypoints(
            connector = connector,
            sourceRect = srcRect,
            targetRect = dstRect,
            sourceType = srcType,
            targetType = dstType,
            mode = routingMode,
            parallelSpec = spec,
        )
    } else {
        ConnectorRouter.computeWaypoints(
            source = srcRect,
            target = dstRect,
            mode = routingMode,
            connector = connector,
            isLifelinePair = connector.startObjectId in lifelineIds && connector.endObjectId in lifelineIds,
            sourceType = srcType,
            targetType = dstType,
            parallelSpec = spec,
        )
    }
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
