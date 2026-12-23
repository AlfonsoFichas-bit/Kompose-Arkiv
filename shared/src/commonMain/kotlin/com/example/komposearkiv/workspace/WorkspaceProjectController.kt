package com.example.komposearkiv.workspace

import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.OpenedArkProject
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.security.SecurityAndVersioningManager
import com.example.komposearkiv.settings.AppSettingsStorage
import kotlinx.coroutines.launch

/**
 * Coordinates `.ark` SQLite project lifecycle operations: creation, switching, opening via native
 * FileKit dialogs, direct WAL flush saving, Save-As copies, and graceful session disposal.
 */
internal class WorkspaceProjectController(
    private val state: WorkspaceStateHolder,
) {
    val effectiveProjectDirectory: String
        get() = state.appSettings.effectiveProjectDirectory(ArkivProjectStorage.defaultProjectsDirectoryPath())

    val preferredSaveDirectoryPath: String
        get() {
            val projPath = state.openedProject?.projectPath?.trim().orEmpty()
            if (projPath.isNotEmpty()) {
                val sepIdx = maxOf(projPath.lastIndexOf('/'), projPath.lastIndexOf('\\'))
                if (sepIdx > 0) {
                    val parent = projPath.substring(0, sepIdx)
                    if (parent.isNotBlank()) return parent
                }
            }
            return effectiveProjectDirectory
        }

    fun createNewProjectInDirectory(
        projectName: String,
        targetDirectoryPath: String,
        seedReference: Boolean,
        openLauncherAfter: Boolean,
    ): OpenedArkProject {
        val chosenDir = targetDirectoryPath.trim().ifBlank { effectiveProjectDirectory }
        state.setDefaultProjectDirectory(chosenDir)
        val createdProj = ArkivProjectStorage.createNewProject(
            projectFileName = projectName,
            seedSampleModel = seedReference,
            targetDirectoryPath = chosenDir,
        )
        switchProject(createdProj)
        state.showNewProjectDialog = false
        if (openLauncherAfter) {
            state.openDiagramLauncherForType()
        }
        return createdProj
    }

    fun switchProject(next: OpenedArkProject) {
        val prev = state.openedProject
        if (prev != null && prev !== next) {
            ArkivProjectStorage.closeProject(prev)
        }
        val pkgs = next.repository.getAllPackages()
        state.openedProject = next
        state.emptyFallbackRepo = InMemoryModelRepository()
        state.commandManager = DiagramCommandManager()
        state.securityManager = SecurityAndVersioningManager()
        state.viewportByDiagramId.clear()
        state.openDiagramIds = emptyList()
        state.selectedDiagramId = 0
        state.selectedPackageId = pkgs.firstOrNull()?.packageId ?: 1
        state.expandedPackageIds = pkgs.map { it.packageId }.toSet()
        state.selectedObjectIds = emptySet()
        state.browserSelectedElementId = null
        state.selectedConnectorId = null
        state.clipboardPayload = null
        state.clipboardPasteStep = 0
        state.activeTool = null
        state.marqueeSelectMode = false
        state.stressTestActive = false
        state.packageFilterQuery = ""
        state.searchQuery = ""
        state.usageDialogElementId = null
        state.viewport = ViewportState()
        state.showBrowserPane = true
        state.showToolboxPane = false
        state.workspaceMode = WorkspaceViewMode.StartPage
        state.navHistory = listOf(NavHistoryEntry(WorkspaceViewMode.StartPage, 0))
        state.navIndex = 0
        state.modelRevision++
        state.projectListRevision++
        state.statusMessage = state.appLanguage.str("ws_status_loaded_repo", next.projectLabel)
    }

    fun promptOpenProject() {
        val scope = state.uiCoroutineScope
        if (scope != null) {
            scope.launch {
                ArkivProjectStorage.pickAndOpenProjectAsync(preferredSaveDirectoryPath)?.let(::switchProject)
            }
        } else {
            ArkivProjectStorage.pickAndOpenProject()?.let(::switchProject)
        }
    }

    /**
     * Direct `.ark` project save (`Ctrl+S` and Simplified Ribbon "Save .ark" / "Guardar .ark").
     * Flushes SQLite WAL frames directly into the active `.ark` file on disk without forcing
     * a Save-As dialog every time. If no `.ark` project is open yet, opens New Project modal.
     */
    fun saveProject(): Boolean {
        val active = state.openedProject
        if (active == null) {
            state.showNewProjectDialog = true
            state.statusMessage = state.appLanguage.str("ws_status_create_or_open_to_save")
            return false
        }
        val flushedPath = ArkivProjectStorage.saveActiveProject(active)
        if (flushedPath != null) {
            state.projectListRevision++
            state.statusMessage = state.appLanguage.str("ws_status_project_saved", active.projectLabel)
            return true
        }
        // Fallback if repository is purely in-memory with no disk path yet
        val scope = state.uiCoroutineScope
        if (scope != null) {
            scope.launch {
                val savedCopyPath = ArkivProjectStorage.pickAndSaveProjectCopyAsync(state.repo, preferredSaveDirectoryPath)
                if (savedCopyPath != null) {
                    ArkivProjectStorage.openProjectAtPath(savedCopyPath)?.let { reopened ->
                        state.openedProject = reopened
                    }
                    state.projectListRevision++
                    state.statusMessage = state.appLanguage.str("ws_status_saved_project_path", savedCopyPath)
                }
            }
            return true
        }
        val savedCopyPath = ArkivProjectStorage.pickAndSaveProjectCopy(state.repo)
        if (savedCopyPath != null) {
            ArkivProjectStorage.openProjectAtPath(savedCopyPath)?.let { reopened ->
                state.openedProject = reopened
            }
            state.projectListRevision++
            state.statusMessage = state.appLanguage.str("ws_status_saved_project_path", savedCopyPath)
            return true
        }
        return false
    }

    fun saveProjectCopy() {
        if (!state.hasActiveProject) {
            state.statusMessage = state.appLanguage.str("ws_status_create_or_open_to_copy")
            return
        }
        val scope = state.uiCoroutineScope
        if (scope != null) {
            scope.launch {
                val savedPath = ArkivProjectStorage.pickAndSaveProjectCopyAsync(state.repo, preferredSaveDirectoryPath)
                if (savedPath != null) {
                    state.projectListRevision++
                    state.statusMessage = state.appLanguage.str("ws_status_saved_ark_copy", savedPath)
                }
            }
        } else {
            val savedPath = ArkivProjectStorage.pickAndSaveProjectCopy(state.repo)
            if (savedPath != null) {
                state.projectListRevision++
                state.statusMessage = state.appLanguage.str("ws_status_saved_ark_copy", savedPath)
            }
        }
    }

    fun dispose() {
        if (state.persistSettings) {
            AppSettingsStorage.save(state.snapshotCurrentSettings())
        }
        if (state.appSettings.autoCheckpointOnEdit && state.openedProject != null) {
            runCatching { ArkivProjectStorage.saveActiveProject(state.openedProject) }
        }
        ArkivProjectStorage.closeProject(state.openedProject)
    }
}
