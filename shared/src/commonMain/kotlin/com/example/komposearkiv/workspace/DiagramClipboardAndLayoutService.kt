package com.example.komposearkiv.workspace

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.codegen.MdaModelTransformer
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.MoveDiagramObjectsCommand
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.clipboard.DiagramClipboardService
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.clipboard.PastePreparationResult
import com.example.komposearkiv.diagram.layout.CLayoutManager
import com.example.komposearkiv.diagram.layout.LayoutRect
import com.example.komposearkiv.i18n.str

/**
 * Handles selection clipboard workflows (Copy, Paste as New, Paste as Link, Duplicate),
 * hierarchical diagram auto-layout (TB/LR with Chen antenna pin orbiting),
 * and MDA PIM-to-Physical ERD transformations.
 */
internal class DiagramClipboardAndLayoutService(
    private val state: WorkspaceStateHolder,
) {
    fun copySelectionToClipboard(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot): Boolean {
        if (!state.hasActiveProject || state.stressTestActive || activeDiagram == null) return false
        val captured = DiagramClipboardService.captureSelection(
            repo = state.repo,
            sourceDiagram = activeDiagram,
            snapshot = activeSnapshot,
            selectedObjectIds = state.selectedObjectIds,
        ) ?: return false
        state.clipboardPayload = captured
        state.clipboardPasteStep = 0
        state.statusMessage = state.appLanguage.str("ws_status_copied_elements", captured.entries.size)
        return true
    }

    fun pasteFromClipboard(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        mode: PasteMode,
        targetWorldOrigin: Offset?,
    ): Boolean {
        if (!state.hasActiveProject || state.stressTestActive || activeDiagram == null) return false
        val nextStep = state.clipboardPasteStep + 1
        val outcome = DiagramClipboardService.preparePaste(
            payload = state.clipboardPayload,
            targetDiagram = activeDiagram,
            targetSnapshot = activeSnapshot,
            mode = mode,
            pasteStep = nextStep,
            targetWorldOrigin = targetWorldOrigin,
        )
        return when (outcome) {
            PastePreparationResult.EmptyClipboard -> {
                state.statusMessage = state.appLanguage.str("ws_status_clipboard_empty")
                false
            }
            PastePreparationResult.NoCompatibleElements -> {
                state.statusMessage = state.appLanguage.str("ws_status_paste_incompatible")
                false
            }
            PastePreparationResult.AllElementsAlreadyOnDiagram -> {
                state.statusMessage = state.appLanguage.str("ws_status_paste_link_already_present")
                false
            }
            is PastePreparationResult.Ready -> {
                state.commandManager.execute(outcome.command, state.repo)
                state.clipboardPasteStep = nextStep
                state.selectedObjectIds = outcome.command.pastedObjectIds
                state.browserSelectedElementId = outcome.command.pastedObjectIds.firstOrNull()
                state.selectedConnectorId = null
                state.expandedPackageIds = state.expandedPackageIds + activeDiagram.packageId
                state.modelRevision++
                state.statusMessage = if (mode == PasteMode.AsLink) {
                    state.appLanguage.str("ws_status_pasted_link", outcome.command.pastedCount)
                } else {
                    state.appLanguage.str("ws_status_pasted_new", outcome.command.pastedCount)
                }
                true
            }
        }
    }

    fun duplicateSelection(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot): Boolean {
        if (!state.hasActiveProject || state.stressTestActive || activeDiagram == null) return false
        val outcome = DiagramClipboardService.prepareDuplicate(
            repo = state.repo,
            diagram = activeDiagram,
            snapshot = activeSnapshot,
            selectedObjectIds = state.selectedObjectIds,
        )
        return when (outcome) {
            is PastePreparationResult.Ready -> {
                state.commandManager.execute(outcome.command, state.repo)
                state.selectedObjectIds = outcome.command.pastedObjectIds
                state.browserSelectedElementId = outcome.command.pastedObjectIds.firstOrNull()
                state.selectedConnectorId = null
                state.expandedPackageIds = state.expandedPackageIds + activeDiagram.packageId
                state.modelRevision++
                state.statusMessage = state.appLanguage.str("ws_status_duplicated", outcome.command.pastedCount)
                true
            }
            else -> false
        }
    }

    fun runMdaTransformToPhysicalErd(activeDiagram: EaDiagram?) {
        if (state.stressTestActive) return
        if (!state.hasActiveProject || activeDiagram == null || !MdaModelTransformer.isTransformableToPhysicalErd(activeDiagram.diagramType)) {
            state.statusMessage = state.appLanguage.str("ws_status_mda_not_applicable")
            return
        }
        val targetTitle = state.appLanguage.str("mda_diag_suffix", activeDiagram.name)
        val result = MdaModelTransformer.transformToPhysicalErd(
            repo = state.repo,
            sourceDiagram = activeDiagram,
            targetDiagramName = targetTitle,
        )
        if (result == null) {
            state.statusMessage = state.appLanguage.str("ws_status_mda_empty")
            return
        }
        state.expandedPackageIds = state.expandedPackageIds + result.diagram.packageId
        state.modelRevision++
        state.openDiagramInEditor(result.diagram)
        state.statusMessage = state.appLanguage.str(
            "ws_status_mda_completed",
            result.diagram.name,
            result.tableCount,
            result.relationshipCount,
        )
    }

    fun runAutoLayout(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot, directionLr: Boolean) {
        if (state.stressTestActive || activeDiagram == null || activeSnapshot.diagramObjects.isEmpty()) return
        val lm = CLayoutManager()
        lm.initialize()
        lm.setDocumentSize(activeDiagram.cx, activeDiagram.cy)
        if (directionLr) {
            lm.setOptions("direction=LR")
        }
        val placements = activeSnapshot.diagramObjects
        placements.forEachIndexed { idx, obj ->
            val el = activeSnapshot.elementsById[obj.objectId]
            lm.addObject(
                id = obj.objectId.toLong(),
                idx = idx,
                flag = obj.objectId in state.selectedObjectIds,
                name = el?.name.orEmpty(),
                rect = LayoutRect(obj.rectLeft, obj.rectTop, obj.rectRight, obj.rectBottom),
                objectType = el?.objectType ?: "Class",
            )
        }
        activeSnapshot.connectors.forEachIndexed { idx, conn ->
            lm.addLink(
                id = conn.connectorId.toLong(),
                srcIdx = idx,
                dstIdx = idx,
                label = conn.name,
                srcObj = conn.startObjectId.toLong(),
                dstObj = conn.endObjectId.toLong(),
            )
        }
        if (lm.doLayout("Hierarchical")) {
            val origById = placements.associateBy { it.objectId }
            val rawUpdated = placements.mapIndexedNotNull { idx, orig ->
                val res = lm.getObject(idx) ?: return@mapIndexedNotNull null
                orig.copy(
                    rectLeft = res.rect.left,
                    rectTop = res.rect.top,
                    rectRight = res.rect.right,
                    rectBottom = res.rect.bottom,
                )
            }
            val updatedById = rawUpdated.associateBy { it.objectId }
            // Keep Chen antenna pins orbiting their parent ChenEntity / ChenRelationship after Auto-Layout
            val parentDeltaByPinId = HashMap<Int, Pair<Int, Int>>()
            for (conn in activeSnapshot.connectors) {
                val srcType = activeSnapshot.elementsById[conn.startObjectId]?.objectType
                val dstType = activeSnapshot.elementsById[conn.endObjectId]?.objectType
                val isChenParentSrc = srcType == ChenErGeometry.OBJ_CHEN_ENTITY ||
                    srcType == ChenErGeometry.OBJ_CHEN_RELATIONSHIP ||
                    srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
                val isChenParentDst = dstType == ChenErGeometry.OBJ_CHEN_ENTITY ||
                    dstType == ChenErGeometry.OBJ_CHEN_RELATIONSHIP ||
                    dstType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
                if (dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE && isChenParentSrc) {
                    val beforeP = origById[conn.startObjectId]
                    val afterP = updatedById[conn.startObjectId]
                    if (beforeP != null && afterP != null) {
                        parentDeltaByPinId[conn.endObjectId] =
                            (afterP.rectLeft - beforeP.rectLeft) to (afterP.rectTop - beforeP.rectTop)
                    }
                } else if (srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE && isChenParentDst) {
                    val beforeP = origById[conn.endObjectId]
                    val afterP = updatedById[conn.endObjectId]
                    if (beforeP != null && afterP != null) {
                        parentDeltaByPinId[conn.startObjectId] =
                            (afterP.rectLeft - beforeP.rectLeft) to (afterP.rectTop - beforeP.rectTop)
                    }
                }
            }
            val updated = rawUpdated.map { pl ->
                val delta = parentDeltaByPinId[pl.objectId]
                if (delta == null) {
                    pl
                } else {
                    pl.copy(
                        rectLeft = pl.rectLeft + delta.first,
                        rectTop = pl.rectTop + delta.second,
                        rectRight = pl.rectRight + delta.first,
                        rectBottom = pl.rectBottom + delta.second,
                    )
                }
            }
            state.commandManager.execute(MoveDiagramObjectsCommand(placements, updated), state.repo)
            state.modelRevision++
            state.statusMessage = if (directionLr) {
                state.appLanguage.str("ws_status_autolayout_lr")
            } else {
                state.appLanguage.str("ws_status_autolayout_tb")
            }
        }
    }
}
