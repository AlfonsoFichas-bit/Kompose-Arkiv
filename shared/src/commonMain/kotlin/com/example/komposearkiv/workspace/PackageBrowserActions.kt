package com.example.komposearkiv.workspace

import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.ModelDiagramCleanupService
import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.security.SecurityAndVersioningManager

/**
 * Handles Project Browser hierarchy actions (root package resolution, subpackage creation,
 * renaming, tree expand/collapse, safe recursive deletion) and Diagram Launcher creation flows.
 */
internal class PackageBrowserActions(
    private val state: WorkspaceStateHolder,
) {
    fun openDiagramLauncherForType(initialType: String?) {
        state.launcherInitialDiagramType = initialType
            ?: state.activePerspective.diagramTypes.firstOrNull()
            ?: "Logical"
        state.showDiagramLauncher = true
    }

    fun openDiagramLauncherForPackage(packageId: Int, initialType: String?) {
        val allPkgs = state.repo.getAllPackages()
        if (allPkgs.any { it.packageId == packageId }) {
            state.selectedPackageId = packageId
            state.expandedPackageIds = state.expandedPackageIds + packageId
        }
        openDiagramLauncherForType(initialType)
    }

    fun createDiagramDirectly(
        diagramType: String,
        customName: String?,
        requestedPkgId: Int?,
        seedBlueprint: Boolean,
        fallbackProjName: String?,
        targetProjectDir: String?,
    ) {
        val targetProject = state.openedProject ?: run {
            val chosenDir = targetProjectDir?.trim()?.ifBlank { null } ?: state.effectiveProjectDirectory
            if (!targetProjectDir.isNullOrBlank()) {
                state.setDefaultProjectDirectory(chosenDir)
            }
            val autoProj = ArkivProjectStorage.createNewProject(
                projectFileName = fallbackProjName?.takeIf { it.isNotBlank() }
                    ?: ArkivProjectStorage.suggestUniqueProjectName("proyecto-uml", chosenDir),
                seedSampleModel = false,
                targetDirectoryPath = chosenDir,
            )
            val initPkgs = autoProj.initialPackages.ifEmpty { autoProj.repository.getAllPackages() }
            state.openedProject = autoProj
            state.commandManager = DiagramCommandManager()
            state.securityManager = SecurityAndVersioningManager()
            state.viewportByDiagramId.clear()
            state.openDiagramIds = emptyList()
            state.selectedDiagramId = 0
            state.selectedPackageId = initPkgs.firstOrNull()?.packageId ?: 1
            state.expandedPackageIds = initPkgs.map { it.packageId }.toSet()
            state.projectListRevision++
            autoProj
        }
        val targetRepo = targetProject.repository
        val pkgs = targetRepo.getAllPackages()
        val resolvedPkgId = requestedPkgId?.takeIf { id -> pkgs.any { it.packageId == id } }
            ?: state.selectedPackageId.takeIf { id -> pkgs.any { it.packageId == id } }
            ?: pkgs.firstOrNull()?.packageId
            ?: 1

        val num = targetRepo.getAllDiagrams().count { it.diagramType == diagramType } + 1
        val defaultTitle = UmlTerminology.diagramDefaultNewName(diagramType, num, state.appLanguage)
        val finalTitle = customName?.trim()?.takeIf { it.isNotEmpty() } ?: defaultTitle
        val initialStyleEx = state.defaultDiagramFontSpec.mergeIntoStyleEx("")
        val created = targetRepo.runInTransaction {
            val diag = targetRepo.saveDiagram(
                EaDiagram(
                    packageId = resolvedPkgId,
                    name = finalTitle,
                    diagramType = diagramType,
                    styleEx = initialStyleEx,
                ),
            )
            if (seedBlueprint) {
                SampleUmlModelFactory.populateStarterDiagram(targetRepo, diag)
            }
            diag
        }
        state.selectedPackageId = resolvedPkgId
        state.expandedPackageIds = state.expandedPackageIds + resolvedPkgId
        state.modelRevision++
        state.openDiagramInEditor(created)
        state.statusMessage = state.appLanguage.str(
            "ws_status_created_diagram",
            created.name,
            UmlTerminology.diagramTypeShortBadge(created.diagramType, state.appLanguage),
        )
    }

    fun resolvePrincipalRootPackage(): EaPackage? {
        val allPkgs = state.repo.getAllPackages()
        return allPkgs.firstOrNull { it.parentId == 0 } ?: allPkgs.firstOrNull()
    }

    fun addSubPackage(
        revealBrowserPane: Boolean,
        parentPackageId: Int?,
        customName: String?,
    ): EaPackage? {
        if (!state.hasActiveProject) {
            state.showNewProjectDialog = true
            return null
        }
        val allPkgs = state.repo.getAllPackages()
        val principalRoot = allPkgs.firstOrNull { it.parentId == 0 } ?: allPkgs.firstOrNull()
        val resolvedParentId = when {
            parentPackageId != null && allPkgs.any { it.packageId == parentPackageId } -> parentPackageId
            allPkgs.any { it.packageId == state.selectedPackageId } -> state.selectedPackageId
            principalRoot != null -> principalRoot.packageId
            else -> {
                val createdRoot = state.repo.savePackage(
                    EaPackage(
                        name = state.openedProject?.projectLabel?.removeSuffix(".ark")
                            ?: state.appLanguage.str("ws_default_root_model"),
                        parentId = 0,
                        tpos = 1,
                    ),
                )
                createdRoot.packageId
            }
        }
        val count = allPkgs.size + 1
        val pkgName = customName?.trim()?.takeIf { it.isNotEmpty() }
            ?: state.appLanguage.str("ws_default_pkg_name", count)
        val pkg = state.repo.savePackage(
            EaPackage(
                name = pkgName,
                parentId = resolvedParentId,
                tpos = count,
            ),
        )
        state.expandedPackageIds = state.expandedPackageIds + resolvedParentId + pkg.packageId
        state.selectedPackageId = pkg.packageId
        if (revealBrowserPane) state.showBrowserPane = true
        state.modelRevision++
        val parentLabel = allPkgs.firstOrNull { it.packageId == resolvedParentId }?.name ?: ""
        state.statusMessage = state.appLanguage.str("ws_status_created_folder_in", pkg.name, parentLabel)
        return pkg
    }

    fun addSubPackageUnderPrincipalRoot(
        customName: String?,
        revealBrowserPane: Boolean,
    ): EaPackage? {
        val rootId = resolvePrincipalRootPackage()?.packageId
        return addSubPackage(
            revealBrowserPane = revealBrowserPane,
            parentPackageId = rootId,
            customName = customName,
        )
    }

    fun renamePackage(pkgId: Int, newName: String) {
        if (!state.hasActiveProject) return
        val cleaned = newName.trim()
        if (cleaned.isEmpty()) return
        val existing = state.repo.getPackage(pkgId) ?: return
        state.repo.savePackage(existing.copy(name = cleaned))
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_renamed_folder", cleaned)
    }

    fun renameDiagram(diagId: Int, newName: String) {
        if (!state.hasActiveProject) return
        val cleaned = newName.trim()
        if (cleaned.isEmpty()) return
        val existing = state.repo.getDiagram(diagId) ?: return
        state.repo.saveDiagram(existing.copy(name = cleaned))
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_renamed_diagram", cleaned)
    }

    fun expandAllPackages() {
        val allIds = state.repo.getAllPackages().map { it.packageId }.toSet()
        state.expandedPackageIds = allIds
    }

    fun collapseSubpackages() {
        val rootIds = state.repo.getAllPackages().filter { it.parentId == 0 }.map { it.packageId }.toSet()
        state.expandedPackageIds = rootIds
    }

    fun deleteDiagram(diag: EaDiagram) {
        if (!state.hasActiveProject) return
        val cleanup = ModelDiagramCleanupService.deleteDiagramAndExclusiveComponents(
            repo = state.repo,
            diagramId = diag.diagramId,
        )
        state.viewportByDiagramId.remove(diag.diagramId)
        state.openDiagramIds = state.openDiagramIds - diag.diagramId

        if (cleanup.deletedExclusiveObjectIds.isNotEmpty()) {
            state.selectedObjectIds = state.selectedObjectIds - cleanup.deletedExclusiveObjectIds
            if (state.browserSelectedElementId != null &&
                state.browserSelectedElementId in cleanup.deletedExclusiveObjectIds
            ) {
                state.browserSelectedElementId = null
            }
            if (state.usageDialogElementId != null &&
                state.usageDialogElementId in cleanup.deletedExclusiveObjectIds
            ) {
                state.usageDialogElementId = null
            }
        }
        val activeConnId = state.selectedConnectorId
        if (activeConnId != null && state.repo.getConnector(activeConnId) == null) {
            state.selectedConnectorId = null
        }

        if (state.selectedDiagramId == diag.diagramId) {
            state.selectedObjectIds = emptySet()
            state.selectedConnectorId = null
            val nextId = state.openDiagramIds.lastOrNull() ?: 0
            state.selectedDiagramId = nextId
            state.viewport = if (nextId > 0) state.viewportByDiagramId[nextId] ?: ViewportState() else ViewportState()
            if (state.selectedDiagramId == 0) {
                state.workspaceMode = WorkspaceViewMode.StartPage
            }
        }
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_deleted_diagram", diag.name)
    }

    fun deletePackage(pkgId: Int) {
        if (!state.hasActiveProject) return
        val pkg = state.repo.getPackage(pkgId) ?: return
        if (pkg.parentId == 0) return
        state.repo.runInTransaction {
            state.repo.deletePackage(pkgId)
        }
        val remainingDiagIds = state.repo.getAllDiagrams().map { it.diagramId }.toSet()
        val remainingObjIds = state.repo.getAllElements().map { it.objectId }.toSet()
        val removedDiagIds = state.openDiagramIds.filterNot { it in remainingDiagIds }
        removedDiagIds.forEach { state.viewportByDiagramId.remove(it) }
        state.openDiagramIds = state.openDiagramIds.filter { it in remainingDiagIds }
        if (state.selectedDiagramId !in remainingDiagIds) {
            val nextId = state.openDiagramIds.lastOrNull() ?: 0
            state.selectedDiagramId = nextId
            state.viewport = if (nextId > 0) state.viewportByDiagramId[nextId] ?: ViewportState() else ViewportState()
            if (state.selectedDiagramId == 0) {
                state.workspaceMode = WorkspaceViewMode.StartPage
            }
        }
        state.selectedObjectIds = state.selectedObjectIds.intersect(remainingObjIds)
        if (state.browserSelectedElementId != null && state.browserSelectedElementId !in remainingObjIds) {
            state.browserSelectedElementId = null
        }
        state.expandedPackageIds = state.expandedPackageIds - pkgId
        state.selectedPackageId = state.repo.getAllPackages().firstOrNull()?.packageId ?: 1
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_deleted_package", pkg.name)
    }
}
