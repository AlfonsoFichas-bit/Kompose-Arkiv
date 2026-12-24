package com.example.komposearkiv.workspace

import com.example.komposearkiv.codegen.MdaModelTransformer
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.model.WorkspaceViewMode

/**
 * Pure domain availability policy governing which Ribbon, Title Bar, Document Bar,
 * Dock Strip, Start Page, and Status Bar actions are enabled vs. locked/disabled.
 *
 * When no `.ark` project is open ([hasActiveProject] == false), only repository
 * loading/creation (`Open .ark`, `New Project`, `Start Page`), global preferences
 * (`Settings`, `Language`, `Perspective`), and the `Project Browser` dock remain active;
 * all project-, model-, and diagram-mutating controls are locked.
 */
data class RibbonActionAvailability(
    val hasActiveProject: Boolean = false,
    val hasActiveDiagram: Boolean = false,
    // Always-available global & project-loading actions
    val canOpenStartPage: Boolean = true,
    val canOpenProject: Boolean = true,
    val canCreateNewProject: Boolean = true,
    val canOpenSettings: Boolean = true,
    val canToggleLanguage: Boolean = true,
    val canToggleBrowserPane: Boolean = true,
    val canChangeDiagramTheme: Boolean = true,
    // Project-level actions (require an open .ark repository)
    val canSaveProject: Boolean = false,
    val canCloseProject: Boolean = false,
    val canCreateDiagram: Boolean = false,
    val canAddPackage: Boolean = false,
    val canSearchModel: Boolean = false,
    val canOpenSpecificationManager: Boolean = false,
    val canOpenRelationshipMatrix: Boolean = false,
    val canOpenCodeEngineering: Boolean = false,
    val canGenerateReport: Boolean = false,
    val canOpenSimulation: Boolean = false,
    val canOpenMdgTechnologies: Boolean = false,
    val canOpenScripting: Boolean = false,
    val canOpenBaselines: Boolean = false,
    val canOpenInterchange: Boolean = false,
    val canTogglePropertiesPane: Boolean = false,
    val canRunBenchmark: Boolean = false,
    // Active-diagram canvas actions (require an open project AND an active diagram in DiagramEditor)
    val canToggleToolboxPane: Boolean = false,
    val canAddElementToDiagram: Boolean = false,
    val canExportDiagram: Boolean = false,
    val canSelectPointer: Boolean = false,
    val canToggleMinimap: Boolean = false,
    val canToggleGrid: Boolean = false,
    val canResetZoom: Boolean = false,
    val canEditDiagramFont: Boolean = false,
    val canEditDiagramStyle: Boolean = false,
    val canChangeRoutingMode: Boolean = false,
    val canAutoLayout: Boolean = false,
    val canTransformToPhysicalErd: Boolean = false,
    // Selection & Undo/Redo actions
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val canDeleteSelection: Boolean = false,
    val canFindInDiagrams: Boolean = false,
    val canAlignElements: Boolean = false,
    val canCopySelection: Boolean = false,
    val canPasteClipboard: Boolean = false,
    val canDuplicateSelection: Boolean = false,
) {
    /**
     * Returns true if [tab] contains at least one currently enabled action.
     * Used by the Ribbon Tab Strip to visually dim project-only tabs when no project is open.
     */
    fun hasAnyEnabledActionInTab(tab: RibbonTab): Boolean = when (tab) {
        RibbonTab.Start -> true
        RibbonTab.Configure -> true
        RibbonTab.Design -> hasActiveProject
        RibbonTab.Layout -> hasActiveDiagram
        RibbonTab.Develop -> hasActiveProject
        RibbonTab.Publish -> hasActiveProject
        RibbonTab.Simulate -> hasActiveProject
        RibbonTab.Specialize -> hasActiveProject
        RibbonTab.Construct -> hasActiveProject
        RibbonTab.Execute -> hasActiveProject
    }

    companion object {
        val NO_PROJECT_OPEN = resolve(
            hasActiveProject = false,
            workspaceMode = WorkspaceViewMode.StartPage,
            activeDiagram = null,
            diagramObjectCount = 0,
            selectedElementCount = 0,
            hasSelectedConnector = false,
            hasBrowserSelectedElement = false,
            canUndoHistory = false,
            canRedoHistory = false,
            stressTestActive = false,
        )

        fun resolve(
            hasActiveProject: Boolean,
            workspaceMode: WorkspaceViewMode,
            activeDiagram: EaDiagram?,
            diagramObjectCount: Int,
            selectedElementCount: Int,
            hasSelectedConnector: Boolean,
            hasBrowserSelectedElement: Boolean,
            canUndoHistory: Boolean,
            canRedoHistory: Boolean,
            hasClipboardPayload: Boolean = false,
            stressTestActive: Boolean = false,
        ): RibbonActionAvailability {
            if (!hasActiveProject) {
                return RibbonActionAvailability(
                    hasActiveProject = false,
                    hasActiveDiagram = false,
                )
            }
            val inDiagramEditor = workspaceMode == WorkspaceViewMode.DiagramEditor &&
                (activeDiagram != null || stressTestActive)
            val editableCanvas = inDiagramEditor && !stressTestActive && activeDiagram != null
            val hasSelectionOnCanvas = selectedElementCount > 0 || hasSelectedConnector
            val canTransformMda = editableCanvas &&
                MdaModelTransformer.isTransformableToPhysicalErd(activeDiagram.diagramType)

            return RibbonActionAvailability(
                hasActiveProject = true,
                hasActiveDiagram = inDiagramEditor,
                canSaveProject = true,
                canCloseProject = true,
                canCreateDiagram = true,
                canAddPackage = true,
                canSearchModel = true,
                canOpenSpecificationManager = true,
                canOpenRelationshipMatrix = true,
                canOpenCodeEngineering = true,
                canGenerateReport = true,
                canOpenSimulation = true,
                canOpenMdgTechnologies = true,
                canOpenScripting = true,
                canOpenBaselines = true,
                canOpenInterchange = true,
                canTogglePropertiesPane = true,
                canRunBenchmark = true,
                canToggleToolboxPane = inDiagramEditor,
                canAddElementToDiagram = editableCanvas,
                canExportDiagram = inDiagramEditor,
                canSelectPointer = inDiagramEditor,
                canToggleMinimap = inDiagramEditor,
                canToggleGrid = inDiagramEditor,
                canResetZoom = inDiagramEditor,
                canEditDiagramFont = editableCanvas,
                canEditDiagramStyle = editableCanvas,
                canChangeRoutingMode = inDiagramEditor,
                canAutoLayout = editableCanvas && diagramObjectCount > 0,
                canTransformToPhysicalErd = canTransformMda,
                canUndo = editableCanvas && canUndoHistory,
                canRedo = editableCanvas && canRedoHistory,
                canDeleteSelection = editableCanvas && hasSelectionOnCanvas,
                canFindInDiagrams = selectedElementCount > 0 || hasBrowserSelectedElement,
                canAlignElements = editableCanvas && selectedElementCount >= 2,
                canCopySelection = editableCanvas && selectedElementCount > 0,
                canPasteClipboard = editableCanvas && hasClipboardPayload,
                canDuplicateSelection = editableCanvas && selectedElementCount > 0,
            )
        }

        fun fromWorkspace(
            state: WorkspaceStateHolder,
            activeDiagram: EaDiagram?,
            activeSnapshot: DiagramRenderSnapshot,
        ): RibbonActionAvailability = resolve(
            hasActiveProject = state.hasActiveProject,
            workspaceMode = state.workspaceMode,
            activeDiagram = activeDiagram,
            diagramObjectCount = activeSnapshot.diagramObjects.size,
            selectedElementCount = state.selectedObjectIds.size,
            hasSelectedConnector = state.selectedConnectorId != null,
            hasBrowserSelectedElement = state.browserSelectedElementId != null,
            canUndoHistory = state.commandManager.canUndo,
            canRedoHistory = state.commandManager.canRedo,
            hasClipboardPayload = state.clipboardPayload?.isEmpty == false,
            stressTestActive = state.stressTestActive,
        )
    }
}
