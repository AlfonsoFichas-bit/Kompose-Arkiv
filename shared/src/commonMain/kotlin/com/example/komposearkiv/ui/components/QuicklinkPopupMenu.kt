package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.roundToInt

/**
 * Distinct vector connector line/arrowhead glyphs displayed beside each Quick Linker option
 * so users can immediately distinguish notation semantics (e.g. Synchronous filled-arrow vs.
 * Asynchronous open-arrow vs. Return dashed-arrow vs. Create message, Hollow vs. Filled diamond,
 * Solid Generalization vs. Dashed Realization, Crow's Foot 1:N / 0..N / 1:1 / M:N, and
 * undirected Chen ER participation / antenna / specialization lines).
 */
enum class QuicklinkConnectorGlyphKind {
    SyncMessage,
    AsyncMessage,
    ReturnMessage,
    CreateMessage,
    UndirectedLine,
    DirectedStickArrow,
    ObjectFlowArrow,
    AggregationHollowDiamond,
    CompositionFilledDiamond,
    GeneralizationHollowTriangle,
    RealisationDashedTriangle,
    DependencyDashedStick,
    AssemblyBallSocket,
    NestingCrossCircle,
    NoteDottedLink,
    ErOneToMany,
    ErZeroToMany,
    ErOneToOne,
    ErManyToMany,
    ChenUndirectedLink,
    ChenAntennaHollow,
    ChenAntennaFilled,
    ChenSpecializationBranch,
}

fun resolveQuicklinkGlyphKind(suggestion: QuicklinkSuggestion): QuicklinkConnectorGlyphKind =
    when (suggestion.connectorType) {
        "Sequence" -> if (suggestion.stereotype.equals("create", ignoreCase = true)) {
            QuicklinkConnectorGlyphKind.CreateMessage
        } else {
            QuicklinkConnectorGlyphKind.SyncMessage
        }
        "AsyncMessage" -> QuicklinkConnectorGlyphKind.AsyncMessage
        "ReturnMessage" -> QuicklinkConnectorGlyphKind.ReturnMessage
        "Association", "CommunicationPath" -> QuicklinkConnectorGlyphKind.UndirectedLine
        "ControlFlow", "StateFlow", "Delegate" -> QuicklinkConnectorGlyphKind.DirectedStickArrow
        "ObjectFlow" -> QuicklinkConnectorGlyphKind.ObjectFlowArrow
        "Aggregation" -> QuicklinkConnectorGlyphKind.AggregationHollowDiamond
        "Composition" -> QuicklinkConnectorGlyphKind.CompositionFilledDiamond
        "Generalization" -> QuicklinkConnectorGlyphKind.GeneralizationHollowTriangle
        "Realisation", "Realization" -> QuicklinkConnectorGlyphKind.RealisationDashedTriangle
        "Dependency", "Include", "Extend", "Abstraction", "Deployment" ->
            QuicklinkConnectorGlyphKind.DependencyDashedStick
        "Assembly" -> QuicklinkConnectorGlyphKind.AssemblyBallSocket
        "Nesting" -> QuicklinkConnectorGlyphKind.NestingCrossCircle
        "NoteLink" -> QuicklinkConnectorGlyphKind.NoteDottedLink
        "EROneToMany" -> QuicklinkConnectorGlyphKind.ErOneToMany
        "ERZeroToMany" -> QuicklinkConnectorGlyphKind.ErZeroToMany
        "EROneToOne" -> QuicklinkConnectorGlyphKind.ErOneToOne
        "ERManyToMany" -> QuicklinkConnectorGlyphKind.ErManyToMany
        ChenErGeometry.CONN_CHEN_LINK -> QuicklinkConnectorGlyphKind.ChenUndirectedLink
        ChenErGeometry.CONN_CHEN_ATTR_LINK -> if (ChenErGeometry.isFilledFkOrKeyAttribute(suggestion.stereotype)) {
            QuicklinkConnectorGlyphKind.ChenAntennaFilled
        } else {
            QuicklinkConnectorGlyphKind.ChenAntennaHollow
        }
        ChenErGeometry.CONN_CHEN_SPEC_LINK -> QuicklinkConnectorGlyphKind.ChenSpecializationBranch
        else -> QuicklinkConnectorGlyphKind.DirectedStickArrow
    }

@Composable
fun QuicklinkPopupMenu(
    dropScreenPos: Offset,
    isConnectingExistingTarget: Boolean,
    targetElementName: String?,
    suggestions: List<QuicklinkSuggestion>,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    onSelectSuggestion: (QuicklinkSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val estimatedMenuWidthPx = with(density) { 276.dp.toPx() }
    val estimatedMenuHeightPx = with(density) { (40 + suggestions.size * 30).dp.toPx() }
    val marginPx = with(density) { 8.dp.toPx() }

    val clampedX = if (canvasWidthPx > estimatedMenuWidthPx + marginPx * 2f) {
        dropScreenPos.x.coerceIn(marginPx, canvasWidthPx - estimatedMenuWidthPx - marginPx)
    } else {
        dropScreenPos.x.coerceAtLeast(marginPx)
    }
    val clampedY = if (canvasHeightPx > estimatedMenuHeightPx + marginPx * 2f) {
        dropScreenPos.y.coerceIn(marginPx, canvasHeightPx - estimatedMenuHeightPx - marginPx)
    } else {
        dropScreenPos.y.coerceAtLeast(marginPx)
    }

    Surface(
        modifier = modifier
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .width(IntrinsicSize.Max)
            .widthIn(min = 236.dp, max = 300.dp),
        shape = RoundedCornerShape(7.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        shadowElevation = 5.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isConnectingExistingTarget) {
                        str("canvas_quicklink_connect")
                    } else {
                        str("canvas_quicklink_create")
                    },
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextMuted,
                    maxLines = 1,
                )
                if (isConnectingExistingTarget && !targetElementName.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(ArkivColors.SelectionBlueSubtle)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = targetElementName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ArkivColors.AccentBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            HorizontalDivider(
                color = ArkivColors.PaneBorder.copy(alpha = 0.65f),
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 2.dp),
            )

            suggestions.forEach { suggestion ->
                val glyphKind = resolveQuicklinkGlyphKind(suggestion)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onSelectSuggestion(suggestion) }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFF1F5F9)),
                        contentAlignment = Alignment.Center,
                    ) {
                        QuicklinkConnectorGlyph(
                            kind = glyphKind,
                            tint = ArkivColors.TitleBlue,
                            modifier = Modifier.size(width = 22.dp, height = 13.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = suggestion.label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ArkivColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun QuicklinkConnectorGlyph(
    kind: QuicklinkConnectorGlyphKind,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.50f
        val sw = (h * 0.125f).coerceAtLeast(1.35f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.16f, w * 0.11f), 0f)
        val dotEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.08f, w * 0.10f), 0f)
        val xStart = w * 0.06f
        val xEnd = w * 0.94f

        fun drawOpenStickTip(tipX: Float, wingDx: Float = w * 0.20f, wingDy: Float = h * 0.27f) {
            drawLine(tint, Offset(tipX, cy), Offset(tipX - wingDx, cy - wingDy), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(tipX, cy), Offset(tipX - wingDx, cy + wingDy), strokeWidth = sw, cap = StrokeCap.Round)
        }

        fun drawFilledTriangleTip(tipX: Float, triLen: Float = w * 0.24f, halfH: Float = h * 0.29f) {
            val tri = Path().apply {
                moveTo(tipX, cy)
                lineTo(tipX - triLen, cy - halfH)
                lineTo(tipX - triLen, cy + halfH)
                close()
            }
            drawPath(tri, tint, style = Fill)
        }

        fun drawHollowTriangleTip(tipX: Float, triLen: Float = w * 0.25f, halfH: Float = h * 0.30f) {
            val tri = Path().apply {
                moveTo(tipX, cy)
                lineTo(tipX - triLen, cy - halfH)
                lineTo(tipX - triLen, cy + halfH)
                close()
            }
            drawPath(tri, Color.White, style = Fill)
            drawPath(tri, tint, style = stroke)
        }

        when (kind) {
            QuicklinkConnectorGlyphKind.SyncMessage -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd - w * 0.20f, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawFilledTriangleTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.AsyncMessage -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawOpenStickTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.ReturnMessage -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, pathEffect = dashEffect, cap = StrokeCap.Round)
                drawOpenStickTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.CreateMessage -> {
                val boxW = w * 0.22f
                val boxH = h * 0.46f
                val tipX = xEnd - boxW - w * 0.03f
                drawLine(tint, Offset(xStart, cy), Offset(tipX, cy), strokeWidth = sw, pathEffect = dashEffect, cap = StrokeCap.Round)
                drawOpenStickTip(tipX, wingDx = w * 0.16f, wingDy = h * 0.22f)
                drawRect(
                    color = tint,
                    topLeft = Offset(xEnd - boxW, cy - boxH * 0.5f),
                    size = Size(boxW, boxH),
                    style = stroke,
                )
            }

            QuicklinkConnectorGlyphKind.UndirectedLine -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
            }

            QuicklinkConnectorGlyphKind.DirectedStickArrow -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawOpenStickTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.ObjectFlowArrow -> {
                val boxW = w * 0.24f
                val boxH = h * 0.44f
                val bx = w * 0.44f - boxW * 0.5f
                drawLine(tint, Offset(xStart, cy), Offset(bx, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawRect(Color.White, Offset(bx, cy - boxH * 0.5f), Size(boxW, boxH))
                drawRect(tint, Offset(bx, cy - boxH * 0.5f), Size(boxW, boxH), style = stroke)
                drawLine(tint, Offset(bx + boxW, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawOpenStickTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.AggregationHollowDiamond -> {
                val dLen = w * 0.30f
                val dHalfH = h * 0.27f
                val d = Path().apply {
                    moveTo(xStart, cy)
                    lineTo(xStart + dLen * 0.5f, cy - dHalfH)
                    lineTo(xStart + dLen, cy)
                    lineTo(xStart + dLen * 0.5f, cy + dHalfH)
                    close()
                }
                drawLine(tint, Offset(xStart + dLen, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawPath(d, Color.White, style = Fill)
                drawPath(d, tint, style = stroke)
            }

            QuicklinkConnectorGlyphKind.CompositionFilledDiamond -> {
                val dLen = w * 0.30f
                val dHalfH = h * 0.27f
                val d = Path().apply {
                    moveTo(xStart, cy)
                    lineTo(xStart + dLen * 0.5f, cy - dHalfH)
                    lineTo(xStart + dLen, cy)
                    lineTo(xStart + dLen * 0.5f, cy + dHalfH)
                    close()
                }
                drawLine(tint, Offset(xStart + dLen, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawPath(d, tint, style = Fill)
            }

            QuicklinkConnectorGlyphKind.GeneralizationHollowTriangle -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd - w * 0.25f, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawHollowTriangleTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.RealisationDashedTriangle -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd - w * 0.25f, cy), strokeWidth = sw, pathEffect = dashEffect, cap = StrokeCap.Round)
                drawHollowTriangleTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.DependencyDashedStick -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, pathEffect = dashEffect, cap = StrokeCap.Round)
                drawOpenStickTip(xEnd)
            }

            QuicklinkConnectorGlyphKind.AssemblyBallSocket -> {
                val r = h * 0.22f
                val cx = w * 0.48f
                drawLine(tint, Offset(xStart, cy), Offset(cx - r, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(tint, radius = r, center = Offset(cx, cy), style = stroke)
                val sockR = r * 1.55f
                drawArc(
                    color = tint,
                    startAngle = -75f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - sockR * 0.72f, cy - sockR),
                    size = Size(sockR * 2f, sockR * 2f),
                    style = stroke,
                )
                drawLine(tint, Offset(cx + sockR * 1.28f, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
            }

            QuicklinkConnectorGlyphKind.NestingCrossCircle -> {
                val r = h * 0.26f
                val cx = xStart + r
                drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                drawCircle(tint, radius = r, center = Offset(cx, cy), style = stroke)
                drawLine(tint, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = sw * 0.85f)
                drawLine(tint, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = sw * 0.85f)
                drawLine(tint, Offset(cx + r, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
            }

            QuicklinkConnectorGlyphKind.NoteDottedLink -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, pathEffect = dotEffect, cap = StrokeCap.Round)
            }

            QuicklinkConnectorGlyphKind.ErOneToMany -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                // Left mandatory bar |
                drawLine(tint, Offset(w * 0.20f, cy - h * 0.25f), Offset(w * 0.20f, cy + h * 0.25f), strokeWidth = sw)
                // Right mandatory bar | + crow's foot <
                drawLine(tint, Offset(w * 0.70f, cy - h * 0.25f), Offset(w * 0.70f, cy + h * 0.25f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.74f, cy), Offset(xEnd, cy - h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.74f, cy), Offset(xEnd, cy + h * 0.28f), strokeWidth = sw)
            }

            QuicklinkConnectorGlyphKind.ErZeroToMany -> {
                val r = h * 0.16f
                drawLine(tint, Offset(xStart, cy), Offset(w * 0.66f - r, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f + r, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, cy - h * 0.25f), Offset(w * 0.20f, cy + h * 0.25f), strokeWidth = sw)
                drawCircle(Color.White, radius = r, center = Offset(w * 0.66f, cy))
                drawCircle(tint, radius = r, center = Offset(w * 0.66f, cy), style = stroke)
                drawLine(tint, Offset(w * 0.76f, cy), Offset(xEnd, cy - h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.76f, cy), Offset(xEnd, cy + h * 0.28f), strokeWidth = sw)
            }

            QuicklinkConnectorGlyphKind.ErOneToOne -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, cy - h * 0.25f), Offset(w * 0.20f, cy + h * 0.25f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.80f, cy - h * 0.25f), Offset(w * 0.80f, cy + h * 0.25f), strokeWidth = sw)
            }

            QuicklinkConnectorGlyphKind.ErManyToMany -> {
                drawLine(tint, Offset(xStart, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.26f, cy), Offset(xStart, cy - h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.26f, cy), Offset(xStart, cy + h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.74f, cy), Offset(xEnd, cy - h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.74f, cy), Offset(xEnd, cy + h * 0.28f), strokeWidth = sw)
            }

            QuicklinkConnectorGlyphKind.ChenUndirectedLink -> {
                // Undirected conceptual Chen participation segment (strictly no arrowhead)
                val dHalfW = w * 0.13f
                val dHalfH = h * 0.24f
                val dCx = xStart + dHalfW
                val d = Path().apply {
                    moveTo(dCx, cy - dHalfH)
                    lineTo(dCx + dHalfW, cy)
                    lineTo(dCx, cy + dHalfH)
                    lineTo(dCx - dHalfW, cy)
                    close()
                }
                drawPath(d, Color.White, style = Fill)
                drawPath(d, tint, style = stroke)
                drawLine(tint, Offset(dCx + dHalfW, cy), Offset(xEnd, cy), strokeWidth = sw, cap = StrokeCap.Round)
            }

            QuicklinkConnectorGlyphKind.ChenAntennaHollow -> {
                val r = h * 0.23f
                val cx = xEnd - r
                drawLine(tint, Offset(xStart, cy), Offset(cx - r, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                drawCircle(tint, radius = r, center = Offset(cx, cy), style = stroke)
            }

            QuicklinkConnectorGlyphKind.ChenAntennaFilled -> {
                val r = h * 0.24f
                val cx = xEnd - r
                drawLine(tint, Offset(xStart, cy), Offset(cx - r, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawCircle(tint, radius = r, center = Offset(cx, cy))
            }

            QuicklinkConnectorGlyphKind.ChenSpecializationBranch -> {
                // Undirected specialization branch fork with disjoint arc
                val midX = w * 0.44f
                drawLine(tint, Offset(xStart, cy), Offset(midX, cy), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(midX, cy), Offset(xEnd, cy - h * 0.30f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(midX, cy), Offset(xEnd, cy + h * 0.30f), strokeWidth = sw, cap = StrokeCap.Round)
                drawArc(
                    color = tint,
                    startAngle = -35f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(midX - w * 0.14f, cy - h * 0.30f),
                    size = Size(w * 0.46f, h * 0.60f),
                    style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round),
                )
            }
        }
    }
}
