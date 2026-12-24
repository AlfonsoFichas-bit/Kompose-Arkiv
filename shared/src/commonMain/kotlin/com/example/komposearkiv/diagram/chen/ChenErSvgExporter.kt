package com.example.komposearkiv.diagram.chen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.theme.DiagramThemePalette
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Modular W3C SVG 1.1 vector emitter for Conceptual Chen ER shapes and connectors.
 * Keeps `DiagramSvgExporter` focused while ensuring 100% visual parity in SVG exports.
 */
object ChenErSvgExporter {

    fun appendNodeSvg(
        sb: StringBuilder,
        el: EaElement,
        x: Int,
        y: Int,
        w: Int,
        h: Int,
        fontScale: Float = 1f,
        subtypeCenters: List<Offset> = emptyList(),
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val strokeW = max(1.5f, el.borderWidth.coerceIn(1, 5) * 1.25f)
        when (el.objectType) {
            ChenErGeometry.OBJ_CHEN_ENTITY -> {
                val fill = palette.resolveNodeFillHex(ChenErGeometry.OBJ_CHEN_ENTITY, el.backcolor)
                val stroke = palette.resolveBorderHex(el.bordercolor)
                val textHex = palette.resolveTextHex(el.fontcolor)
                val fs = scaledPx(13.5f, fontScale)
                sb.appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" fill="$fill" stroke="$stroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                if (ChenErGeometry.isWeakEntity(el.stereotype) && w > 16 && h > 16) {
                    sb.appendLine("""  <rect x="${x + 4}" y="${y + 4}" width="${w - 8}" height="${h - 8}" fill="none" stroke="$stroke" stroke-width="1.2" />""")
                }
                sb.appendLine("""  <text x="${x + w / 2}" y="${y + h / 2 + 5}" text-anchor="middle" font-size="$fs" font-weight="500" fill="$textHex">${escapeXml(el.name)}</text>""")
            }

            ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> {
                val fill = palette.resolveNodeFillHex(ChenErGeometry.OBJ_CHEN_RELATIONSHIP, el.backcolor)
                val stroke = palette.resolveBorderHex(el.bordercolor)
                val textHex = palette.resolveTextHex(el.fontcolor)
                val cx = x + w / 2
                val cy = y + h / 2
                val verbFs = scaledPx(13f, fontScale)
                val ratioFs = scaledPx(12f, fontScale)
                sb.appendLine("""  <polygon points="$cx,$y ${x + w},$cy $cx,${y + h} $x,$cy" fill="$fill" stroke="$stroke" stroke-width="$strokeW" />""")
                if (ChenErGeometry.isIdentifyingRelationship(el.alias) && w > 24 && h > 20) {
                    sb.appendLine("""  <polygon points="$cx,${y + 4} ${x + w - 5},$cy $cx,${y + h - 4} ${x + 5},$cy" fill="none" stroke="$stroke" stroke-width="1.15" />""")
                }
                sb.appendLine("""  <text x="$cx" y="${cy + 4}" text-anchor="middle" font-size="$verbFs" fill="$textHex">${escapeXml(el.name)}</text>""")
                val ratio = el.stereotype.ifBlank { el.multiplicity }.trim()
                if (ratio.isNotEmpty()) {
                    sb.appendLine("""  <text x="$cx" y="${y - 6}" text-anchor="middle" font-size="$ratioFs" font-weight="700" fill="${palette.chenRatioAccentHex}">${escapeXml(ratio)}</text>""")
                }
            }

            ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> {
                val fill = palette.resolveNodeFillHex(ChenErGeometry.OBJ_CHEN_SPECIALIZATION, el.backcolor)
                val stroke = palette.resolveBorderHex(el.bordercolor)
                val textHex = palette.resolveTextHex(el.fontcolor)
                val cx = x + w / 2
                val rect = Rect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat())

                sb.appendLine("""  <polygon points="$x,$y ${x + w},$y $cx,${y + h}" fill="$fill" stroke="$stroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")

                if (ChenErGeometry.isSpecializationDisjointArc(el.stereotype)) {
                    val arc = ChenErGeometry.computeSpecializationArc(rect, subtypeCenters)
                    val startRad = arc.startAngleDeg * (PI / 180.0)
                    val endRad = (arc.startAngleDeg + arc.sweepAngleDeg) * (PI / 180.0)
                    val sx = fmt1(arc.center.x + (arc.radiusX * cos(startRad)).toFloat())
                    val sy = fmt1(arc.center.y + (arc.radiusY * sin(startRad)).toFloat())
                    val ex = fmt1(arc.center.x + (arc.radiusX * cos(endRad)).toFloat())
                    val ey = fmt1(arc.center.y + (arc.radiusY * sin(endRad)).toFloat())
                    val rx = fmt1(arc.radiusX)
                    val ry = fmt1(arc.radiusY)
                    val largeArc = if (arc.sweepAngleDeg > 180f) 1 else 0
                    sb.appendLine("""  <path d="M $sx $sy A $rx $ry 0 $largeArc 1 $ex $ey" fill="none" stroke="$stroke" stroke-width="1.5" stroke-linecap="round" />""")
                }

                val discrimLabel = el.name.trim()
                if (discrimLabel.isNotEmpty()) {
                    val (stemStart, circleCenter) = ChenErGeometry.specializationDiscriminatorAntenna(rect)
                    val r = ChenErGeometry.CHEN_ATTR_CIRCLE_RADIUS.roundToInt()
                    val cxi = circleCenter.x.roundToInt()
                    val cyi = circleCenter.y.roundToInt()
                    val lineEndX = max(stemStart.x.roundToInt(), cxi - r)
                    sb.appendLine("""  <line x1="${stemStart.x.roundToInt()}" y1="$cyi" x2="$lineEndX" y2="$cyi" stroke="$stroke" stroke-width="1.45" stroke-linecap="round" />""")
                    sb.appendLine("""  <circle cx="$cxi" cy="$cyi" r="$r" fill="${palette.chenAttributeHollowFillHex}" stroke="$stroke" stroke-width="1.5" />""")
                    val fs = scaledPx(12f, fontScale)
                    val pillW = max(28, (discrimLabel.length * 6.8f * fontScale).roundToInt() + 8)
                    val pillH = max(14, (14f * fontScale).roundToInt())
                    val labelBaselineY = cyi - r - 4
                    sb.appendLine("""  <rect x="${cxi - pillW / 2}" y="${labelBaselineY - pillH + 3}" width="$pillW" height="$pillH" rx="2" fill="#FFFFFF" fill-opacity="0.94" />""")
                    sb.appendLine("""  <text x="$cxi" y="$labelBaselineY" text-anchor="middle" font-size="$fs" fill="$textHex">${escapeXml(discrimLabel)}</text>""")
                }
            }

            ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> {
                val cx = x + w / 2
                val cy = y + h / 2
                val r = ChenErGeometry.CHEN_ATTR_CIRCLE_RADIUS.roundToInt()
                val ink = palette.resolveBorderHex(el.bordercolor)
                val textHex = palette.resolveTextHex(el.fontcolor)
                val isFkKey = ChenErGeometry.isFilledFkOrKeyAttribute(el.stereotype)
                val isPk = ChenErGeometry.isPrimaryKeyAttribute(el.stereotype)
                if (isFkKey) {
                    sb.appendLine("""  <circle cx="$cx" cy="$cy" r="$r" fill="$ink" stroke="$ink" stroke-width="1.45" />""")
                } else {
                    val hollowFill = palette.resolveNodeFillHex(ChenErGeometry.OBJ_CHEN_ATTRIBUTE, el.backcolor)
                    sb.appendLine("""  <circle cx="$cx" cy="$cy" r="$r" fill="$hollowFill" stroke="$ink" stroke-width="1.5" />""")
                }
                if (el.name.isNotBlank()) {
                    val fs = scaledPx(12f, fontScale)
                    val pillW = max(30, (el.name.length * 6.8f * fontScale).roundToInt() + 8)
                    val pillH = max(14, (14f * fontScale).roundToInt())
                    val labelBaselineY = cy - r - 4
                    val weightAttr = if (isPk) """ font-weight="600" text-decoration="underline"""" else ""
                    sb.appendLine("""  <rect x="${cx - pillW / 2}" y="${labelBaselineY - pillH + 3}" width="$pillW" height="$pillH" rx="2" fill="#FFFFFF" fill-opacity="0.94" />""")
                    sb.appendLine("""  <text x="$cx" y="$labelBaselineY" text-anchor="middle" font-size="$fs"$weightAttr fill="$textHex">${escapeXml(el.name)}</text>""")
                }
            }
        }
    }

    fun appendConnectorSvg(
        sb: StringBuilder,
        conn: EaConnector,
        srcRect: Rect,
        dstRect: Rect,
        srcType: String?,
        dstType: String?,
        routingMode: ConnectorRoutingMode,
        fontScale: Float = 1f,
        srcElement: EaElement? = null,
        dstElement: EaElement? = null,
        parallelSpec: com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec =
            com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec.SINGLE,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val pts = ChenErGeometry.computeWaypoints(
            sourceRect = srcRect,
            targetRect = dstRect,
            sourceType = srcType,
            targetType = dstType,
            connector = conn,
            mode = routingMode,
            parallelSpec = parallelSpec,
        )
        if (pts.size < 2) return

        val strokeHex = palette.resolveConnectorHex(conn.lineColor)
        val isAntenna = conn.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
            srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
            dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
        val isSpecHierarchy = conn.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK ||
            srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
            dstType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION

        val isTotalSupertypeLink = if (isSpecHierarchy && pts.size == 2) {
            val specEl = when {
                srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> srcElement
                dstType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> dstElement
                else -> null
            }
            val specRect = if (srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION) srcRect else dstRect
            val entityRect = if (srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION) dstRect else srcRect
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
            sb.appendLine("""  <line x1="${fmt1(a.x - nx)}" y1="${fmt1(a.y - ny)}" x2="${fmt1(b.x - nx)}" y2="${fmt1(b.y - ny)}" stroke="$strokeHex" stroke-width="1.4" stroke-linecap="round" />""")
            sb.appendLine("""  <line x1="${fmt1(a.x + nx)}" y1="${fmt1(a.y + ny)}" x2="${fmt1(b.x + nx)}" y2="${fmt1(b.y + ny)}" stroke="$strokeHex" stroke-width="1.4" stroke-linecap="round" />""")
        } else {
            val pointsAttr = pts.joinToString(" ") { "${it.x.roundToInt()},${it.y.roundToInt()}" }
            val sw = when {
                isAntenna -> "1.45"
                isSpecHierarchy -> "1.55"
                else -> "1.65"
            }
            sb.appendLine("""  <polyline points="$pointsAttr" fill="none" stroke="$strokeHex" stroke-width="$sw" stroke-linecap="round" />""")
        }
        if (isAntenna) return

        val roleText = conn.name.trim()
        if (roleText.isNotEmpty()) {
            val midIdx = pts.size / 2
            val midX = ((pts[midIdx - 1].x + pts[midIdx].x) * 0.5f).roundToInt()
            val midY = ((pts[midIdx - 1].y + pts[midIdx].y) * 0.5f).roundToInt()
            val roleFs = scaledPx(12f, fontScale)
            val pillW = max(36, (roleText.length * 7.2f * fontScale).roundToInt() + 10)
            sb.appendLine("""  <rect x="${midX - pillW / 2}" y="${midY - 19}" width="$pillW" height="15" rx="3" fill="#FFFFFF" fill-opacity="0.92" />""")
            sb.appendLine("""  <text x="$midX" y="${midY - 7}" text-anchor="middle" font-size="$roleFs" font-weight="700" fill="${palette.chenRoleAccentHex}">${escapeXml(roleText)}</text>""")
        }

        if (isSpecHierarchy) return

        val startPt = pts.first()
        val secondPt = pts[1]
        val prevPt = pts[pts.size - 2]
        val tipPt = pts.last()
        val endAngle = atan2(tipPt.y - prevPt.y, tipPt.x - prevPt.x)

        val cardText = conn.destCard.ifBlank { conn.sourceCard }.trim()
        if (cardText.isNotEmpty()) {
            val cardFs = scaledPx(11.5f, fontScale)
            val entityAtStart = srcType == ChenErGeometry.OBJ_CHEN_ENTITY && dstType != ChenErGeometry.OBJ_CHEN_ENTITY
            val (cx, cy) = if (entityAtStart) {
                val a = atan2(secondPt.y - startPt.y, secondPt.x - startPt.x)
                (startPt.x + cos(a) * 32f).roundToInt() to (startPt.y + sin(a) * 18f + 17f).roundToInt()
            } else {
                (tipPt.x - cos(endAngle) * 32f).roundToInt() to (tipPt.y - sin(endAngle) * 18f + 17f).roundToInt()
            }
            sb.appendLine("""  <text x="$cx" y="$cy" text-anchor="middle" font-size="$cardFs" fill="${palette.secondaryTextHex}">${escapeXml(cardText)}</text>""")
        }
    }

    private fun fmt1(value: Float): String {
        val v = (value * 10f).roundToInt() / 10f
        return if (v == v.roundToInt().toFloat()) v.roundToInt().toString() else v.toString()
    }

    private fun scaledPx(basePx: Float, scale: Float): String {
        val v = (basePx * scale * 10f).roundToInt() / 10f
        return if (v == v.roundToInt().toFloat()) v.roundToInt().toString() else v.toString()
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
