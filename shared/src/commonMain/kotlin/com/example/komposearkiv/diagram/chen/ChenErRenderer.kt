package com.example.komposearkiv.diagram.chen

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.TextMeasureCache
import com.example.komposearkiv.diagram.theme.DiagramThemePalette
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Native Compose Canvas renderer for Conceptual Chen ER diagrams:
 * - `ChenEntity`: Clean rectangular entity box (supports weak entity double border).
 * - `ChenRelationship`: Diamond with centered verb and `N:M` / `1:N` ratio badge on top.
 * - `ChenAttribute`: Refined antenna dot (`●` filled when PK/FK, `○` hollow when common attribute) + label.
 * - `ChenSpecialization`: Inverted triangle (`▽`) with curved exclusivity arc (`⌣`) across subtype branches
 *   and horizontal discriminator attribute antenna (`──○ Tipo`).
 * - `ChenLink`, `ChenAttrLink`, `ChenSpecLink`: Exact perimeter-clipped connectors with optional user-editable role labels.
 */
object ChenErRenderer {
    val DefaultInkNavy = DiagramVisualTheme.DEFAULT.palette.borderStroke
    val DefaultAttributeHollowFill = DiagramVisualTheme.DEFAULT.palette.chenAttributeHollowFill

    private val entityTitleStyle = TextStyle(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
    )

    private val relationshipVerbStyle = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
    )

    private val ratioBadgeStyle = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
    )

    private val attributeNameStyle = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
    )

    private val roleLabelStyle = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
    )

    private val participationStyle = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Normal,
    )

    fun DrawScope.drawChenEntity(
        rect: Rect,
        element: EaElement,
        isSelected: Boolean,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val fill = palette.resolveNodeFill(ChenErGeometry.OBJ_CHEN_ENTITY, element.backcolor)
        val baseBorder = palette.resolveBorderColor(element.bordercolor)
        val textColor = palette.resolveTextColor(element.fontcolor)
        val strokeColor = if (isSelected) ArkivColors.AccentBlue else baseBorder
        val baseWidth = element.borderWidth.coerceIn(1, 5).toFloat()
        val strokeWidth = if (isSelected) max(2.2f, baseWidth + 0.6f) else max(1.45f, baseWidth * 1.25f)

        drawRect(
            color = Color(0x100F172A),
            topLeft = Offset(rect.left + 2f, rect.top + 2f),
            size = rect.size,
        )
        drawRect(color = fill, topLeft = rect.topLeft, size = rect.size)
        drawRect(
            color = strokeColor,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = strokeWidth),
        )
        if (ChenErGeometry.isWeakEntity(element.stereotype) && rect.width > 16f && rect.height > 16f) {
            val inset = 3.5f
            drawRect(
                color = strokeColor,
                topLeft = Offset(rect.left + inset, rect.top + inset),
                size = Size(rect.width - inset * 2f, rect.height - inset * 2f),
                style = Stroke(width = max(1.15f, strokeWidth * 0.8f)),
            )
        }

        val maxW = (rect.width - 14f).toInt().coerceAtLeast(24)
        val layout = textCache.measure(
            measurer = textMeasurer,
            text = element.name,
            style = entityTitleStyle.copy(color = textColor),
            maxWidthPx = maxW,
        )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(
                rect.center.x - layout.size.width * 0.5f,
                rect.center.y - layout.size.height * 0.5f,
            ),
        )
    }

    fun DrawScope.drawChenRelationship(
        rect: Rect,
        element: EaElement,
        isSelected: Boolean,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val fill = palette.resolveNodeFill(ChenErGeometry.OBJ_CHEN_RELATIONSHIP, element.backcolor)
        val baseBorder = palette.resolveBorderColor(element.bordercolor)
        val textColor = palette.resolveTextColor(element.fontcolor)
        val strokeColor = if (isSelected) ArkivColors.AccentBlue else baseBorder
        val baseWidth = element.borderWidth.coerceIn(1, 5).toFloat()
        val strokeWidth = if (isSelected) max(2.2f, baseWidth + 0.6f) else max(1.45f, baseWidth * 1.25f)

        val diamond = Path().apply {
            moveTo(rect.center.x, rect.top)
            lineTo(rect.right, rect.center.y)
            lineTo(rect.center.x, rect.bottom)
            lineTo(rect.left, rect.center.y)
            close()
        }
        drawPath(path = diamond, color = fill)
        drawPath(path = diamond, color = strokeColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Miter))

        if (ChenErGeometry.isIdentifyingRelationship(element.alias) && rect.width > 24f && rect.height > 20f) {
            val ix = 5f
            val iy = 4f
            val inner = Path().apply {
                moveTo(rect.center.x, rect.top + iy)
                lineTo(rect.right - ix, rect.center.y)
                lineTo(rect.center.x, rect.bottom - iy)
                lineTo(rect.left + ix, rect.center.y)
                close()
            }
            drawPath(path = inner, color = strokeColor, style = Stroke(width = max(1.1f, strokeWidth * 0.78f), join = StrokeJoin.Miter))
        }

        val maxVerbW = (rect.width * 0.72f).toInt().coerceAtLeast(24)
        val verbLayout = textCache.measure(
            measurer = textMeasurer,
            text = element.name,
            style = relationshipVerbStyle.copy(color = textColor),
            maxWidthPx = maxVerbW,
        )
        drawText(
            textLayoutResult = verbLayout,
            topLeft = Offset(
                rect.center.x - verbLayout.size.width * 0.5f,
                rect.center.y - verbLayout.size.height * 0.5f,
            ),
        )

        val ratioText = element.stereotype.ifBlank { element.multiplicity }.trim()
        if (ratioText.isNotEmpty()) {
            val ratioLayout = textCache.measure(
                measurer = textMeasurer,
                text = ratioText,
                style = ratioBadgeStyle.copy(color = palette.chenRatioAccent),
                maxWidthPx = 96,
            )
            drawRoundRect(
                color = Color(0xEBFFFFFF),
                topLeft = Offset(
                    rect.center.x - ratioLayout.size.width * 0.5f - 3f,
                    rect.top - ratioLayout.size.height - 4f,
                ),
                size = Size(ratioLayout.size.width + 6f, ratioLayout.size.height + 2f),
                cornerRadius = CornerRadius(2f, 2f),
            )
            drawText(
                textLayoutResult = ratioLayout,
                topLeft = Offset(
                    rect.center.x - ratioLayout.size.width * 0.5f,
                    rect.top - ratioLayout.size.height - 3f,
                ),
            )
        }
    }

    fun DrawScope.drawChenSpecialization(
        rect: Rect,
        element: EaElement,
        subtypeCenters: List<Offset>,
        isSelected: Boolean,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val fill = palette.resolveNodeFill(ChenErGeometry.OBJ_CHEN_SPECIALIZATION, element.backcolor)
        val baseBorder = palette.resolveBorderColor(element.bordercolor)
        val textColor = palette.resolveTextColor(element.fontcolor)
        val strokeColor = if (isSelected) ArkivColors.AccentBlue else baseBorder
        val baseWidth = element.borderWidth.coerceIn(1, 5).toFloat()
        val strokeWidth = if (isSelected) max(2.2f, baseWidth + 0.6f) else max(1.45f, baseWidth * 1.25f)

        // Subtle drop shadow
        val shadowTri = Path().apply {
            moveTo(rect.left + 1.5f, rect.top + 2f)
            lineTo(rect.right + 1.5f, rect.top + 2f)
            lineTo(rect.center.x + 1.5f, rect.bottom + 2f)
            close()
        }
        drawPath(path = shadowTri, color = Color(0x100F172A))

        // Inverted specialization triangle (▽)
        val tri = Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(rect.right, rect.top)
            lineTo(rect.center.x, rect.bottom)
            close()
        }
        drawPath(path = tri, color = fill)
        drawPath(path = tri, color = strokeColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Miter))

        // Curved exclusivity / disjointness U-arc (⌣) sweeping across subtype lines below apex
        if (ChenErGeometry.isSpecializationDisjointArc(element.stereotype)) {
            val arc = ChenErGeometry.computeSpecializationArc(rect, subtypeCenters)
            drawArc(
                color = strokeColor,
                startAngle = arc.startAngleDeg,
                sweepAngle = arc.sweepAngleDeg,
                useCenter = false,
                topLeft = Offset(arc.center.x - arc.radiusX, arc.center.y - arc.radiusY),
                size = Size(arc.radiusX * 2f, arc.radiusY * 2f),
                style = Stroke(width = if (isSelected) 2.0f else 1.5f, cap = StrokeCap.Round),
            )
        }

        // Optional built-in discriminator attribute antenna (e.g. "Tipo") protruding horizontally to the right
        val discrimLabel = element.name.trim()
        if (discrimLabel.isNotEmpty()) {
            val (stemStart, circleCenter) = ChenErGeometry.specializationDiscriminatorAntenna(rect)
            val r = ChenErGeometry.CHEN_ATTR_CIRCLE_RADIUS
            val lineEnd = Offset(max(stemStart.x, circleCenter.x - r), circleCenter.y)
            drawLine(
                color = strokeColor,
                start = stemStart,
                end = lineEnd,
                strokeWidth = if (isSelected) 1.9f else 1.45f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = palette.chenAttributeHollowFill,
                radius = r,
                center = circleCenter,
            )
            drawCircle(
                color = strokeColor,
                radius = r,
                center = circleCenter,
                style = Stroke(width = if (isSelected) 2.0f else 1.5f),
            )

            val labelLayout = textCache.measure(
                measurer = textMeasurer,
                text = discrimLabel,
                style = attributeNameStyle.copy(color = textColor),
                maxWidthPx = 160,
            )
            val lx = circleCenter.x - labelLayout.size.width * 0.5f
            val ly = circleCenter.y - r - labelLayout.size.height - 2.5f
            drawRoundRect(
                color = Color(0xF5FFFFFF),
                topLeft = Offset(lx - 3f, ly - 1f),
                size = Size(labelLayout.size.width + 6f, labelLayout.size.height + 2f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(lx, ly),
            )
        }
    }

    fun DrawScope.drawChenAttribute(
        rect: Rect,
        element: EaElement,
        isSelected: Boolean,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val center = rect.center
        val radius = ChenErGeometry.CHEN_ATTR_CIRCLE_RADIUS
        val isFilledKey = ChenErGeometry.isFilledFkOrKeyAttribute(element.stereotype)
        val isPrimaryKey = ChenErGeometry.isPrimaryKeyAttribute(element.stereotype)

        val baseInk = palette.resolveBorderColor(element.bordercolor)
        val textColor = palette.resolveTextColor(element.fontcolor)
        val hollowFill = palette.resolveNodeFill(ChenErGeometry.OBJ_CHEN_ATTRIBUTE, element.backcolor)
        val ringColor = if (isSelected) ArkivColors.AccentBlue else baseInk

        if (isFilledKey) {
            drawCircle(
                color = baseInk,
                radius = radius,
                center = center,
            )
            if (isSelected) {
                drawCircle(
                    color = ArkivColors.AccentBlue,
                    radius = radius + 2.5f,
                    center = center,
                    style = Stroke(width = 1.9f),
                )
            }
        } else {
            drawCircle(
                color = hollowFill,
                radius = radius,
                center = center,
            )
            drawCircle(
                color = ringColor,
                radius = radius,
                center = center,
                style = Stroke(width = if (isSelected) 2.05f else 1.5f),
            )
        }

        if (element.name.isNotBlank()) {
            val labelLayout = textCache.measure(
                measurer = textMeasurer,
                text = element.name,
                style = attributeNameStyle.copy(
                    color = textColor,
                    fontWeight = if (isPrimaryKey) FontWeight.SemiBold else FontWeight.Normal,
                ),
                maxWidthPx = 190,
            )
            val labelX = center.x - labelLayout.size.width * 0.5f
            val labelY = center.y - radius - labelLayout.size.height - 2.5f
            drawRoundRect(
                color = Color(0xF5FFFFFF),
                topLeft = Offset(labelX - 3f, labelY - 1f),
                size = Size(labelLayout.size.width + 6f, labelLayout.size.height + (if (isPrimaryKey) 4f else 2f)),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(labelX, labelY),
            )
            if (isPrimaryKey) {
                val uy = labelY + labelLayout.size.height
                drawLine(
                    color = textColor,
                    start = Offset(labelX, uy),
                    end = Offset(labelX + labelLayout.size.width, uy),
                    strokeWidth = 1.25f,
                )
            }
        }
    }

    fun DrawScope.drawChenConnector(
        connector: EaConnector,
        sourceRect: Rect,
        targetRect: Rect,
        sourceType: String?,
        targetType: String?,
        isSelected: Boolean,
        routingMode: ConnectorRoutingMode,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        sourceElement: EaElement? = null,
        targetElement: EaElement? = null,
        parallelSpec: com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec =
            com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec.SINGLE,
        manualWaypointsOverride: List<Offset>? = null,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val pts = ChenErGeometry.computeWaypoints(
            sourceRect = sourceRect,
            targetRect = targetRect,
            sourceType = sourceType,
            targetType = targetType,
            connector = connector,
            mode = routingMode,
            parallelSpec = parallelSpec,
            manualWaypointsOverride = manualWaypointsOverride,
        )
        if (pts.size < 2) return

        val baseColor = palette.resolveConnectorColor(connector.lineColor)
        val lineColor = if (isSelected) ArkivColors.AccentBlue else baseColor
        val isAntenna = connector.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
            sourceType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
            targetType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
        val isSpecHierarchy = connector.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK ||
            sourceType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
            targetType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION

        val strokeW = when {
            isSelected -> 2.3f
            isAntenna -> 1.45f
            isSpecHierarchy -> 1.55f
            else -> 1.65f
        }

        // Check if this is a Total Specialization supertype link (double parallel line)
        val isTotalSupertypeLink = if (isSpecHierarchy && pts.size == 2) {
            val specEl = when {
                sourceType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> sourceElement
                targetType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> targetElement
                else -> null
            }
            val specRect = if (sourceType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION) sourceRect else targetRect
            val entityRect = if (sourceType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION) targetRect else sourceRect
            specEl != null &&
                ChenErGeometry.isSpecializationTotal(specEl.stereotype) &&
                entityRect.center.y <= specRect.center.y + 4f
        } else {
            false
        }

        if (isTotalSupertypeLink) {
            val a = pts[0]
            val b = pts[1]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = max(1f, hypot(dx, dy))
            val nx = (-dy / len) * 2.2f
            val ny = (dx / len) * 2.2f
            drawLine(
                color = lineColor,
                start = Offset(a.x - nx, a.y - ny),
                end = Offset(b.x - nx, b.y - ny),
                strokeWidth = if (isSelected) 1.9f else 1.4f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = lineColor,
                start = Offset(a.x + nx, a.y + ny),
                end = Offset(b.x + nx, b.y + ny),
                strokeWidth = if (isSelected) 1.9f else 1.4f,
                cap = StrokeCap.Round,
            )
        } else {
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    lineTo(pts[i].x, pts[i].y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        if (isAntenna) return

        // User-editable role / verb label above the midpoint (only drawn when the user entered text)
        val roleText = connector.name.trim()
        if (roleText.isNotEmpty()) {
            val midIdx = pts.size / 2
            val midPt = Offset(
                (pts[midIdx - 1].x + pts[midIdx].x) * 0.5f,
                (pts[midIdx - 1].y + pts[midIdx].y) * 0.5f,
            )
            val roleLayout = textCache.measure(textMeasurer, roleText, roleLabelStyle.copy(color = palette.chenRoleAccent), 210)
            val rx = midPt.x - roleLayout.size.width * 0.5f
            val ry = midPt.y - roleLayout.size.height - 4f
            drawRoundRect(
                color = Color(0xF2FFFFFF),
                topLeft = Offset(rx - 3f, ry - 1f),
                size = Size(roleLayout.size.width + 6f, roleLayout.size.height + 2f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawText(roleLayout, topLeft = Offset(rx, ry))
        }

        // Specialization hierarchy lines have NO arrowheads and NO (1,n) participation labels
        if (isSpecHierarchy) return

        val startPt = pts.first()
        val secondPt = pts[1]
        val prevPt = pts[pts.size - 2]
        val tipPt = pts.last()
        val endAngle = atan2(tipPt.y - prevPt.y, tipPt.x - prevPt.x)

        // Participation cardinality `(1,n)`, `(0,n)`, `(1,1)` placed cleanly below the line near the Entity
        val cardText = connector.destCard.ifBlank { connector.sourceCard }.trim()
        if (cardText.isNotEmpty()) {
            val cLayout = textCache.measure(textMeasurer, cardText, participationStyle.copy(color = palette.secondaryText), 96)
            val entityAtStart = sourceType == ChenErGeometry.OBJ_CHEN_ENTITY && targetType != ChenErGeometry.OBJ_CHEN_ENTITY
            val anchorPt = if (entityAtStart) {
                val a = atan2(secondPt.y - startPt.y, secondPt.x - startPt.x)
                Offset(
                    startPt.x + cos(a) * (24f + cLayout.size.width * 0.35f) - cLayout.size.width * 0.5f,
                    startPt.y + sin(a) * 18f + 5f,
                )
            } else {
                Offset(
                    tipPt.x - cos(endAngle) * (24f + cLayout.size.width * 0.5f) - cLayout.size.width * 0.35f,
                    tipPt.y - sin(endAngle) * 18f + 5f,
                )
            }
            drawRoundRect(
                color = Color(0xEBFFFFFF),
                topLeft = Offset(anchorPt.x - 2f, anchorPt.y - 1f),
                size = Size(cLayout.size.width + 4f, cLayout.size.height + 2f),
                cornerRadius = CornerRadius(2f, 2f),
            )
            drawText(cLayout, topLeft = anchorPt)
        }
    }
}
