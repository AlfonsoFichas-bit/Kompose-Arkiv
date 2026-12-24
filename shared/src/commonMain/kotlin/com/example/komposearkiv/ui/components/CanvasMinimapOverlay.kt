package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Computes a [ViewportState] that frames all [objects] inside `(canvasWidthPx, canvasHeightPx)` with margin.
 */
fun computeFitViewport(
    objects: List<EaDiagramObject>,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    marginPx: Float = 48f,
): ViewportState {
    if (objects.isEmpty() || canvasWidthPx <= 20f || canvasHeightPx <= 20f) {
        return ViewportState()
    }
    var minL = Float.MAX_VALUE
    var minT = Float.MAX_VALUE
    var maxR = -Float.MAX_VALUE
    var maxB = -Float.MAX_VALUE
    for (obj in objects) {
        val r = obj.toRect()
        minL = min(minL, r.left)
        minT = min(minT, r.top)
        maxR = max(maxR, r.right)
        maxB = max(maxB, r.bottom)
    }
    val worldW = max(120f, maxR - minL)
    val worldH = max(90f, maxB - minT)
    val availW = max(80f, canvasWidthPx - marginPx * 2f)
    val availH = max(60f, canvasHeightPx - marginPx * 2f)
    val targetZoom = min(availW / worldW, availH / worldH)
        .coerceIn(0.2f, 1.35f)
    val cx = (minL + maxR) * 0.5f
    val cy = (minT + maxB) * 0.5f
    return ViewportState(
        panX = canvasWidthPx * 0.5f - cx * targetZoom,
        panY = canvasHeightPx * 0.5f - cy * targetZoom,
        zoom = targetZoom,
    )
}

private data class MinimapTransform(
    val worldBounds: Rect,
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
) {
    fun worldToMini(pt: Offset): Offset = Offset(
        x = offsetX + (pt.x - worldBounds.left) * scale,
        y = offsetY + (pt.y - worldBounds.top) * scale,
    )

    fun miniToWorld(pt: Offset): Offset = Offset(
        x = worldBounds.left + (pt.x - offsetX) / scale,
        y = worldBounds.top + (pt.y - offsetY) / scale,
    )
}

private fun computeMinimapTransform(
    objects: List<EaDiagramObject>,
    visibleWorld: Rect,
    miniWidth: Float,
    miniHeight: Float,
): MinimapTransform {
    var minL = visibleWorld.left
    var minT = visibleWorld.top
    var maxR = visibleWorld.right
    var maxB = visibleWorld.bottom
    if (objects.isNotEmpty()) {
        for (obj in objects) {
            val r = obj.toRect()
            minL = min(minL, r.left)
            minT = min(minT, r.top)
            maxR = max(maxR, r.right)
            maxB = max(maxB, r.bottom)
        }
    } else {
        minL = min(minL, 0f)
        minT = min(minT, 0f)
        maxR = max(maxR, 1000f)
        maxB = max(maxB, 700f)
    }
    val padX = max(80f, (maxR - minL) * 0.08f)
    val padY = max(60f, (maxB - minT) * 0.08f)
    val worldBounds = Rect(minL - padX, minT - padY, maxR + padX, maxB + padY)
    val safeW = max(1f, miniWidth - 10f)
    val safeH = max(1f, miniHeight - 10f)
    val scale = min(safeW / max(1f, worldBounds.width), safeH / max(1f, worldBounds.height))
    val offsetX = (miniWidth - worldBounds.width * scale) * 0.5f
    val offsetY = (miniHeight - worldBounds.height * scale) * 0.5f
    return MinimapTransform(worldBounds, scale, offsetX, offsetY)
}

/**
 * Enterprise Architect-style floating Pan & Zoom Minimap overlay in the bottom-right corner of the diagram canvas.
 * Supports click-to-jump, drag-to-pan, one-click Fit to Diagram, and collapsible dismissal.
 */
@Composable
fun CanvasMinimapOverlay(
    snapshot: DiagramRenderSnapshot,
    selectedObjectIds: Set<Int>,
    viewport: ViewportState,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    onViewportChange: (ViewportState) -> Unit,
    onHide: () -> Unit,
    diagramTheme: DiagramVisualTheme = DiagramVisualTheme.DEFAULT,
    modifier: Modifier = Modifier,
) {
    val palette = diagramTheme.palette
    val safeCanvasW = max(320f, canvasWidthPx)
    val safeCanvasH = max(240f, canvasHeightPx)
    val visibleWorld = viewport.visibleWorldRect(safeCanvasW, safeCanvasH)

    val currentSnapshot by rememberUpdatedState(snapshot)
    val currentViewport by rememberUpdatedState(viewport)
    val currentVisibleWorld by rememberUpdatedState(visibleWorld)
    val currentCanvasW by rememberUpdatedState(safeCanvasW)
    val currentCanvasH by rememberUpdatedState(safeCanvasH)
    val currentOnViewportChange by rememberUpdatedState(onViewportChange)

    Surface(
        modifier = modifier.width(204.dp),
        shape = RoundedCornerShape(7.dp),
        color = Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        shadowElevation = 4.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(25.dp)
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = str("minimap_title"),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextSecondary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${(viewport.zoom * 100f).roundToInt()}%",
                    fontSize = 10.sp,
                    color = ArkivColors.TextMuted,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                        .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(3.dp))
                        .clickable {
                            val fitted = computeFitViewport(
                                objects = snapshot.diagramObjects,
                                canvasWidthPx = safeCanvasW,
                                canvasHeightPx = safeCanvasH,
                            )
                            onViewportChange(fitted)
                        }
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = str("minimap_fit_btn"),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArkivColors.AccentBlue,
                    )
                }
                Text(
                    text = "✕",
                    fontSize = 10.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(onClick = onHide)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }

            HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(palette.minimapSurface)
                    .clipToBounds()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            var press: PointerEvent
                            do {
                                press = awaitPointerEvent()
                            } while (press.changes.none { it.pressed })

                            val first = press.changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
                            val miniW = size.width.toFloat()
                            val miniH = size.height.toFloat()
                            // Capture transform at press start so dragging doesn't feedback-jitter the bounds
                            val startTransform = computeMinimapTransform(
                                objects = currentSnapshot.diagramObjects,
                                visibleWorld = currentVisibleWorld,
                                miniWidth = miniW,
                                miniHeight = miniH,
                            )
                            val centerOnMiniPos: (Offset) -> Unit = { pos ->
                                val targetWorld = startTransform.miniToWorld(pos)
                                val vp = currentViewport
                                currentOnViewportChange(
                                    vp.copy(
                                        panX = currentCanvasW * 0.5f - targetWorld.x * vp.zoom,
                                        panY = currentCanvasH * 0.5f - targetWorld.y * vp.zoom,
                                    ),
                                )
                            }
                            first.consume()
                            centerOnMiniPos(first.position)

                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == first.id }
                                    ?: ev.changes.firstOrNull()
                                    ?: break
                                if (!ch.pressed) {
                                    ch.consume()
                                    break
                                }
                                ch.consume()
                                centerOnMiniPos(ch.position)
                            }
                        }
                    },
            ) {
                val transform = computeMinimapTransform(
                    objects = snapshot.diagramObjects,
                    visibleWorld = visibleWorld,
                    miniWidth = size.width,
                    miniHeight = size.height,
                )

                // Draw scaled silhouettes of diagram elements
                for (obj in snapshot.diagramObjects) {
                    val el = snapshot.elementsById[obj.objectId]
                    if (el?.objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE) continue
                    val r = obj.toRect()
                    val tl = transform.worldToMini(r.topLeft)
                    val br = transform.worldToMini(r.bottomRight)
                    val w = max(3f, br.x - tl.x)
                    val h = max(2.5f, br.y - tl.y)
                    val isSelected = obj.objectId in selectedObjectIds
                    val isContainer = el?.objectType in setOf("Boundary", "Swimlane", "Fragment", "Package")

                    drawRoundRect(
                        color = when {
                            isSelected -> ArkivColors.AccentBlue.copy(alpha = 0.36f)
                            isContainer -> palette.minimapContainerFill.copy(alpha = 0.6f)
                            else -> palette.minimapNodeFill
                        },
                        topLeft = tl,
                        size = Size(w, h),
                        cornerRadius = CornerRadius(1.5f, 1.5f),
                    )
                    drawRoundRect(
                        color = if (isSelected) ArkivColors.AccentBlue else palette.borderStroke.copy(alpha = 0.68f),
                        topLeft = tl,
                        size = Size(w, h),
                        cornerRadius = CornerRadius(1.5f, 1.5f),
                        style = Stroke(width = if (isSelected) 1.3f else 0.8f),
                    )
                }

                // Draw live camera viewport frame
                val vpTl = transform.worldToMini(visibleWorld.topLeft)
                val vpBr = transform.worldToMini(visibleWorld.bottomRight)
                val vpRectSize = Size(
                    width = max(8f, vpBr.x - vpTl.x),
                    height = max(6f, vpBr.y - vpTl.y),
                )
                drawRect(
                    color = ArkivColors.AccentBlue.copy(alpha = 0.08f),
                    topLeft = vpTl,
                    size = vpRectSize,
                )
                drawRect(
                    color = ArkivColors.AccentBlue,
                    topLeft = vpTl,
                    size = vpRectSize,
                    style = Stroke(width = 1.4f),
                )
            }
        }
    }
}
