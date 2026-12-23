package com.example.komposearkiv.workspace

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.ChangeZOrderCommand
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DeleteConnectorCommand
import com.example.komposearkiv.diagram.canvas.DeleteDiagramObjectCommand
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentHelper
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.MoveDiagramObjectsCommand
import com.example.komposearkiv.diagram.canvas.RenameConnectorCommand
import com.example.komposearkiv.diagram.canvas.RenameElementCommand
import com.example.komposearkiv.diagram.canvas.ReverseConnectorCommand
import com.example.komposearkiv.diagram.canvas.UpdateConnectorCommand
import com.example.komposearkiv.diagram.canvas.UpdateElementsStyleCommand
import com.example.komposearkiv.i18n.str
import kotlin.math.roundToInt

/**
 * Coordinates Undo/Redo command execution and mutations on existing diagram elements and connectors:
 * moves, resizing, inline renaming, deletion, composite child diagrams, Z-ordering, bend points,
 * visual style presets/colors, and multi-element alignment/distribution.
 */
internal class DiagramEditingCoordinator(
    private val state: WorkspaceStateHolder,
) {
    fun commitMove(movedObjs: List<EaDiagramObject>, deltaWorld: Offset) {
        if (state.stressTestActive) return
        val dx = deltaWorld.x.roundToInt()
        val dy = deltaWorld.y.roundToInt()
        val after = movedObjs.map {
            it.copy(
                rectLeft = it.rectLeft + dx,
                rectTop = it.rectTop + dy,
                rectRight = it.rectRight + dx,
                rectBottom = it.rectBottom + dy,
            )
        }
        state.commandManager.execute(MoveDiagramObjectsCommand(movedObjs, after), state.repo)
        state.modelRevision++
    }

    fun commitResize(beforeObj: EaDiagramObject, afterObj: EaDiagramObject) {
        if (state.stressTestActive) return
        state.commandManager.execute(MoveDiagramObjectsCommand(listOf(beforeObj), listOf(afterObj)), state.repo)
        state.modelRevision++
    }

    fun renameElement(objectId: Int, oldName: String, newName: String) {
        if (state.stressTestActive) return
        state.commandManager.execute(RenameElementCommand(objectId, oldName, newName), state.repo)
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_renamed_element", newName)
    }

    fun renameConnector(connectorId: Int, oldName: String, newName: String) {
        if (state.stressTestActive) return
        state.commandManager.execute(RenameConnectorCommand(connectorId, oldName, newName), state.repo)
        state.modelRevision++
        state.statusMessage = if (newName.isBlank()) {
            state.appLanguage.str("ws_status_cleared_connector_label")
        } else {
            state.appLanguage.str("ws_status_renamed_connector", newName)
        }
    }

    fun runUndo() {
        if (state.commandManager.undo(state.repo)) {
            state.modelRevision++
            state.statusMessage = state.appLanguage.str("ws_status_undo")
        }
    }

    fun runRedo() {
        if (state.commandManager.redo(state.repo)) {
            state.modelRevision++
            state.statusMessage = state.appLanguage.str("ws_status_redo")
        }
    }

    fun runDelete(activeSnapshot: DiagramRenderSnapshot) {
        if (state.stressTestActive) return
        val toDelete = activeSnapshot.diagramObjects.filter { it.objectId in state.selectedObjectIds }
        if (toDelete.isNotEmpty()) {
            state.repo.runInTransaction {
                toDelete.forEach { state.commandManager.execute(DeleteDiagramObjectCommand(it), state.repo) }
            }
            state.selectedObjectIds = emptySet()
            state.modelRevision++
            state.statusMessage = state.appLanguage.str("ws_status_removed_elements", toDelete.size)
        } else if (state.selectedConnectorId != null) {
            val connId = state.selectedConnectorId!!
            val existing = activeSnapshot.connectors.firstOrNull { it.connectorId == connId }
                ?: state.repo.getConnector(connId)
            if (existing != null) {
                state.commandManager.execute(DeleteConnectorCommand(existing), state.repo)
            } else {
                state.repo.deleteConnector(connId)
            }
            state.selectedConnectorId = null
            state.modelRevision++
            state.statusMessage = state.appLanguage.str("ws_status_deleted_connector")
        }
    }

    fun openOrCreateCompositeDiagram(
        objectId: Int,
        activeDiagramType: String?,
        createIfMissing: Boolean,
    ): Boolean {
        if (!state.hasActiveProject || state.stressTestActive) return false
        val element = state.repo.getElement(objectId) ?: return false
        val existing = ModelNavigationService.findCompositeChildDiagram(state.repo, objectId)
        if (existing != null) {
            state.openDiagramInEditor(existing)
            state.statusMessage = state.appLanguage.str("ws_status_opened_composite", existing.name)
            return true
        }
        if (!createIfMissing || !ModelNavigationService.isCompositeCapable(element.objectType)) {
            return false
        }
        val initialStyleEx = state.defaultDiagramFontSpec.mergeIntoStyleEx("")
        val created = ModelNavigationService.createCompositeChildDiagram(
            repo = state.repo,
            element = element,
            hostDiagramType = activeDiagramType,
            defaultStyleEx = initialStyleEx,
        )
        state.expandedPackageIds = state.expandedPackageIds + element.packageId
        state.modelRevision++
        state.openDiagramInEditor(created)
        state.statusMessage = state.appLanguage.str("ws_status_created_composite", created.name, element.name)
        return true
    }

    fun unlinkCompositeDiagram(objectId: Int) {
        if (!state.hasActiveProject || state.stressTestActive) return
        val element = state.repo.getElement(objectId) ?: return
        if (ModelNavigationService.unlinkCompositeChildDiagram(state.repo, objectId)) {
            state.modelRevision++
            state.statusMessage = state.appLanguage.str("ws_status_unlinked_composite", element.name)
        }
    }

    fun bringSelectionToFront(activeSnapshot: DiagramRenderSnapshot) {
        if (state.stressTestActive || state.selectedObjectIds.isEmpty()) return
        val selected = activeSnapshot.diagramObjects.filter { it.objectId in state.selectedObjectIds }
        if (selected.isEmpty()) return
        val maxSeq = (activeSnapshot.diagramObjects.maxOfOrNull { it.sequence } ?: 0).coerceAtLeast(1)
        val after = selected.sortedBy { it.sequence }.mapIndexed { idx, obj ->
            obj.copy(sequence = maxSeq + idx + 1)
        }
        state.commandManager.execute(ChangeZOrderCommand(selected, after, "Bring to Front"), state.repo)
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_z_front")
    }

    fun sendSelectionToBack(activeSnapshot: DiagramRenderSnapshot) {
        if (state.stressTestActive || state.selectedObjectIds.isEmpty()) return
        val all = activeSnapshot.diagramObjects
        val selected = all.filter { it.objectId in state.selectedObjectIds }
        if (selected.isEmpty()) return
        val ordered = selected.sortedBy { it.sequence } +
            all.filterNot { it.objectId in state.selectedObjectIds }.sortedBy { it.sequence }
        val after = ordered.mapIndexed { idx, obj -> obj.copy(sequence = idx + 1) }
        state.commandManager.execute(ChangeZOrderCommand(all, after, "Send to Back"), state.repo)
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_z_back")
    }

    fun updateConnectorWaypoints(
        connectorId: Int,
        waypoints: List<Offset>,
        statusKey: String,
    ) {
        if (state.stressTestActive) return
        val prev = state.repo.getConnector(connectorId) ?: return
        val nextStyleEx = ConnectorWaypointCodec.encodeWaypoints(prev.styleEx, waypoints)
        if (nextStyleEx == prev.styleEx) return
        val updated = prev.copy(styleEx = nextStyleEx)
        state.commandManager.execute(UpdateConnectorCommand(prev, updated, "Update Bend Points"), state.repo)
        state.modelRevision++
        state.statusMessage = state.appLanguage.str(statusKey)
    }

    fun resetConnectorWaypoints(connectorId: Int) {
        updateConnectorWaypoints(connectorId, emptyList(), "ws_status_waypoints_reset")
    }

    fun reverseConnector(connectorId: Int) {
        if (state.stressTestActive) return
        val prev = state.repo.getConnector(connectorId) ?: return
        state.commandManager.execute(ReverseConnectorCommand(prev), state.repo)
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_connector_reversed")
    }

    fun applyStyleMutation(
        activeSnapshot: DiagramRenderSnapshot,
        transform: (EaElement) -> EaElement,
        description: String,
    ) {
        if (state.stressTestActive) return
        val before = state.selectedObjectIds.mapNotNull { activeSnapshot.elementsById[it] }
        if (before.isEmpty()) {
            state.statusMessage = state.appLanguage.str("ws_status_select_to_style")
        } else {
            val after = before.map(transform)
            state.commandManager.execute(UpdateElementsStyleCommand(before, after, description), state.repo)
            state.modelRevision++
            state.statusMessage = state.appLanguage.str("ws_status_style_applied_count", description, after.size)
        }
    }

    fun runAlignment(activeSnapshot: DiagramRenderSnapshot, action: DiagramAlignmentAction) {
        if (state.stressTestActive) return
        val selectedPlacements = activeSnapshot.diagramObjects.filter { it.objectId in state.selectedObjectIds }
        if (selectedPlacements.size < 2) {
            state.statusMessage = state.appLanguage.str("ws_status_select_2_to_align")
        } else {
            val aligned = DiagramAlignmentHelper.apply(selectedPlacements, action)
            state.commandManager.execute(MoveDiagramObjectsCommand(selectedPlacements, aligned), state.repo)
            state.modelRevision++
            val actionLabel = when (action) {
                DiagramAlignmentAction.AlignLeft -> state.appLanguage.str("align_left")
                DiagramAlignmentAction.AlignCenterHorizontal -> state.appLanguage.str("align_center_h")
                DiagramAlignmentAction.AlignRight -> state.appLanguage.str("align_right")
                DiagramAlignmentAction.AlignTop -> state.appLanguage.str("align_top")
                DiagramAlignmentAction.AlignBottom -> state.appLanguage.str("ws_align_bottom")
                DiagramAlignmentAction.AlignMiddleVertical -> state.appLanguage.str("align_middle_v")
                DiagramAlignmentAction.DistributeHorizontally -> state.appLanguage.str("align_distribute_h")
                DiagramAlignmentAction.DistributeVertically -> state.appLanguage.str("align_distribute_v")
                DiagramAlignmentAction.MatchWidth -> state.appLanguage.str("ws_align_match_w")
                DiagramAlignmentAction.MatchHeight -> state.appLanguage.str("ws_align_match_h")
                DiagramAlignmentAction.MatchBothSizes -> state.appLanguage.str("ws_align_match_both")
            }
            state.statusMessage = state.appLanguage.str("ws_status_applied_alignment", actionLabel)
        }
    }
}
