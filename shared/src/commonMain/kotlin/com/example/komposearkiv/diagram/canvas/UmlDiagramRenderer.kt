package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Simple bounded LRU-style cache for [TextMeasurer] results to avoid per-frame text layout allocations.
 */
class TextMeasureCache(private val maxEntries: Int = 512) {
    private data class Key(
        val text: String,
        val maxWidth: Int,
        val fontSizeSp: Float,
        val bold: Boolean,
        val italic: Boolean,
    )

    private val cache = LinkedHashMap<Key, TextLayoutResult>(64, 0.75f, true)

    fun measure(
        measurer: TextMeasurer,
        text: String,
        style: TextStyle,
        maxWidthPx: Int,
    ): TextLayoutResult {
        val clampedWidth = max(16, maxWidthPx)
        val key = Key(
            text = text,
            maxWidth = clampedWidth,
            fontSizeSp = style.fontSize.value,
            bold = (style.fontWeight?.weight ?: 400) >= 600,
            italic = style.fontStyle == FontStyle.Italic,
        )
        cache[key]?.let { return it }

        val measured = measurer.measure(
            text = text,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = clampedWidth),
        )
        if (cache.size >= maxEntries) {
            val oldest = cache.keys.firstOrNull()
            if (oldest != null) cache.remove(oldest)
        }
        cache[key] = measured
        return measured
    }
}

data class DiagramRenderSnapshot(
    val diagramObjects: List<EaDiagramObject>,
    val elementsById: Map<Int, EaElement>,
    val attributesByObjectId: Map<Int, List<EaAttribute>>,
    val operationsByObjectId: Map<Int, List<EaOperation>>,
    val connectors: List<EaConnector>,
)

object UmlDiagramRenderer {
    private val titleStyle = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = ArkivColors.TextPrimary,
    )
    private val stereotypeStyle = TextStyle(
        fontSize = 10.5.sp,
        fontStyle = FontStyle.Italic,
        color = ArkivColors.TextMuted,
    )
    private val memberStyle = TextStyle(
        fontSize = 11.sp,
        color = ArkivColors.TextSecondary,
    )
    private val labelStyle = TextStyle(
        fontSize = 10.5.sp,
        color = ArkivColors.TextMuted,
    )

    private val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)

    fun drawGrid(drawScope: DrawScope, viewport: ViewportState) = with(drawScope) {
        val visible = viewport.visibleWorldRect(size.width, size.height)
        val step = if (viewport.zoom < 0.45f) 100f else 25f
        val startX = floor(visible.left / step) * step
        val endX = ceil(visible.right / step) * step
        val startY = floor(visible.top / step) * step
        val endY = ceil(visible.bottom / step) * step

        val minorColor = Color(0xFFEAEFF6)
        val majorColor = Color(0xFFD9E1EC)

        withTransform({
            translate(viewport.panX, viewport.panY)
            scale(viewport.zoom, viewport.zoom, Offset.Zero)
        }) {
            var x = startX
            while (x <= endX) {
                val isMajor = ((x / step).toInt() % 4) == 0
                drawLine(
                    color = if (isMajor) majorColor else minorColor,
                    start = Offset(x, visible.top),
                    end = Offset(x, visible.bottom),
                    strokeWidth = (if (isMajor) 1.1f else 0.7f) / viewport.zoom,
                )
                x += step
            }
            var y = startY
            while (y <= endY) {
                val isMajor = ((y / step).toInt() % 4) == 0
                drawLine(
                    color = if (isMajor) majorColor else minorColor,
                    start = Offset(visible.left, y),
                    end = Offset(visible.right, y),
                    strokeWidth = (if (isMajor) 1.1f else 0.7f) / viewport.zoom,
                )
                y += step
            }
        }
    }

    /**
     * Renders visible diagram objects and connectors in world space (mirrors `RenderDiagram` in `docs/10-pseudocode.md`).
     */
    fun renderDiagram(
        drawScope: DrawScope,
        snapshot: DiagramRenderSnapshot,
        visibleObjects: List<EaDiagramObject>,
        viewport: ViewportState,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        selectedObjectIds: Set<Int> = emptySet(),
        selectedConnectorId: Int? = null,
        dragDeltaWorld: Offset = Offset.Zero,
        resizingObjectId: Int? = null,
        activeResizeHandle: ResizeHandle? = null,
        resizeDeltaWorld: Offset = Offset.Zero,
        routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
        pendingConnectionStart: Offset? = null,
        pendingConnectionEnd: Offset? = null,
    ) = with(drawScope) {
        val effectiveRectByObjectId = HashMap<Int, Rect>(snapshot.diagramObjects.size)
        for (obj in snapshot.diagramObjects) {
            val base = obj.toRect()
            effectiveRectByObjectId[obj.objectId] = when {
                obj.objectId == resizingObjectId && activeResizeHandle != null ->
                    applyResizeDelta(base, activeResizeHandle, resizeDeltaWorld)
                obj.objectId in selectedObjectIds ->
                    base.translate(dragDeltaWorld)
                else -> base
            }
        }

        withTransform({
            translate(viewport.panX, viewport.panY)
            scale(viewport.zoom, viewport.zoom, Offset.Zero)
        }) {
            // 1. Draw nodes sorted by z-order (sequence)
            val showQuicklink = selectedObjectIds.size == 1 && resizingObjectId == null
            for (placement in visibleObjects) {
                val element = snapshot.elementsById[placement.objectId] ?: continue
                val rect = effectiveRectByObjectId[placement.objectId] ?: placement.toRect()
                val attrs = snapshot.attributesByObjectId[placement.objectId].orEmpty()
                val ops = snapshot.operationsByObjectId[placement.objectId].orEmpty()
                val isSelected = placement.objectId in selectedObjectIds

                drawUmlNode(
                    element = element,
                    rect = rect,
                    attributes = attrs,
                    operations = ops,
                    isSelected = isSelected,
                    showQuicklinkHandle = isSelected && showQuicklink,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                )
            }

            // 2. Draw connectors
            for (connector in snapshot.connectors) {
                val srcRect = effectiveRectByObjectId[connector.startObjectId] ?: continue
                val dstRect = effectiveRectByObjectId[connector.endObjectId] ?: continue
                drawUmlConnector(
                    connector = connector,
                    sourceRect = srcRect,
                    targetRect = dstRect,
                    isSelected = connector.connectorId == selectedConnectorId,
                    routingMode = routingMode,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                )
            }

            // 3. Draw rubber-band connector preview while creating a link
            if (pendingConnectionStart != null && pendingConnectionEnd != null) {
                drawLine(
                    color = ArkivColors.AccentBlue,
                    start = pendingConnectionStart,
                    end = pendingConnectionEnd,
                    strokeWidth = 1.8f,
                    pathEffect = dashedEffect,
                )
            }
        }
    }

    private fun DrawScope.drawUmlNode(
        element: EaElement,
        rect: Rect,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
        isSelected: Boolean,
        showQuicklinkHandle: Boolean,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val fill = when (element.objectType) {
            "Note", "Comment" -> Color(0xFFFFF9DB)
            "Package", "Boundary" -> Color(0xFFF6F9FE)
            "State" -> Color(0xFFF3F8FF)
            else -> Color(0xFFFFFFFF)
        }
        val strokeColor = if (isSelected) ArkivColors.AccentBlue else Color(0xFF4B6280)
        val strokeWidth = if (isSelected) 2.2f else 1.3f

        when (element.objectType) {
            "Actor" -> drawActorShape(rect, element.name, strokeColor, strokeWidth, textMeasurer, textCache)
            "UseCase" -> drawUseCaseShape(rect, element, fill, strokeColor, strokeWidth, textMeasurer, textCache)
            "Note", "Comment" -> drawNoteShape(rect, element, fill, strokeColor, strokeWidth, textMeasurer, textCache)
            "Component" -> drawComponentShape(rect, element, fill, strokeColor, strokeWidth, textMeasurer, textCache)
            "Node", "Device" -> drawDeploymentNodeShape(rect, element, fill, strokeColor, strokeWidth, textMeasurer, textCache)
            "Package" -> drawPackageShape(rect, element, fill, strokeColor, strokeWidth, textMeasurer, textCache)
            "Decision" -> drawDiamondShape(rect, fill, strokeColor, strokeWidth)
            "StateNode" -> drawStatePseudoNode(rect, strokeColor)
            "State", "Action", "Activity" -> drawRoundedStateShape(rect, element, fill, strokeColor, strokeWidth, textMeasurer, textCache)
            else -> drawClassBoxShape(rect, element, attributes, operations, fill, strokeColor, strokeWidth, textMeasurer, textCache)
        }

        if (isSelected) {
            drawSelectionHandles(rect)
        }
        if (showQuicklinkHandle) {
            drawQuicklinkHandle(rect)
        }
    }

    private fun DrawScope.drawClassBoxShape(
        rect: Rect,
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRoundRect(
            color = Color(0x14000000),
            topLeft = Offset(rect.left + 2f, rect.top + 3f),
            size = rect.size,
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = fill,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = strokeWidth),
        )

        val maxW = (rect.width - 16f).toInt().coerceAtLeast(24)
        var y = rect.top + 8f

        val stereo = element.stereotype.ifBlank {
            if (element.objectType == "Interface") "interface" else ""
        }
        if (stereo.isNotBlank()) {
            val stereoLayout = textCache.measure(textMeasurer, "<<$stereo>>", stereotypeStyle, maxW)
            drawText(
                textLayoutResult = stereoLayout,
                topLeft = Offset(rect.left + (rect.width - stereoLayout.size.width) * 0.5f, y),
            )
            y += stereoLayout.size.height + 2f
        }

        val nameStyle = if (element.isAbstract) titleStyle.copy(fontStyle = FontStyle.Italic) else titleStyle
        val titleLayout = textCache.measure(textMeasurer, element.name, nameStyle, maxW)
        drawText(
            textLayoutResult = titleLayout,
            topLeft = Offset(rect.left + (rect.width - titleLayout.size.width) * 0.5f, y),
        )
        y += titleLayout.size.height + 8f

        // Header divider
        if (y < rect.bottom - 8f) {
            drawLine(Color(0xFFD5DCE6), Offset(rect.left, y), Offset(rect.right, y), strokeWidth = 1f)
            y += 5f
        }

        // Attributes compartment
        for (attr in attributes) {
            if (y + 15f > rect.bottom) break
            val vis = visibilitySymbol(attr.scope)
            val attrLayout = textCache.measure(textMeasurer, "$vis ${attr.name}: ${attr.type}", memberStyle, maxW)
            drawText(attrLayout, topLeft = Offset(rect.left + 8f, y))
            y += attrLayout.size.height + 3f
        }

        // Operations divider + compartment
        if (operations.isNotEmpty() && y + 18f < rect.bottom) {
            y += 2f
            drawLine(Color(0xFFD5DCE6), Offset(rect.left, y), Offset(rect.right, y), strokeWidth = 1f)
            y += 5f
            for (op in operations) {
                if (y + 15f > rect.bottom) break
                val vis = visibilitySymbol(op.scope)
                val paramStr = op.params.joinToString(", ") { "${it.name}: ${it.type}" }
                val opLayout = textCache.measure(textMeasurer, "$vis ${op.name}($paramStr): ${op.returnType}", memberStyle, maxW)
                drawText(opLayout, topLeft = Offset(rect.left + 8f, y))
                y += opLayout.size.height + 3f
            }
        }
    }

    private fun DrawScope.drawActorShape(
        rect: Rect,
        name: String,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val cx = rect.center.x
        val headRadius = min(rect.width, rect.height) * 0.14f
        val headCenterY = rect.top + headRadius + 6f
        drawCircle(Color.White, radius = headRadius, center = Offset(cx, headCenterY))
        drawCircle(strokeColor, radius = headRadius, center = Offset(cx, headCenterY), style = Stroke(strokeWidth))

        val bodyTop = headCenterY + headRadius
        val bodyBottom = rect.bottom - 34f
        val armY = bodyTop + (bodyBottom - bodyTop) * 0.28f
        val armSpan = min(rect.width * 0.34f, 24f)
        val legSpan = min(rect.width * 0.28f, 20f)

        drawLine(strokeColor, Offset(cx, bodyTop), Offset(cx, bodyBottom), strokeWidth)
        drawLine(strokeColor, Offset(cx - armSpan, armY), Offset(cx + armSpan, armY), strokeWidth)
        drawLine(strokeColor, Offset(cx, bodyBottom), Offset(cx - legSpan, rect.bottom - 20f), strokeWidth)
        drawLine(strokeColor, Offset(cx, bodyBottom), Offset(cx + legSpan, rect.bottom - 20f), strokeWidth)

        val labelLayout = textCache.measure(textMeasurer, name, titleStyle, rect.width.toInt().coerceAtLeast(40))
        drawText(
            labelLayout,
            topLeft = Offset(cx - labelLayout.size.width * 0.5f, rect.bottom - labelLayout.size.height),
        )
    }

    private fun DrawScope.drawUseCaseShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawOval(fill, topLeft = rect.topLeft, size = rect.size)
        drawOval(strokeColor, topLeft = rect.topLeft, size = rect.size, style = Stroke(strokeWidth))
        val layout = textCache.measure(textMeasurer, element.name, titleStyle, (rect.width - 24f).toInt().coerceAtLeast(24))
        drawText(
            layout,
            topLeft = Offset(rect.center.x - layout.size.width * 0.5f, rect.center.y - layout.size.height * 0.5f),
        )
    }

    private fun DrawScope.drawNoteShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val fold = 14f
        val notePath = Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(rect.right - fold, rect.top)
            lineTo(rect.right, rect.top + fold)
            lineTo(rect.right, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
        drawPath(notePath, color = fill)
        drawPath(notePath, color = strokeColor, style = Stroke(strokeWidth))
        drawLine(strokeColor, Offset(rect.right - fold, rect.top), Offset(rect.right - fold, rect.top + fold), 1f)
        drawLine(strokeColor, Offset(rect.right - fold, rect.top + fold), Offset(rect.right, rect.top + fold), 1f)

        val text = element.note.ifBlank { element.name }
        val layout = textCache.measure(textMeasurer, text, memberStyle, (rect.width - 18f).toInt().coerceAtLeast(24))
        drawText(layout, topLeft = Offset(rect.left + 8f, rect.top + 10f))
    }

    private fun DrawScope.drawComponentShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRect(fill, topLeft = rect.topLeft, size = rect.size)
        drawRect(strokeColor, topLeft = rect.topLeft, size = rect.size, style = Stroke(strokeWidth))
        // Component badge top-right
        val badgeW = 16f
        val badgeH = 20f
        val bx = rect.right - badgeW - 8f
        val by = rect.top + 8f
        drawRect(fill, Offset(bx, by), Size(badgeW, badgeH))
        drawRect(strokeColor, Offset(bx, by), Size(badgeW, badgeH), style = Stroke(1f))
        drawRect(fill, Offset(bx - 5f, by + 3f), Size(9f, 5f))
        drawRect(strokeColor, Offset(bx - 5f, by + 3f), Size(9f, 5f), style = Stroke(1f))
        drawRect(fill, Offset(bx - 5f, by + 12f), Size(9f, 5f))
        drawRect(strokeColor, Offset(bx - 5f, by + 12f), Size(9f, 5f), style = Stroke(1f))

        val layout = textCache.measure(textMeasurer, element.name, titleStyle, (rect.width - 36f).toInt().coerceAtLeast(24))
        drawText(layout, topLeft = Offset(rect.left + 12f, rect.center.y - layout.size.height * 0.5f))
    }

    private fun DrawScope.drawDeploymentNodeShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val depth = 10f
        val front = Rect(rect.left, rect.top + depth, rect.right - depth, rect.bottom)
        val topFace = Path().apply {
            moveTo(front.left, front.top)
            lineTo(front.left + depth, rect.top)
            lineTo(rect.right, rect.top)
            lineTo(front.right, front.top)
            close()
        }
        val rightFace = Path().apply {
            moveTo(front.right, front.top)
            lineTo(rect.right, rect.top)
            lineTo(rect.right, rect.bottom - depth)
            lineTo(front.right, front.bottom)
            close()
        }
        drawPath(topFace, color = Color(0xFFEFF4FB))
        drawPath(topFace, color = strokeColor, style = Stroke(strokeWidth))
        drawPath(rightFace, color = Color(0xFFE3EAF5))
        drawPath(rightFace, color = strokeColor, style = Stroke(strokeWidth))
        drawRect(fill, topLeft = front.topLeft, size = front.size)
        drawRect(strokeColor, topLeft = front.topLeft, size = front.size, style = Stroke(strokeWidth))

        val layout = textCache.measure(textMeasurer, element.name, titleStyle, (front.width - 16f).toInt().coerceAtLeast(24))
        drawText(layout, topLeft = Offset(front.left + 10f, front.top + 10f))
    }

    private fun DrawScope.drawPackageShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val tabH = 20f
        val tabW = min(rect.width * 0.48f, 96f)
        drawRect(fill, Offset(rect.left, rect.top), Size(tabW, tabH))
        drawRect(strokeColor, Offset(rect.left, rect.top), Size(tabW, tabH), style = Stroke(strokeWidth))
        drawRect(fill, Offset(rect.left, rect.top + tabH), Size(rect.width, rect.height - tabH))
        drawRect(strokeColor, Offset(rect.left, rect.top + tabH), Size(rect.width, rect.height - tabH), style = Stroke(strokeWidth))

        val layout = textCache.measure(textMeasurer, element.name, titleStyle, (rect.width - 16f).toInt().coerceAtLeast(24))
        drawText(layout, topLeft = Offset(rect.left + 10f, rect.top + tabH + 8f))
    }

    private fun DrawScope.drawRoundedStateShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRoundRect(fill, rect.topLeft, rect.size, CornerRadius(14f, 14f))
        drawRoundRect(strokeColor, rect.topLeft, rect.size, CornerRadius(14f, 14f), style = Stroke(strokeWidth))
        val layout = textCache.measure(textMeasurer, element.name, titleStyle, (rect.width - 18f).toInt().coerceAtLeast(24))
        drawText(
            layout,
            topLeft = Offset(rect.center.x - layout.size.width * 0.5f, rect.center.y - layout.size.height * 0.5f),
        )
    }

    private fun DrawScope.drawDiamondShape(
        rect: Rect,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
    ) {
        val p = Path().apply {
            moveTo(rect.center.x, rect.top)
            lineTo(rect.right, rect.center.y)
            lineTo(rect.center.x, rect.bottom)
            lineTo(rect.left, rect.center.y)
            close()
        }
        drawPath(p, fill)
        drawPath(p, strokeColor, style = Stroke(strokeWidth))
    }

    private fun DrawScope.drawStatePseudoNode(rect: Rect, strokeColor: Color) {
        val r = min(rect.width, rect.height) * 0.36f
        drawCircle(strokeColor, radius = r, center = rect.center)
    }

    private fun DrawScope.drawSelectionHandles(rect: Rect) {
        val handleSize = 7f
        val half = handleSize * 0.5f
        val points = listOf(
            Offset(rect.left, rect.top),
            Offset(rect.right, rect.top),
            Offset(rect.left, rect.bottom),
            Offset(rect.right, rect.bottom),
        )
        for (pt in points) {
            drawRect(
                color = Color.White,
                topLeft = Offset(pt.x - half, pt.y - half),
                size = Size(handleSize, handleSize),
            )
            drawRect(
                color = ArkivColors.AccentBlue,
                topLeft = Offset(pt.x - half, pt.y - half),
                size = Size(handleSize, handleSize),
                style = Stroke(1.5f),
            )
        }
    }

    private fun DrawScope.drawQuicklinkHandle(rect: Rect) {
        val c = quicklinkHandleCenter(rect)
        drawCircle(color = ArkivColors.AccentBlue, radius = 9.5f, center = c)
        drawCircle(color = Color.White, radius = 9.5f, center = c, style = Stroke(1.2f))
        // White diagonal arrow inside badge
        drawLine(Color.White, Offset(c.x - 3.5f, c.y + 3.5f), Offset(c.x + 3.5f, c.y - 3.5f), strokeWidth = 1.6f)
        drawLine(Color.White, Offset(c.x + 3.5f, c.y - 3.5f), Offset(c.x - 1f, c.y - 3.5f), strokeWidth = 1.6f)
        drawLine(Color.White, Offset(c.x + 3.5f, c.y - 3.5f), Offset(c.x + 3.5f, c.y + 1f), strokeWidth = 1.6f)
    }

    private fun DrawScope.drawUmlConnector(
        connector: EaConnector,
        sourceRect: Rect,
        targetRect: Rect,
        isSelected: Boolean,
        routingMode: ConnectorRoutingMode,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val pts = ConnectorRouter.computeWaypoints(sourceRect, targetRect, routingMode)
        if (pts.size < 2) return

        val color = if (isSelected) ArkivColors.AccentBlue else Color(0xFF475569)
        val width = if (isSelected) 2.2f else 1.5f
        val isDashed = connector.connectorType in setOf("Dependency", "Realisation", "NoteLink", "Deployment", "Abstraction")
        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                lineTo(pts[i].x, pts[i].y)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = width,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = if (isDashed) dashedEffect else null,
            ),
        )

        // Draw head at target
        val tip = pts.last()
        val prev = pts[pts.size - 2]
        val angle = atan2(tip.y - prev.y, tip.x - prev.x)
        when (connector.connectorType) {
            "Generalization", "Realisation" -> drawTriangleHead(tip, angle, color, filled = false)
            "Aggregation" -> drawDiamondHead(pts.first(), atan2(pts[1].y - pts.first().y, pts[1].x - pts.first().x), color, filled = false)
            "Association" -> if (connector.destIsNavigable) drawOpenArrowHead(tip, angle, color)
            "NoteLink" -> Unit
            else -> drawOpenArrowHead(tip, angle, color)
        }

        // Draw connector label or stereotype
        val caption = connector.name.ifBlank {
            if (connector.stereotype.isNotBlank()) "<<${connector.stereotype}>>" else ""
        }
        if (caption.isNotBlank()) {
            val midIdx = pts.size / 2
            val midPt = Offset((pts[midIdx - 1].x + pts[midIdx].x) * 0.5f, (pts[midIdx - 1].y + pts[midIdx].y) * 0.5f)
            val layout = textCache.measure(textMeasurer, caption, labelStyle, 140)
            drawRoundRect(
                color = Color(0xF0FFFFFF),
                topLeft = Offset(midPt.x - layout.size.width * 0.5f - 4f, midPt.y - layout.size.height - 4f),
                size = Size(layout.size.width + 8f, layout.size.height + 4f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawText(
                layout,
                topLeft = Offset(midPt.x - layout.size.width * 0.5f, midPt.y - layout.size.height - 2f),
            )
        }
    }

    private fun DrawScope.drawOpenArrowHead(tip: Offset, angle: Float, color: Color) {
        val len = 11f
        val spread = 0.45f
        val p1 = Offset(tip.x - len * cos(angle - spread), tip.y - len * sin(angle - spread))
        val p2 = Offset(tip.x - len * cos(angle + spread), tip.y - len * sin(angle + spread))
        drawLine(color, tip, p1, strokeWidth = 1.6f)
        drawLine(color, tip, p2, strokeWidth = 1.6f)
    }

    private fun DrawScope.drawTriangleHead(tip: Offset, angle: Float, color: Color, filled: Boolean) {
        val len = 13f
        val spread = 0.45f
        val p1 = Offset(tip.x - len * cos(angle - spread), tip.y - len * sin(angle - spread))
        val p2 = Offset(tip.x - len * cos(angle + spread), tip.y - len * sin(angle + spread))
        val tri = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            close()
        }
        drawPath(tri, color = if (filled) color else Color.White)
        drawPath(tri, color = color, style = Stroke(1.5f))
    }

    private fun DrawScope.drawDiamondHead(tip: Offset, angle: Float, color: Color, filled: Boolean) {
        val len = 9f
        val spread = 0.45f
        val p1 = Offset(tip.x + len * cos(angle - spread), tip.y + len * sin(angle - spread))
        val p2 = Offset(tip.x + len * 1.8f * cos(angle), tip.y + len * 1.8f * sin(angle))
        val p3 = Offset(tip.x + len * cos(angle + spread), tip.y + len * sin(angle + spread))
        val diamond = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
            close()
        }
        drawPath(diamond, color = if (filled) color else Color.White)
        drawPath(diamond, color = color, style = Stroke(1.5f))
    }

    private fun visibilitySymbol(scope: String): String = when (scope.lowercase()) {
        "private" -> "-"
        "protected" -> "#"
        "package" -> "~"
        else -> "+"
    }
}

fun applyResizeDelta(
    base: Rect,
    handle: ResizeHandle,
    delta: Offset,
    minWidth: Float = 80f,
    minHeight: Float = 50f,
): Rect {
    var l = base.left
    var t = base.top
    var r = base.right
    var b = base.bottom
    when (handle) {
        ResizeHandle.TopLeft -> {
            l = min(r - minWidth, l + delta.x)
            t = min(b - minHeight, t + delta.y)
        }
        ResizeHandle.TopRight -> {
            r = max(l + minWidth, r + delta.x)
            t = min(b - minHeight, t + delta.y)
        }
        ResizeHandle.BottomLeft -> {
            l = min(r - minWidth, l + delta.x)
            b = max(t + minHeight, b + delta.y)
        }
        ResizeHandle.BottomRight -> {
            r = max(l + minWidth, r + delta.x)
            b = max(t + minHeight, b + delta.y)
        }
    }
    return Rect(l, t, r, b)
}
