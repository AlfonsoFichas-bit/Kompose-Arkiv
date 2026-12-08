package com.example.komposearkiv.diagram.chen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.ConnectorRouter
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure geometry, perimeter intersection math, radial antenna auto-placement,
 * specialization/generalization (ISA) inverted triangle & exclusivity arc math,
 * and bounds helpers for Conceptual Chen ER diagrams.
 */
object ChenErGeometry {
    const val CHEN_DIAGRAM_TYPE = "Chen ER"

    const val OBJ_CHEN_ENTITY = "ChenEntity"
    const val OBJ_CHEN_RELATIONSHIP = "ChenRelationship"
    const val OBJ_CHEN_ATTRIBUTE = "ChenAttribute"
    const val OBJ_CHEN_SPECIALIZATION = "ChenSpecialization"

    const val CONN_CHEN_LINK = "ChenLink"
    const val CONN_CHEN_ATTR_LINK = "ChenAttrLink"
    const val CONN_CHEN_SPEC_LINK = "ChenSpecLink"

    /**
     * Refined attribute antenna dot radius (16px diameter — sleeker and proportional to 12sp labels).
     */
    const val CHEN_ATTR_CIRCLE_RADIUS = 8.0f
    const val CHEN_ATTR_BOX_SIZE = 28

    const val CHEN_SPEC_DEFAULT_WIDTH = 76
    const val CHEN_SPEC_DEFAULT_HEIGHT = 46
    const val CHEN_SPEC_DISCRIM_OFFSET_X = 34f

    val CHEN_OBJECT_TYPES = setOf(
        OBJ_CHEN_ENTITY,
        OBJ_CHEN_RELATIONSHIP,
        OBJ_CHEN_ATTRIBUTE,
        OBJ_CHEN_SPECIALIZATION,
    )

    val CHEN_CONNECTOR_TYPES = setOf(
        CONN_CHEN_LINK,
        CONN_CHEN_ATTR_LINK,
        CONN_CHEN_SPEC_LINK,
    )

    /**
     * Returns `true` when a Chen antenna attribute represents a Primary/Foreign Key (`●`),
     * or `false` for a regular descriptive attribute (`○`).
     */
    fun isFilledFkOrKeyAttribute(stereotype: String): Boolean {
        val norm = stereotype.trim().uppercase()
        return norm == "FK" || norm == "PK" || norm == "KEY" || norm == "CLAVE"
    }

    fun isPrimaryKeyAttribute(stereotype: String): Boolean {
        val norm = stereotype.trim().uppercase()
        return norm == "PK" || norm == "KEY" || norm == "CLAVE"
    }

    fun isWeakEntity(stereotype: String): Boolean {
        val norm = stereotype.trim().lowercase()
        return norm == "weak" || norm == "debil" || norm == "débil"
    }

    fun isIdentifyingRelationship(aliasOrStereo: String): Boolean {
        val norm = aliasOrStereo.trim().lowercase()
        return "identifying" in norm || "identificadora" in norm || "weak" in norm || "debil" in norm
    }

    /**
     * Returns `true` when a `ChenSpecialization` hierarchy renders the curved exclusivity/disjointness arc (`⌣`)
     * sweeping across subtype lines below the inverted triangle (default = `true`).
     */
    fun isSpecializationDisjointArc(stereotype: String): Boolean {
        val norm = stereotype.trim().lowercase()
        return "overlap" !in norm && "solapad" !in norm
    }

    /**
     * Returns `true` when a `ChenSpecialization` hierarchy represents Total completeness
     * (double parallel line from Supertype to top edge of triangle), or `false` for Partial (single line).
     */
    fun isSpecializationTotal(stereotype: String): Boolean {
        val norm = stereotype.trim().lowercase()
        return "total" in norm
    }

    fun encodeSpecializationStereotype(isDisjointArc: Boolean, isTotal: Boolean): String = when {
        !isTotal && isDisjointArc -> ""
        !isTotal && !isDisjointArc -> "overlapping"
        isTotal && isDisjointArc -> "total,disjoint"
        else -> "total,overlapping"
    }

    /**
     * Centroid of the inverted specialization triangle `(left, top) -> (right, top) -> (center.x, bottom)`.
     */
    fun specializationFocalPoint(triangleRect: Rect): Offset =
        Offset(triangleRect.center.x, triangleRect.top + triangleRect.height / 3f)

    /**
     * Returns `(stemStartOnRightSlant, circleCenter)` for the built-in horizontal discriminator antenna
     * (e.g. `Tipo`) protruding from the right slanted edge of a `ChenSpecialization` inverted triangle.
     */
    fun specializationDiscriminatorAntenna(triangleRect: Rect): Pair<Offset, Offset> {
        val t = 0.36f
        val anchorX = triangleRect.right - (triangleRect.width * 0.5f) * t
        val anchorY = triangleRect.top + triangleRect.height * t
        val circleCenter = Offset(triangleRect.right + CHEN_SPEC_DISCRIM_OFFSET_X, anchorY)
        return Offset(anchorX, anchorY) to circleCenter
    }

    /**
     * Computes `(arcCenter, radiusX, radiusY, startAngleDeg, sweepAngleDeg)` for the curved
     * exclusivity arc (`⌣`) below an inverted specialization triangle, spanning all connected subtype rays.
     */
    data class SpecializationArcSpec(
        val center: Offset,
        val radiusX: Float,
        val radiusY: Float,
        val startAngleDeg: Float,
        val sweepAngleDeg: Float,
    )

    fun computeSpecializationArc(
        triangleRect: Rect,
        subtypeCenters: List<Offset>,
    ): SpecializationArcSpec {
        val focal = specializationFocalPoint(triangleRect)
        val rx = max(26f, triangleRect.width * 0.52f)
        val ry = max(28f, triangleRect.height * 0.84f)

        val validDownAngles = subtypeCenters.mapNotNull { sub ->
            val dy = sub.y - focal.y
            if (dy <= 2f) return@mapNotNull null
            val u = (sub.x - focal.x) / rx
            val v = dy / ry
            val deg = (atan2(v, u) * (180.0 / PI)).toFloat()
            deg.takeIf { it in 5f..175f }
        }

        val (minDeg, maxDeg) = if (validDownAngles.size >= 2) {
            val rawMin = (validDownAngles.min() - 15f).coerceIn(14f, 70f)
            val rawMax = (validDownAngles.max() + 15f).coerceIn(110f, 166f)
            rawMin to rawMax
        } else {
            32f to 148f
        }
        return SpecializationArcSpec(
            center = focal,
            radiusX = rx,
            radiusY = ry,
            startAngleDeg = minDeg,
            sweepAngleDeg = (maxDeg - minDeg).coerceAtLeast(36f),
        )
    }

    /**
     * Intersects the ray from `diamondRect.center` toward [outside] with the exact 4-edge diamond polygon.
     */
    fun clipSegmentToDiamondEdge(diamondRect: Rect, outside: Offset): Offset {
        val cx = diamondRect.center.x
        val cy = diamondRect.center.y
        val dx = outside.x - cx
        val dy = outside.y - cy
        val hw = max(1f, diamondRect.width * 0.5f)
        val hh = max(1f, diamondRect.height * 0.5f)
        val l1Norm = abs(dx) / hw + abs(dy) / hh
        if (l1Norm < 0.0001f) {
            return Offset(cx, diamondRect.top)
        }
        val t = 1f / l1Norm
        return Offset(cx + dx * t, cy + dy * t)
    }

    /**
     * Intersects the ray from the inverted triangle centroid toward [outside] with the exact 3 edges
     * of the inverted specialization triangle:
     * - Top horizontal edge `(left, top) -> (right, top)` (snaps cleanly to `(center.x, top)` for supertypes above)
     * - Right slanted edge `(right, top) -> (center.x, bottom)`
     * - Left slanted edge `(center.x, bottom) -> (left, top)`
     */
    fun clipSegmentToInvertedTriangleEdge(triangleRect: Rect, outside: Offset): Offset {
        val focal = specializationFocalPoint(triangleRect)
        // If target is above the top flat edge and horizontally near the supertype column, anchor cleanly at top-center
        if (outside.y < triangleRect.top && abs(outside.x - triangleRect.center.x) <= triangleRect.width * 0.85f) {
            return Offset(triangleRect.center.x, triangleRect.top)
        }

        val dx = outside.x - focal.x
        val dy = outside.y - focal.y
        if (abs(dx) < 0.001f && abs(dy) < 0.001f) {
            return Offset(triangleRect.center.x, triangleRect.bottom)
        }

        val vTopLeft = Offset(triangleRect.left, triangleRect.top)
        val vTopRight = Offset(triangleRect.right, triangleRect.top)
        val vApex = Offset(triangleRect.center.x, triangleRect.bottom)
        val edges = arrayOf(
            vTopLeft to vTopRight,
            vTopRight to vApex,
            vApex to vTopLeft,
        )

        var bestT = Float.MAX_VALUE
        for ((a, b) in edges) {
            val ex = b.x - a.x
            val ey = b.y - a.y
            val det = dx * ey - dy * ex
            if (abs(det) < 0.00001f) continue
            val qx = a.x - focal.x
            val qy = a.y - focal.y
            val t = (qx * ey - qy * ex) / det
            val u = (qx * dy - qy * dx) / det
            if (t > 0f && u in -0.001f..1.001f && t < bestT) {
                bestT = t
            }
        }
        return if (bestT < Float.MAX_VALUE) {
            Offset(focal.x + dx * bestT, focal.y + dy * bestT)
        } else {
            Offset(triangleRect.center.x, triangleRect.bottom)
        }
    }

    /**
     * Intersects the ray from [center] toward [outside] with a circle of [radius].
     */
    fun clipSegmentToCircleEdge(center: Offset, radius: Float, outside: Offset): Offset {
        val dx = outside.x - center.x
        val dy = outside.y - center.y
        val dist = hypot(dx, dy)
        if (dist < 0.001f) {
            return Offset(center.x, center.y - radius)
        }
        if (dist <= radius) {
            return outside
        }
        return Offset(center.x + (dx / dist) * radius, center.y + (dy / dist) * radius)
    }

    /**
     * Clips a connector segment endpoint to the exact visual perimeter of [objectType].
     */
    fun clipToShapePerimeter(rect: Rect, objectType: String?, towards: Offset): Offset =
        when (objectType) {
            OBJ_CHEN_RELATIONSHIP, "Decision" -> clipSegmentToDiamondEdge(rect, towards)
            OBJ_CHEN_SPECIALIZATION -> clipSegmentToInvertedTriangleEdge(rect, towards)
            OBJ_CHEN_ATTRIBUTE -> clipSegmentToCircleEdge(rect.center, CHEN_ATTR_CIRCLE_RADIUS, towards)
            else -> ConnectorRouter.clipSegmentToRectEdge(rect.center, towards, rect)
        }

    /**
     * Computes crisp waypoints for:
     * - `ChenAttrLink` (always straight radial stem)
     * - `ChenSpecialization` hierarchy links (always straight direct lines from supertype/subtypes to triangle edges)
     * - `ChenLink` (Diamond <-> Entity)
     */
    fun computeWaypoints(
        sourceRect: Rect,
        targetRect: Rect,
        sourceType: String?,
        targetType: String?,
        connector: EaConnector,
        mode: ConnectorRoutingMode,
        parallelSpec: com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec =
            com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec.SINGLE,
        manualWaypointsOverride: List<Offset>? = null,
    ): List<Offset> {
        val isAntenna = connector.connectorType == CONN_CHEN_ATTR_LINK ||
            sourceType == OBJ_CHEN_ATTRIBUTE ||
            targetType == OBJ_CHEN_ATTRIBUTE

        val isSpecializationHierarchy = connector.connectorType == CONN_CHEN_SPEC_LINK ||
            sourceType == OBJ_CHEN_SPECIALIZATION ||
            targetType == OBJ_CHEN_SPECIALIZATION

        val srcCenter = sourceRect.center
        val dstCenter = targetRect.center

        if (isAntenna) {
            val start = clipToShapePerimeter(sourceRect, sourceType, dstCenter)
            val end = clipToShapePerimeter(targetRect, targetType, srcCenter)
            return listOf(start, end)
        }

        val manualPts = manualWaypointsOverride
            ?: com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec.decodeWaypoints(connector.styleEx)
        if (manualPts.isNotEmpty()) {
            val start = clipToShapePerimeter(sourceRect, sourceType, manualPts.first())
            val end = clipToShapePerimeter(targetRect, targetType, manualPts.last())
            return buildList(manualPts.size + 2) {
                add(start)
                addAll(manualPts)
                add(end)
            }
        }

        if (isSpecializationHierarchy && !parallelSpec.hasParallelSiblings) {
            // Supertype above triangle aligns cleanly vertically when horizontally overlapping
            if (sourceType == OBJ_CHEN_SPECIALIZATION) {
                val focal = specializationFocalPoint(sourceRect)
                val isSupertypeAbove = dstCenter.y <= sourceRect.top + 4f &&
                    sourceRect.center.x in (targetRect.left + 8f)..(targetRect.right - 8f)
                if (isSupertypeAbove) {
                    val x = sourceRect.center.x
                    return listOf(Offset(x, sourceRect.top), Offset(x, targetRect.bottom))
                }
                val start = clipSegmentToInvertedTriangleEdge(sourceRect, dstCenter)
                val end = clipToShapePerimeter(targetRect, targetType, focal)
                return listOf(start, end)
            } else if (targetType == OBJ_CHEN_SPECIALIZATION) {
                val focal = specializationFocalPoint(targetRect)
                val isSupertypeAbove = srcCenter.y <= targetRect.top + 4f &&
                    targetRect.center.x in (sourceRect.left + 8f)..(sourceRect.right - 8f)
                if (isSupertypeAbove) {
                    val x = targetRect.center.x
                    return listOf(Offset(x, sourceRect.bottom), Offset(x, targetRect.top))
                }
                val start = clipToShapePerimeter(sourceRect, sourceType, focal)
                val end = clipSegmentToInvertedTriangleEdge(targetRect, srcCenter)
                return listOf(start, end)
            }
        }

        // Parallel Chen links (e.g. recursive dual-role entity <-> relationship diamond)
        if (parallelSpec.hasParallelSiblings && connector.startObjectId != connector.endObjectId) {
            val (canonA, canonB) = if (connector.startObjectId <= connector.endObjectId) {
                srcCenter to dstCenter
            } else {
                dstCenter to srcCenter
            }
            val cdx = canonB.x - canonA.x
            val cdy = canonB.y - canonA.y
            val clen = max(1f, hypot(cdx, cdy))
            val nx = -cdy / clen
            val ny = cdx / clen
            val lateral = parallelSpec.canonicalLateralOffsetPx
            val mid = Offset(
                (srcCenter.x + dstCenter.x) * 0.5f + nx * lateral,
                (srcCenter.y + dstCenter.y) * 0.5f + ny * lateral,
            )
            val start = clipToShapePerimeter(sourceRect, sourceType, mid)
            val end = clipToShapePerimeter(targetRect, targetType, mid)
            return listOf(start, mid, end)
        }

        val dx = dstCenter.x - srcCenter.x
        val dy = dstCenter.y - srcCenter.y
        val nearlyAligned = abs(dy) <= 28f || abs(dx) <= 28f
        if (mode == ConnectorRoutingMode.Direct || nearlyAligned) {
            val start = clipToShapePerimeter(sourceRect, sourceType, dstCenter)
            val end = clipToShapePerimeter(targetRect, targetType, srcCenter)
            return listOf(start, end)
        }

        return if (abs(dx) >= abs(dy)) {
            val midX = (srcCenter.x + dstCenter.x) * 0.5f
            val p1 = Offset(midX, srcCenter.y)
            val p2 = Offset(midX, dstCenter.y)
            val start = clipToShapePerimeter(sourceRect, sourceType, p1)
            val end = clipToShapePerimeter(targetRect, targetType, p2)
            listOf(start, p1, p2, end)
        } else {
            val midY = (srcCenter.y + dstCenter.y) * 0.5f
            val p1 = Offset(srcCenter.x, midY)
            val p2 = Offset(dstCenter.x, midY)
            val start = clipToShapePerimeter(sourceRect, sourceType, p1)
            val end = clipToShapePerimeter(targetRect, targetType, p2)
            listOf(start, p1, p2, end)
        }
    }

    /**
     * Collects center points of subtype entities connected below a `ChenSpecialization` node.
     */
    fun collectConnectedSubtypeCenters(
        specializationId: Int,
        triangleRect: Rect,
        connectors: List<EaConnector>,
        rectByObjectId: Map<Int, Rect>,
        elementsById: Map<Int, EaElement>,
    ): List<Offset> {
        val centers = ArrayList<Offset>()
        for (conn in connectors) {
            val otherId = when {
                conn.startObjectId == specializationId -> conn.endObjectId
                conn.endObjectId == specializationId -> conn.startObjectId
                else -> continue
            }
            val otherType = elementsById[otherId]?.objectType
            if (otherType == OBJ_CHEN_ATTRIBUTE || otherType == "Note") continue
            val otherRect = rectByObjectId[otherId] ?: continue
            if (otherRect.center.y > triangleRect.center.y + 4f) {
                centers += otherRect.center
            }
        }
        return centers
    }

    /**
     * Chooses the next uncluttered radial antenna position around an Entity, Relationship diamond,
     * or Specialization triangle.
     */
    fun suggestNextAntennaCenter(
        parentRect: Rect,
        parentObjectType: String,
        existingPinCenters: List<Offset>,
    ): Offset {
        val cx = parentRect.center.x
        val cy = parentRect.center.y
        val halfW = parentRect.width * 0.5f
        val halfH = parentRect.height * 0.5f

        val candidateSlots = when (parentObjectType) {
            OBJ_CHEN_SPECIALIZATION -> listOf(
                Offset(parentRect.right + CHEN_SPEC_DISCRIM_OFFSET_X, parentRect.top + parentRect.height * 0.36f),
                Offset(parentRect.left - CHEN_SPEC_DISCRIM_OFFSET_X, parentRect.top + parentRect.height * 0.36f),
            )
            OBJ_CHEN_RELATIONSHIP -> listOf(
                Offset(cx, parentRect.bottom + 48f),
                Offset(cx - halfW - 32f, parentRect.bottom + 38f),
                Offset(cx + halfW + 32f, parentRect.bottom + 38f),
                Offset(cx - halfW - 36f, parentRect.top - 30f),
                Offset(cx + halfW + 36f, parentRect.top - 30f),
                Offset(cx, parentRect.top - 50f),
            )
            else -> listOf(
                Offset(cx - halfW - 20f, parentRect.top - 44f),
                Offset(cx, parentRect.top - 48f),
                Offset(cx + halfW + 24f, parentRect.top - 44f),
                Offset(cx - halfW - 30f, parentRect.bottom + 32f),
                Offset(cx - 10f, parentRect.bottom + 56f),
                Offset(cx + halfW + 28f, parentRect.bottom + 48f),
                Offset(parentRect.left - 52f, cy),
                Offset(parentRect.right + 52f, cy),
            )
        }

        for (slot in candidateSlots) {
            val occupied = existingPinCenters.any { hypot(it.x - slot.x, it.y - slot.y) < 38f }
            if (!occupied) return slot
        }

        val extraIdx = existingPinCenters.size
        val angleRad = (-PI * 0.75) + (extraIdx % 10) * (PI * 0.2)
        val ringDistX = halfW + 58f + (extraIdx / 10) * 34f
        val ringDistY = halfH + 52f + (extraIdx / 10) * 34f
        return Offset(
            x = cx + (cos(angleRad) * ringDistX).toFloat(),
            y = cy + (sin(angleRad) * ringDistY).toFloat(),
        )
    }

    /**
     * Finds `ChenAttribute` object IDs attached via `ChenAttrLink` to any parent in [parentObjectIds]
     * so dragging a Chen Entity, Relationship, or Specialization moves its antenna pins along seamlessly.
     */
    fun collectAttachedAttributeIds(
        parentObjectIds: Set<Int>,
        connectors: List<EaConnector>,
        elementsById: Map<Int, EaElement>,
    ): Set<Int> {
        if (parentObjectIds.isEmpty()) return emptySet()
        val validParents = parentObjectIds.filterTo(HashSet()) { id ->
            val t = elementsById[id]?.objectType
            t == OBJ_CHEN_ENTITY || t == OBJ_CHEN_RELATIONSHIP || t == OBJ_CHEN_SPECIALIZATION
        }
        if (validParents.isEmpty()) return emptySet()

        val attached = HashSet<Int>()
        for (conn in connectors) {
            val srcType = elementsById[conn.startObjectId]?.objectType
            val dstType = elementsById[conn.endObjectId]?.objectType
            if (conn.startObjectId in validParents && dstType == OBJ_CHEN_ATTRIBUTE) {
                attached += conn.endObjectId
            } else if (conn.endObjectId in validParents && srcType == OBJ_CHEN_ATTRIBUTE) {
                attached += conn.startObjectId
            }
        }
        return attached
    }

    /**
     * Computes diagram export bounds `(minX, minY, maxX, maxY)` including space for Chen attribute names
     * above circles, `N:M` cardinality badges above diamonds, and specialization discriminator antennas / arcs.
     */
    fun computeExpandedDiagramBounds(
        objects: List<EaDiagramObject>,
        elementsById: Map<Int, EaElement>,
    ): IntArray {
        if (objects.isEmpty()) return intArrayOf(0, 0, 800, 500)
        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxY = Int.MIN_VALUE
        for (obj in objects) {
            var l = min(obj.rectLeft, obj.rectRight)
            var t = min(obj.rectTop, obj.rectBottom)
            var r = max(obj.rectLeft, obj.rectRight)
            var b = max(obj.rectTop, obj.rectBottom)
            val el = elementsById[obj.objectId]
            when (el?.objectType) {
                OBJ_CHEN_ATTRIBUTE -> {
                    val estLabelHalfW = max(28, (el.name.length * 4.5f).roundToInt() + 10)
                    val cx = (l + r) / 2
                    l = min(l, cx - estLabelHalfW)
                    r = max(r, cx + estLabelHalfW)
                    t -= 24
                }
                OBJ_CHEN_RELATIONSHIP -> {
                    if (el.stereotype.isNotBlank() || el.multiplicity.isNotBlank()) {
                        t -= 24
                    }
                }
                OBJ_CHEN_SPECIALIZATION -> {
                    l -= 16
                    b += 18
                    if (el.name.isNotBlank()) {
                        val discrimHalfW = max(24, (el.name.length * 4.5f).roundToInt() + 10)
                        r += CHEN_SPEC_DISCRIM_OFFSET_X.roundToInt() + discrimHalfW
                        t -= 16
                    } else {
                        r += 16
                    }
                }
            }
            minX = min(minX, l)
            minY = min(minY, t)
            maxX = max(maxX, r)
            maxY = max(maxY, b)
        }
        return intArrayOf(minX, minY, maxX, maxY)
    }
}
