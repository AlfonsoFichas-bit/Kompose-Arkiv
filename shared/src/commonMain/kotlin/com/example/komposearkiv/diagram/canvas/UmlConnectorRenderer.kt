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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawCrowsFootHead
import com.example.komposearkiv.diagram.theme.DiagramThemePalette
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal object UmlConnectorRenderer {
    private val labelStyle = TextStyle(
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Medium,
        color = ArkivColors.TextPrimary,
    )
    private val cardStyle = TextStyle(
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF334155),
    )
    private val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)

    fun DrawScope.drawUmlConnector(
        connector: EaConnector,
        sourceRect: Rect,
        targetRect: Rect,
        isSelected: Boolean,
        routingMode: ConnectorRoutingMode,
        isLifelinePair: Boolean,
        messageIndex: Int,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        sourceType: String? = null,
        targetType: String? = null,
        parallelSpec: ParallelConnectorSpec = ParallelConnectorSpec.SINGLE,
        manualWaypointsOverride: List<Offset>? = null,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val pts = ConnectorRouter.computeWaypoints(
            source = sourceRect,
            target = targetRect,
            mode = routingMode,
            connector = connector,
            isLifelinePair = isLifelinePair,
            messageIndex = messageIndex,
            sourceType = sourceType,
            targetType = targetType,
            parallelSpec = parallelSpec,
            manualWaypointsOverride = manualWaypointsOverride,
        )
        if (pts.size < 2) return

        val baseColor = palette.resolveConnectorColor(connector.lineColor)
        val color = if (isSelected) ArkivColors.AccentBlue else baseColor
        val width = if (isSelected) 2.2f else 1.55f
        val isDashed = connector.connectorType in setOf(
            "Dependency", "Realisation", "NoteLink", "Deployment",
            "Abstraction", "Extension", "Include", "Extend", "ReturnMessage",
        )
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

        val startAngle = atan2(pts[1].y - pts.first().y, pts[1].x - pts.first().x)
        val tip = pts.last()
        val prev = pts[pts.size - 2]
        val endAngle = atan2(tip.y - prev.y, tip.x - prev.x)

        when (connector.connectorType) {
            "Generalization", "Realisation" -> drawTriangleHead(tip, endAngle, color, filled = false)
            "Sequence" -> drawTriangleHead(tip, endAngle, color, filled = true)
            "AsyncMessage", "ReturnMessage" -> drawOpenArrowHead(tip, endAngle, color)
            "Aggregation" -> {
                drawDiamondHead(pts.first(), startAngle, color, filled = false)
                if (connector.destIsNavigable && connector.direction.contains("->")) {
                    drawOpenArrowHead(tip, endAngle, color)
                }
            }
            "Composition" -> {
                drawDiamondHead(pts.first(), startAngle, color, filled = true)
                if (connector.destIsNavigable && connector.direction.contains("->")) {
                    drawOpenArrowHead(tip, endAngle, color)
                }
            }
            "EROneToMany", "ERZeroToMany" -> {
                val srcAngle = atan2(pts.first().y - pts[1].y, pts.first().x - pts[1].x)
                drawCrowsFootHead(pts.first(), srcAngle, connector.sourceCard.ifBlank { "1" }, color)
                drawCrowsFootHead(tip, endAngle, connector.destCard.ifBlank { "0..*" }, color)
            }
            "EROneToOne" -> {
                val srcAngle = atan2(pts.first().y - pts[1].y, pts.first().x - pts[1].x)
                drawCrowsFootHead(pts.first(), srcAngle, connector.sourceCard.ifBlank { "1" }, color)
                drawCrowsFootHead(tip, endAngle, connector.destCard.ifBlank { "0..1" }, color)
            }
            "ERManyToMany" -> {
                val srcAngle = atan2(pts.first().y - pts[1].y, pts.first().x - pts[1].x)
                drawCrowsFootHead(pts.first(), srcAngle, connector.sourceCard.ifBlank { "0..*" }, color)
                drawCrowsFootHead(tip, endAngle, connector.destCard.ifBlank { "0..*" }, color)
            }
            "Nesting" -> drawPlusCircleHead(pts.first(), startAngle, color)
            "Association", "CommunicationPath" -> {
                val toSource = connector.sourceIsNavigable ||
                    (connector.destIsNavigable && connector.direction == "Destination -> Source")
                val toTarget = !toSource && connector.destIsNavigable && connector.direction != "Unspecified"
                if (connector.sourceIsAggregate == 2) {
                    drawDiamondHead(pts.first(), startAngle, color, filled = true)
                } else if (connector.sourceIsAggregate == 1) {
                    drawDiamondHead(pts.first(), startAngle, color, filled = false)
                } else if (toSource) {
                    val srcTipAngle = atan2(pts.first().y - pts[1].y, pts.first().x - pts[1].x)
                    drawOpenArrowHead(pts.first(), srcTipAngle, color)
                }
                if (connector.destIsAggregate == 2) {
                    val revAngle = atan2(prev.y - tip.y, prev.x - tip.x)
                    drawDiamondHead(tip, revAngle, color, filled = true)
                } else if (toTarget) {
                    drawOpenArrowHead(tip, endAngle, color)
                }
            }
            "NoteLink", "Assembly" -> Unit
            else -> drawOpenArrowHead(tip, endAngle, color)
        }

        val isPhysicalEr = connector.connectorType.startsWith("ER")
        val srcTag = if (isPhysicalEr) {
            connector.sourceRole.trim()
        } else {
            listOf(connector.sourceRole, connector.sourceCard).filter { it.isNotBlank() }.joinToString(" ")
        }
        val themedCardStyle = cardStyle.copy(color = palette.secondaryText)
        if (srcTag.isNotBlank()) {
            val sLayout = textCache.measure(textMeasurer, srcTag, themedCardStyle, 110)
            val offsetPt = Offset(
                pts.first().x + cos(startAngle) * 18f + 4f,
                pts.first().y + sin(startAngle) * 18f - sLayout.size.height - 2f,
            )
            drawText(sLayout, topLeft = offsetPt)
        }
        val dstTag = if (isPhysicalEr) {
            connector.destRole.trim()
        } else {
            listOf(connector.destRole, connector.destCard).filter { it.isNotBlank() }.joinToString(" ")
        }
        if (dstTag.isNotBlank()) {
            val dLayout = textCache.measure(textMeasurer, dstTag, themedCardStyle, 110)
            val offsetPt = Offset(
                tip.x - cos(endAngle) * (18f + dLayout.size.width * 0.5f),
                tip.y - sin(endAngle) * 18f - dLayout.size.height - 2f,
            )
            drawText(dLayout, topLeft = offsetPt)
        }

        val baseCaption = when {
            connector.name.isNotBlank() && connector.stereotype.isNotBlank() -> "<<${connector.stereotype}>> ${connector.name}"
            connector.name.isNotBlank() -> connector.name
            connector.stereotype.isNotBlank() -> "<<${connector.stereotype}>>"
            else -> ""
        }
        val isSequenceMessage = isLifelinePair ||
            connector.connectorType in setOf("Sequence", "AsyncMessage", "ReturnMessage")
        val caption = if (isSequenceMessage && connector.seqNo > 0 && baseCaption.isNotBlank()) {
            "${connector.seqNo}: $baseCaption"
        } else {
            baseCaption
        }
        if (caption.isNotBlank()) {
            val midIdx = pts.size / 2
            val midPt = Offset((pts[midIdx - 1].x + pts[midIdx].x) * 0.5f, (pts[midIdx - 1].y + pts[midIdx].y) * 0.5f)
            val layout = textCache.measure(textMeasurer, caption, labelStyle.copy(color = palette.primaryText), 190)
            drawRoundRect(
                color = Color(0xF2FFFFFF),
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
        val len = 12.5f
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

    private fun DrawScope.drawPlusCircleHead(tip: Offset, angle: Float, color: Color) {
        val r = 6.5f
        val c = Offset(tip.x + cos(angle) * r, tip.y + sin(angle) * r)
        drawCircle(Color.White, radius = r, center = c)
        drawCircle(color, radius = r, center = c, style = Stroke(1.4f))
        drawLine(color, Offset(c.x - 4f, c.y), Offset(c.x + 4f, c.y), 1.3f)
        drawLine(color, Offset(c.x, c.y - 4f), Offset(c.x, c.y + 4f), 1.3f)
    }
}
