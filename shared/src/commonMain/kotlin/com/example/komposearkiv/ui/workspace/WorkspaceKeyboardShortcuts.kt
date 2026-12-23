package com.example.komposearkiv.ui.workspace

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.SettingsCategoryTab
import com.example.komposearkiv.workspace.RibbonActionAvailability
import com.example.komposearkiv.workspace.WorkspaceStateHolder

internal fun Modifier.workspaceGlobalPreviewShortcuts(
    state: WorkspaceStateHolder,
    ribbonAvailability: RibbonActionAvailability,
    activeDiagram: EaDiagram?,
    activeSnapshot: DiagramRenderSnapshot,
    exportTextMeasurer: TextMeasurer,
    searchFocusRequester: FocusRequester,
    packageFilterFocusRequester: FocusRequester,
): Modifier = this.onPreviewKeyEvent { keyEvent ->
    if (keyEvent.type == KeyEventType.KeyDown) {
        val ctrlOrMeta = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
        when {
            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.S -> {
                if (ribbonAvailability.canSaveProject) {
                    state.saveProject()
                }
                true
            }
            ctrlOrMeta && keyEvent.key == Key.Comma -> {
                state.openSettingsDialog(SettingsCategoryTab.Language)
                true
            }
            ctrlOrMeta && keyEvent.key == Key.Q -> {
                runCatching { searchFocusRequester.requestFocus() }
                true
            }
            ctrlOrMeta && keyEvent.key == Key.F -> {
                if (ribbonAvailability.canSearchModel) {
                    state.setBrowserPaneVisible(true)
                    runCatching { packageFilterFocusRequester.requestFocus() }
                }
                true
            }
            ctrlOrMeta && keyEvent.key == Key.N -> {
                if (ribbonAvailability.canCreateDiagram) {
                    state.openDiagramLauncherForType()
                } else {
                    state.showNewProjectDialog = true
                }
                true
            }
            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.U -> {
                if (ribbonAvailability.canFindInDiagrams) {
                    state.openFindInDiagramsDialog()
                }
                true
            }
            ctrlOrMeta && keyEvent.isShiftPressed && keyEvent.key == Key.P -> {
                if (ribbonAvailability.canExportDiagram) {
                    state.runExportPng(activeDiagram, activeSnapshot, exportTextMeasurer)
                }
                true
            }
            ctrlOrMeta && keyEvent.isShiftPressed && keyEvent.key == Key.S -> {
                if (ribbonAvailability.canExportDiagram) {
                    state.runExportSvg(activeDiagram, activeSnapshot)
                }
                true
            }
            keyEvent.key == Key.Escape && state.activeDragPayload != null -> {
                state.cancelCanvasDrag()
                true
            }
            else -> false
        }
    } else {
        false
    }
}

internal fun Modifier.workspaceCanvasEditShortcuts(
    state: WorkspaceStateHolder,
    activeDiagram: EaDiagram?,
    activeSnapshot: DiagramRenderSnapshot,
): Modifier = this.onKeyEvent { keyEvent ->
    if (keyEvent.type == KeyEventType.KeyDown) {
        val ctrlOrMeta = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
        val canRunCanvasShortcuts = state.workspaceMode == WorkspaceViewMode.DiagramEditor &&
            state.canvasHasFocus &&
            !state.isCanvasInlineEditing
        when {
            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.Z && canRunCanvasShortcuts -> {
                state.runUndo()
                true
            }
            ctrlOrMeta && keyEvent.key == Key.Y && canRunCanvasShortcuts -> {
                state.runRedo()
                true
            }
            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.C && canRunCanvasShortcuts -> {
                state.copySelectionToClipboard(activeDiagram, activeSnapshot)
                true
            }
            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.V && canRunCanvasShortcuts -> {
                state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsNew)
                true
            }
            ctrlOrMeta && keyEvent.isShiftPressed && keyEvent.key == Key.V && canRunCanvasShortcuts -> {
                state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsLink)
                true
            }
            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.D && canRunCanvasShortcuts -> {
                state.duplicateSelection(activeDiagram, activeSnapshot)
                true
            }
            keyEvent.key == Key.Delete && canRunCanvasShortcuts -> {
                state.runDelete(activeSnapshot)
                true
            }
            else -> false
        }
    } else {
        false
    }
}
