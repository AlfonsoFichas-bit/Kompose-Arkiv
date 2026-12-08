package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * World-space alignment guide segment rendered on the canvas while dragging elements.
 */
data class AlignmentGuideLine(
    val startWorld: Offset,
    val endWorld: Offset,
    val isCenterAxis: Boolean,
)

data class SmartSnapResult(
    val snappedDeltaWorld: Offset,
    val guides: List<AlignmentGuideLine>,
)

/**
 * Computes dynamic magnetic alignment snap deltas and visual guide lines (Left / CenterX / Right
 * and Top / CenterY / Bottom) against sibling diagram elements during interactive drag gestures.
 */
object SmartAlignmentGuides {
    const val DEFAULT_THRESHOLD_SCREEN_PX = 7.0f
    private const val GUIDE_EXTEND_WORLD_PX = 18f

    fun computeSnap(
        draggingObjects: List<EaDiagramObject>,
        allObjects: List<EaDiagramObject>,
        elementsById: Map<Int, EaElement>,
        rawDeltaWorld: Offset,
        thresholdWorld: Float = DEFAULT_THRESHOLD_SCREEN_PX,
    ): SmartSnapResult {
        if (draggingObjects.isEmpty() || (rawDeltaWorld.x == 0f && rawDeltaWorld.y == 0f)) {
            return SmartSnapResult(rawDeltaWorld, emptyList())
        }

        val draggingIds = draggingObjects.mapTo(HashSet()) { it.objectId }

        // Anchor snapping on primary shapes rather than orbiting Chen antenna pins when dragging an entity + antennas
        val primaryMoved = draggingObjects.filter { obj ->
            elementsById[obj.objectId]?.objectType != ChenErGeometry.OBJ_CHEN_ATTRIBUTE
        }.ifEmpty { draggingObjects }

        val baseMovingRect = unionRect(primaryMoved)
        val rawMovedRect = baseMovingRect.translate(rawDeltaWorld)

        val candidates = allObjects.filter { obj ->
            obj.objectId !in draggingIds &&
                elementsById[obj.objectId]?.objectType != ChenErGeometry.OBJ_CHEN_ATTRIBUTE
        }
        if (candidates.isEmpty()) {
            return SmartSnapResult(rawDeltaWorld, emptyList())
        }

        val movingXs = floatArrayOf(rawMovedRect.left, rawMovedRect.center.x, rawMovedRect.right)
        val movingYs = floatArrayOf(rawMovedRect.top, rawMovedRect.center.y, rawMovedRect.bottom)

        var bestDx = 0f
        var bestAbsDx = thresholdWorld + 0.001f
        var matchedTargetX: Float? = null
        var matchedXIsCenter = false
        var matchedXRefRect: Rect? = null

        var bestDy = 0f
        var bestAbsDy = thresholdWorld + 0.001f
        var matchedTargetY: Float? = null
        var matchedYIsCenter = false
        var matchedYRefRect: Rect? = null

        for (refObj in candidates) {
            val refRect = refObj.toRect()
            val refXs = floatArrayOf(refRect.left, refRect.center.x, refRect.right)
            val refYs = floatArrayOf(refRect.top, refRect.center.y, refRect.bottom)

            for (mi in movingXs.indices) {
                for (ri in refXs.indices) {
                    val diff = refXs[ri] - movingXs[mi]
                    val ad = abs(diff)
                    if (ad <= thresholdWorld && ad < bestAbsDx) {
                        bestAbsDx = ad
                        bestDx = diff
                        matchedTargetX = refXs[ri]
                        matchedXIsCenter = (mi == 1 && ri == 1)
                        matchedXRefRect = refRect
                    }
                }
            }

            for (mi in movingYs.indices) {
                for (ri in refYs.indices) {
                    val diff = refYs[ri] - movingYs[mi]
                    val ad = abs(diff)
                    if (ad <= thresholdWorld && ad < bestAbsDy) {
                        bestAbsDy = ad
                        bestDy = diff
                        matchedTargetY = refYs[ri]
                        matchedYIsCenter = (mi == 1 && ri == 1)
                        matchedYRefRect = refRect
                    }
                }
            }
        }

        val finalDelta = Offset(
            x = rawDeltaWorld.x + (if (matchedTargetX != null) bestDx else 0f),
            y = rawDeltaWorld.y + (if (matchedTargetY != null) bestDy else 0f),
        )
        val snappedRect = baseMovingRect.translate(finalDelta)
        val guides = ArrayList<AlignmentGuideLine>(2)

        val targetX = matchedTargetX
        val xRef = matchedXRefRect
        if (targetX != null && xRef != null) {
            val minY = min(snappedRect.top, xRef.top) - GUIDE_EXTEND_WORLD_PX
            val maxY = max(snappedRect.bottom, xRef.bottom) + GUIDE_EXTEND_WORLD_PX
            guides += AlignmentGuideLine(
                startWorld = Offset(targetX, minY),
                endWorld = Offset(targetX, maxY),
                isCenterAxis = matchedXIsCenter,
            )
        }

        val targetY = matchedTargetY
        val yRef = matchedYRefRect
        if (targetY != null && yRef != null) {
            val minX = min(snappedRect.left, yRef.left) - GUIDE_EXTEND_WORLD_PX
            val maxX = max(snappedRect.right, yRef.right) + GUIDE_EXTEND_WORLD_PX
            guides += AlignmentGuideLine(
                startWorld = Offset(minX, targetY),
                endWorld = Offset(maxX, targetY),
                isCenterAxis = matchedYIsCenter,
            )
        }

        return SmartSnapResult(
            snappedDeltaWorld = finalDelta,
            guides = guides,
        )
    }

    private fun unionRect(objects: List<EaDiagramObject>): Rect {
        var minL = Float.MAX_VALUE
        var minT = Float.MAX_VALUE
        var maxR = -Float.MAX_VALUE
        var maxB = -Float.MAX_VALUE
        for (obj in objects) {
            val r = obj.toRect()
            minL = min(minL, r.left)
            minT = min(minT, r.top)
            maxR = max(maxR, r.right)
            maxB = max(maxB, r.bottom)
        }
        return Rect(minL, minT, maxR, maxB)
    }
}
