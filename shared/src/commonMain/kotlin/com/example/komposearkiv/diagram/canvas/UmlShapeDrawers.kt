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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Native Jetpack Compose Canvas shape drawers for specialized UML 2.5 & Software Engineering elements:
 * Sequence Lifelines & Combined Fragments, ER Database Tables & Cylinders, Requirements, Artifacts,
 * Interfaces (Lollipop/Socket), Activity/State pseudo-nodes, Signals, Boundaries & Swimlanes.
 */
internal object UmlShapeDrawers {
    private val lifelineDash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
    private val boundaryDash = PathEffect.dashPathEffect(floatArrayOf(9f, 5f), 0f)

    fun DrawScope.drawLifelineShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        activationFill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val headerHeight = min(52f, rect.height * 0.28f).coerceAtLeast(38f)
        val headerRect = Rect(rect.left, rect.top, rect.right, rect.top + headerHeight)

        // Subtle shadow + header box
        drawRoundRect(
            color = Color(0x12000000),
            topLeft = Offset(headerRect.left + 2f, headerRect.top + 2f),
            size = headerRect.size,
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = fill,
            topLeft = headerRect.topLeft,
            size = headerRect.size,
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = headerRect.topLeft,
            size = headerRect.size,
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(strokeWidth),
        )

        val maxW = (headerRect.width - 12f).toInt().coerceAtLeast(24)
        var y = headerRect.top + 6f
        if (element.stereotype.isNotBlank()) {
            val stStyle = TextStyle(fontSize = 9.5.sp, fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.72f))
            val stLayout = textCache.measure(textMeasurer, "<<${element.stereotype}>>", stStyle, maxW)
            drawText(stLayout, topLeft = Offset(headerRect.center.x - stLayout.size.width * 0.5f, y))
            y += stLayout.size.height + 1f
        }
        val titleText = if (element.name.startsWith(":")) element.name else ":${element.name}"
        val tStyle = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        val tLayout = textCache.measure(textMeasurer, titleText, tStyle, maxW)
        drawText(tLayout, topLeft = Offset(headerRect.center.x - tLayout.size.width * 0.5f, y))

        // Underline instance name per UML 2.5 Lifeline notation
        val ulY = (y + tLayout.size.height).coerceAtMost(headerRect.bottom - 3f)
        drawLine(
            color = textColor.copy(alpha = 0.65f),
            start = Offset(headerRect.center.x - tLayout.size.width * 0.5f, ulY),
            end = Offset(headerRect.center.x + tLayout.size.width * 0.5f, ulY),
            strokeWidth = 1f,
        )

        // Vertical dashed stem
        val cx = rect.center.x
        val stemTop = headerRect.bottom
        val stemBottom = rect.bottom
        if (stemBottom > stemTop + 12f) {
            drawLine(
                color = strokeColor.copy(alpha = 0.85f),
                start = Offset(cx, stemTop),
                end = Offset(cx, stemBottom),
                strokeWidth = 1.3f,
                pathEffect = lifelineDash,
            )

            // Execution specification activation bar
            val actTop = stemTop + 20f
            val actBottom = (stemBottom - 22f).coerceAtLeast(actTop + 24f)
            if (actBottom <= stemBottom - 6f) {
                val barRect = Rect(cx - 5.5f, actTop, cx + 5.5f, actBottom)
                drawRect(activationFill, barRect.topLeft, barRect.size)
                drawRect(strokeColor, barRect.topLeft, barRect.size, style = Stroke(1.1f))
            }
        }
    }

    fun DrawScope.drawCombinedFragmentShape(
        rect: Rect,
        element: EaElement,
        frameFill: Color,
        tagFill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        // Semi-transparent frame so lifelines underneath remain clearly visible
        drawRect(frameFill.copy(alpha = 0.42f), rect.topLeft, rect.size)
        drawRect(strokeColor, rect.topLeft, rect.size, style = Stroke(strokeWidth))

        val opText = element.stereotype.ifBlank { "alt" }
        val tagW = min(rect.width * 0.45f, (opText.length * 8f + 26f).coerceAtLeast(48f))
        val tagH = 20f
        val cut = 7f
        val pentagon = Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(rect.left + tagW, rect.top)
            lineTo(rect.left + tagW, rect.top + tagH - cut)
            lineTo(rect.left + tagW - cut, rect.top + tagH)
            lineTo(rect.left, rect.top + tagH)
            close()
        }
        drawPath(pentagon, tagFill)
        drawPath(pentagon, strokeColor, style = Stroke(1.2f))

        val opStyle = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = textColor)
        val opLayout = textCache.measure(textMeasurer, opText, opStyle, (tagW - 10f).toInt().coerceAtLeast(16))
        drawText(opLayout, topLeft = Offset(rect.left + 6f, rect.top + 2f))

        // Guard condition in header
        val guardText = element.note.ifBlank { "[${element.name}]" }
        val guardStyle = TextStyle(fontSize = 10.5.sp, fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.85f))
        val maxGuardW = (rect.width - tagW - 16f).toInt().coerceAtLeast(24)
        val guardLayout = textCache.measure(textMeasurer, guardText, guardStyle, maxGuardW)
        drawText(guardLayout, topLeft = Offset(rect.left + tagW + 8f, rect.top + 3f))

        // Optional else operand divider for "alt"
        if (opText.equals("alt", ignoreCase = true) && rect.height > 90f) {
            val midY = rect.top + rect.height * 0.56f
            drawLine(
                color = strokeColor.copy(alpha = 0.7f),
                start = Offset(rect.left, midY),
                end = Offset(rect.right, midY),
                strokeWidth = 1.1f,
                pathEffect = lifelineDash,
            )
            val elseLayout = textCache.measure(textMeasurer, "[else]", guardStyle, 80)
            drawText(elseLayout, topLeft = Offset(rect.left + 8f, midY + 4f))
        }
    }

    fun DrawScope.drawErTableShape(
        rect: Rect,
        element: EaElement,
        attributes: List<EaAttribute>,
        fill: Color,
        headerBandFill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val headerH = 32f
        val effectiveHeaderH = min(headerH, rect.height)
        val stNorm = element.stereotype.trim().lowercase()
        val isView = stNorm == "view" || stNorm == "vista"
        val isJunction = "junc" in stNorm || "assoc" in stNorm || "bridge" in stNorm

        drawRoundRect(
            color = Color(0x16000000),
            topLeft = Offset(rect.left + 2f, rect.top + 3f),
            size = rect.size,
            cornerRadius = CornerRadius(5f, 5f),
        )
        drawRoundRect(fill, rect.topLeft, rect.size, CornerRadius(5f, 5f))

        // Unified theme header band with square bottom corners where it meets the column compartment
        val bandColor = if (element.backcolor >= 0) fill else headerBandFill
        drawRoundRect(
            color = bandColor,
            topLeft = rect.topLeft,
            size = Size(rect.width, effectiveHeaderH),
            cornerRadius = CornerRadius(5f, 5f),
        )
        if (rect.height > headerH && effectiveHeaderH > 6f) {
            drawRect(
                color = bandColor,
                topLeft = Offset(rect.left, rect.top + effectiveHeaderH - 6f),
                size = Size(rect.width, 6f),
            )
        }

        // Table grid icon + title + semantic tag harmonized with theme strokeColor
        val iconLeft = rect.left + 8f
        val iconTop = rect.top + 9.5f
        val accentInk = strokeColor
        drawRect(accentInk.copy(alpha = 0.85f), Offset(iconLeft, iconTop), Size(13f, 13f), style = Stroke(1.2f))
        drawLine(accentInk, Offset(iconLeft, iconTop + 4.5f), Offset(iconLeft + 13f, iconTop + 4.5f), 1f)
        drawLine(accentInk, Offset(iconLeft + 5f, iconTop + 4.5f), Offset(iconLeft + 5f, iconTop + 13f), 1f)

        val kindTag = when {
            isView -> "VIEW"
            isJunction -> "ASSOC"
            else -> "TABLE"
        }
        val showKindTag = rect.width >= 152f
        val tagReserve = if (showKindTag) 44f else 0f
        if (showKindTag) {
            val tagStyle = TextStyle(fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = accentInk.copy(alpha = 0.8f))
            val tagLayout = textCache.measure(textMeasurer, kindTag, tagStyle, 44)
            drawText(tagLayout, topLeft = Offset(rect.right - tagLayout.size.width - 8f, rect.top + 10.5f))
        }

        val maxW = (rect.width - 34f - tagReserve).toInt().coerceAtLeast(24)
        val tStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textColor)
        val titleLayout = textCache.measure(textMeasurer, element.name, tStyle, maxW)
        drawText(titleLayout, topLeft = Offset(iconLeft + 18f, rect.top + 8f))

        var y = rect.top + headerH + 5f
        val colNameStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = textColor)
        val pkNameStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        val colTypeStyle = TextStyle(fontSize = 10.sp, color = textColor.copy(alpha = 0.66f))

        var renderedCount = 0
        for ((rowIdx, attr) in attributes.withIndex()) {
            val hasMoreAfterThis = rowIdx < attributes.lastIndex
            val reserveBottom = if (hasMoreAfterThis && y + 34f > rect.bottom) 15f else 0f
            if (y + 16f + reserveBottom > rect.bottom) break

            if (rowIdx % 2 == 1) {
                val rowH = min(18f, rect.bottom - y - 2f)
                if (rowH > 6f) {
                    drawRect(
                        color = Color(0x09475569),
                        topLeft = Offset(rect.left + 1.5f, y - 1.5f),
                        size = Size((rect.width - 3f).coerceAtLeast(4f), rowH),
                    )
                }
            }

            val stUpper = attr.stereotype.uppercase()
            val isPk = "PK" in stUpper || (attr.name.equals("id", ignoreCase = true) && attr.pos <= 1 && stUpper.isBlank())
            val isFk = "FK" in stUpper || (attr.name.endsWith("_id", ignoreCase = true) && stUpper.isBlank())
            val isUq = "UQ" in stUpper || "UNIQ" in stUpper
            val badgeLabel = when {
                isPk && isFk -> "PFK"
                isPk -> "PK"
                isFk -> "FK"
                isUq -> "UQ"
                stUpper.isNotBlank() -> stUpper.take(3)
                else -> ""
            }
            val (badgeBg, badgeFg) = when {
                isPk -> Color(0xFFFEF3C7) to Color(0xFF92400E)
                isFk -> Color(0xFFDBEAFE) to Color(0xFF1E40AF)
                isUq -> Color(0xFFF3E8FF) to Color(0xFF6B21A8)
                else -> Color(0xFFE2E8F0) to Color(0xFF334155)
            }
            if (badgeLabel.isNotEmpty()) {
                val badgeW = if (badgeLabel.length >= 3) 24f else 22f
                drawRoundRect(badgeBg, Offset(rect.left + 7f, y + 1f), Size(badgeW, 13f), CornerRadius(3f, 3f))
                val bStyle = TextStyle(fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = badgeFg)
                val bLayout = textCache.measure(textMeasurer, badgeLabel, bStyle, 28)
                drawText(bLayout, topLeft = Offset(rect.left + 7f + (badgeW - bLayout.size.width) * 0.5f, y + 1.5f))
            }

            val colX = rect.left + 35f
            val typeLayout = textCache.measure(textMeasurer, attr.type, colTypeStyle, (rect.width * 0.42f).toInt().coerceAtLeast(24))
            val availColW = (rect.right - colX - typeLayout.size.width - 12f).toInt().coerceAtLeast(24)
            val nullSuffix = if (!attr.allowDuplicates && !isPk) "" else ""
            val nameText = (if (isPk) "${attr.name} *" else attr.name) + nullSuffix
            val cLayout = textCache.measure(textMeasurer, nameText, if (isPk) pkNameStyle else colNameStyle, availColW)
            drawText(cLayout, topLeft = Offset(colX, y))
            drawText(typeLayout, topLeft = Offset(rect.right - typeLayout.size.width - 8f, y + 1f))
            y += cLayout.size.height + 4f
            renderedCount++
        }

        val remaining = attributes.size - renderedCount
        if (remaining > 0 && y + 12f <= rect.bottom) {
            val moreStyle = TextStyle(fontSize = 9.5.sp, fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.58f))
            val moreLayout = textCache.measure(textMeasurer, "+$remaining …", moreStyle, 72)
            drawText(moreLayout, topLeft = Offset(rect.left + 35f, (rect.bottom - moreLayout.size.height - 3f).coerceAtLeast(y - 1f)))
        }

        if (rect.height > headerH) {
            drawLine(strokeColor.copy(alpha = 0.75f), Offset(rect.left, rect.top + headerH), Offset(rect.right, rect.top + headerH), 1.1f)
        }
        drawRoundRect(strokeColor, rect.topLeft, rect.size, CornerRadius(5f, 5f), style = Stroke(strokeWidth))
    }

    fun DrawScope.drawDatabaseCylinderShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        capFill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val capH = min(22f, rect.height * 0.24f).coerceAtLeast(14f)
        val halfCap = capH * 0.5f

        val bodyPath = Path().apply {
            moveTo(rect.left, rect.top + halfCap)
            lineTo(rect.left, rect.bottom - halfCap)
            quadraticTo(rect.center.x, rect.bottom + halfCap, rect.right, rect.bottom - halfCap)
            lineTo(rect.right, rect.top + halfCap)
            close()
        }
        drawPath(bodyPath, fill)
        drawLine(strokeColor, Offset(rect.left, rect.top + halfCap), Offset(rect.left, rect.bottom - halfCap), strokeWidth)
        drawLine(strokeColor, Offset(rect.right, rect.top + halfCap), Offset(rect.right, rect.bottom - halfCap), strokeWidth)

        drawArc(
            color = strokeColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(rect.left, rect.bottom - capH),
            size = Size(rect.width, capH),
            style = Stroke(strokeWidth),
        )

        // Top ellipse cap
        drawOval(if (element.backcolor >= 0) fill else capFill, Offset(rect.left, rect.top), Size(rect.width, capH))
        drawOval(strokeColor, Offset(rect.left, rect.top), Size(rect.width, capH), style = Stroke(strokeWidth))

        val maxW = (rect.width - 16f).toInt().coerceAtLeast(24)
        var y = rect.top + capH + 10f
        if (element.stereotype.isNotBlank()) {
            val stStyle = TextStyle(fontSize = 10.sp, fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.7f))
            val stLayout = textCache.measure(textMeasurer, "<<${element.stereotype}>>", stStyle, maxW)
            drawText(stLayout, topLeft = Offset(rect.center.x - stLayout.size.width * 0.5f, y))
            y += stLayout.size.height + 2f
        }
        val tStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        val tLayout = textCache.measure(textMeasurer, element.name, tStyle, maxW)
        drawText(tLayout, topLeft = Offset(rect.center.x - tLayout.size.width * 0.5f, y))
    }

    fun DrawScope.drawRequirementShape(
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
        drawRoundRect(fill, rect.topLeft, rect.size, CornerRadius(4f, 4f))
        drawRoundRect(strokeColor, rect.topLeft, rect.size, CornerRadius(4f, 4f), style = Stroke(strokeWidth))

        val statusAccent = when (element.status.lowercase()) {
            "approved", "validated" -> Color(0xFF10B981)
            "implemented" -> Color(0xFF0078D4)
            "mandatory", "high" -> Color(0xFFEF4444)
            else -> Color(0xFFF59E0B)
        }
        drawRoundRect(
            color = statusAccent,
            topLeft = Offset(rect.left + 1f, rect.top + 1f),
            size = Size(5f, (rect.height - 2f).coerceAtLeast(8f)),
            cornerRadius = CornerRadius(3f, 3f),
        )

        val maxW = (rect.width - 20f).toInt().coerceAtLeast(24)
        val stereo = element.stereotype.ifBlank { "requirement" }
        val stStyle = TextStyle(fontSize = 10.sp, fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.72f))
        val stLayout = textCache.measure(textMeasurer, "<<$stereo>> [${element.status}]", stStyle, maxW)
        drawText(stLayout, topLeft = Offset(rect.left + 12f, rect.top + 6f))

        val tStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        val tLayout = textCache.measure(textMeasurer, element.name, tStyle, maxW)
        drawText(tLayout, topLeft = Offset(rect.left + 12f, rect.top + 22f))

        if (rect.height > 54f) {
            drawLine(Color(0xFFD5DCE6), Offset(rect.left + 6f, rect.top + 42f), Offset(rect.right, rect.top + 42f), 1f)
            val bodyText = element.note.ifBlank { "ID: REQ-${element.objectId} • v${element.version}" }
            val bStyle = TextStyle(fontSize = 10.5.sp, color = textColor.copy(alpha = 0.85f))
            val availLines = ((rect.height - 50f) / 14f).toInt().coerceIn(1, 5)
            val bLayout = textCache.measure(textMeasurer, bodyText, bStyle, maxW, maxLines = availLines)
            drawText(bLayout, topLeft = Offset(rect.left + 12f, rect.top + 47f))
        }
    }

    fun DrawScope.drawArtifactShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRect(fill, rect.topLeft, rect.size)
        drawRect(strokeColor, rect.topLeft, rect.size, style = Stroke(strokeWidth))

        // Document page icon in top-right
        val docW = 14f
        val docH = 18f
        val dx = rect.right - docW - 8f
        val dy = rect.top + 8f
        val fold = 5f
        val p = Path().apply {
            moveTo(dx, dy)
            lineTo(dx + docW - fold, dy)
            lineTo(dx + docW, dy + fold)
            lineTo(dx + docW, dy + docH)
            lineTo(dx, dy + docH)
            close()
        }
        drawPath(p, Color.White)
        drawPath(p, strokeColor, style = Stroke(1.1f))
        drawLine(strokeColor, Offset(dx + docW - fold, dy), Offset(dx + docW - fold, dy + fold), 1f)
        drawLine(strokeColor, Offset(dx + docW - fold, dy + fold), Offset(dx + docW, dy + fold), 1f)

        val maxW = (rect.width - 34f).toInt().coerceAtLeast(24)
        val stStyle = TextStyle(fontSize = 10.sp, fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.7f))
        val stLayout = textCache.measure(textMeasurer, "<<artifact>>", stStyle, maxW)
        drawText(stLayout, topLeft = Offset(rect.left + 10f, rect.top + 10f))

        val tStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        val tLayout = textCache.measure(textMeasurer, element.name, tStyle, maxW)
        drawText(tLayout, topLeft = Offset(rect.left + 10f, rect.top + 28f))
    }

    fun DrawScope.drawBoundaryOrSwimlaneShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        headerBandFill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val isSwimlane = element.objectType == "Swimlane"
        val maxW = (rect.width - 20f).toInt().coerceAtLeast(24)
        val effectiveBand = if (element.backcolor >= 0) fill else headerBandFill
        if (isSwimlane) {
            drawRect(fill.copy(alpha = 0.55f), rect.topLeft, rect.size)
            drawRect(effectiveBand, rect.topLeft, Size(rect.width, min(28f, rect.height)))
            drawRect(strokeColor, rect.topLeft, rect.size, style = Stroke(strokeWidth))
            if (rect.height > 28f) {
                drawLine(strokeColor, Offset(rect.left, rect.top + 28f), Offset(rect.right, rect.top + 28f), strokeWidth)
            }
            val label = if (element.stereotype.isNotBlank()) "«${element.stereotype}» ${element.name}" else element.name
            val tStyle = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            val tLayout = textCache.measure(textMeasurer, label, tStyle, maxW)
            drawText(tLayout, topLeft = Offset(rect.center.x - tLayout.size.width * 0.5f, rect.top + 6f))
        } else {
            val stLower = element.stereotype.trim().lowercase()
            val isDashedZone = stLower in setOf("context", "vpc", "subnet", "zone", "cloud", "enterprise")
            val corner = CornerRadius(4f, 4f)

            // Subtle shadow + crisp subject container interior so enclosed Use Cases stand out
            drawRoundRect(
                color = Color(0x0E0F172A),
                topLeft = Offset(rect.left + 2f, rect.top + 3f),
                size = rect.size,
                cornerRadius = corner,
            )
            drawRoundRect(
                color = fill.copy(alpha = if (isDashedZone) 0.55f else 0.92f),
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = corner,
            )

            // Top subject title band
            val headerH = min(28f, rect.height)
            drawRoundRect(
                color = effectiveBand,
                topLeft = rect.topLeft,
                size = Size(rect.width, headerH),
                cornerRadius = corner,
            )
            if (rect.height > headerH + 4f) {
                drawLine(
                    color = strokeColor.copy(alpha = 0.28f),
                    start = Offset(rect.left, rect.top + headerH),
                    end = Offset(rect.right, rect.top + headerH),
                    strokeWidth = 1f,
                )
            }

            // Solid UML 2.5 System / Subject Boundary border (or dashed for cloud/context zones)
            drawRoundRect(
                color = strokeColor,
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = corner,
                style = Stroke(
                    width = kotlin.math.max(1.6f, strokeWidth),
                    pathEffect = if (isDashedZone) boundaryDash else null,
                ),
            )

            val showStereo = element.stereotype.isNotBlank() && stLower !in setOf("system", "subject")
            val label = if (showStereo) "«${element.stereotype}» ${element.name}" else element.name
            val tStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textColor)
            val tLayout = textCache.measure(textMeasurer, label, tStyle, maxW)
            drawText(
                tLayout,
                topLeft = Offset(rect.center.x - tLayout.size.width * 0.5f, rect.top + 6f),
            )
        }
    }

    fun DrawScope.drawInterfaceLollipopOrSocket(
        rect: Rect,
        element: EaElement,
        isSocket: Boolean,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val r = min(rect.width, rect.height) * 0.24f
        val cy = rect.top + r + 8f
        val cx = rect.center.x
        if (isSocket) {
            drawArc(
                color = strokeColor,
                startAngle = 30f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(strokeWidth + 0.4f),
            )
        } else {
            drawCircle(Color.White, radius = r, center = Offset(cx, cy))
            drawCircle(strokeColor, radius = r, center = Offset(cx, cy), style = Stroke(strokeWidth + 0.3f))
        }
        val tStyle = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = textColor)
        val tLayout = textCache.measure(textMeasurer, element.name, tStyle, rect.width.toInt().coerceAtLeast(48))
        drawText(tLayout, topLeft = Offset(cx - tLayout.size.width * 0.5f, rect.bottom - tLayout.size.height))
    }

    fun DrawScope.drawStatePseudoNode(rect: Rect, objectType: String, strokeColor: Color) {
        val r = min(rect.width, rect.height) * 0.38f
        val c = rect.center
        when (objectType) {
            "FinalState" -> {
                drawCircle(Color.White, radius = r, center = c)
                drawCircle(strokeColor, radius = r, center = c, style = Stroke(1.8f))
                drawCircle(strokeColor, radius = r * 0.58f, center = c)
            }
            "FlowFinal" -> {
                drawCircle(Color.White, radius = r, center = c)
                drawCircle(strokeColor, radius = r, center = c, style = Stroke(1.8f))
                val d = r * 0.68f
                drawLine(strokeColor, Offset(c.x - d, c.y - d), Offset(c.x + d, c.y + d), 1.6f)
                drawLine(strokeColor, Offset(c.x - d, c.y + d), Offset(c.x + d, c.y - d), 1.6f)
            }
            else -> {
                drawCircle(strokeColor, radius = r, center = c)
            }
        }
    }

    fun DrawScope.drawForkJoinBar(rect: Rect, strokeColor: Color) {
        drawRoundRect(
            color = strokeColor,
            topLeft = rect.topLeft,
            size = Size(rect.width.coerceAtLeast(10f), rect.height.coerceAtLeast(8f)),
            cornerRadius = CornerRadius(3f, 3f),
        )
    }

    fun DrawScope.drawSignalShape(
        rect: Rect,
        element: EaElement,
        isSend: Boolean,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val notch = min(18f, rect.width * 0.22f)
        val path = Path().apply {
            if (isSend) {
                moveTo(rect.left, rect.top)
                lineTo(rect.right - notch, rect.top)
                lineTo(rect.right, rect.center.y)
                lineTo(rect.right - notch, rect.bottom)
                lineTo(rect.left, rect.bottom)
            } else {
                moveTo(rect.left, rect.top)
                lineTo(rect.right, rect.top)
                lineTo(rect.right, rect.bottom)
                lineTo(rect.left, rect.bottom)
                lineTo(rect.left + notch, rect.center.y)
            }
            close()
        }
        drawPath(path, fill)
        drawPath(path, strokeColor, style = Stroke(strokeWidth))
        val tStyle = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = textColor)
        val maxW = (rect.width - notch - 14f).toInt().coerceAtLeast(24)
        val layout = textCache.measure(textMeasurer, element.name, tStyle, maxW)
        val textX = if (isSend) rect.left + 10f else rect.left + notch + 8f
        drawText(layout, topLeft = Offset(textX, rect.center.y - layout.size.height * 0.5f))
    }

    fun DrawScope.drawRoundedStateWithCompartments(
        rect: Rect,
        element: EaElement,
        operations: List<EaOperation>,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRoundRect(Color(0x12000000), Offset(rect.left + 2f, rect.top + 2f), rect.size, CornerRadius(14f, 14f))
        drawRoundRect(fill, rect.topLeft, rect.size, CornerRadius(14f, 14f))
        drawRoundRect(strokeColor, rect.topLeft, rect.size, CornerRadius(14f, 14f), style = Stroke(strokeWidth))

        val maxW = (rect.width - 18f).toInt().coerceAtLeast(24)
        val tStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        val layout = textCache.measure(textMeasurer, element.name, tStyle, maxW)

        val hasBehaviors = element.objectType == "State" && (operations.isNotEmpty() || element.note.isNotBlank())
        if (!hasBehaviors || rect.height < 68f) {
            drawText(
                layout,
                topLeft = Offset(rect.center.x - layout.size.width * 0.5f, rect.center.y - layout.size.height * 0.5f),
            )
            return
        }

        drawText(layout, topLeft = Offset(rect.center.x - layout.size.width * 0.5f, rect.top + 8f))
        val divY = rect.top + 30f
        drawLine(strokeColor.copy(alpha = 0.45f), Offset(rect.left, divY), Offset(rect.right, divY), 1f)

        var y = divY + 5f
        val bStyle = TextStyle(fontSize = 10.5.sp, color = textColor.copy(alpha = 0.85f))
        if (operations.isNotEmpty()) {
            for (op in operations) {
                if (y + 14f > rect.bottom) break
                val prefix = op.stereotype.ifBlank { "do" }
                val opLayout = textCache.measure(textMeasurer, "$prefix / ${op.name}()", bStyle, maxW)
                drawText(opLayout, topLeft = Offset(rect.left + 9f, y))
                y += opLayout.size.height + 2f
            }
        } else if (element.note.isNotBlank()) {
            val nLayout = textCache.measure(textMeasurer, element.note, bStyle, maxW)
            drawText(nLayout, topLeft = Offset(rect.left + 9f, y))
        }
    }

    /**
     * Draws Crow's Foot ER relationship endings (`1`, `0..1`, `1..*`, `0..*`).
     */
    fun DrawScope.drawCrowsFootHead(
        tip: Offset,
        angle: Float,
        cardinality: String,
        color: Color,
    ) {
        val dirX = cos(angle)
        val dirY = sin(angle)
        val perpX = -dirY
        val perpY = dirX

        val isMany = "*" in cardinality || "N" in cardinality.uppercase() || "M" in cardinality.uppercase()
        val isZero = "0" in cardinality

        if (isMany) {
            val forkBack = Offset(tip.x - dirX * 11f, tip.y - dirY * 11f)
            val wing1 = Offset(tip.x + perpX * 6.5f, tip.y + perpY * 6.5f)
            val wing2 = Offset(tip.x - perpX * 6.5f, tip.y - perpY * 6.5f)
            drawLine(color, forkBack, wing1, 1.6f)
            drawLine(color, forkBack, wing2, 1.6f)
            if (isZero) {
                val ringCenter = Offset(tip.x - dirX * 16f, tip.y - dirY * 16f)
                drawCircle(Color.White, radius = 3.8f, center = ringCenter)
                drawCircle(color, radius = 3.8f, center = ringCenter, style = Stroke(1.4f))
            } else {
                val barPt = Offset(tip.x - dirX * 14f, tip.y - dirY * 14f)
                drawLine(color, Offset(barPt.x - perpX * 5.5f, barPt.y - perpY * 5.5f), Offset(barPt.x + perpX * 5.5f, barPt.y + perpY * 5.5f), 1.6f)
            }
        } else {
            // One ('1' or '0..1')
            val bar1 = Offset(tip.x - dirX * 7f, tip.y - dirY * 7f)
            drawLine(color, Offset(bar1.x - perpX * 5.5f, bar1.y - perpY * 5.5f), Offset(bar1.x + perpX * 5.5f, bar1.y + perpY * 5.5f), 1.6f)
            if (isZero) {
                val ringCenter = Offset(tip.x - dirX * 14.5f, tip.y - dirY * 14.5f)
                drawCircle(Color.White, radius = 3.8f, center = ringCenter)
                drawCircle(color, radius = 3.8f, center = ringCenter, style = Stroke(1.4f))
            } else {
                val bar2 = Offset(tip.x - dirX * 12f, tip.y - dirY * 12f)
                drawLine(color, Offset(bar2.x - perpX * 5.5f, bar2.y - perpY * 5.5f), Offset(bar2.x + perpX * 5.5f, bar2.y + perpY * 5.5f), 1.6f)
            }
        }
    }
}
