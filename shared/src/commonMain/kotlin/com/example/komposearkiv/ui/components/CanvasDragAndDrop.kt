package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.roundToInt

/**
 * Cross-pane drag payload allowing items from UML Toolbox or Project Browser
 * to be dragged and dropped directly onto the native UML Canvas.
 */
sealed interface CanvasDragPayload {
    data class ToolboxNode(val tool: ToolboxEntry.NodeTool) : CanvasDragPayload
    data class RepositoryElement(val element: EaElement) : CanvasDragPayload
    data class RepositoryDiagram(val diagram: EaDiagram) : CanvasDragPayload
}

fun defaultDimensionsForElementType(objectType: String): Pair<Int, Int> = when (objectType) {
    "Lifeline" -> 135 to 300
    "Boundary" -> 360 to 270
    "Swimlane" -> 280 to 360
    "Fragment" -> 300 to 190
    "Actor" -> 84 to 112
    "UseCase" -> 172 to 86
    "Table" -> 215 to 145
    "ChenEntity" -> 144 to 60
    "ChenRelationship" -> 148 to 82
    "ChenSpecialization" -> 76 to 46
    "ChenAttribute" -> 28 to 28
    "Requirement" -> 220 to 105
    "InitialState", "FinalState", "FlowFinal", "StateNode" -> 34 to 34
    "Decision" -> 58 to 58
    "ForkJoin" -> 130 to 14
    else -> 185 to 115
}

/**
 * Converts a window-space pointer coordinate [windowPosPx] into canvas world coordinates
 * when inside [canvasBoundsInWindowPx], or returns `null` when outside the canvas.
 */
fun computeDropWorldPosition(
    windowPosPx: Offset,
    canvasBoundsInWindowPx: Rect,
    viewport: ViewportState,
): Offset? {
    if (canvasBoundsInWindowPx.width <= 1f || canvasBoundsInWindowPx.height <= 1f) return null
    if (!canvasBoundsInWindowPx.contains(windowPosPx)) return null
    val localCanvasPx = windowPosPx - canvasBoundsInWindowPx.topLeft
    return viewport.screenToWorld(localCanvasPx)
}

/**
 * Computes the centered world-space bounding rectangle preview for a dragged node/element.
 */
fun computeDropWorldFootprint(
    payload: CanvasDragPayload,
    worldCenter: Offset,
): Rect? {
    val (w, h) = when (payload) {
        is CanvasDragPayload.ToolboxNode -> payload.tool.defaultWidth.toFloat() to payload.tool.defaultHeight.toFloat()
        is CanvasDragPayload.RepositoryElement -> {
            val (dw, dh) = defaultDimensionsForElementType(payload.element.objectType)
            dw.toFloat() to dh.toFloat()
        }
        is CanvasDragPayload.RepositoryDiagram -> return null
    }
    return Rect(
        left = worldCenter.x - w * 0.5f,
        top = worldCenter.y - h * 0.5f,
        right = worldCenter.x + w * 0.5f,
        bottom = worldCenter.y + h * 0.5f,
    )
}

/**
 * Attaches both crisp single-click and cross-pane press-and-drag behavior to Toolbox or Browser items.
 */
@Composable
fun Modifier.draggableToCanvas(
    key: Any,
    payloadProvider: () -> CanvasDragPayload,
    onClick: () -> Unit,
    onStartDrag: (CanvasDragPayload, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: (Offset) -> Unit,
    onCancelDrag: () -> Unit = {},
): Modifier {
    var originInWindow by remember { mutableStateOf(Offset.Zero) }
    val currentPayloadProvider by rememberUpdatedState(payloadProvider)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnStartDrag by rememberUpdatedState(onStartDrag)
    val currentOnUpdateDrag by rememberUpdatedState(onUpdateDrag)
    val currentOnEndDrag by rememberUpdatedState(onEndDrag)
    val currentOnCancelDrag by rememberUpdatedState(onCancelDrag)

    return this
        .onGloballyPositioned { coords ->
            originInWindow = coords.positionInWindow()
        }
        .pointerInput(key) {
            awaitEachGesture {
                var pressEvent: PointerEvent
                do {
                    pressEvent = awaitPointerEvent()
                } while (pressEvent.changes.none { it.pressed })

                if (pressEvent.buttons.isSecondaryPressed || pressEvent.buttons.isTertiaryPressed) {
                    return@awaitEachGesture
                }
                val down = pressEvent.changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
                if (down.isConsumed) return@awaitEachGesture

                val pointerId = down.id
                val startLocal = down.position
                var lastLocal = startLocal
                var dragging = false
                var childConsumedUp = false
                var completedNormally = false
                val dragThresholdPx = 6f

                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull()
                            ?: break

                        lastLocal = change.position
                        if (!change.pressed) {
                            childConsumedUp = change.isConsumed
                            if (dragging) {
                                change.consume()
                            }
                            break
                        }

                        if (change.isConsumed && !dragging) {
                            childConsumedUp = true
                            break
                        }

                        val delta = change.position - startLocal
                        if (!dragging && delta.getDistance() >= dragThresholdPx) {
                            dragging = true
                            currentOnStartDrag(currentPayloadProvider(), originInWindow + change.position)
                        }
                        if (dragging) {
                            change.consume()
                            currentOnUpdateDrag(originInWindow + change.position)
                        }
                    }

                    completedNormally = true
                    if (dragging) {
                        currentOnEndDrag(originInWindow + lastLocal)
                    } else if (!childConsumedUp) {
                        currentOnClick()
                    }
                } finally {
                    if (dragging && !completedNormally) {
                        currentOnCancelDrag()
                    }
                }
            }
        }
}

/**
 * Floating Fluent Design ghost badge rendered above the workspace during cross-pane drag-and-drop.
 */
@Composable
fun CanvasDragGhostOverlay(
    payload: CanvasDragPayload,
    windowPosPx: Offset,
    rootOriginInWindowPx: Offset,
    canvasBoundsInWindowPx: Rect,
    centerBoundsInWindowPx: Rect,
    viewport: ViewportState,
    activeDiagram: EaDiagram?,
    placedObjectIds: Set<Int>,
) {
    val lang = LocalAppLanguage.current
    val dropWorld = computeDropWorldPosition(windowPosPx, canvasBoundsInWindowPx, viewport)
    val overCenter = centerBoundsInWindowPx.width > 1f && centerBoundsInWindowPx.contains(windowPosPx)

    val (badgeText, titleText, statusText, statusColor) = when (payload) {
        is CanvasDragPayload.ToolboxNode -> {
            val status = if (dropWorld != null && activeDiagram != null) {
                lang.str("drag_drop_at_xy", dropWorld.x.roundToInt(), dropWorld.y.roundToInt()) to ArkivColors.AccentBlue
            } else {
                lang.str("drag_onto_canvas") to ArkivColors.TextMuted
            }
            GhostPresentation(
                badge = payload.tool.objectType.take(4).uppercase(),
                title = payload.tool.label,
                status = status.first,
                accent = status.second,
            )
        }

        is CanvasDragPayload.RepositoryElement -> {
            val el = payload.element
            val diag = activeDiagram
            val allowed = diag != null && UmlToolboxCatalog.isObjectTypeAllowedInDiagram(diag.diagramType, el.objectType)
            val alreadyPlaced = el.objectId in placedObjectIds
            val (status, color) = when {
                dropWorld == null || diag == null ->
                    lang.str("drag_onto_active_diag") to ArkivColors.TextMuted
                alreadyPlaced ->
                    lang.str("drag_already_placed") to ArkivColors.AccentBlue
                !allowed -> {
                    val diagLabel = UmlTerminology.diagramTypeShortBadge(diag.diagramType, lang)
                    lang.str("drag_not_part_notation", diagLabel) to Color(0xFFB45309)
                }
                else -> lang.str(
                    "drag_drop_named_xy",
                    el.name,
                    dropWorld.x.roundToInt(),
                    dropWorld.y.roundToInt(),
                ) to Color(0xFF047857)
            }
            GhostPresentation(
                badge = el.objectType.take(4).uppercase(),
                title = el.name,
                status = status,
                accent = color,
            )
        }

        is CanvasDragPayload.RepositoryDiagram -> {
            val (status, color) = if (overCenter) {
                lang.str("drag_release_open_tab") to ArkivColors.AccentBlue
            } else {
                lang.str("drag_to_workspace_open") to ArkivColors.TextMuted
            }
            GhostPresentation(
                badge = diagramShortCode(payload.diagram.diagramType),
                title = payload.diagram.name,
                status = status,
                accent = color,
            )
        }
    }

    val relX = (windowPosPx.x - rootOriginInWindowPx.x).roundToInt() + 14
    val relY = (windowPosPx.y - rootOriginInWindowPx.y).roundToInt() + 14

    Surface(
        modifier = Modifier
            .offset { IntOffset(relX, relY) }
            .widthIn(min = 170.dp, max = 270.dp),
        shape = RoundedCornerShape(7.dp),
        color = Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, statusColor),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badgeText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                )
            }
            Column {
                Text(
                    text = titleText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = statusText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class GhostPresentation(
    val badge: String,
    val title: String,
    val status: String,
    val accent: Color,
)
