package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Metadata describing how a connector sits relative to sibling connectors between the same pair of nodes.
 *
 * - [siblingIndex]: 0-based index within the unordered `(minId, maxId)` bundle.
 * - [siblingCount]: Total connectors in the bundle (`>= 1`).
 * - [canonicalLateralOffsetPx]: Signed world-space offset along the canonical `(minId -> maxId)` normal,
 *   guaranteeing opposite-direction connectors (`A -> B` and `B -> A`) separate onto opposite sides
 *   instead of overlapping.
 */
data class ParallelConnectorSpec(
    val siblingIndex: Int = 0,
    val siblingCount: Int = 1,
    val canonicalLateralOffsetPx: Float = 0f,
) {
    val hasParallelSiblings: Boolean
        get() = siblingCount > 1

    /**
     * Returns the signed offset relative to [connector]'s own `startObjectId -> endObjectId` direction.
     */
    fun signedOffsetForDirection(connector: EaConnector): Float =
        if (connector.startObjectId <= connector.endObjectId) {
            canonicalLateralOffsetPx
        } else {
            -canonicalLateralOffsetPx
        }

    companion object {
        val SINGLE = ParallelConnectorSpec()
    }
}

/**
 * Pure `commonMain` codec, hit-tester, and parallel-bundle analyzer for manual connector bend points
 * (*waypoints*) persisted inside `EaConnector.styleEx` (`Waypoints=x1,y1|x2,y2;`).
 */
object ConnectorWaypointCodec {
    const val STYLE_KEY = "Waypoints"
    const val PARALLEL_SPACING_PX = 24f
    private const val MAX_WAYPOINTS = 24

    fun decodeWaypoints(styleEx: String): List<Offset> {
        if (styleEx.isBlank() || STYLE_KEY !in styleEx) return emptyList()
        val rawToken = styleEx
            .split(';')
            .firstOrNull { it.trim().startsWith("$STYLE_KEY=") }
            ?.substringAfter('=')
            ?.trim()
            .orEmpty()
        if (rawToken.isEmpty()) return emptyList()
        val parsed = ArrayList<Offset>()
        for (pair in rawToken.split('|')) {
            val parts = pair.split(',')
            if (parts.size != 2) continue
            val x = parts[0].trim().toFloatOrNull() ?: continue
            val y = parts[1].trim().toFloatOrNull() ?: continue
            if (x.isFinite() && y.isFinite()) {
                parsed += Offset(x, y)
                if (parsed.size >= MAX_WAYPOINTS) break
            }
        }
        return parsed
    }

    fun hasManualWaypoints(connector: EaConnector?): Boolean =
        connector != null && decodeWaypoints(connector.styleEx).isNotEmpty()

    fun encodeWaypoints(existingStyleEx: String, waypoints: List<Offset>): String {
        val preserved = existingStyleEx
            .split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("$STYLE_KEY=") }
        val bounded = waypoints.take(MAX_WAYPOINTS)
        if (bounded.isEmpty()) {
            return if (preserved.isEmpty()) "" else preserved.joinToString(";") + ";"
        }
        val payload = bounded.joinToString("|") { "${fmtCoord(it.x)},${fmtCoord(it.y)}" }
        val allTokens = preserved + "$STYLE_KEY=$payload"
        return allTokens.joinToString(";") + ";"
    }

    fun clearWaypoints(existingStyleEx: String): String =
        encodeWaypoints(existingStyleEx, emptyList())

    /**
     * Groups connectors sharing the same unordered pair `(min(start, end), max(start, end))`
     * (excluding Chen antenna stems and sequence diagram horizontal messages which already stack by `seqNo`)
     * so parallel relationships never overlap on the canvas or in SVG/PNG exports.
     */
    fun computeParallelSpecs(
        connectors: List<EaConnector>,
        lifelineIds: Set<Int> = emptySet(),
        spacingPx: Float = PARALLEL_SPACING_PX,
    ): Map<Int, ParallelConnectorSpec> {
        if (connectors.size <= 1) return emptyMap()
        val groups = LinkedHashMap<Long, MutableList<EaConnector>>()
        for (conn in connectors) {
            if (conn.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK) continue
            val isSeq = conn.connectorType in ConnectorRouter.SEQUENCE_CONNECTOR_TYPES ||
                (conn.startObjectId in lifelineIds && conn.endObjectId in lifelineIds)
            if (isSeq) continue
            val a = min(conn.startObjectId, conn.endObjectId)
            val b = max(conn.startObjectId, conn.endObjectId)
            val pairKey = (a.toLong() shl 32) or (b.toLong() and 0xFFFFFFFFL)
            groups.getOrPut(pairKey) { mutableListOf() }.add(conn)
        }
        if (groups.values.none { it.size > 1 }) return emptyMap()

        val specs = HashMap<Int, ParallelConnectorSpec>(connectors.size)
        for (bundle in groups.values) {
            if (bundle.size <= 1) continue
            val sorted = bundle.sortedWith(compareBy<EaConnector> { it.connectorId }.thenBy { it.name })
            val count = sorted.size
            val centerIdx = (count - 1) * 0.5f
            sorted.forEachIndexed { idx, conn ->
                specs[conn.connectorId] = ParallelConnectorSpec(
                    siblingIndex = idx,
                    siblingCount = count,
                    canonicalLateralOffsetPx = (idx - centerIdx) * spacingPx,
                )
            }
        }
        return specs
    }

    /**
     * Hit-tests existing manual bend points on a selected connector.
     * Returns the 0-based index into [manualWaypoints], or `null` if none is within [radiusWorld].
     */
    fun hitTestBendPoint(
        worldPos: Offset,
        manualWaypoints: List<Offset>,
        radiusWorld: Float,
    ): Int? {
        var bestIdx: Int? = null
        var bestDist = radiusWorld
        manualWaypoints.forEachIndexed { idx, pt ->
            val d = hypot(worldPos.x - pt.x, worldPos.y - pt.y)
            if (d <= bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        return bestIdx
    }

    /**
     * Computes segment midpoint handles `(segmentIndex, midpointWorld)` for segments long enough to split interactively.
     */
    fun computeSegmentMidpointHandles(
        fullPolyline: List<Offset>,
        minSegmentLengthWorld: Float = 26f,
    ): List<Pair<Int, Offset>> {
        if (fullPolyline.size < 2) return emptyList()
        val result = ArrayList<Pair<Int, Offset>>(fullPolyline.size - 1)
        for (i in 0 until fullPolyline.size - 1) {
            val a = fullPolyline[i]
            val b = fullPolyline[i + 1]
            if (hypot(b.x - a.x, b.y - a.y) >= minSegmentLengthWorld) {
                result += i to Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
            }
        }
        return result
    }

    /**
     * Hit-tests segment midpoint `+` handles on a selected connector.
     * Returns the segment index `segIdx` (`0 until fullPolyline.size - 1`), or `null`.
     */
    fun hitTestSegmentMidpoint(
        worldPos: Offset,
        fullPolyline: List<Offset>,
        radiusWorld: Float,
        minSegmentLengthWorld: Float = 26f,
    ): Int? {
        val midpoints = computeSegmentMidpointHandles(fullPolyline, minSegmentLengthWorld)
        var bestSeg: Int? = null
        var bestDist = radiusWorld
        for ((segIdx, mid) in midpoints) {
            val d = hypot(worldPos.x - mid.x, worldPos.y - mid.y)
            if (d <= bestDist) {
                bestDist = d
                bestSeg = segIdx
            }
        }
        return bestSeg
    }

    /**
     * Inserts a new bend point at [newPoint] on segment [segmentIndex] of [fullPolyline],
     * preserving any automatic orthogonal interior points when transitioning from auto-routed to manual,
     * or inserting cleanly into [existingManual] when manual waypoints already exist.
     *
     * Returns `(updatedManualWaypoints, activeBendIndex)`.
     */
    fun insertWaypointOnSegment(
        existingManual: List<Offset>,
        fullPolyline: List<Offset>,
        segmentIndex: Int,
        newPoint: Offset,
    ): Pair<List<Offset>, Int> {
        if (existingManual.isNotEmpty()) {
            val insertAt = segmentIndex.coerceIn(0, existingManual.size)
            val updated = existingManual.toMutableList().apply { add(insertAt, newPoint) }
            return updated to insertAt
        }
        // Transitioning from auto-routed polyline [start, (auto1, auto2, ...), end] -> manual interior points
        val autoInterior = if (fullPolyline.size > 2) {
            fullPolyline.subList(1, fullPolyline.size - 1)
        } else {
            emptyList()
        }
        val insertAt = segmentIndex.coerceIn(0, autoInterior.size)
        val updated = autoInterior.toMutableList().apply { add(insertAt, newPoint) }
        return updated to insertAt
    }

    /**
     * Inserts a new bend point at the segment of [fullPolyline] nearest to [worldPos].
     */
    fun insertWaypointAtNearestSegment(
        existingManual: List<Offset>,
        fullPolyline: List<Offset>,
        worldPos: Offset,
    ): Pair<List<Offset>, Int> {
        if (fullPolyline.size < 2) {
            return listOf(worldPos) to 0
        }
        var bestSegIdx = 0
        var bestDist = Float.MAX_VALUE
        for (i in 0 until fullPolyline.size - 1) {
            val d = pointToSegmentDistance(worldPos, fullPolyline[i], fullPolyline[i + 1])
            if (d < bestDist) {
                bestDist = d
                bestSegIdx = i
            }
        }
        return insertWaypointOnSegment(existingManual, fullPolyline, bestSegIdx, worldPos)
    }

    fun removeNearestWaypoint(existingManual: List<Offset>, worldPos: Offset): List<Offset> {
        if (existingManual.isEmpty()) return emptyList()
        var bestIdx = 0
        var bestDist = Float.MAX_VALUE
        existingManual.forEachIndexed { idx, pt ->
            val d = hypot(worldPos.x - pt.x, worldPos.y - pt.y)
            if (d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        return existingManual.filterIndexed { idx, _ -> idx != bestIdx }
    }

    private fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 0.0001f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }

    private fun fmtCoord(v: Float): String {
        val rounded = (v * 10f).roundToInt() / 10f
        return if (rounded == rounded.roundToInt().toFloat()) {
            rounded.roundToInt().toString()
        } else {
            rounded.toString()
        }
    }
}
