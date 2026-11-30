package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ResizeHandle
import com.example.komposearkiv.diagram.canvas.SpatialHitTester
import com.example.komposearkiv.diagram.canvas.TextMeasureCache
import com.example.komposearkiv.diagram.canvas.UmlDiagramRenderer
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.applyResizeDelta
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.toolbox.QuicklinkCatalog
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun UmlCanvasPane(
    diagram: EaDiagram?,
    openDiagrams: List<EaDiagram> = emptyList(),
    onSelectDiagramTab: (Int) -> Unit = {},
    onCloseDiagramTab: (Int) -> Unit = {},
    snapshot: DiagramRenderSnapshot,
    selectedObjectIds: Set<Int>,
    selectedConnectorId: Int?,
    activeTool: ToolboxEntry?,
    routingMode: ConnectorRoutingMode,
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
    onToggleRoutingMode: () -> Unit,
    onAutoLayoutClick: () -> Unit,
    onExportPngClick: () -> Unit,
    stressTestActive: Boolean,
    onToggleStressTest: () -> Unit,
    statusMessage: String?,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val textCache = remember { TextMeasureCache() }
    val hitTester = remember { SpatialHitTester() }

    // Rebuilds spatial grid only when placements change (never during drag frames)
    LaunchedEffect(snapshot.diagramObjects) {
        hitTester.rebuild(snapshot.diagramObjects)
    }
    remember(snapshot.diagramObjects) {
        hitTester.rebuild(snapshot.diagramObjects)
    }

    // Isolated drag & resize state read ONLY inside Canvas DrawScope (zero recomposition during 60fps drag)
    var dragDeltaWorld by remember { mutableStateOf(Offset.Zero) }
    var draggingObjects by remember { mutableStateOf<List<EaDiagramObject>>(emptyList()) }
    var resizingObject by remember { mutableStateOf<EaDiagramObject?>(null) }
    var activeResizeHandle by remember { mutableStateOf<ResizeHandle?>(null) }
    var resizeDeltaWorld by remember { mutableStateOf(Offset.Zero) }
    var panningCamera by remember { mutableStateOf(false) }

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

    // Inline text editing overlay state (double-click)
    var editingObjectId by remember { mutableStateOf<Int?>(null) }
    var editingText by remember { mutableStateOf("") }
    var editingScreenOffset by remember { mutableStateOf(Offset.Zero) }
    var editingWidthPx by remember { mutableStateOf(160f) }

    var visibleCount by remember { mutableStateOf(snapshot.diagramObjects.size) }

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(8.dp),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        shadowElevation = 0.5.dp,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Multiple Diagram Tab Strip (mirrors Fluent Start Page / Diagram tabs)
            if (openDiagrams.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(ArkivColors.SurfaceSubtle)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    openDiagrams.forEach { tabDiag ->
                        val active = tabDiag.diagramId == diagram?.diagramId
                        Row(
                            modifier = Modifier
                                .height(27.dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(if (active) ArkivColors.SurfaceWhite else Color.Transparent)
                                .border(
                                    width = if (active) 1.dp else 0.dp,
                                    color = if (active) ArkivColors.PaneBorder else Color.Transparent,
                                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                                )
                                .clickable { onSelectDiagramTab(tabDiag.diagramId) }
                                .padding(start = 10.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (active) ArkivColors.AccentBlue else Color(0xFF94A3B8)),
                            )
                            Text(
                                text = tabDiag.name,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) ArkivColors.TextPrimary else ArkivColors.TextMuted,
                            )
                            Text(
                                text = "✕",
                                fontSize = 10.sp,
                                color = ArkivColors.TextSubtle,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .clickable { onCloseDiagramTab(tabDiag.diagramId) }
                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)
            }

            // Top diagram header bar inside workspace card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = diagram?.name ?: "No Diagram Selected",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                if (diagram != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(ArkivColors.SelectionBlueSubtle)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = diagram.diagramType,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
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
                            text = "Tool: ${activeTool.label}",
                            fontSize = 11.sp,
                            color = Color(0xFF047857),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))

                CanvasHeaderPill(
                    label = if (routingMode == ConnectorRoutingMode.Orthogonal) "Route: Orthogonal" else "Route: Direct",
                    onClick = onToggleRoutingMode,
                )
                CanvasHeaderPill(label = "Auto-Layout", onClick = onAutoLayoutClick)
                CanvasHeaderPill(label = "Export PNG", onClick = onExportPngClick)
                CanvasHeaderPill(
                    label = if (stressTestActive) "1000 Nodes: ON" else "Stress 1000",
                    highlighted = stressTestActive,
                    onClick = onToggleStressTest,
                )
            }

            HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

            // Main Diagram Canvas + InlineTextEditorOverlay
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFFFAFBFD))
                    .clipToBounds(),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onPointerEvent(PointerEventType.Scroll) { event ->
                            val change = event.changes.firstOrNull() ?: return@onPointerEvent
                            val deltaY = change.scrollDelta.y
                            if (deltaY != 0f) {
                                val factor = if (deltaY < 0f) 1.1f else 0.9f
                                onViewportChange(viewport.zoomAt(change.position, factor))
                            }
                        }
                        .pointerInput(snapshot, activeTool, viewport) {
                            detectTapGestures(
                                onTap = { screenPos ->
                                    editingObjectId = null
                                    quicklinkMenu = null
                                    val worldPos = viewport.screenToWorld(screenPos)
                                    if (activeTool is ToolboxEntry.NodeTool) {
                                        onPlaceNodeAt(activeTool, worldPos)
                                        return@detectTapGestures
                                    }

                                    val hitObj = hitTester.hitTestObject(worldPos)
                                    if (hitObj != null) {
                                        onSelectObjects(setOf(hitObj.objectId))
                                        onSelectConnector(null)
                                    } else {
                                        val rectMap = snapshot.diagramObjects.associate { it.objectId to it.toRect() }
                                        val hitConn = hitTester.hitTestConnector(worldPos, snapshot.connectors, rectMap, routingMode)
                                        onSelectObjects(emptySet())
                                        onSelectConnector(hitConn?.connectorId)
                                    }
                                },
                                onDoubleTap = { screenPos ->
                                    val worldPos = viewport.screenToWorld(screenPos)
                                    val hitObj = hitTester.hitTestObject(worldPos) ?: return@detectTapGestures
                                    val el = snapshot.elementsById[hitObj.objectId] ?: return@detectTapGestures
                                    val topLeftScreen = viewport.worldToScreen(Offset(hitObj.rectLeft.toFloat(), hitObj.rectTop.toFloat()))
                                    editingObjectId = el.objectId
                                    editingText = el.name
                                    editingScreenOffset = topLeftScreen
                                    editingWidthPx = ((hitObj.rectRight - hitObj.rectLeft) * viewport.zoom).coerceAtLeast(120f)
                                },
                            )
                        }
                        .pointerInput(snapshot, activeTool, viewport, selectedObjectIds) {
                            detectDragGestures(
                                onDragStart = { screenStart ->
                                    val worldStart = viewport.screenToWorld(screenStart)
                                    val singleSelected = if (selectedObjectIds.size == 1) {
                                        snapshot.diagramObjects.firstOrNull { it.objectId == selectedObjectIds.first() }
                                    } else {
                                        null
                                    }
                                    val handleHit = singleSelected?.let {
                                        hitTester.hitTestHandle(worldStart, it, handleRadiusWorld = 12f / viewport.zoom)
                                    }
                                    val quicklinkHit = singleSelected?.let {
                                        hitTester.hitTestQuicklinkHandle(worldStart, it, handleRadiusWorld = 14f / viewport.zoom)
                                    } ?: false
                                    val hitObj = hitTester.hitTestObject(worldStart)

                                    if (quicklinkHit && singleSelected != null) {
                                        quicklinkMenu = null
                                        draggingQuicklink = true
                                        pendingConnSourceId = singleSelected.objectId
                                        pendingConnStartWorld = singleSelected.toRect().center
                                        pendingConnEndWorld = worldStart
                                        panningCamera = false
                                        draggingObjects = emptyList()
                                        resizingObject = null
                                        activeResizeHandle = null
                                    } else if (activeTool is ToolboxEntry.ConnectorTool && hitObj != null) {
                                        pendingConnSourceId = hitObj.objectId
                                        pendingConnStartWorld = hitObj.toRect().center
                                        pendingConnEndWorld = worldStart
                                        panningCamera = false
                                        draggingObjects = emptyList()
                                        resizingObject = null
                                        activeResizeHandle = null
                                    } else if (handleHit != null && singleSelected != null) {
                                        resizingObject = singleSelected
                                        activeResizeHandle = handleHit
                                        resizeDeltaWorld = Offset.Zero
                                        draggingObjects = emptyList()
                                        panningCamera = false
                                    } else if (hitObj != null) {
                                        val nextSelected = if (hitObj.objectId in selectedObjectIds) {
                                            selectedObjectIds
                                        } else {
                                            setOf(hitObj.objectId)
                                        }
                                        onSelectObjects(nextSelected)
                                        onSelectConnector(null)
                                        draggingObjects = snapshot.diagramObjects.filter { it.objectId in nextSelected }
                                        dragDeltaWorld = Offset.Zero
                                        resizingObject = null
                                        activeResizeHandle = null
                                        panningCamera = false
                                    } else {
                                        panningCamera = true
                                        draggingObjects = emptyList()
                                        resizingObject = null
                                        activeResizeHandle = null
                                    }
                                },
                                onDrag = { change, dragAmountScreen ->
                                    change.consume()
                                    when {
                                        pendingConnSourceId != null -> {
                                            pendingConnEndWorld = viewport.screenToWorld(change.position)
                                        }
                                        resizingObject != null -> {
                                            resizeDeltaWorld += Offset(dragAmountScreen.x / viewport.zoom, dragAmountScreen.y / viewport.zoom)
                                        }
                                        draggingObjects.isNotEmpty() -> {
                                            dragDeltaWorld += Offset(dragAmountScreen.x / viewport.zoom, dragAmountScreen.y / viewport.zoom)
                                        }
                                        panningCamera -> {
                                            onViewportChange(
                                                viewport.copy(
                                                    panX = viewport.panX + dragAmountScreen.x,
                                                    panY = viewport.panY + dragAmountScreen.y,
                                                ),
                                            )
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val connTool = activeTool as? ToolboxEntry.ConnectorTool
                                    val srcId = pendingConnSourceId
                                    val endWorld = pendingConnEndWorld
                                    if (draggingQuicklink && srcId != null && endWorld != null) {
                                        val srcType = snapshot.elementsById[srcId]?.objectType ?: "Class"
                                        val targetObj = hitTester.hitTestObject(endWorld)
                                        val targetId = if (targetObj != null && targetObj.objectId != srcId) targetObj.objectId else null
                                        val targetType = targetId?.let { snapshot.elementsById[it]?.objectType }
                                        val suggestions = QuicklinkCatalog.suggestionsFor(
                                            diagramType = diagram?.diagramType ?: "Logical",
                                            sourceObjectType = srcType,
                                            targetObjectType = targetType,
                                        )
                                        if (suggestions.isNotEmpty()) {
                                            quicklinkMenu = QuicklinkMenuState(
                                                sourceId = srcId,
                                                targetId = targetId,
                                                dropWorldPos = endWorld,
                                                dropScreenPos = viewport.worldToScreen(endWorld),
                                                suggestions = suggestions,
                                            )
                                        }
                                    } else if (connTool != null && srcId != null && endWorld != null) {
                                        val targetObj = hitTester.hitTestObject(endWorld)
                                        if (targetObj != null && targetObj.objectId != srcId) {
                                            onCreateConnector(connTool, srcId, targetObj.objectId)
                                        }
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
                                        onCommitResize(rObj, updated)
                                    }
                                    if (draggingObjects.isNotEmpty() && dragDeltaWorld != Offset.Zero) {
                                        onCommitMove(draggingObjects, dragDeltaWorld)
                                    }
                                    dragDeltaWorld = Offset.Zero
                                    draggingObjects = emptyList()
                                    resizingObject = null
                                    activeResizeHandle = null
                                    resizeDeltaWorld = Offset.Zero
                                    panningCamera = false
                                    draggingQuicklink = false
                                    pendingConnSourceId = null
                                    pendingConnStartWorld = null
                                    pendingConnEndWorld = null
                                },
                                onDragCancel = {
                                    dragDeltaWorld = Offset.Zero
                                    draggingObjects = emptyList()
                                    resizingObject = null
                                    activeResizeHandle = null
                                    resizeDeltaWorld = Offset.Zero
                                    panningCamera = false
                                    draggingQuicklink = false
                                    pendingConnSourceId = null
                                    pendingConnStartWorld = null
                                    pendingConnEndWorld = null
                                },
                            )
                        },
                ) {
                    UmlDiagramRenderer.drawGrid(this, viewport)
                    val visibleWorld = viewport.visibleWorldRect(size.width, size.height)
                    val visible = hitTester.queryVisible(visibleWorld)
                    visibleCount = visible.size
                    UmlDiagramRenderer.renderDiagram(
                        drawScope = this,
                        snapshot = snapshot,
                        visibleObjects = visible,
                        viewport = viewport,
                        textMeasurer = textMeasurer,
                        textCache = textCache,
                        selectedObjectIds = selectedObjectIds,
                        selectedConnectorId = selectedConnectorId,
                        dragDeltaWorld = dragDeltaWorld,
                        resizingObjectId = resizingObject?.objectId,
                        activeResizeHandle = activeResizeHandle,
                        resizeDeltaWorld = resizeDeltaWorld,
                        routingMode = routingMode,
                        pendingConnectionStart = pendingConnStartWorld,
                        pendingConnectionEnd = pendingConnEndWorld,
                    )
                }

                // Quicklink Picker Popup (after dragging Quicklink handle)
                val activeMenu = quicklinkMenu
                if (activeMenu != null) {
                    Surface(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    activeMenu.dropScreenPos.x.roundToInt().coerceAtLeast(8),
                                    activeMenu.dropScreenPos.y.roundToInt().coerceAtLeast(8),
                                )
                            }
                            .width(210.dp),
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
                        shadowElevation = 4.dp,
                    ) {
                        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (activeMenu.targetId != null) "Connect with:" else "Quicklink create:",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ArkivColors.TextMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            activeMenu.suggestions.forEach { suggestion ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            if (activeMenu.targetId != null) {
                                                onQuicklinkConnect(activeMenu.sourceId, activeMenu.targetId, suggestion)
                                            } else {
                                                onQuicklinkCreateAndConnect(activeMenu.sourceId, activeMenu.dropWorldPos, suggestion)
                                            }
                                            quicklinkMenu = null
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = suggestion.label,
                                        fontSize = 11.5.sp,
                                        color = ArkivColors.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline Text Editor Overlay (only mounted during double-click edit)
                val activeEditId = editingObjectId
                if (activeEditId != null) {
                    val focusRequester = remember(activeEditId) { FocusRequester() }
                    LaunchedEffect(activeEditId) {
                        focusRequester.requestFocus()
                    }
                    val commitEdit = {
                        val original = snapshot.elementsById[activeEditId]?.name ?: ""
                        val trimmed = editingText.trim()
                        if (trimmed.isNotEmpty() && trimmed != original) {
                            onRenameElement(activeEditId, original, trimmed)
                        }
                        editingObjectId = null
                    }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    editingScreenOffset.x.roundToInt() + 6,
                                    editingScreenOffset.y.roundToInt() + 6,
                                )
                            }
                            .width((editingWidthPx / 2f).coerceIn(120f, 260f).dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                            .border(1.5.dp, ArkivColors.AccentBlue, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        BasicTextField(
                            value = editingText,
                            onValueChange = { editingText = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ArkivColors.TextPrimary,
                            ),
                            cursorBrush = SolidColor(ArkivColors.AccentBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown) {
                                        when (keyEvent.key) {
                                            Key.Enter -> {
                                                commitEdit()
                                                true
                                            }
                                            Key.Escape -> {
                                                editingObjectId = null
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                },
                        )
                    }
                }
            }

            HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

            // Bottom Canvas Status Bar (mirrors zoom slider in docs/stitch_fluent_modern_ui_redesign)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Visible: $visibleCount / ${snapshot.diagramObjects.size} nodes  •  Connectors: ${snapshot.connectors.size}",
                    fontSize = 11.sp,
                    color = ArkivColors.TextMuted,
                )
                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = "•  $statusMessage",
                        fontSize = 11.sp,
                        color = ArkivColors.AccentBlue,
                    )
                }
                Spacer(Modifier.weight(1f))
                CanvasHeaderPill(label = "-", onClick = {
                    onViewportChange(viewport.copy(zoom = (viewport.zoom * 0.85f).coerceIn(0.2f, 3.0f)))
                })
                Text(
                    text = "${(viewport.zoom * 100).roundToInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = ArkivColors.TextSecondary,
                    modifier = Modifier.clickable { onViewportChange(ViewportState()) },
                )
                CanvasHeaderPill(label = "+", onClick = {
                    onViewportChange(viewport.copy(zoom = (viewport.zoom * 1.15f).coerceIn(0.2f, 3.0f)))
                })
            }
        }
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
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (highlighted) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
        )
    }
}
