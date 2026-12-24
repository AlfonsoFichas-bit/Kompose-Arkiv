package com.example.komposearkiv

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.workspace.WorkspaceStateHolder
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProjectLifecycleAndDiagramCleanupTest {

    private fun withTempDir(block: (File) -> Unit) {
        val dir = Files.createTempDirectory("arkiv_lifecycle_test_").toFile()
        try {
            block(dir)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun closeActiveProjectFlushesWalResetsWorkspaceStateAndAllowsCleanReopen() = withTempDir { tempDir ->
        val state = WorkspaceStateHolder(initialLanguage = AppLanguage.ES)
        assertFalse(state.resolveRibbonAvailability(null, DiagramRenderSnapshot.EMPTY).canCloseProject)
        assertFalse(state.closeActiveProject())

        val created = state.createNewProjectInDirectory(
            projectName = "__unit_test_close_flow",
            targetDirectoryPath = tempDir.absolutePath,
            seedReference = false,
            openLauncherAfter = false,
        )
        val projectPath = created.projectPath
        assertTrue(state.hasActiveProject)
        assertTrue(created.initialPackages.isNotEmpty())

        state.createDiagramDirectly(
            diagramType = "Logical",
            customName = "Dominio Ventas",
            requestedPkgId = state.selectedPackageId,
            seedBlueprint = true,
            fallbackProjName = null,
        )
        val activeDiag = state.repo.getAllDiagrams().single()
        val snap = state.loadActiveDiagramSnapshot()
        assertTrue(snap.diagramObjects.isNotEmpty())
        state.selectedObjectIds = setOf(snap.diagramObjects.first().objectId)
        state.browserSelectedElementId = snap.diagramObjects.first().objectId
        state.showToolboxPane = true
        state.showPropertiesPane = true

        val availabilityWhileOpen = state.resolveRibbonAvailability(activeDiag, snap)
        assertTrue(availabilityWhileOpen.canCloseProject)

        val closed = state.closeActiveProject()
        assertTrue(closed)
        assertFalse(state.hasActiveProject)
        assertNull(state.openedProject)
        assertTrue(state.openDiagramIds.isEmpty())
        assertEquals(0, state.selectedDiagramId)
        assertTrue(state.selectedObjectIds.isEmpty())
        assertNull(state.browserSelectedElementId)
        assertFalse(state.showToolboxPane)
        assertFalse(state.showPropertiesPane)
        assertEquals(WorkspaceViewMode.StartPage, state.workspaceMode)
        assertFalse(state.resolveRibbonAvailability(null, DiagramRenderSnapshot.EMPTY).canCloseProject)

        // Reopen persisted .ark repository and confirm all saved data survived closing
        state.openProjectFromPath(projectPath)
        assertTrue(state.hasActiveProject)
        assertEquals(1, state.repo.getAllDiagrams().size)
        assertTrue(state.repo.getAllElements().isNotEmpty())
        state.closeActiveProject()
    }

    @Test
    fun deletingDiagramRemovesExclusiveComponentsFromExplorerIncludingChenAntennas() = withTempDir { tempDir ->
        val state = WorkspaceStateHolder(initialLanguage = AppLanguage.ES)
        state.createNewProjectInDirectory(
            projectName = "__unit_test_diag_cleanup",
            targetDirectoryPath = tempDir.absolutePath,
            seedReference = false,
            openLauncherAfter = false,
        )
        val rootPkgId = state.selectedPackageId

        // 1. Seed a Logical Class diagram and a Conceptual Chen ER diagram in the same package
        state.createDiagramDirectly(
            diagramType = "Logical",
            customName = "Clases Pedidos",
            requestedPkgId = rootPkgId,
            seedBlueprint = true,
            fallbackProjName = null,
        )
        val classDiag = state.repo.getAllDiagrams().single { it.name == "Clases Pedidos" }
        val classSnap = state.loadActiveDiagramSnapshot()
        assertTrue(classSnap.diagramObjects.isNotEmpty())
        state.browserSelectedElementId = classSnap.diagramObjects.first().objectId

        // Delete the Class diagram ("x" in Project Browser) -> package must have 0 leftover elements
        state.deleteDiagram(classDiag)
        assertTrue(state.repo.getAllDiagrams().isEmpty())
        assertTrue(state.repo.getAllElements().isEmpty(), "Expected all exclusive diagram elements to be removed")
        assertTrue(state.repo.getAllConnectors().isEmpty(), "Expected all exclusive connectors to be removed")
        assertTrue(state.repo.loadPackageTree().single().elements.isEmpty(), "Explorer tree must list no orphaned components")
        assertNull(state.browserSelectedElementId)

        // 2. Verify Chen ER diagram deletion also cleans up Chen entities, relationships, and antenna attributes
        state.createDiagramDirectly(
            diagramType = "Chen ER",
            customName = "Modelo Conceptual ER",
            requestedPkgId = rootPkgId,
            seedBlueprint = true,
            fallbackProjName = null,
        )
        val chenDiag = state.repo.getAllDiagrams().single()
        assertTrue(state.repo.getAllElements().isNotEmpty())
        state.deleteDiagram(chenDiag)
        assertTrue(state.repo.getAllDiagrams().isEmpty())
        assertTrue(state.repo.getAllElements().isEmpty(), "Expected Chen entities, relationships, and antenna attributes to be removed")
        state.closeActiveProject()
    }

    @Test
    fun deletingDiagramPreservesSharedElementsStillPlacedOnAnotherDiagram() = withTempDir { tempDir ->
        val state = WorkspaceStateHolder(initialLanguage = AppLanguage.EN)
        state.createNewProjectInDirectory(
            projectName = "__unit_test_shared_preserve",
            targetDirectoryPath = tempDir.absolutePath,
            seedReference = false,
            openLauncherAfter = false,
        )
        val pkgId = state.selectedPackageId

        state.createDiagramDirectly("Logical", "Diagram A", pkgId, seedBlueprint = true, fallbackProjName = null)
        val diagA = state.repo.getAllDiagrams().single { it.name == "Diagram A" }
        val snapA = state.loadActiveDiagramSnapshot()
        val sharedObjId = snapA.diagramObjects.first().objectId
        val sharedElement = state.repo.getElement(sharedObjId)!!
        val exclusiveIdsInA = snapA.diagramObjects.map { it.objectId }.filter { it != sharedObjId }.toSet()
        assertTrue(exclusiveIdsInA.isNotEmpty())

        // Create Diagram B and place sharedElement as a linked reference on Diagram B
        state.createDiagramDirectly("Logical", "Diagram B", pkgId, seedBlueprint = false, fallbackProjName = null)
        val diagB = state.repo.getAllDiagrams().single { it.name == "Diagram B" }
        val snapB = state.loadActiveDiagramSnapshot()
        state.placeExistingElementOnDiagram(diagB, snapB, sharedElement, Offset(180f, 160f))

        // Delete Diagram A -> exclusive elements of A are removed, but sharedElement on Diagram B remains intact
        state.deleteDiagram(diagA)

        val remainingIds = state.repo.getAllElements().map { it.objectId }.toSet()
        assertTrue(sharedObjId in remainingIds, "Shared element placed on Diagram B must be preserved")
        assertTrue(exclusiveIdsInA.none { it in remainingIds }, "Exclusive elements of Diagram A must be deleted")
        assertEquals(listOf(diagB.diagramId), state.repo.getAllDiagrams().map { it.diagramId })
        state.closeActiveProject()
    }

    @Test
    fun fastArkProjectCreationAndReopenPreservesSchemaAndPackages() = withTempDir { tempDir ->
        val created = ArkivProjectStorage.createNewProject(
            projectFileName = "__unit_test_fast_bootstrap",
            seedSampleModel = true,
            targetDirectoryPath = tempDir.absolutePath,
        )
        assertTrue(created.initialPackages.isNotEmpty())
        assertTrue(created.initialDiagramId > 0)
        val expectedPkgCount = created.repository.getAllPackages().size
        val expectedDiagCount = created.repository.getAllDiagrams().size
        ArkivProjectStorage.closeProject(created)

        // Reopen hits PRAGMA user_version fast-path without re-running DDL or seeding
        val reopened = ArkivProjectStorage.openProjectAtPath(created.projectPath)!!
        assertEquals(expectedPkgCount, reopened.initialPackages.size)
        assertEquals(expectedDiagCount, reopened.repository.getAllDiagrams().size)
        assertTrue(reopened.repository.getObjectTypes().isNotEmpty())
        ArkivProjectStorage.closeProject(reopened)
    }

    @Test
    fun closeProjectAndLoadingLocalizationStringsResolveInEnglishAndSpanish() {
        val keys = listOf(
            "menu_close_project_ark",
            "ribbon_close_project",
            "start_link_close_project",
            "browser_chip_close_project",
            "ws_cmd_close_project",
            "ws_status_closed_repo",
            "ws_status_loading_project",
            "ws_status_creating_project",
        )
        for (lang in listOf(AppLanguage.EN, AppLanguage.ES)) {
            for (key in keys) {
                val resolved = lang.str(key, "demo.ark")
                assertTrue(resolved.isNotBlank() && resolved != key, "Missing $lang translation for $key")
            }
        }
    }
}
