package com.example.komposearkiv.ui.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.CanvasDragGhostOverlay
import com.example.komposearkiv.ui.components.ElementUsageDialog
import com.example.komposearkiv.ui.components.FluentDiagramLauncherDialog
import com.example.komposearkiv.ui.components.FluentNewProjectDialog
import com.example.komposearkiv.ui.components.FluentSettingsDialog
import com.example.komposearkiv.workspace.WorkspaceStateHolder

@Composable
internal fun WorkspaceDragOverlayAndDialogsHost(
    state: WorkspaceStateHolder,
    rootOriginInWindowPx: Offset,
    activeDiagram: EaDiagram?,
    placedIdsOnActiveDiagram: Set<Int>,
    allPackages: List<EaPackage>,
) {
    // Cross-Pane Fluent Drag-and-Drop Ghost Overlay
    val dragPayload = state.activeDragPayload
    if (dragPayload != null) {
        CanvasDragGhostOverlay(
            payload = dragPayload,
            windowPosPx = state.dragWindowPosPx,
            rootOriginInWindowPx = rootOriginInWindowPx,
            canvasBoundsInWindowPx = state.canvasBoundsInWindowPx,
            centerBoundsInWindowPx = state.centerBoundsInWindowPx,
            viewport = state.viewport,
            activeDiagram = if (state.workspaceMode == WorkspaceViewMode.DiagramEditor) activeDiagram else null,
            placedObjectIds = placedIdsOnActiveDiagram,
        )
    }

    if (state.showNewProjectDialog) {
        val activeDefaultDir = state.effectiveProjectDirectory
        val suggestedProjName = remember(state.projectListRevision, state.openedProject, activeDefaultDir) {
            ArkivProjectStorage.suggestUniqueProjectName("proyecto-uml", activeDefaultDir)
        }
        FluentNewProjectDialog(
            suggestedProjectName = suggestedProjName,
            initialDirectoryPath = activeDefaultDir,
            uiFontFamilyName = state.appSettings.uiFontFamilyName,
            uiFontScalePercent = state.appSettings.uiFontScalePercent,
            onDismiss = { state.showNewProjectDialog = false },
            onCreateProject = { projName, targetDirPath, seedReference, openLauncherAfter ->
                state.launchCreateNewProjectInDirectory(
                    projectName = projName,
                    targetDirectoryPath = targetDirPath,
                    seedReference = seedReference,
                    openLauncherAfter = openLauncherAfter,
                )
            },
        )
    }

    if (state.showDiagramLauncher) {
        val activeDefaultDir = state.effectiveProjectDirectory
        val suggestedProjName = remember(state.projectListRevision, state.openedProject, activeDefaultDir) {
            ArkivProjectStorage.suggestUniqueProjectName("proyecto-uml", activeDefaultDir)
        }
        FluentDiagramLauncherDialog(
            initialDiagramType = state.launcherInitialDiagramType,
            initialPerspective = state.activePerspective,
            hasActiveProject = state.hasActiveProject,
            activeProjectLabel = state.activeProjectLabel,
            packages = allPackages,
            defaultPackageId = state.selectedPackageId,
            suggestedProjectName = suggestedProjName,
            initialProjectDirectoryPath = activeDefaultDir,
            uiFontFamilyName = state.appSettings.uiFontFamilyName,
            uiFontScalePercent = state.appSettings.uiFontScalePercent,
            onDismiss = { state.showDiagramLauncher = false },
            onConfirmCreate = { diagType, diagName, targetPkgId, seedStarter, newProjName, targetProjDir ->
                state.showDiagramLauncher = false
                state.createDiagramDirectly(
                    diagramType = diagType,
                    customName = diagName,
                    requestedPkgId = targetPkgId,
                    seedBlueprint = seedStarter,
                    fallbackProjName = newProjName,
                    targetProjectDir = targetProjDir,
                )
            },
        )
    }

    if (state.showSettingsDialog) {
        FluentSettingsDialog(
            settings = state.appSettings,
            hasActiveProject = state.hasActiveProject,
            activeProjectLabel = state.activeProjectLabel,
            activeProjectPath = state.activeProjectPath,
            onSelectLanguage = state::setLanguage,
            onSelectUiFontFamily = state::setUiFontFamily,
            onSelectUiFontScale = state::setUiFontScalePercent,
            onDefaultDiagramFontChange = state::setDefaultDiagramFontFromSettings,
            onToggleAutoCheckpoint = state::setAutoCheckpointOnEdit,
            onDefaultProjectDirectoryChange = state::setDefaultProjectDirectory,
            onSaveProjectNow = { state.saveProject() },
            onResetDefaults = state::resetSettingsToDefaults,
            onSaveAndClose = {
                state.saveSettingsExplicitly()
                state.showSettingsDialog = false
            },
            onDismiss = {
                state.saveSettingsExplicitly()
                state.showSettingsDialog = false
            },
            initialCategory = state.settingsInitialCategory,
        )
    }

    val usageTargetId = state.usageDialogElementId
    if (usageTargetId != null) {
        val usageTargetElement = remember(usageTargetId, state.modelRevision, state.openedProject) {
            state.repo.getElement(usageTargetId)
        }
        if (usageTargetElement != null) {
            val usages = remember(usageTargetId, state.modelRevision, state.openedProject) {
                ModelNavigationService.findDiagramsContainingElement(state.repo, usageTargetId)
            }
            ElementUsageDialog(
                element = usageTargetElement,
                usages = usages,
                activeDiagramId = state.selectedDiagramId,
                uiFontFamilyName = state.appSettings.uiFontFamilyName,
                uiFontScalePercent = state.appSettings.uiFontScalePercent,
                onOpenDiagramAndFocus = { diag ->
                    state.focusElementInDiagram(diag, usageTargetId)
                },
                onDismiss = state::dismissFindInDiagramsDialog,
            )
        } else {
            state.dismissFindInDiagramsDialog()
        }
    }
}
