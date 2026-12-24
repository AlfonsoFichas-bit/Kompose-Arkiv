package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.UmlClassifierAndBehaviorDrawers.memberStyle
import com.example.komposearkiv.diagram.canvas.UmlClassifierAndBehaviorDrawers.stereotypeStyle
import com.example.komposearkiv.diagram.canvas.UmlClassifierAndBehaviorDrawers.titleStyle
import kotlin.math.min

/**
 * DrawScope shape renderers for structural, architecture, and annotation UML nodes:
 * Notes/Comments/Constraints, Components, 3D Deployment Nodes, Packages, and Decision Diamonds.
 */
internal object UmlStructuralNodeDrawers {

    fun DrawScope.drawNoteShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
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
        val availLines = ((rect.height - 18f) / 15f).toInt().coerceIn(1, 10)
        val layout = textCache.measure(
            textMeasurer,
            text,
            memberStyle.copy(color = textColor),
            (rect.width - 18f).toInt().coerceAtLeast(24),
            maxLines = availLines,
        )
        drawText(layout, topLeft = Offset(rect.left + 8f, rect.top + 9f))
    }

    fun DrawScope.drawComponentShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRoundRect(Color(0x14000000), Offset(rect.left + 2f, rect.top + 3f), rect.size, CornerRadius(4f, 4f))
        drawRoundRect(fill, topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(4f, 4f))
        drawRoundRect(strokeColor, topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(4f, 4f), style = Stroke(strokeWidth))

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

        val maxW = (rect.width - 36f).toInt().coerceAtLeast(24)
        var y = rect.center.y - 8f
        if (element.stereotype.isNotBlank()) {
            val stLayout = textCache.measure(
                textMeasurer,
                "<<${element.stereotype}>>",
                stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f)),
                maxW,
            )
            drawText(stLayout, topLeft = Offset(rect.left + 12f, rect.center.y - 16f))
            y = rect.center.y
        }
        val layout = textCache.measure(textMeasurer, element.name, titleStyle.copy(color = textColor), maxW)
        drawText(layout, topLeft = Offset(rect.left + 12f, y))
    }

    fun DrawScope.drawDeploymentNodeShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        topFaceFill: Color,
        rightFaceFill: Color,
        strokeColor: Color,
        textColor: Color,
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
        drawPath(topFace, color = if (element.backcolor >= 0) fill else topFaceFill)
        drawPath(topFace, color = strokeColor, style = Stroke(strokeWidth))
        drawPath(rightFace, color = if (element.backcolor >= 0) fill else rightFaceFill)
        drawPath(rightFace, color = strokeColor, style = Stroke(strokeWidth))
        drawRect(fill, topLeft = front.topLeft, size = front.size)
        drawRect(strokeColor, topLeft = front.topLeft, size = front.size, style = Stroke(strokeWidth))

        val maxW = (front.width - 16f).toInt().coerceAtLeast(24)
        var y = front.top + 8f
        if (element.stereotype.isNotBlank()) {
            val stLayout = textCache.measure(
                textMeasurer,
                "<<${element.stereotype}>>",
                stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f)),
                maxW,
            )
            drawText(stLayout, topLeft = Offset(front.left + 10f, y))
            y += stLayout.size.height + 2f
        }
        val layout = textCache.measure(textMeasurer, element.name, titleStyle.copy(color = textColor), maxW)
        drawText(layout, topLeft = Offset(front.left + 10f, y))
    }

    fun DrawScope.drawPackageShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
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

        val maxW = (rect.width - 16f).toInt().coerceAtLeast(24)
        var y = rect.top + tabH + 8f
        if (element.stereotype.isNotBlank()) {
            val stLayout = textCache.measure(
                textMeasurer,
                "<<${element.stereotype}>>",
                stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f)),
                maxW,
            )
            drawText(stLayout, topLeft = Offset(rect.left + 10f, y))
            y += stLayout.size.height + 2f
        }
        val layout = textCache.measure(textMeasurer, element.name, titleStyle.copy(color = textColor), maxW)
        drawText(layout, topLeft = Offset(rect.left + 10f, y))
    }

    fun DrawScope.drawDiamondShape(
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
}
