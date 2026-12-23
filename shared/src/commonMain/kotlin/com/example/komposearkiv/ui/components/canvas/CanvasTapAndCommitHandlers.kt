package com.example.komposearkiv.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.ConnectorRouter
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec
import com.example.komposearkiv.diagram.canvas.SpatialHitTester
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.applyResizeDelta
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.QuicklinkCatalog
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.i18n.AppLanguage
import kotlin.math.roundToInt
import kotlin.time.TimeSource

internal class CanvasTapTracker {
    var lastTapMark: TimeSource.Monotonic.ValueTimeMark? = null
    var lastTapObjectId: Int? = null
    var lastTapConnectorId: Int? = null
    var lastTapScreenPos: Offset = Offset.Zero
}

internal fun handleCanvasDragCommit(
    state: CanvasInteractionState,
    hitTester: SpatialHitTester,
    diagram: EaDiagram?,
    snapshot: DiagramRenderSnapshot,
    activeTool: ToolboxEntry?,
    language: AppLanguage,
    onUpdateConnectorWaypoints: (connectorId: Int, waypoints: List<Offset>, statusKey: String) -> Unit,
    onCreateConnector: (ToolboxEntry.ConnectorTool, Int, Int) -> Unit,
    onSelectObjects: (Set<Int>) -> Unit,
    onSelectConnector: (Int?) -> Unit,
    onCommitResize: (EaDiagramObject, EaDiagramObject) -> Unit,
    onCommitMove: (List<EaDiagramObject>, Offset) -> Unit,
    onViewportChange: (ViewportState) -> Unit,
) {
    val wpConnId = state.draggingWaypointConnId
    val wpList = state.draggingWaypointsList
    if (wpConnId != null && wpList != null) {
        val statusKey = if (state.insertedNewWaypointDuringDrag) {
            "ws_status_waypoint_added"
        } else {
            "ws_status_waypoint_moved"
        }
        onUpdateConnectorWaypoints(wpConnId, wpList, statusKey)
    }

    val connTool = activeTool as? ToolboxEntry.ConnectorTool
    val srcId = state.pendingConnSourceId
    val endWorld = state.pendingConnEndWorld
    if (state.draggingQuicklink && srcId != null && endWorld != null) {
        val srcType = snapshot.elementsById[srcId]?.objectType ?: "Class"
        val targetObj = hitTester.hitTestObject(endWorld)
        val targetId = if (targetObj != null && targetObj.objectId != srcId) targetObj.objectId else null
        val targetType = targetId?.let { snapshot.elementsById[it]?.objectType }
        val suggestions = QuicklinkCatalog.suggestionsFor(
            diagramType = diagram?.diagramType ?: "Logical",
            sourceObjectType = srcType,
            targetObjectType = targetType,
            language = language,
        )
        if (suggestions.isNotEmpty()) {
            state.quicklinkMenu = QuicklinkMenuState(
                sourceId = srcId,
                targetId = targetId,
                dropWorldPos = endWorld,
                dropScreenPos = state.localViewport.worldToScreen(endWorld),
                suggestions = suggestions,
            )
        }
    } else if (connTool != null && srcId != null && endWorld != null) {
        val targetObj = hitTester.hitTestObject(endWorld)
        if (targetObj != null) {
            onCreateConnector(connTool, srcId, targetObj.objectId)
        }
    }

    val mStart = state.marqueeStartWorld
    val mEnd = state.marqueeCurrentWorld
    if (mStart != null && mEnd != null) {
        val hits = hitTester.queryMarquee(Rect(mStart, mEnd))
        onSelectObjects(hits.map { it.objectId }.toSet())
        onSelectConnector(null)
    }

    val rObj = state.resizingObject
    val rHandle = state.activeResizeHandle
    if (rObj != null && rHandle != null && state.resizeDeltaWorld != Offset.Zero) {
        val newRect = applyResizeDelta(rObj.toRect(), rHandle, state.resizeDeltaWorld)
        val updated = rObj.copy(
            rectLeft = newRect.left.roundToInt(),
            rectTop = newRect.top.roundToInt(),
            rectRight = newRect.right.roundToInt(),
            rectBottom = newRect.bottom.roundToInt(),
        )
        onCommitResize(rObj, updated)
    }

    if (state.draggingObjects.isNotEmpty() && state.dragDeltaWorld != Offset.Zero) {
        onCommitMove(state.draggingObjects, state.dragDeltaWorld)
    }

    if (state.panningCamera) {
        onViewportChange(state.localViewport)
    }
}

internal fun handleCanvasSecondaryTap(
    state: CanvasInteractionState,
    hitTester: SpatialHitTester,
    lastScreenPos: Offset,
    snapshot: DiagramRenderSnapshot,
    selectedIds: Set<Int>,
    allDiagrams: List<EaDiagram>,
    routingMode: ConnectorRoutingMode,
    lifelineIds: Set<Int>,
    canTransformMda: Boolean,
    hasClipboard: Boolean,
    onSelectObjects: (Set<Int>) -> Unit,
    onSelectConnector: (Int?) -> Unit,
) {
    state.quicklinkMenu = null
    val worldPos = state.localViewport.screenToWorld(lastScreenPos)
    val hitObj = hitTester.hitTestObject(worldPos)
    val hitEl = hitObj?.let { snapshot.elementsById[it.objectId] }
    if (hitObj != null && hitEl != null) {
        val nextSelected = if (hitObj.objectId in selectedIds) selectedIds else setOf(hitObj.objectId)
        onSelectObjects(nextSelected)
        onSelectConnector(null)
        val childDiag = allDiagrams.firstOrNull { it.parentId == hitObj.objectId }
        state.contextMenuState = CanvasContextMenuState(
            screenPos = lastScreenPos,
            target = CanvasContextTarget.ElementTarget(
                objectId = hitObj.objectId,
                element = hitEl,
                compositeChildDiagram = childDiag,
                canBeComposite = ModelNavigationService.isCompositeCapable(hitEl.objectType),
            ),
        )
    } else {
        val rectMap = snapshot.diagramObjects.associate { it.objectId to it.toRect() }
        val hitConn = hitTester.hitTestConnector(
            worldPos = worldPos,
            connectors = snapshot.connectors,
            rectByObjectId = rectMap,
            routingMode = routingMode,
            lifelineIds = lifelineIds,
            elementsById = snapshot.elementsById,
        )
        if (hitConn != null) {
            onSelectObjects(emptySet())
            onSelectConnector(hitConn.connectorId)
            state.contextMenuState = CanvasContextMenuState(
                screenPos = lastScreenPos,
                target = CanvasContextTarget.ConnectorTarget(
                    connector = hitConn,
                    worldPos = worldPos,
                    hasManualWaypoints = ConnectorWaypointCodec.hasManualWaypoints(hitConn),
                ),
            )
        } else {
            state.contextMenuState = CanvasContextMenuState(
                screenPos = lastScreenPos,
                target = CanvasContextTarget.EmptyCanvasTarget(
                    worldPos = worldPos,
                    canTransformMda = canTransformMda,
                    hasClipboard = hasClipboard,
                ),
            )
        }
    }
}

internal fun handleCanvasPrimaryTap(
    state: CanvasInteractionState,
    tapTracker: CanvasTapTracker,
    hitTester: SpatialHitTester,
    lastScreenPos: Offset,
    isShift: Boolean,
    snapshot: DiagramRenderSnapshot,
    selectedIds: Set<Int>,
    selectedConnectorId: Int?,
    activeTool: ToolboxEntry?,
    routingMode: ConnectorRoutingMode,
    lifelineIds: Set<Int>,
    compositeObjectIds: Set<Int>,
    onPlaceNodeAt: (ToolboxEntry.NodeTool, Offset) -> Unit,
    onUpdateConnectorWaypoints: (connectorId: Int, waypoints: List<Offset>, statusKey: String) -> Unit,
    onSelectObjects: (Set<Int>) -> Unit,
    onSelectConnector: (Int?) -> Unit,
    onOpenOrCreateComposite: (Int) -> Unit,
    onStartInlineRename: (Int) -> Unit,
    onStartInlineConnectorRename: (Int) -> Unit,
) {
    state.quicklinkMenu = null
    state.contextMenuState = null
    val worldPos = state.localViewport.screenToWorld(lastScreenPos)

    // Check tap on selected connector's bend point (double-tap removes) or `+` segment handle (tap splits)
    val selConn = selectedConnectorId?.let { cid ->
        snapshot.connectors.firstOrNull { it.connectorId == cid }
    }?.takeIf { it.connectorType != ChenErGeometry.CONN_CHEN_ATTR_LINK }
    val selManualPts = selConn?.let { ConnectorWaypointCodec.decodeWaypoints(it.styleEx) }.orEmpty()
    val tappedBendIdx = if (selConn != null && selManualPts.isNotEmpty()) {
        ConnectorWaypointCodec.hitTestBendPoint(worldPos, selManualPts, 12f / state.localViewport.zoom)
    } else {
        null
    }
    val selFullPts = if (selConn != null && tappedBendIdx == null) {
        computeConnectorFullPolyline(selConn, snapshot, routingMode, lifelineIds)
    } else {
        emptyList()
    }
    val tappedMidSegIdx = if (selConn != null && tappedBendIdx == null && selFullPts.size >= 2) {
        ConnectorWaypointCodec.hitTestSegmentMidpoint(worldPos, selFullPts, 11f / state.localViewport.zoom)
    } else {
        null
    }

    if (activeTool is ToolboxEntry.NodeTool) {
        onPlaceNodeAt(activeTool, worldPos)
        tapTracker.lastTapMark = null
        tapTracker.lastTapObjectId = null
        tapTracker.lastTapConnectorId = null
    } else if (selConn != null && tappedBendIdx != null) {
        val prevMark = tapTracker.lastTapMark
        val isDoubleClickBend = prevMark != null &&
            tapTracker.lastTapConnectorId == selConn.connectorId &&
            prevMark.elapsedNow().inWholeMilliseconds <= 380L &&
            (lastScreenPos - tapTracker.lastTapScreenPos).getDistance() <= 16f
        if (isDoubleClickBend) {
            tapTracker.lastTapMark = null
            tapTracker.lastTapConnectorId = null
            val remaining = selManualPts.filterIndexed { idx, _ -> idx != tappedBendIdx }
            onUpdateConnectorWaypoints(
                selConn.connectorId,
                remaining,
                "ws_status_waypoint_removed",
            )
        } else {
            tapTracker.lastTapMark = TimeSource.Monotonic.markNow()
            tapTracker.lastTapConnectorId = selConn.connectorId
            tapTracker.lastTapScreenPos = lastScreenPos
        }
    } else if (selConn != null && tappedMidSegIdx != null) {
        val (updatedPts, _) = ConnectorWaypointCodec.insertWaypointOnSegment(
            existingManual = selManualPts,
            fullPolyline = selFullPts,
            segmentIndex = tappedMidSegIdx,
            newPoint = worldPos,
        )
        tapTracker.lastTapMark = null
        tapTracker.lastTapConnectorId = null
        onUpdateConnectorWaypoints(
            selConn.connectorId,
            updatedPts,
            "ws_status_waypoint_added",
        )
    } else {
        val hitObj = hitTester.hitTestObject(worldPos)
        if (hitObj != null) {
            tapTracker.lastTapConnectorId = null
            val prevMark = tapTracker.lastTapMark
            val isDoubleClick = prevMark != null &&
                tapTracker.lastTapObjectId == hitObj.objectId &&
                prevMark.elapsedNow().inWholeMilliseconds <= 380L &&
                (lastScreenPos - tapTracker.lastTapScreenPos).getDistance() <= 14f

            if (isDoubleClick) {
                tapTracker.lastTapMark = null
                tapTracker.lastTapObjectId = null
                onSelectObjects(setOf(hitObj.objectId))
                onSelectConnector(null)
                if (hitObj.objectId in compositeObjectIds) {
                    onOpenOrCreateComposite(hitObj.objectId)
                } else {
                    onStartInlineRename(hitObj.objectId)
                }
            } else {
                tapTracker.lastTapMark = TimeSource.Monotonic.markNow()
                tapTracker.lastTapObjectId = hitObj.objectId
                tapTracker.lastTapScreenPos = lastScreenPos
                if (isShift) {
                    val toggled = if (hitObj.objectId in selectedIds) {
                        selectedIds - hitObj.objectId
                    } else {
                        selectedIds + hitObj.objectId
                    }
                    onSelectObjects(toggled)
                } else {
                    onSelectObjects(setOf(hitObj.objectId))
                }
                onSelectConnector(null)
            }
        } else {
            tapTracker.lastTapObjectId = null
            val rectMap = snapshot.diagramObjects.associate { it.objectId to it.toRect() }
            val hitConn = hitTester.hitTestConnector(
                worldPos = worldPos,
                connectors = snapshot.connectors,
                rectByObjectId = rectMap,
                routingMode = routingMode,
                lifelineIds = lifelineIds,
                elementsById = snapshot.elementsById,
            )
            onSelectObjects(emptySet())
            onSelectConnector(hitConn?.connectorId)
            if (hitConn != null) {
                val prevMark = tapTracker.lastTapMark
                val isDoubleClickConn = prevMark != null &&
                    tapTracker.lastTapConnectorId == hitConn.connectorId &&
                    prevMark.elapsedNow().inWholeMilliseconds <= 380L &&
                    (lastScreenPos - tapTracker.lastTapScreenPos).getDistance() <= 16f
                if (isDoubleClickConn) {
                    tapTracker.lastTapMark = null
                    tapTracker.lastTapConnectorId = null
                    onStartInlineConnectorRename(hitConn.connectorId)
                } else {
                    tapTracker.lastTapMark = TimeSource.Monotonic.markNow()
                    tapTracker.lastTapConnectorId = hitConn.connectorId
                    tapTracker.lastTapScreenPos = lastScreenPos
                }
            } else {
                tapTracker.lastTapMark = null
                tapTracker.lastTapConnectorId = null
            }
        }
    }
}

internal fun computeConnectorFullPolyline(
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
