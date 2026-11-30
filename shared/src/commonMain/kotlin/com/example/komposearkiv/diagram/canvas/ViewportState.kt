package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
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
}

/**
 * Computes connector waypoints with border clipping and orthogonal routing.
 */
object ConnectorRouter {
    fun computeWaypoints(
        source: Rect,
        target: Rect,
        mode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
    ): List<Offset> {
        val srcCenter = source.center
        val dstCenter = target.center
        if (mode == ConnectorRoutingMode.Direct) {
            val start = clipSegmentToRectEdge(srcCenter, dstCenter, source)
            val end = clipSegmentToRectEdge(dstCenter, srcCenter, target)
            return listOf(start, end)
        }

        val dx = dstCenter.x - srcCenter.x
        val dy = dstCenter.y - srcCenter.y
        return if (abs(dx) >= abs(dy)) {
            val midX = (srcCenter.x + dstCenter.x) * 0.5f
            val p1 = Offset(midX, srcCenter.y)
            val p2 = Offset(midX, dstCenter.y)
            val start = clipSegmentToRectEdge(srcCenter, p1, source)
            val end = clipSegmentToRectEdge(dstCenter, p2, target)
            listOf(start, p1, p2, end)
        } else {
            val midY = (srcCenter.y + dstCenter.y) * 0.5f
            val p1 = Offset(srcCenter.x, midY)
            val p2 = Offset(dstCenter.x, midY)
            val start = clipSegmentToRectEdge(srcCenter, p1, source)
            val end = clipSegmentToRectEdge(dstCenter, p2, target)
            listOf(start, p1, p2, end)
        }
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
}

/**
 * Spatial grid index + culling + hit-testing in pure Kotlin (`commonMain`) for O(1) average lookup.
 */
class SpatialHitTester(private val cellSize: Float = 512f) {
    private val grid = HashMap<Long, MutableList<EaDiagramObject>>()

    fun rebuild(objects: List<EaDiagramObject>) {
        grid.clear()
        for (obj in objects) {
            val minCx = floor(obj.rectLeft / cellSize).toInt()
            val maxCx = floor(obj.rectRight / cellSize).toInt()
            val minCy = floor(obj.rectTop / cellSize).toInt()
            val maxCy = floor(obj.rectBottom / cellSize).toInt()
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
                    if (seen.add(obj.instanceId) && obj.toRect().overlaps(visibleWorld)) {
                        result.add(obj)
                    }
                }
            }
        }
        result.sortWith(compareBy<EaDiagramObject> { it.sequence }.thenBy { it.instanceId })
        return result
    }

    fun hitTestObject(worldPos: Offset): EaDiagramObject? {
        val cx = floor(worldPos.x / cellSize).toInt()
        val cy = floor(worldPos.y / cellSize).toInt()
        val candidates = grid[cellKey(cx, cy)] ?: return null
        return candidates
            .asSequence()
            .filter { it.toRect().contains(worldPos) }
            .maxWithOrNull(compareBy<EaDiagramObject> { it.sequence }.thenBy { it.instanceId })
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
    ): EaConnector? {
        for (conn in connectors.asReversed()) {
            val src = rectByObjectId[conn.startObjectId] ?: continue
            val dst = rectByObjectId[conn.endObjectId] ?: continue
            val pts = ConnectorRouter.computeWaypoints(src, dst, routingMode)
            for (i in 0 until pts.size - 1) {
                if (pointToSegmentDistance(worldPos, pts[i], pts[i + 1]) <= toleranceWorld) {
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
