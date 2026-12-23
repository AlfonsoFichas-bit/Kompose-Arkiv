package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.roundToInt

/**
 * Global Fluent Status Bar at bottom of window matching `docs/stitch_fluent_modern_ui_redesign/`.
 */
@Composable
fun FluentGlobalStatusBar(
    perspective: EaPerspective,
    projectLabel: String,
    nodeCount: Int,
    connectorCount: Int,
    selectedCount: Int,
    statusMessage: String?,
    viewport: ViewportState,
    onViewportChange: (ViewportState) -> Unit,
    zoomEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = ArkivColors.PaneBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(Color(0xFFF8FAFC))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Ready indicator
            val lang = LocalAppLanguage.current
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ArkivColors.StatusReadyGreen),
                )
                Text(str("status_ready"), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = ArkivColors.TextSecondary)
            }

            StatusPipe()
            Text(UmlTerminology.perspectiveLabel(perspective, lang), fontSize = 11.sp, color = ArkivColors.TextMuted)

            StatusPipe()
            Text(
                text = if (selectedCount > 0) {
                    str("status_bar_counts_selected", nodeCount, connectorCount, selectedCount)
                } else {
                    str("status_bar_counts", nodeCount, connectorCount)
                },
                fontSize = 11.sp,
                color = ArkivColors.TextMuted,
            )

            if (!statusMessage.isNullOrBlank()) {
                StatusPipe()
                Text(
                    text = statusMessage,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = ArkivColors.AccentBlue,
                    maxLines = 1,
                )
            }

            Spacer(Modifier.weight(1f))

            // Interactive Zoom Controls (- [draggable slider] + 100%)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val currentViewport by rememberUpdatedState(viewport)
                val currentOnViewportChange by rememberUpdatedState(onViewportChange)
                val currentZoomEnabled by rememberUpdatedState(zoomEnabled)
                val zoomControlTint = if (zoomEnabled) ArkivColors.TextSecondary else ArkivColors.TextDisabled
                val zoomAccent = if (zoomEnabled) ArkivColors.AccentBlue else Color(0xFFCBD5E1)

                Text(
                    text = "−",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = zoomControlTint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(enabled = zoomEnabled) {
                            onViewportChange(viewport.copy(zoom = (viewport.zoom - 0.1f).coerceIn(0.2f, 3.0f)))
                        }
                        .padding(horizontal = 5.dp),
                )
                val normalized = ((viewport.zoom - 0.2f) / 2.8f).coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .width(84.dp)
                        .height(16.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                var pressEvent: PointerEvent
                                do {
                                    pressEvent = awaitPointerEvent()
                                } while (pressEvent.changes.none { it.pressed })

                                if (!currentZoomEnabled) return@awaitEachGesture

                                val down = pressEvent.changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
                                val pointerId = down.id
                                val applyX = { xPx: Float ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val ratio = (xPx / w).coerceIn(0f, 1f)
                                    val nextZoom = (0.2f + ratio * 2.8f).coerceIn(0.2f, 3.0f)
                                    currentOnViewportChange(currentViewport.copy(zoom = nextZoom))
                                }
                                down.consume()
                                applyX(down.position.x)

                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == pointerId }
                                        ?: ev.changes.firstOrNull()
                                        ?: break
                                    if (!ch.pressed) {
                                        ch.consume()
                                        break
                                    }
                                    ch.consume()
                                    applyX(ch.position.x)
                                }
                            }
                        },
                ) {
                    val pad = 5f
                    val trackWidth = (size.width - pad * 2f).coerceAtLeast(1f)
                    val cy = size.height * 0.5f
                    drawLine(Color(0xFFCBD5E1), Offset(pad, cy), Offset(pad + trackWidth, cy), strokeWidth = 2.5f)
                    val thumbX = pad + normalized * trackWidth
                    drawLine(zoomAccent, Offset(pad, cy), Offset(thumbX, cy), strokeWidth = 2.5f)
                    drawCircle(zoomAccent, radius = 5f, center = Offset(thumbX, cy))
                }
                Text(
                    text = "+",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = zoomControlTint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(enabled = zoomEnabled) {
                            onViewportChange(viewport.copy(zoom = (viewport.zoom + 0.1f).coerceIn(0.2f, 3.0f)))
                        }
                        .padding(horizontal = 5.dp),
                )
                Text(
                    text = "${(viewport.zoom * 100).roundToInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = zoomControlTint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(enabled = zoomEnabled) { onViewportChange(ViewportState()) }
                        .padding(horizontal = 4.dp),
                )
            }

            StatusPipe()
            val noProject = projectLabel == lang.str("no_current_project")
            Text(
                text = if (noProject) {
                    str("status_ready_init_ark")
                } else {
                    "LOCAL .ARK ($projectLabel)"
                },
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextSubtle,
            )
        }
    }
}

@Composable
private fun StatusPipe() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(12.dp)
            .background(Color(0xFFCBD5E1)),
    )
}
