package com.example.komposearkiv.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isAltPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.SmartAlignmentGuides
import com.example.komposearkiv.diagram.canvas.SpatialHitTester
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.i18n.AppLanguage

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun Modifier.canvasGestureAndKeyController(
    state: CanvasInteractionState,
    canvasFocusRequester: FocusRequester,
    hitTester: SpatialHitTester,
    diagram: EaDiagram?,
    snapshot: DiagramRenderSnapshot,
    selectedObjectIds: Set<Int>,
    selectedConnectorId: Int?,
    activeTool: ToolboxEntry?,
    marqueeSelectMode: Boolean,
    routingMode: ConnectorRoutingMode,
    lifelineIds: Set<Int>,
    compositeObjectIds: Set<Int>,
    allDiagrams: List<EaDiagram>,
    canTransformMda: Boolean,
    hasClipboard: Boolean,
    lang: AppLanguage,
    onCanvasFocusChange: (Boolean) -> Unit,
    onDeleteSelection: () -> Unit,
    onViewportChange: (ViewportState) -> Unit,
    onSelectObjects: (Set<Int>) -> Unit,
    onSelectConnector: (Int?) -> Unit,
    onPlaceNodeAt: (ToolboxEntry.NodeTool, Offset) -> Unit,
    onCreateConnector: (ToolboxEntry.ConnectorTool, Int, Int) -> Unit,
    onCommitMove: (List<EaDiagramObject>, Offset) -> Unit,
    onCommitResize: (EaDiagramObject, EaDiagramObject) -> Unit,
    onOpenOrCreateComposite: (Int) -> Unit,
    onUpdateConnectorWaypoints: (connectorId: Int, waypoints: List<Offset>, statusKey: String) -> Unit,
    onCommitInlineEdit: () -> Unit,
    onStartInlineRename: (Int) -> Unit,
    onStartInlineConnectorRename: (Int) -> Unit,
): Modifier {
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
    val currentCommitInlineEdit by rememberUpdatedState(onCommitInlineEdit)
    val currentStartInlineRename by rememberUpdatedState(onStartInlineRename)
    val currentStartInlineConnectorRename by rememberUpdatedState(onStartInlineConnectorRename)
    val currentLanguage by rememberUpdatedState(lang)

    return this
        .pointerHoverIcon(state.cursorFor(activeTool, marqueeSelectMode))
        .focusRequester(canvasFocusRequester)
        .onFocusChanged { focusState ->
            if (!focusState.isFocused) {
                state.spaceHeldForPan = false
            }
            onCanvasFocusChange(focusState.isFocused)
        }
        .focusable()
        .onKeyEvent { keyEvent ->
            if (state.isInlineEditing) return@onKeyEvent false
            when (keyEvent.key) {
                Key.Spacebar -> {
                    state.spaceHeldForPan = keyEvent.type == KeyEventType.KeyDown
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
                                onStartInlineRename(selectedObjectIds.first())
                                true
                            }
                            selectedConnectorId != null -> {
                                onStartInlineConnectorRename(selectedConnectorId)
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                Key.Escape -> {
                    if (keyEvent.type == KeyEventType.KeyDown && (state.quicklinkMenu != null || state.contextMenuState != null)) {
                        state.quicklinkMenu = null
                        state.contextMenuState = null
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
                val nextVp = state.localViewport.zoomAt(change.position, factor)
                state.localViewport = nextVp
                currentOnViewportChange(nextVp)
            }
        }
        .pointerInput(Unit) {
            val tapTracker = CanvasTapTracker()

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
                    state.spaceHeldForPan
                val isPrimaryPress = pressEvent.buttons.isPrimaryPressed || !isDedicatedPan
                val isShift = pressEvent.keyboardModifiers.isShiftPressed

                if (!wasSecondaryPress) {
                    state.contextMenuState = null
                }
                currentCommitInlineEdit()
                runCatching { canvasFocusRequester.requestFocus() }

                val startVp = state.localViewport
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
                            state.quicklinkMenu = null
                            state.contextMenuState = null
                            val snap = currentSnapshot
                            val selIds = currentSelectedIds
                            val selConnId = currentSelectedConnectorId
                            val tool = currentActiveTool
                            val worldStart = startVp.screenToWorld(startScreenPos)

                            if (isDedicatedPan) {
                                state.panningCamera = true
                                state.draggingObjects = emptyList()
                                state.resizingObject = null
                                state.activeResizeHandle = null
                            } else {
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
                                        state.draggingWaypointConnId = selConn.connectorId
                                        state.draggingWaypointsList = selConnManualPts
                                        state.activeWaypointIdx = hitBendIdx
                                        state.insertedNewWaypointDuringDrag = false
                                        state.panningCamera = false
                                        state.draggingObjects = emptyList()
                                        state.resizingObject = null
                                        state.activeResizeHandle = null
                                    }
                                    selConn != null && hitMidSegIdx != null -> {
                                        val (updatedPts, newIdx) = ConnectorWaypointCodec.insertWaypointOnSegment(
                                            existingManual = selConnManualPts,
                                            fullPolyline = selConnFullPts,
                                            segmentIndex = hitMidSegIdx,
                                            newPoint = worldStart,
                                        )
                                        state.draggingWaypointConnId = selConn.connectorId
                                        state.draggingWaypointsList = updatedPts
                                        state.activeWaypointIdx = newIdx
                                        state.insertedNewWaypointDuringDrag = true
                                        state.panningCamera = false
                                        state.draggingObjects = emptyList()
                                        state.resizingObject = null
                                        state.activeResizeHandle = null
                                    }
                                    quicklinkHit && singleSelected != null -> {
                                        state.draggingQuicklink = true
                                        state.pendingConnSourceId = singleSelected.objectId
                                        state.pendingConnStartWorld = singleSelected.toRect().center
                                        state.pendingConnEndWorld = worldStart
                                        state.panningCamera = false
                                        state.draggingObjects = emptyList()
                                        state.resizingObject = null
                                        state.activeResizeHandle = null
                                    }
                                    tool is ToolboxEntry.ConnectorTool && hitObj != null -> {
                                        state.pendingConnSourceId = hitObj.objectId
                                        state.pendingConnStartWorld = hitObj.toRect().center
                                        state.pendingConnEndWorld = worldStart
                                        state.panningCamera = false
                                        state.draggingObjects = emptyList()
                                        state.resizingObject = null
                                        state.activeResizeHandle = null
                                    }
                                    handleHit != null && singleSelected != null -> {
                                        state.resizingObject = singleSelected
                                        state.activeResizeHandle = handleHit
                                        state.resizeDeltaWorld = Offset.Zero
                                        state.draggingObjects = emptyList()
                                        state.panningCamera = false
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
                                        state.draggingObjects = snap.diagramObjects.filter { it.objectId in moveGroupIds }
                                        state.dragDeltaWorld = Offset.Zero
                                        state.resizingObject = null
                                        state.activeResizeHandle = null
                                        state.panningCamera = false
                                    }
                                    currentMarqueeMode || isShift -> {
                                        state.marqueeStartWorld = worldStart
                                        state.marqueeCurrentWorld = worldStart
                                        state.panningCamera = false
                                        state.draggingObjects = emptyList()
                                        state.resizingObject = null
                                        state.activeResizeHandle = null
                                    }
                                    else -> {
                                        state.panningCamera = true
                                        state.draggingObjects = emptyList()
                                        state.resizingObject = null
                                        state.activeResizeHandle = null
                                    }
                                }
                            }
                        }

                        if (dragStarted) {
                            change.consume()
                            when {
                                state.draggingWaypointConnId != null && state.activeWaypointIdx != null && state.draggingWaypointsList != null -> {
                                    val worldNow = state.localViewport.screenToWorld(change.position)
                                    val editIdx = state.activeWaypointIdx!!
                                    state.draggingWaypointsList = state.draggingWaypointsList!!.mapIndexed { idx, pt ->
                                        if (idx == editIdx) worldNow else pt
                                    }
                                }
                                state.pendingConnSourceId != null -> {
                                    state.pendingConnEndWorld = state.localViewport.screenToWorld(change.position)
                                }
                                state.resizingObject != null -> {
                                    state.resizeDeltaWorld = Offset(
                                        totalScreenDelta.x / startVp.zoom,
                                        totalScreenDelta.y / startVp.zoom,
                                    )
                                }
                                state.draggingObjects.isNotEmpty() -> {
                                    val rawDelta = Offset(
                                        totalScreenDelta.x / startVp.zoom,
                                        totalScreenDelta.y / startVp.zoom,
                                    )
                                    if (event.keyboardModifiers.isAltPressed) {
                                        state.dragDeltaWorld = rawDelta
                                        state.activeAlignmentGuides = emptyList()
                                    } else {
                                        val snapResult = SmartAlignmentGuides.computeSnap(
                                            draggingObjects = state.draggingObjects,
                                            allObjects = currentSnapshot.diagramObjects,
                                            elementsById = currentSnapshot.elementsById,
                                            rawDeltaWorld = rawDelta,
                                            thresholdWorld = SmartAlignmentGuides.DEFAULT_THRESHOLD_SCREEN_PX / startVp.zoom,
                                        )
                                        state.dragDeltaWorld = snapResult.snappedDeltaWorld
                                        state.activeAlignmentGuides = snapResult.guides
                                    }
                                }
                                state.marqueeStartWorld != null -> {
                                    state.marqueeCurrentWorld = state.localViewport.screenToWorld(change.position)
                                }
                                state.panningCamera -> {
                                    state.localViewport = startVp.copy(
                                        panX = startVp.panX + totalScreenDelta.x,
                                        panY = startVp.panY + totalScreenDelta.y,
                                    )
                                }
                            }
                        }
                    }

                    if (dragStarted) {
                        handleCanvasDragCommit(
                            state = state,
                            hitTester = hitTester,
                            diagram = currentDiagram,
                            snapshot = currentSnapshot,
                            activeTool = currentActiveTool,
                            language = currentLanguage,
                            onUpdateConnectorWaypoints = currentOnUpdateConnectorWaypoints,
                            onCreateConnector = currentOnCreateConnector,
                            onSelectObjects = currentOnSelectObjects,
                            onSelectConnector = currentOnSelectConnector,
                            onCommitResize = currentOnCommitResize,
                            onCommitMove = currentOnCommitMove,
                            onViewportChange = currentOnViewportChange,
                        )
                    } else if (wasSecondaryPress && currentDiagram != null) {
                        handleCanvasSecondaryTap(
                            state = state,
                            hitTester = hitTester,
                            lastScreenPos = lastScreenPos,
                            snapshot = currentSnapshot,
                            selectedIds = currentSelectedIds,
                            allDiagrams = currentAllDiagrams,
                            routingMode = currentRoutingMode,
                            lifelineIds = currentLifelineIds,
                            canTransformMda = currentCanTransformMda,
                            hasClipboard = currentHasClipboard,
                            onSelectObjects = currentOnSelectObjects,
                            onSelectConnector = currentOnSelectConnector,
                        )
                    } else if (isPrimaryPress && !isDedicatedPan) {
                        handleCanvasPrimaryTap(
                            state = state,
                            tapTracker = tapTracker,
                            hitTester = hitTester,
                            lastScreenPos = lastScreenPos,
                            isShift = isShift,
                            snapshot = currentSnapshot,
                            selectedIds = currentSelectedIds,
                            selectedConnectorId = currentSelectedConnectorId,
                            activeTool = currentActiveTool,
                            routingMode = currentRoutingMode,
                            lifelineIds = currentLifelineIds,
                            compositeObjectIds = currentCompositeObjectIds,
                            onPlaceNodeAt = currentOnPlaceNodeAt,
                            onUpdateConnectorWaypoints = currentOnUpdateConnectorWaypoints,
                            onSelectObjects = currentOnSelectObjects,
                            onSelectConnector = currentOnSelectConnector,
                            onOpenOrCreateComposite = currentOnOpenOrCreateComposite,
                            onStartInlineRename = currentStartInlineRename,
                            onStartInlineConnectorRename = currentStartInlineConnectorRename,
                        )
                    }
                } finally {
                    state.resetTransientGestureState()
                }
            }
        }
}
