package com.example.komposearkiv.diagram.layout

import kotlin.math.max
import kotlin.math.min

data class LayoutRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

data class LayoutPoint(val x: Int, val y: Int)

data class LayoutObjectResult(
    val id: Long,
    val pos: LayoutPoint,
    val flag: Boolean,
    val rect: LayoutRect,
)

data class LayoutLinkResult(
    val id: Long,
    val waypoints: List<LayoutPoint>,
)

/**
 * Kotlin port of `CLayoutManager` decompiled from `EALayout151.dll` (`docs/12-decompiled-ealayout.md`).
 * Provides hierarchical layered layout + orthogonal link routing while preserving EA's lifecycle API.
 */
class CLayoutManager {
    private data class ObjectNode(
        val externalId: Long,
        val idx: Int,
        val flag: Boolean,
        val name: String,
        var rect: LayoutRect,
        val objectType: String = "Class",
    )

    private data class LinkNode(
        val externalId: Long,
        val srcIdx: Int,
        val dstIdx: Int,
        val label: String,
        val srcObjId: Long,
        val dstObjId: Long,
        var waypoints: List<LayoutPoint> = emptyList(),
    )

    private var initialized = false
    private var docWidth = 1200
    private var docHeight = 900
    private var layoutAll = true
    private var selectedOnly = false
    private var options = ""

    private val objects = mutableListOf<ObjectNode>()
    private val links = mutableListOf<LinkNode>()

    fun initialize() {
        objects.clear()
        links.clear()
        docWidth = 1200
        docHeight = 900
        layoutAll = true
        selectedOnly = false
        options = ""
        initialized = true
    }

    fun setDocumentSize(w: Int, h: Int) {
        if (!initialized) return
        docWidth = max(400, w)
        docHeight = max(300, h)
    }

    fun getDocSize(): LayoutPoint = LayoutPoint(docWidth, docHeight)

    fun setLayoutAll(flag: Boolean) {
        if (!initialized) return
        layoutAll = flag
    }

    fun setSelectedOnly(flag: Boolean) {
        if (!initialized) return
        selectedOnly = flag
    }

    fun setOptions(opts: String) {
        if (!initialized) return
        options = opts
    }

    fun addObject(
        id: Long,
        idx: Int,
        flag: Boolean,
        name: String,
        rect: LayoutRect,
        objectType: String = "Class",
    ) {
        if (!initialized) return
        objects += ObjectNode(
            externalId = id,
            idx = idx,
            flag = flag,
            name = name,
            rect = rect,
            objectType = objectType,
        )
    }

    fun addLink(
        id: Long,
        srcIdx: Int,
        dstIdx: Int,
        label: String,
        srcObj: Long,
        dstObj: Long,
    ) {
        if (!initialized) return
        links += LinkNode(
            externalId = id,
            srcIdx = srcIdx,
            dstIdx = dstIdx,
            label = label,
            srcObjId = srcObj,
            dstObjId = dstObj,
        )
    }

    fun getObjectCount(): Int = objects.size

    fun getLinkCount(): Int = links.size

    fun getObject(idx: Int): LayoutObjectResult? =
        objects.getOrNull(idx)?.let {
            LayoutObjectResult(
                id = it.externalId,
                pos = LayoutPoint(it.rect.left, it.rect.top),
                flag = it.flag,
                rect = it.rect,
            )
        }

    fun getLink(idx: Int): LayoutLinkResult? =
        links.getOrNull(idx)?.let {
            LayoutLinkResult(id = it.externalId, waypoints = it.waypoints)
        }

    /**
     * Executes hierarchical/orthogonal layout (`FUN_10002510` semantics from `docs/12-decompiled-ealayout.md`).
     */
    fun doLayout(algorithmName: String = "Hierarchical"): Boolean {
        if (!initialized || objects.isEmpty()) return false

        val participators = objects.filter { node ->
            val excluded = node.objectType.lowercase() in EXCLUDED_LAYOUT_TYPES
            !excluded && (!selectedOnly || node.flag)
        }
        if (participators.isEmpty()) return false

        // Compute original global bounding box so layout preserves anchor origin
        var origMinX = Int.MAX_VALUE
        var origMinY = Int.MAX_VALUE
        for (node in participators) {
            origMinX = min(origMinX, node.rect.left)
            origMinY = min(origMinY, node.rect.top)
        }
        val anchorX = if (origMinX == Int.MAX_VALUE) 60 else max(40, origMinX)
        val anchorY = if (origMinY == Int.MAX_VALUE) 60 else max(40, origMinY)

        val byId = participators.associateBy { it.externalId }
        val inDegree = mutableMapOf<Long, Int>().withDefault { 0 }
        val adj = mutableMapOf<Long, MutableList<Long>>()

        for (link in links) {
            if (link.srcObjId == link.dstObjId) continue
            if (link.srcObjId !in byId || link.dstObjId !in byId) continue
            adj.getOrPut(link.srcObjId) { mutableListOf() }.add(link.dstObjId)
            inDegree[link.dstObjId] = inDegree.getValue(link.dstObjId) + 1
        }

        // Layered topological assignment (Kahn + cycle breaker)
        val layerOf = mutableMapOf<Long, Int>()
        val queue = ArrayDeque<Long>()
        participators.forEach { node ->
            if (inDegree.getValue(node.externalId) == 0) {
                layerOf[node.externalId] = 0
                queue.addLast(node.externalId)
            }
        }
        if (queue.isEmpty()) {
            val first = participators.first().externalId
            layerOf[first] = 0
            queue.addLast(first)
        }

        val remainingIn = inDegree.toMutableMap()
        while (layerOf.size < participators.size) {
            if (queue.isEmpty()) {
                val nextUnassigned = participators.first { it.externalId !in layerOf }.externalId
                layerOf[nextUnassigned] = 0
                queue.addLast(nextUnassigned)
            }
            val current = queue.removeFirst()
            val curLayer = layerOf[current] ?: 0
            for (next in adj[current].orEmpty()) {
                val candidateLayer = curLayer + 1
                if ((layerOf[next] ?: -1) < candidateLayer) {
                    layerOf[next] = candidateLayer
                }
                val deg = (remainingIn[next] ?: 1) - 1
                remainingIn[next] = deg
                if (deg <= 0 && next !in queue) {
                    queue.addLast(next)
                }
            }
        }

        // Group nodes per layer and assign coordinates
        val layers = participators.groupBy { layerOf[it.externalId] ?: 0 }.toSortedMap()
        val horizontalGap = 72
        val verticalGap = 84
        val horizontal = algorithmName.equals("Tree", ignoreCase = true).not() &&
            options.contains("direction=LR", ignoreCase = true)

        var cursorPrimary = if (horizontal) anchorX else anchorY
        var maxExtentX = anchorX
        var maxExtentY = anchorY

        for ((_, layerNodes) in layers) {
            var cursorSecondary = if (horizontal) anchorY else anchorX
            var maxLayerThickness = 0

            for (node in layerNodes) {
                val w = max(80, node.rect.width)
                val h = max(50, node.rect.height)
                val newLeft = if (horizontal) cursorPrimary else cursorSecondary
                val newTop = if (horizontal) cursorSecondary else cursorPrimary
                node.rect = LayoutRect(
                    left = newLeft,
                    top = newTop,
                    right = newLeft + w,
                    bottom = newTop + h,
                )
                maxExtentX = max(maxExtentX, node.rect.right + 60)
                maxExtentY = max(maxExtentY, node.rect.bottom + 60)

                if (horizontal) {
                    cursorSecondary += h + verticalGap
                    maxLayerThickness = max(maxLayerThickness, w)
                } else {
                    cursorSecondary += w + horizontalGap
                    maxLayerThickness = max(maxLayerThickness, h)
                }
            }

            cursorPrimary += maxLayerThickness + if (horizontal) horizontalGap else verticalGap
        }

        setDocumentSize(max(docWidth, maxExtentX), max(docHeight, maxExtentY))

        // Route orthogonal waypoints for links
        val allById = objects.associateBy { it.externalId }
        for (link in links) {
            val src = allById[link.srcObjId]
            val dst = allById[link.dstObjId]
            if (src == null || dst == null) continue
            val srcCx = (src.rect.left + src.rect.right) / 2
            val srcCy = (src.rect.top + src.rect.bottom) / 2
            val dstCx = (dst.rect.left + dst.rect.right) / 2
            val dstCy = (dst.rect.top + dst.rect.bottom) / 2
            val midY = (srcCy + dstCy) / 2
            link.waypoints = listOf(
                LayoutPoint(srcCx, srcCy),
                LayoutPoint(srcCx, midY),
                LayoutPoint(dstCx, midY),
                LayoutPoint(dstCx, dstCy),
            )
        }

        return true
    }

    companion object {
        // Matches local_e4 exclusion list documented in `docs/12-decompiled-ealayout.md`
        private val EXCLUDED_LAYOUT_TYPES = setOf(
            "activityparameter",
            "providedinterface",
            "requiredinterface",
            "actionpin",
            "objectnode",
            "port",
            "part",
            "text",
            "boundary",
            "sequence",
            "entrypoint",
            "exitpoint",
            "expansionnode",
            "parameter",
            "chenattribute",
        )
    }
}
