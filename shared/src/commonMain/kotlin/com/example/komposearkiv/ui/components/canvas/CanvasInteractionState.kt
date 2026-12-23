package com.example.komposearkiv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.AlignmentGuideLine
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ResizeHandle
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry

internal data class QuicklinkMenuState(
    val sourceId: Int,
    val targetId: Int?,
    val dropWorldPos: Offset,
    val dropScreenPos: Offset,
    val suggestions: List<QuicklinkSuggestion>,
)

/**
 * Isolated high-FPS interaction state for [UmlCanvasPane].
 *
 * Keeps camera panning, node dragging, smart alignment guides, handle resizing,
 * manual connector waypoint manipulation, rubber-band Quicklink/connector creation,
 * marquee selection, context menus, and inline F2/double-click text editing isolated
 * inside the canvas scope without triggering full workspace shell recompositions.
 */
@Stable
internal class CanvasInteractionState(
    initialViewport: ViewportState,
) {
    var localCanvasBoundsInWindow by mutableStateOf(Rect.Zero)

    // Isolated high-FPS viewport state so mouse panning only redraws Canvas without recomposing the App shell
    var panningCamera by mutableStateOf(false)
    var spaceHeldForPan by mutableStateOf(false)
    var localViewport by mutableStateOf(initialViewport)

    // Isolated drag, resize, smart-alignment & marquee state
    var dragDeltaWorld by mutableStateOf(Offset.Zero)
    var draggingObjects by mutableStateOf<List<EaDiagramObject>>(emptyList())
    var activeAlignmentGuides by mutableStateOf<List<AlignmentGuideLine>>(emptyList())
    var resizingObject by mutableStateOf<EaDiagramObject?>(null)
    var activeResizeHandle by mutableStateOf<ResizeHandle?>(null)
    var resizeDeltaWorld by mutableStateOf(Offset.Zero)
    var marqueeStartWorld by mutableStateOf<Offset?>(null)
    var marqueeCurrentWorld by mutableStateOf<Offset?>(null)

    // Manual connector bend-point dragging state
    var draggingWaypointConnId by mutableStateOf<Int?>(null)
    var draggingWaypointsList by mutableStateOf<List<Offset>?>(null)
    var activeWaypointIdx by mutableStateOf<Int?>(null)
    var insertedNewWaypointDuringDrag by mutableStateOf(false)

    // Pending connector / Quicklink rubber-band & floating picker
    var pendingConnSourceId by mutableStateOf<Int?>(null)
    var pendingConnStartWorld by mutableStateOf<Offset?>(null)
    var pendingConnEndWorld by mutableStateOf<Offset?>(null)
    var draggingQuicklink by mutableStateOf(false)

    var quicklinkMenu by mutableStateOf<QuicklinkMenuState?>(null)
    var contextMenuState by mutableStateOf<CanvasContextMenuState?>(null)

    // Inline text editing overlay state (double-click or F2 on elements and connectors)
    var editingObjectId by mutableStateOf<Int?>(null)
    var editingConnectorId by mutableStateOf<Int?>(null)
    var editingField by mutableStateOf(TextFieldValue(""))

    val isInlineEditing: Boolean
        get() = editingObjectId != null || editingConnectorId != null

    val activeMarqueeWorldRect: Rect?
        get() {
            val start = marqueeStartWorld
            val current = marqueeCurrentWorld
            return if (start != null && current != null) Rect(start, current) else null
        }

    fun cursorFor(activeTool: ToolboxEntry?, marqueeSelectMode: Boolean): PointerIcon = when {
        panningCamera || spaceHeldForPan -> PointerIcon.Hand
        activeTool != null || marqueeSelectMode -> PointerIcon.Crosshair
        else -> PointerIcon.Default
    }

    fun startInlineRename(snapshot: DiagramRenderSnapshot, objId: Int) {
        val el = snapshot.elementsById[objId]
        if (el != null) {
            editingConnectorId = null
            editingObjectId = el.objectId
            editingField = TextFieldValue(
                text = el.name,
                selection = TextRange(0, el.name.length),
            )
        }
    }

    fun startInlineConnectorRename(snapshot: DiagramRenderSnapshot, connId: Int) {
        val conn = snapshot.connectors.firstOrNull { it.connectorId == connId }
        if (conn != null) {
            editingObjectId = null
            editingConnectorId = conn.connectorId
            editingField = TextFieldValue(
                text = conn.name,
                selection = TextRange(0, conn.name.length),
            )
        }
    }

    fun commitInlineEditIfActive(
        snapshot: DiagramRenderSnapshot,
        onRenameElement: (Int, String, String) -> Unit,
        onRenameConnector: (Int, String, String) -> Unit,
    ) {
        val activeId = editingObjectId
        if (activeId != null) {
            val editEl = snapshot.elementsById[activeId]
            val original = editEl?.name ?: ""
            val trimmed = editingField.text.trim()
            val allowBlank = editEl?.objectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
            if ((allowBlank || trimmed.isNotEmpty()) && trimmed != original) {
                onRenameElement(activeId, original, trimmed)
            }
            editingObjectId = null
        }
        val activeConnId = editingConnectorId
        if (activeConnId != null) {
            val original = snapshot.connectors.firstOrNull { it.connectorId == activeConnId }?.name ?: ""
            val trimmed = editingField.text.trim()
            if (trimmed != original) {
                onRenameConnector(activeConnId, original, trimmed)
            }
            editingConnectorId = null
        }
    }

    fun cancelInlineEdit() {
        editingObjectId = null
        editingConnectorId = null
    }

    fun resetTransientGestureState() {
        dragDeltaWorld = Offset.Zero
        draggingObjects = emptyList()
        activeAlignmentGuides = emptyList()
        resizingObject = null
        activeResizeHandle = null
        resizeDeltaWorld = Offset.Zero
        panningCamera = false
        marqueeStartWorld = null
        marqueeCurrentWorld = null
        draggingQuicklink = false
        pendingConnSourceId = null
        pendingConnStartWorld = null
        pendingConnEndWorld = null
        draggingWaypointConnId = null
        draggingWaypointsList = null
        activeWaypointIdx = null
        insertedNewWaypointDuringDrag = false
    }
}

@Composable
internal fun rememberCanvasInteractionState(
    viewport: ViewportState,
    onInlineEditingChange: (Boolean) -> Unit,
): CanvasInteractionState {
    val state = remember { CanvasInteractionState(viewport) }

    LaunchedEffect(viewport) {
        if (!state.panningCamera) {
            state.localViewport = viewport
        }
    }

    LaunchedEffect(state.editingObjectId, state.editingConnectorId) {
        onInlineEditingChange(state.editingObjectId != null || state.editingConnectorId != null)
    }

    return state
}
