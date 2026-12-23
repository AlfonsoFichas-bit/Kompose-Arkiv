package com.example.komposearkiv.workspace

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.CanvasDragPayload
import com.example.komposearkiv.ui.components.computeDropWorldPosition

/**
 * Manages multi-tab diagram navigation, LRU tab eviction, per-tab camera zoom/pan memory,
 * back/forward history stack, cross-pane drag-and-drop completion, and element usage focusing.
 */
internal class WorkspaceNavigationController(
    private val state: WorkspaceStateHolder,
) {
    fun updatePackageFilter(query: String) {
        state.packageFilterQuery = query
        if (query.isNotBlank() && state.hasActiveProject && !state.showBrowserPane) {
            state.showBrowserPane = true
        }
    }

    fun startCanvasDrag(payload: CanvasDragPayload, windowPosPx: Offset) {
        state.activeDragPayload = payload
        state.dragWindowPosPx = windowPosPx
    }

    fun updateCanvasDrag(windowPosPx: Offset) {
        if (state.activeDragPayload != null) {
            state.dragWindowPosPx = windowPosPx
        }
    }

    fun cancelCanvasDrag() {
        state.activeDragPayload = null
    }

    fun completeCanvasDrag(
        windowPosPx: Offset,
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
    ) {
        val payload = state.activeDragPayload ?: return
        state.activeDragPayload = null
        when (payload) {
            is CanvasDragPayload.RepositoryDiagram -> {
                if (state.centerBoundsInWindowPx.width > 1f && state.centerBoundsInWindowPx.contains(windowPosPx)) {
                    openDiagramInEditor(payload.diagram)
                }
            }

            is CanvasDragPayload.ToolboxNode -> {
                val dropWorld = computeDropWorldPosition(windowPosPx, state.canvasBoundsInWindowPx, state.viewport)
                if (dropWorld != null && state.workspaceMode == WorkspaceViewMode.DiagramEditor && activeDiagram != null) {
                    state.placeToolboxNodeAt(activeDiagram, activeSnapshot, payload.tool, dropWorld)
                }
            }

            is CanvasDragPayload.RepositoryElement -> {
                val dropWorld = computeDropWorldPosition(windowPosPx, state.canvasBoundsInWindowPx, state.viewport)
                if (dropWorld != null && state.workspaceMode == WorkspaceViewMode.DiagramEditor && activeDiagram != null) {
                    state.placeExistingElementOnDiagram(activeDiagram, activeSnapshot, payload.element, worldPos = dropWorld)
                }
            }
        }
    }

    fun cachedViewportFor(diagramId: Int): ViewportState? = state.viewportByDiagramId[diagramId]

    fun updateViewport(next: ViewportState) {
        state.viewport = next
        if (state.selectedDiagramId > 0 && !state.stressTestActive) {
            state.viewportByDiagramId[state.selectedDiagramId] = next
        }
    }

    fun resetZoom() {
        updateViewport(ViewportState())
    }

    private fun saveCurrentTabViewport() {
        if (state.selectedDiagramId > 0 && !state.stressTestActive) {
            state.viewportByDiagramId[state.selectedDiagramId] = state.viewport
        }
    }

    private fun switchActiveDiagramAndRestoreViewport(targetDiagramId: Int) {
        if (targetDiagramId != state.selectedDiagramId) {
            saveCurrentTabViewport()
        }
        state.selectedDiagramId = targetDiagramId
        if (targetDiagramId > 0) {
            state.viewport = state.viewportByDiagramId[targetDiagramId] ?: ViewportState()
        }
    }

    fun pushHistory(mode: WorkspaceViewMode, diagId: Int) {
        val current = state.navHistory.getOrNull(state.navIndex)
        if (current == null || current.mode != mode || current.diagramId != diagId) {
            val trimmed = state.navHistory.take(state.navIndex + 1) + NavHistoryEntry(mode, diagId)
            state.navHistory = trimmed.takeLast(WorkspaceStateHolder.MAX_NAV_HISTORY)
            state.navIndex = state.navHistory.lastIndex
        }
        state.workspaceMode = mode
        if (diagId > 0) {
            switchActiveDiagramAndRestoreViewport(diagId)
        }
    }

    fun navigateBack() {
        if (state.navIndex > 0) {
            state.navIndex--
            val target = state.navHistory[state.navIndex]
            state.workspaceMode = target.mode
            if (target.diagramId > 0) {
                switchActiveDiagramAndRestoreViewport(target.diagramId)
            }
        }
    }

    fun navigateForward() {
        if (state.navIndex < state.navHistory.lastIndex) {
            state.navIndex++
            val target = state.navHistory[state.navIndex]
            state.workspaceMode = target.mode
            if (target.diagramId > 0) {
                switchActiveDiagramAndRestoreViewport(target.diagramId)
            }
        }
    }

    fun loadActiveDiagramSnapshot(): DiagramRenderSnapshot {
        if (state.selectedDiagramId <= 0) return DiagramRenderSnapshot.EMPTY
        return DiagramRenderSnapshot.fromBundle(state.repo.loadDiagramBundle(state.selectedDiagramId))
    }

    fun openDiagramInEditor(diagram: EaDiagram) {
        saveCurrentTabViewport()
        val updatedTabs = if (diagram.diagramId in state.openDiagramIds) {
            state.openDiagramIds
        } else {
            val candidate = state.openDiagramIds + diagram.diagramId
            if (candidate.size > state.maxOpenTabs) {
                val evicted = candidate.first()
                state.viewportByDiagramId.remove(evicted)
                candidate.drop(1)
            } else {
                candidate
            }
        }
        state.openDiagramIds = updatedTabs
        state.selectedPackageId = diagram.packageId
        state.selectedObjectIds = emptySet()
        state.browserSelectedElementId = null
        state.selectedConnectorId = null
        state.activeTool = null
        state.marqueeSelectMode = false
        state.stressTestActive = false
        state.showBrowserPane = true
        state.showToolboxPane = true
        state.showPropertiesPane = true
        if (state.selectedRibbonTab == RibbonTab.Start) {
            state.selectedRibbonTab = RibbonTab.Design
        }
        pushHistory(WorkspaceViewMode.DiagramEditor, diagram.diagramId)
        state.statusMessage = state.appLanguage.str(
            "ws_status_opened_diagram",
            diagram.name,
            UmlTerminology.diagramTypeShortBadge(diagram.diagramType, state.appLanguage),
        )
    }

    fun selectDiagramTab(diagId: Int) {
        state.selectedObjectIds = emptySet()
        state.selectedConnectorId = null
        state.activeTool = null
        state.stressTestActive = false
        pushHistory(WorkspaceViewMode.DiagramEditor, diagId)
    }

    fun closeDiagramTab(diagId: Int) {
        val remaining = state.openDiagramIds.filterNot { it == diagId }
        state.openDiagramIds = remaining
        state.viewportByDiagramId.remove(diagId)
        if (state.selectedDiagramId == diagId) {
            if (remaining.isNotEmpty()) {
                val nextId = remaining.last()
                state.selectedDiagramId = nextId
                state.viewport = state.viewportByDiagramId[nextId] ?: ViewportState()
            } else {
                state.selectedDiagramId = 0
                state.viewport = ViewportState()
                state.workspaceMode = WorkspaceViewMode.StartPage
            }
        }
    }

    fun closeToolView() {
        state.workspaceMode = if (state.openDiagramIds.isNotEmpty()) {
            WorkspaceViewMode.DiagramEditor
        } else {
            WorkspaceViewMode.StartPage
        }
    }

    fun openFindInDiagramsDialog(explicitObjectId: Int?) {
        val targetId = explicitObjectId
            ?: state.selectedObjectIds.singleOrNull()
            ?: state.browserSelectedElementId
            ?: state.selectedObjectIds.firstOrNull()
        if (!state.hasActiveProject || targetId == null || state.repo.getElement(targetId) == null) {
            state.statusMessage = state.appLanguage.str("ws_status_select_element_for_usage")
            return
        }
        state.usageDialogElementId = targetId
    }

    fun dismissFindInDiagramsDialog() {
        state.usageDialogElementId = null
    }

    fun focusElementInDiagram(diagram: EaDiagram, objectId: Int) {
        state.usageDialogElementId = null
        openDiagramInEditor(diagram)
        state.selectedObjectIds = setOf(objectId)
        state.browserSelectedElementId = objectId
        state.selectedConnectorId = null
        val placement = state.repo.getDiagramObjects(diagram.diagramId).firstOrNull { it.objectId == objectId }
        if (placement != null && state.canvasBoundsInWindowPx.width > 1f && state.canvasBoundsInWindowPx.height > 1f) {
            val cx = (placement.rectLeft + placement.rectRight) * 0.5f
            val cy = (placement.rectTop + placement.rectBottom) * 0.5f
            updateViewport(
                state.viewport.copy(
                    panX = state.canvasBoundsInWindowPx.width * 0.5f - cx * state.viewport.zoom,
                    panY = state.canvasBoundsInWindowPx.height * 0.5f - cy * state.viewport.zoom,
                ),
            )
        }
        state.repo.getElement(objectId)?.let { el ->
            state.statusMessage = state.appLanguage.str("ws_status_focused_element", el.name, diagram.name)
        }
    }
}
