package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Camera state for the UML diagram canvas (world <-> screen transforms).
 */
data class ViewportState(
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f,
) {
    fun worldToScreen(world: Offset): Offset =
        Offset(world.x * zoom + panX, world.y * zoom + panY)

    fun screenToWorld(screen: Offset): Offset =
        Offset((screen.x - panX) / zoom, (screen.y - panY) / zoom)

    fun visibleWorldRect(canvasWidth: Float, canvasHeight: Float): Rect {
        val topLeft = screenToWorld(Offset.Zero)
        val bottomRight = screenToWorld(Offset(canvasWidth, canvasHeight))
        return Rect(topLeft.x, topLeft.y, bottomRight.x, bottomRight.y)
    }

    fun zoomAt(screenPivot: Offset, zoomFactor: Float, minZoom: Float = 0.2f, maxZoom: Float = 3.0f): ViewportState {
        val newZoom = (zoom * zoomFactor).coerceIn(minZoom, maxZoom)
        val worldBefore = screenToWorld(screenPivot)
        val newPanX = screenPivot.x - worldBefore.x * newZoom
        val newPanY = screenPivot.y - worldBefore.y * newZoom
        return ViewportState(panX = newPanX, panY = newPanY, zoom = newZoom)
    }
}

enum class ResizeHandle {
    TopLeft,
    TopRight,
    BottomLeft,
    BottomRight,
}

enum class ConnectorRoutingMode {
    Direct,
    Orthogonal,
    Tree,
}

/**
 * Computes connector waypoints with border clipping, orthogonal routing, tree bus routing,
 * self-connector loops, and sequence lifeline horizontal message routing.
 */
object ConnectorRouter {
    fun computeWaypoints(
        source: Rect,
        target: Rect,
        mode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
        connector: EaConnector? = null,
        isLifelinePair: Boolean = false,
        messageIndex: Int = 0,
        sourceType: String? = null,
        targetType: String? = null,
        parallelSpec: ParallelConnectorSpec = ParallelConnectorSpec.SINGLE,
        manualWaypointsOverride: List<Offset>? = null,
    ): List<Offset> {
        if (
            connector != null && (
                connector.connectorType in ChenErGeometry.CHEN_CONNECTOR_TYPES ||
                    sourceType in ChenErGeometry.CHEN_OBJECT_TYPES ||
                    targetType in ChenErGeometry.CHEN_OBJECT_TYPES
                )
        ) {
            return ChenErGeometry.computeWaypoints(
                sourceRect = source,
                targetRect = target,
                sourceType = sourceType,
                targetType = targetType,
                connector = connector,
                mode = mode,
                parallelSpec = parallelSpec,
                manualWaypointsOverride = manualWaypointsOverride,
            )
        }

        // 0. User-defined manual bend points (waypoints) take precedence over automatic routing
        val manualPts = manualWaypointsOverride
            ?: connector?.let { ConnectorWaypointCodec.decodeWaypoints(it.styleEx) }.orEmpty()
        if (manualPts.isNotEmpty() && !isLifelinePair && connector?.connectorType !in SEQUENCE_CONNECTOR_TYPES) {
            val start = clipToUmlShapePerimeter(source, sourceType, manualPts.first())
            val end = clipToUmlShapePerimeter(target, targetType, manualPts.last())
            return buildList(manualPts.size + 2) {
                add(start)
                addAll(manualPts)
                add(end)
            }
        }

        // 1. Sequence diagram horizontal lifeline messages
        if (isLifelinePair || connector?.connectorType in SEQUENCE_CONNECTOR_TYPES) {
            val baseTop = max(source.top, target.top) + 66f
            val maxBottom = min(source.bottom, target.bottom) - 20f
            val desiredY = when {
                connector != null && connector.ptStartY > 0 -> connector.ptStartY.toFloat()
                connector != null && connector.seqNo > 0 -> baseTop + (connector.seqNo - 1) * 42f
                else -> baseTop + messageIndex * 42f
            }.coerceIn(baseTop, max(baseTop + 10f, maxBottom))

            if (source == target || (connector != null && connector.startObjectId == connector.endObjectId)) {
                val stemX = source.center.x + 6f
                return listOf(
                    Offset(stemX, desiredY),
                    Offset(stemX + 42f, desiredY),
                    Offset(stemX + 42f, desiredY + 24f),
                    Offset(stemX, desiredY + 24f),
                )
            }

            val goingRight = target.center.x >= source.center.x
            val startX = if (goingRight) source.center.x + 6f else source.center.x - 6f
            val endX = if (goingRight) target.center.x - 6f else target.center.x + 6f
            return listOf(Offset(startX, desiredY), Offset(endX, desiredY))
        }

        // 2. Self-referential UML relationship loop (e.g., Manager -> Employee Class), staggered when multiple exist
        if (source == target || (connector != null && connector.startObjectId == connector.endObjectId)) {
            val loopIdx = parallelSpec.siblingIndex
            val loopOut = 32f + loopIdx * 18f
            val yOffset = min(28f + loopIdx * 12f, max(14f, source.height - 10f))
            val xInset = min(36f + loopIdx * 14f, max(14f, source.width - 10f))
            val start = Offset(source.right, source.top + yOffset)
            val c1 = Offset(source.right + loopOut, start.y)
            val c2 = Offset(source.right + loopOut, source.top - loopOut * 0.8f)
            val c3 = Offset(source.right - xInset, source.top - loopOut * 0.8f)
            val end = Offset(c3.x, source.top)
            return listOf(start, c1, c2, c3, end)
        }

        val srcCenter = source.center
        val dstCenter = target.center
        val dx = dstCenter.x - srcCenter.x
        val dy = dstCenter.y - srcCenter.y
        val nearlyAligned = abs(dx) <= 14f || abs(dy) <= 14f

        // 3. Parallel multi-connector separation between the same pair of distinct elements
        if (parallelSpec.hasParallelSiblings && connector != null) {
            val (canonA, canonB) = if (connector.startObjectId <= connector.endObjectId) {
                srcCenter to dstCenter
            } else {
                dstCenter to srcCenter
            }
            val cdx = canonB.x - canonA.x
            val cdy = canonB.y - canonA.y
            val lateral = parallelSpec.canonicalLateralOffsetPx
            val isSpecialPerimeter = sourceType in NON_RECT_PERIMETER_TYPES || targetType in NON_RECT_PERIMETER_TYPES

            if (mode == ConnectorRoutingMode.Direct || (mode == ConnectorRoutingMode.Orthogonal && nearlyAligned)) {
                val clen = max(1f, hypot(cdx, cdy))
                val nx = -cdy / clen
                val ny = cdx / clen
                if (!isSpecialPerimeter) {
                    val maxAnchorShift = min(
                        min(source.width, source.height),
                        min(target.width, target.height),
                    ) * 0.36f
                    val clamped = lateral.coerceIn(-maxAnchorShift, maxAnchorShift)
                    val srcInside = Offset(srcCenter.x + nx * clamped, srcCenter.y + ny * clamped)
                    val dstInside = Offset(dstCenter.x + nx * clamped, dstCenter.y + ny * clamped)
                    val start = clipSegmentToRectEdge(srcInside, dstInside, source)
                    val end = clipSegmentToRectEdge(dstInside, srcInside, target)
                    return listOf(start, end)
                } else {
                    val mid = Offset(
                        (srcCenter.x + dstCenter.x) * 0.5f + nx * lateral,
                        (srcCenter.y + dstCenter.y) * 0.5f + ny * lateral,
                    )
                    val start = clipToUmlShapePerimeter(source, sourceType, mid)
                    val end = clipToUmlShapePerimeter(target, targetType, mid)
                    return listOf(start, mid, end)
                }
            }

            if (abs(dx) >= abs(dy) && mode != ConnectorRoutingMode.Tree) {
                // Canonical vertical sign so A->B and B->A shift to opposite vertical lanes
                val sign = if (cdx >= 0f) 1f else -1f
                val laneShift = lateral * sign
                val maxYShiftSrc = source.height * 0.36f
                val maxYShiftDst = target.height * 0.36f
                val srcY = srcCenter.y + laneShift.coerceIn(-maxYShiftSrc, maxYShiftSrc)
                val dstY = dstCenter.y + laneShift.coerceIn(-maxYShiftDst, maxYShiftDst)
                val midX = (srcCenter.x + dstCenter.x) * 0.5f + laneShift * 0.65f
                val p1 = Offset(midX, srcY)
                val p2 = Offset(midX, dstY)
                val start = if (!isSpecialPerimeter) {
                    clipSegmentToRectEdge(Offset(srcCenter.x, srcY), p1, source)
                } else {
                    clipToUmlShapePerimeter(source, sourceType, p1)
                }
                val end = if (!isSpecialPerimeter) {
                    clipSegmentToRectEdge(Offset(dstCenter.x, dstY), p2, target)
                } else {
                    clipToUmlShapePerimeter(target, targetType, p2)
                }
                return listOf(start, p1, p2, end)
            } else {
                val sign = if (cdy >= 0f) 1f else -1f
                val laneShift = lateral * sign
                val maxXShiftSrc = source.width * 0.36f
                val maxXShiftDst = target.width * 0.36f
                val srcX = srcCenter.x + laneShift.coerceIn(-maxXShiftSrc, maxXShiftSrc)
                val dstX = dstCenter.x + laneShift.coerceIn(-maxXShiftDst, maxXShiftDst)
                val midY = (srcCenter.y + dstCenter.y) * 0.5f + laneShift * 0.65f
                val p1 = Offset(srcX, midY)
                val p2 = Offset(dstX, midY)
                val start = if (!isSpecialPerimeter) {
                    clipSegmentToRectEdge(Offset(srcX, srcCenter.y), p1, source)
                } else {
                    clipToUmlShapePerimeter(source, sourceType, p1)
                }
                val end = if (!isSpecialPerimeter) {
                    clipSegmentToRectEdge(Offset(dstX, dstCenter.y), p2, target)
                } else {
                    clipToUmlShapePerimeter(target, targetType, p2)
                }
                return listOf(start, p1, p2, end)
            }
        }

        if (mode == ConnectorRoutingMode.Direct || (mode == ConnectorRoutingMode.Orthogonal && nearlyAligned)) {
            val start = clipToUmlShapePerimeter(source, sourceType, dstCenter)
            val end = clipToUmlShapePerimeter(target, targetType, srcCenter)
            return listOf(start, end)
        }

        if (mode == ConnectorRoutingMode.Tree) {
            val midY = (srcCenter.y + dstCenter.y) * 0.5f
            val p1 = Offset(srcCenter.x, midY)
            val p2 = Offset(dstCenter.x, midY)
            val start = clipToUmlShapePerimeter(source, sourceType, p1)
            val end = clipToUmlShapePerimeter(target, targetType, p2)
            return listOf(start, p1, p2, end)
        }

        return if (abs(dx) >= abs(dy)) {
            val midX = (srcCenter.x + dstCenter.x) * 0.5f
            val p1 = Offset(midX, srcCenter.y)
            val p2 = Offset(midX, dstCenter.y)
            val start = clipToUmlShapePerimeter(source, sourceType, p1)
            val end = clipToUmlShapePerimeter(target, targetType, p2)
            listOf(start, p1, p2, end)
        } else {
            val midY = (srcCenter.y + dstCenter.y) * 0.5f
            val p1 = Offset(srcCenter.x, midY)
            val p2 = Offset(dstCenter.x, midY)
            val start = clipToUmlShapePerimeter(source, sourceType, p1)
            val end = clipToUmlShapePerimeter(target, targetType, p2)
            listOf(start, p1, p2, end)
        }
    }

    fun clipToUmlShapePerimeter(rect: Rect, objectType: String?, towards: Offset): Offset =
        when (objectType) {
            "UseCase" -> clipSegmentToEllipseEdge(rect, towards)
            "Decision", "Merge" -> ChenErGeometry.clipSegmentToDiamondEdge(rect, towards)
            "InitialState", "FinalState", "FlowFinal", "StateNode" -> {
                val r = min(rect.width, rect.height) * 0.5f
                ChenErGeometry.clipSegmentToCircleEdge(rect.center, r, towards)
            }
            else -> clipSegmentToRectEdge(rect.center, towards, rect)
        }

    fun clipSegmentToEllipseEdge(rect: Rect, outside: Offset): Offset {
        val cx = rect.center.x
        val cy = rect.center.y
        val dx = outside.x - cx
        val dy = outside.y - cy
        val rx = max(1f, rect.width * 0.5f)
        val ry = max(1f, rect.height * 0.5f)
        val norm = hypot(dx / rx, dy / ry)
        if (norm < 0.0001f) return Offset(cx, rect.top)
        val t = 1f / norm
        return Offset(cx + dx * t, cy + dy * t)
    }

    fun clipSegmentToRectEdge(inside: Offset, outside: Offset, rect: Rect): Offset {
        val dx = outside.x - inside.x
        val dy = outside.y - inside.y
        if (abs(dx) < 0.001f && abs(dy) < 0.001f) return inside

        var tMin = Float.MAX_VALUE
        if (abs(dx) > 0.001f) {
            val tx1 = (rect.left - inside.x) / dx
            val tx2 = (rect.right - inside.x) / dx
            if (tx1 > 0f) tMin = min(tMin, tx1)
            if (tx2 > 0f) tMin = min(tMin, tx2)
        }
        if (abs(dy) > 0.001f) {
            val ty1 = (rect.top - inside.y) / dy
            val ty2 = (rect.bottom - inside.y) / dy
            if (ty1 > 0f) tMin = min(tMin, ty1)
            if (ty2 > 0f) tMin = min(tMin, ty2)
        }
        return if (tMin == Float.MAX_VALUE) inside else Offset(inside.x + dx * tMin, inside.y + dy * tMin)
    }

    fun connectorMidpoint(pts: List<Offset>): Offset {
        if (pts.isEmpty()) return Offset.Zero
        if (pts.size == 1) return pts[0]
        val midIdx = pts.size / 2
        return Offset(
            (pts[midIdx - 1].x + pts[midIdx].x) * 0.5f,
            (pts[midIdx - 1].y + pts[midIdx].y) * 0.5f,
        )
    }

    val SEQUENCE_CONNECTOR_TYPES = setOf("Sequence", "AsyncMessage", "ReturnMessage")
    private val NON_RECT_PERIMETER_TYPES = setOf(
        "UseCase",
        "Decision",
        "Merge",
        "InitialState",
        "FinalState",
        "FlowFinal",
        "StateNode",
    )
}

/**
 * Spatial grid index + culling + hit-testing in pure Kotlin (`commonMain`) for O(1) average lookup.
 */
class SpatialHitTester(private val cellSize: Float = 512f) {
    private val grid = HashMap<Long, MutableList<EaDiagramObject>>()
    private var containerObjectIds: Set<Int> = emptySet()
    private var chenAttributeObjectIds: Set<Int> = emptySet()
    private var chenSpecializationObjectIds: Set<Int> = emptySet()

    fun rebuild(
        objects: List<EaDiagramObject>,
        elementsById: Map<Int, EaElement> = emptyMap(),
    ) {
        grid.clear()
        containerObjectIds = if (elementsById.isEmpty()) {
            emptySet()
        } else {
            elementsById.values
                .asSequence()
                .filter { it.objectType in CONTAINER_OBJECT_TYPES }
                .map { it.objectId }
                .toSet()
        }
        chenAttributeObjectIds = if (elementsById.isEmpty()) {
            emptySet()
        } else {
            elementsById.values
                .asSequence()
                .filter { it.objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE }
                .map { it.objectId }
                .toSet()
        }
        chenSpecializationObjectIds = if (elementsById.isEmpty()) {
            emptySet()
        } else {
            elementsById.values
                .asSequence()
                .filter { it.objectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION }
                .map { it.objectId }
                .toSet()
        }
        for (obj in objects) {
            val isAttr = obj.objectId in chenAttributeObjectIds
            val isSpec = obj.objectId in chenSpecializationObjectIds
            val padTop = if (isAttr || isSpec) 24f else 0f
            val padLeft = if (isAttr) 40f else if (isSpec) 18f else 0f
            val padRight = if (isAttr) 40f else if (isSpec) 74f else 0f
            val padBottom = if (isSpec) 22f else 0f
            val minCx = floor((obj.rectLeft - padLeft) / cellSize).toInt()
            val maxCx = floor((obj.rectRight + padRight) / cellSize).toInt()
            val minCy = floor((obj.rectTop - padTop) / cellSize).toInt()
            val maxCy = floor((obj.rectBottom + padBottom) / cellSize).toInt()
            for (cx in minCx..maxCx) {
                for (cy in minCy..maxCy) {
                    grid.getOrPut(cellKey(cx, cy)) { mutableListOf() }.add(obj)
                }
            }
        }
    }

    fun queryVisible(visibleWorld: Rect): List<EaDiagramObject> {
        val minCx = floor(visibleWorld.left / cellSize).toInt()
        val maxCx = floor(visibleWorld.right / cellSize).toInt()
        val minCy = floor(visibleWorld.top / cellSize).toInt()
        val maxCy = floor(visibleWorld.bottom / cellSize).toInt()
        val seen = HashSet<Int>()
        val result = ArrayList<EaDiagramObject>()
        for (cx in minCx..maxCx) {
            for (cy in minCy..maxCy) {
                val bucket = grid[cellKey(cx, cy)] ?: continue
                for (obj in bucket) {
                    val effectiveBounds = when {
                        obj.objectId in chenAttributeObjectIds -> {
                            val r = obj.toRect()
                            Rect(r.left - 40f, r.top - 24f, r.right + 40f, r.bottom)
                        }
                        obj.objectId in chenSpecializationObjectIds -> {
                            val r = obj.toRect()
                            Rect(r.left - 18f, r.top - 24f, r.right + 74f, r.bottom + 22f)
                        }
                        else -> obj.toRect()
                    }
                    if (seen.add(obj.instanceId) && effectiveBounds.overlaps(visibleWorld)) {
                        result.add(obj)
                    }
                }
            }
        }
        result.sortWith(compareBy<EaDiagramObject> { it.sequence }.thenBy { it.instanceId })
        return result
    }

    fun queryMarquee(marqueeWorld: Rect): List<EaDiagramObject> {
        val normalized = Rect(
            left = min(marqueeWorld.left, marqueeWorld.right),
            top = min(marqueeWorld.top, marqueeWorld.bottom),
            right = max(marqueeWorld.left, marqueeWorld.right),
            bottom = max(marqueeWorld.top, marqueeWorld.bottom),
        )
        return queryVisible(normalized).filter { normalized.overlaps(it.toRect()) }
    }

    /**
     * Hit-tests diagram nodes at [worldPos], prioritizing inner non-container elements
     * (e.g. `UseCase` ellipses inside a `Boundary` Subject rectangle) over enclosing containers,
     * while still selecting containers when clicking their header bar, border, or empty interior.
     */
    fun hitTestObject(worldPos: Offset): EaDiagramObject? {
        val cx = floor(worldPos.x / cellSize).toInt()
        val cy = floor(worldPos.y / cellSize).toInt()
        val candidates = grid[cellKey(cx, cy)] ?: return null
        return candidates
            .asSequence()
            .filter { obj ->
                val r = obj.toRect()
                r.contains(worldPos) || (
                    obj.objectId in chenAttributeObjectIds &&
                        Rect(r.center.x - 36f, r.top - 20f, r.center.x + 36f, r.bottom).contains(worldPos)
                    ) || (
                    obj.objectId in chenSpecializationObjectIds &&
                        Rect(r.left - 8f, r.top - 16f, r.right + 62f, r.bottom + 14f).contains(worldPos)
                    )
            }
            .maxWithOrNull(
                compareBy<EaDiagramObject> { if (it.objectId in containerObjectIds) 0 else 1 }
                    .thenBy { obj ->
                        if (obj.objectId in containerObjectIds) {
                            val r = obj.toRect()
                            -(r.width * r.height)
                        } else {
                            0f
                        }
                    }
                    .thenBy { it.sequence }
                    .thenBy { it.instanceId },
            )
    }

    companion object {
        val CONTAINER_OBJECT_TYPES = setOf("Boundary", "Swimlane", "Package", "Fragment")
    }

    fun hitTestHandle(worldPos: Offset, selected: EaDiagramObject, handleRadiusWorld: Float = 10f): ResizeHandle? {
        val r = selected.toRect()
        val corners = listOf(
            ResizeHandle.TopLeft to Offset(r.left, r.top),
            ResizeHandle.TopRight to Offset(r.right, r.top),
            ResizeHandle.BottomLeft to Offset(r.left, r.bottom),
            ResizeHandle.BottomRight to Offset(r.right, r.bottom),
        )
        for ((handle, pt) in corners) {
            if (hypot(worldPos.x - pt.x, worldPos.y - pt.y) <= handleRadiusWorld) {
                return handle
            }
        }
        return null
    }

    fun hitTestQuicklinkHandle(worldPos: Offset, selected: EaDiagramObject, handleRadiusWorld: Float = 13f): Boolean {
        val r = selected.toRect()
        val center = quicklinkHandleCenter(r)
        return hypot(worldPos.x - center.x, worldPos.y - center.y) <= handleRadiusWorld
    }

    fun hitTestConnector(
        worldPos: Offset,
        connectors: List<EaConnector>,
        rectByObjectId: Map<Int, Rect>,
        routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
        toleranceWorld: Float = 9f,
        lifelineIds: Set<Int> = emptySet(),
        elementsById: Map<Int, EaElement> = emptyMap(),
    ): EaConnector? {
        val parallelSpecs = ConnectorWaypointCodec.computeParallelSpecs(connectors, lifelineIds)
        val total = connectors.size
        for (revIdx in connectors.indices) {
            val idx = total - 1 - revIdx
            val conn = connectors[idx]
            val src = rectByObjectId[conn.startObjectId] ?: continue
            val dst = rectByObjectId[conn.endObjectId] ?: continue
            val isLifelinePair = conn.startObjectId in lifelineIds && conn.endObjectId in lifelineIds
            val pts = ConnectorRouter.computeWaypoints(
                source = src,
                target = dst,
                mode = routingMode,
                connector = conn,
                isLifelinePair = isLifelinePair,
                messageIndex = idx,
                sourceType = elementsById[conn.startObjectId]?.objectType,
                targetType = elementsById[conn.endObjectId]?.objectType,
                parallelSpec = parallelSpecs[conn.connectorId] ?: ParallelConnectorSpec.SINGLE,
            )
            for (i in 0 until pts.size - 1) {
                if (pointToSegmentDistance(worldPos, pts[i], pts[i + 1]) <= toleranceWorld) {
                    return conn
                }
            }
            // Also allow clicking directly on the connector's rendered label box above the midpoint
            val labelText = conn.name.ifBlank { conn.stereotype }.trim()
            if (labelText.isNotEmpty() && pts.size >= 2) {
                val mid = ConnectorRouter.connectorMidpoint(pts)
                val halfW = max(24f, labelText.length * 4f + 8f)
                val labelBox = Rect(mid.x - halfW, mid.y - 24f, mid.x + halfW, mid.y + 4f)
                if (labelBox.contains(worldPos)) {
                    return conn
                }
            }
        }
        return null
    }

    private fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 0.0001f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * dx
        val projY = a.y + t * dy
        return hypot(p.x - projX, p.y - projY)
    }

    private fun cellKey(cx: Int, cy: Int): Long = (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)
}

fun EaDiagramObject.toRect(): Rect =
    Rect(
        left = min(rectLeft, rectRight).toFloat(),
        top = min(rectTop, rectBottom).toFloat(),
        right = max(rectLeft, rectRight).toFloat(),
        bottom = max(rectTop, rectBottom).toFloat(),
    )

fun quicklinkHandleCenter(rect: Rect): Offset =
    Offset(rect.right + 16f, rect.top + 18f)
