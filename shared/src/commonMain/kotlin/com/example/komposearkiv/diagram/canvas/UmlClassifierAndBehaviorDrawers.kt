package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.min

/**
 * DrawScope shape renderers for core UML Classifiers (Class, Interface, Enumeration, DataType,
 * PrimitiveType, Object) and Use Case actors/ovals.
 */
internal object UmlClassifierAndBehaviorDrawers {
    internal val titleStyle = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = ArkivColors.TextPrimary,
    )
    internal val stereotypeStyle = TextStyle(
        fontSize = 10.5.sp,
        fontStyle = FontStyle.Italic,
        color = ArkivColors.TextMuted,
    )
    internal val memberStyle = TextStyle(
        fontSize = 11.sp,
        color = ArkivColors.TextSecondary,
    )

    fun DrawScope.drawClassBoxShape(
        rect: Rect,
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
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

        val maxW = (rect.width - 16f).toInt().coerceAtLeast(24)
        var y = rect.top + 8f

        val stereo = element.stereotype.ifBlank {
            when (element.objectType) {
                "Interface" -> "interface"
                "Enumeration" -> "enumeration"
                "DataType" -> "dataType"
                "PrimitiveType" -> "primitive"
                else -> ""
            }
        }
        val stereoLayout = if (stereo.isNotBlank()) {
            val stStyle = stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f))
            textCache.measure(textMeasurer, "<<$stereo>>", stStyle, maxW)
        } else {
            null
        }
        val displayTitle = if (element.objectType == "Object" && ":" !in element.name) ":${element.name}" else element.name
        val nameStyle = titleStyle.copy(
            color = textColor,
            fontStyle = if (element.isAbstract || element.objectType == "Interface") FontStyle.Italic else FontStyle.Normal,
        )
        val titleLayout = textCache.measure(textMeasurer, displayTitle, nameStyle, maxW)

        val headerBottomY = rect.top + 8f +
            (if (stereoLayout != null) stereoLayout.size.height + 2f else 0f) +
            titleLayout.size.height + 8f
        val hasCompartmentBelow = headerBottomY < rect.bottom - 8f

        if (element.backcolor < 0 && hasCompartmentBelow) {
            val headerTint = when (element.objectType) {
                "Interface" -> Color(0xFFEEF2FF)
                "Enumeration" -> Color(0xFFFEF9E7)
                "DataType", "PrimitiveType" -> Color(0xFFECFDF5)
                else -> Color(0xFFF3F7FD)
            }
            val bandH = (headerBottomY - rect.top).coerceAtMost(rect.height)
            drawRoundRect(
                color = headerTint,
                topLeft = rect.topLeft,
                size = Size(rect.width, bandH),
                cornerRadius = CornerRadius(4f, 4f),
            )
            if (bandH > 5f) {
                drawRect(
                    color = headerTint,
                    topLeft = Offset(rect.left, rect.top + bandH - 5f),
                    size = Size(rect.width, 5f),
                )
            }
        }

        drawRoundRect(
            color = strokeColor,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = strokeWidth),
        )

        if (stereoLayout != null) {
            drawText(
                textLayoutResult = stereoLayout,
                topLeft = Offset(rect.left + (rect.width - stereoLayout.size.width) * 0.5f, y),
            )
            y += stereoLayout.size.height + 2f
        }

        val titleX = rect.left + (rect.width - titleLayout.size.width) * 0.5f
        drawText(textLayoutResult = titleLayout, topLeft = Offset(titleX, y))
        if (element.objectType == "Object") {
            drawLine(
                color = textColor.copy(alpha = 0.7f),
                start = Offset(titleX, y + titleLayout.size.height),
                end = Offset(titleX + titleLayout.size.width, y + titleLayout.size.height),
                strokeWidth = 1f,
            )
        }
        y += titleLayout.size.height + 8f

        if (hasCompartmentBelow) {
            drawLine(strokeColor.copy(alpha = 0.4f), Offset(rect.left, y), Offset(rect.right, y), strokeWidth = 1f)
            y += 5f
        }

        val attrStyle = memberStyle.copy(color = textColor.copy(alpha = 0.88f))
        val isEnum = element.objectType == "Enumeration"
        for (attr in attributes) {
            if (y + 15f > rect.bottom) break
            val lineText = if (isEnum) {
                if (attr.defaultValue.isNotBlank()) "${attr.name} = ${attr.defaultValue}" else attr.name
            } else {
                val vis = visibilitySymbol(attr.scope)
                val mult = if (attr.upperBound.isNotBlank() && attr.upperBound != "1") "[${attr.lowerBound}..${attr.upperBound}]" else ""
                "$vis ${attr.name}: ${attr.type}$mult"
            }
            val attrLayout = textCache.measure(textMeasurer, lineText, attrStyle, maxW)
            drawText(attrLayout, topLeft = Offset(rect.left + 8f, y))
            y += attrLayout.size.height + 3f
        }

        if (operations.isNotEmpty() && y + 18f < rect.bottom) {
            y += 2f
            drawLine(strokeColor.copy(alpha = 0.35f), Offset(rect.left, y), Offset(rect.right, y), strokeWidth = 1f)
            y += 5f
            for (op in operations) {
                if (y + 15f > rect.bottom) break
                val vis = visibilitySymbol(op.scope)
                val paramStr = op.params.joinToString(", ") { "${it.name}: ${it.type}" }
                val opStyle = if (op.isAbstract) attrStyle.copy(fontStyle = FontStyle.Italic) else attrStyle
                val opLayout = textCache.measure(textMeasurer, "$vis ${op.name}($paramStr): ${op.returnType}", opStyle, maxW)
                drawText(opLayout, topLeft = Offset(rect.left + 8f, y))
                y += opLayout.size.height + 3f
            }
        }
    }

    fun DrawScope.drawActorShape(
        rect: Rect,
        name: String,
        strokeColor: Color,
        textColor: Color,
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

        val labelLayout = textCache.measure(textMeasurer, name, titleStyle.copy(color = textColor), rect.width.toInt().coerceAtLeast(40))
        drawText(
            labelLayout,
            topLeft = Offset(cx - labelLayout.size.width * 0.5f, rect.bottom - labelLayout.size.height),
        )
    }

    fun DrawScope.drawUseCaseShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawOval(Color(0x12000000), topLeft = Offset(rect.left + 2f, rect.top + 2f), size = rect.size)
        drawOval(fill, topLeft = rect.topLeft, size = rect.size)
        drawOval(strokeColor, topLeft = rect.topLeft, size = rect.size, style = Stroke(strokeWidth))
        val layout = textCache.measure(
            textMeasurer,
            element.name,
            titleStyle.copy(color = textColor),
            (rect.width - 24f).toInt().coerceAtLeast(24),
        )
        drawText(
            layout,
            topLeft = Offset(rect.center.x - layout.size.width * 0.5f, rect.center.y - layout.size.height * 0.5f),
        )
    }

    private fun visibilitySymbol(scope: String): String = when (scope.lowercase()) {
        "private" -> "-"
        "protected" -> "#"
        "package" -> "~"
        else -> "+"
    }
}
