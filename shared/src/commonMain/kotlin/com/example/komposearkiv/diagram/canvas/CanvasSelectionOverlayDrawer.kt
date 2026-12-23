package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.komposearkiv.theme.ArkivColors

/**
 * Interactive canvas selection gizmos and overlay guides rendered in world space:
 * corner resize handles, Quicklink arrow badge, composite chain-link (`∞`) glyph,
 * connector bend-point/midpoint handles, and magnetic alignment guide lines.
 */
internal object CanvasSelectionOverlayDrawer {

    fun DrawScope.drawSelectionHandles(rect: Rect) {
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

    fun DrawScope.drawQuicklinkHandle(rect: Rect) {
        val c = quicklinkHandleCenter(rect)
        drawCircle(color = ArkivColors.AccentBlue, radius = 9.5f, center = c)
        drawCircle(color = Color.White, radius = 9.5f, center = c, style = Stroke(1.2f))
        drawLine(Color.White, Offset(c.x - 3.5f, c.y + 3.5f), Offset(c.x + 3.5f, c.y - 3.5f), strokeWidth = 1.6f)
        drawLine(Color.White, Offset(c.x + 3.5f, c.y - 3.5f), Offset(c.x - 1f, c.y - 3.5f), strokeWidth = 1.6f)
        drawLine(Color.White, Offset(c.x + 3.5f, c.y - 3.5f), Offset(c.x + 3.5f, c.y + 1f), strokeWidth = 1.6f)
    }

    /**
     * Enterprise Architect composite sub-diagram chain-link (`∞`) corner glyph.
     */
    fun DrawScope.drawCompositeChainGlyph(rect: Rect) {
        if (rect.width < 36f || rect.height < 28f) return
        val badgeW = 20f
        val badgeH = 12f
        val bx = rect.right - badgeW - 6f
        val by = rect.bottom - badgeH - 5f
        drawRoundRect(
            color = Color(0xF2EFF6FF),
            topLeft = Offset(bx, by),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = ArkivColors.AccentBlue.copy(alpha = 0.65f),
            topLeft = Offset(bx, by),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(1.05f),
        )
        val cy = by + badgeH * 0.5f
        val r = 2.8f
        val leftCenter = Offset(bx + 6.8f, cy)
        val rightCenter = Offset(bx + 13.2f, cy)
        drawCircle(ArkivColors.AccentBlue, radius = r, center = leftCenter, style = Stroke(1.35f))
        drawCircle(ArkivColors.AccentBlue, radius = r, center = rightCenter, style = Stroke(1.35f))
        drawLine(
            color = ArkivColors.AccentBlue,
            start = Offset(leftCenter.x + 1.1f, cy),
            end = Offset(rightCenter.x - 1.1f, cy),
            strokeWidth = 1.35f,
        )
    }

    fun DrawScope.drawConnectorWaypointHandles(
        fullPolyline: List<Offset>,
        manualWaypoints: List<Offset>,
        activeIndex: Int?,
        zoom: Float,
    ) {
        val invZoom = (1f / zoom.coerceAtLeast(0.35f)).coerceIn(0.55f, 2.2f)

        // Subtle '+' midpoint handles on segments so the user can drag any segment to insert a bend point
        val midHandles = ConnectorWaypointCodec.computeSegmentMidpointHandles(fullPolyline)
        val midRadius = 4.5f * invZoom
        for ((_, mid) in midHandles) {
            drawCircle(color = Color.White, radius = midRadius, center = mid)
            drawCircle(
                color = ArkivColors.AccentBlue.copy(alpha = 0.85f),
                radius = midRadius,
                center = mid,
                style = Stroke(1.25f * invZoom),
            )
            val arm = 2.1f * invZoom
            drawLine(ArkivColors.AccentBlue, Offset(mid.x - arm, mid.y), Offset(mid.x + arm, mid.y), 1.1f * invZoom)
            drawLine(ArkivColors.AccentBlue, Offset(mid.x, mid.y - arm), Offset(mid.x, mid.y + arm), 1.1f * invZoom)
        }

        // Crisp diamond handles at manual bend points
        val halfD = 5.4f * invZoom
        manualWaypoints.forEachIndexed { idx, pt ->
            val isDraggingThis = idx == activeIndex
            val d = if (isDraggingThis) halfD * 1.22f else halfD
            val diamond = Path().apply {
                moveTo(pt.x, pt.y - d)
                lineTo(pt.x + d, pt.y)
                lineTo(pt.x, pt.y + d)
                lineTo(pt.x - d, pt.y)
                close()
            }
            drawPath(diamond, color = if (isDraggingThis) ArkivColors.AccentBlue else Color.White)
            drawPath(
                diamond,
                color = if (isDraggingThis) Color.White else ArkivColors.AccentBlue,
                style = Stroke(1.65f * invZoom),
            )
        }
    }

    fun DrawScope.drawSmartAlignmentGuides(
        guides: List<AlignmentGuideLine>,
        zoom: Float,
    ) {
        val invZoom = (1f / zoom.coerceAtLeast(0.35f)).coerceIn(0.5f, 2.4f)
        val guideDash = PathEffect.dashPathEffect(floatArrayOf(5f * invZoom, 3.5f * invZoom), 0f)
        for (guide in guides) {
            val guideColor = if (guide.isCenterAxis) Color(0xFF0284C7) else Color(0xFFE11D48)
            drawLine(
                color = guideColor,
                start = guide.startWorld,
                end = guide.endWorld,
                strokeWidth = 1.25f * invZoom,
                pathEffect = guideDash,
            )
            drawCircle(color = guideColor, radius = 2.6f * invZoom, center = guide.startWorld)
            drawCircle(color = guideColor, radius = 2.6f * invZoom, center = guide.endWorld)
        }
    }
}
