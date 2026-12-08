package com.example.komposearkiv.diagram

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.OpenedArkProject
import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.UpdateConnectorCommand
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.export.DiagramSvgExporter
import com.example.komposearkiv.diagram.toolbox.ConnectorRelationshipPresets
import com.example.komposearkiv.diagram.toolbox.QuicklinkCatalog
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.workspace.WorkspaceStateHolder
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChenErAndTypographyTest {

    @Test
    fun diagramFontSpecRoundTripsStyleExAndStepsSizesLikeWord() {
        val custom = DiagramFontSpec(familyName = "Georgia", fontSizePt = 14)
        val encoded = custom.mergeIntoStyleEx("ShowTags=1;HideQuals=0;")
        assertTrue(encoded.contains("ShowTags=1"))
        assertTrue(encoded.contains("DiagramFont=Georgia"))
        assertTrue(encoded.contains("DiagramFontPt=14"))

        val parsed = DiagramFontSpec.fromStyleEx(encoded)
        assertEquals("Georgia", parsed.familyName)
        assertEquals(14, parsed.fontSizePt)
        assertEquals(14f / 12f, parsed.fontScale, 0.001f)
        assertTrue(parsed.svgFontFamilyCss.startsWith("'Georgia'"))

        val grown = parsed.stepSize(+1)
        assertEquals(16, grown.fontSizePt)
        val shrunk = parsed.stepSize(-1)
        assertEquals(12, shrunk.fontSizePt)
    }

    @Test
    fun chenErToolboxAndQuicklinkAreStrictlyScopedAndSupportPins() {
        val allowed = UmlToolboxCatalog.allowedObjectTypesForDiagram("Chen ER")
        assertEquals(
            setOf("ChenEntity", "ChenRelationship", "ChenSpecialization", "ChenAttribute", "Note"),
            allowed,
        )
        assertFalse(UmlToolboxCatalog.isObjectTypeAllowedInDiagram("Chen ER", "Class"))
        assertFalse(UmlToolboxCatalog.isObjectTypeAllowedInDiagram("Chen ER", "Package"))

        assertEquals(8.0f, ChenErGeometry.CHEN_ATTR_CIRCLE_RADIUS, 0.01f)
        assertEquals(28, ChenErGeometry.CHEN_ATTR_BOX_SIZE)

        val entityQl = QuicklinkCatalog.suggestionsFor("Chen ER", "ChenEntity")
        assertTrue(entityQl.any { it.targetObjectType == "ChenAttribute" && it.stereotype == "" })
        assertTrue(entityQl.any { it.targetObjectType == "ChenAttribute" && it.stereotype == "FK" })
        assertTrue(entityQl.any { it.targetObjectType == "ChenRelationship" && it.connectorType == "ChenLink" })
        assertTrue(entityQl.any { it.targetObjectType == "ChenSpecialization" && it.connectorType == "ChenSpecLink" })

        val specQl = QuicklinkCatalog.suggestionsFor("Chen ER", "ChenSpecialization")
        assertTrue(specQl.any { it.targetObjectType == "ChenEntity" && it.connectorType == "ChenSpecLink" })

        assertTrue(ChenErGeometry.isFilledFkOrKeyAttribute("FK"))
        assertTrue(ChenErGeometry.isFilledFkOrKeyAttribute("fk"))
        assertTrue(ChenErGeometry.isFilledFkOrKeyAttribute("PK"))
        assertTrue(ChenErGeometry.isPrimaryKeyAttribute("PK"))
        assertFalse(ChenErGeometry.isPrimaryKeyAttribute("FK"))
        assertFalse(ChenErGeometry.isFilledFkOrKeyAttribute(""))
        assertFalse(ChenErGeometry.isFilledFkOrKeyAttribute("common"))
    }

    @Test
    fun chenDiamondTriangleAndCirclePerimeterClippingAreExact() {
        val diamond = Rect(left = 300f, top = 160f, right = 460f, bottom = 240f)
        // Ray straight left from center (380, 200) -> hits left vertex (300, 200)
        val leftVertex = ChenErGeometry.clipSegmentToDiamondEdge(diamond, Offset(120f, 200f))
        assertEquals(300f, leftVertex.x, 0.05f)
        assertEquals(200f, leftVertex.y, 0.05f)

        // Ray straight down -> hits bottom vertex (380, 240)
        val bottomVertex = ChenErGeometry.clipSegmentToDiamondEdge(diamond, Offset(380f, 340f))
        assertEquals(380f, bottomVertex.x, 0.05f)
        assertEquals(240f, bottomVertex.y, 0.05f)

        // Diagonal ray hits exact L1 diamond boundary: |x - 380|/80 + |y - 200|/40 == 1
        val diagPt = ChenErGeometry.clipSegmentToDiamondEdge(diamond, Offset(520f, 310f))
        val l1 = abs(diagPt.x - 380f) / 80f + abs(diagPt.y - 200f) / 40f
        assertEquals(1f, l1, 0.01f)

        // Inverted triangle specialization perimeter clipping: top edge horizontal, slanted bottom sides
        val specTri = Rect(left = 362f, top = 220f, right = 438f, bottom = 266f)
        val topHit = ChenErGeometry.clipSegmentToInvertedTriangleEdge(specTri, Offset(400f, 120f))
        assertEquals(400f, topHit.x, 0.05f)
        assertEquals(220f, topHit.y, 0.05f)

        val circleCenter = Offset(100f, 100f)
        val clippedCircle = ChenErGeometry.clipSegmentToCircleEdge(
            circleCenter,
            ChenErGeometry.CHEN_ATTR_CIRCLE_RADIUS,
            Offset(100f, 200f),
        )
        assertEquals(100f, clippedCircle.x, 0.05f)
        assertEquals(108.0f, clippedCircle.y, 0.05f)
    }

    @Test
    fun chenStarterBlueprintAntennaGroupingAndSvgExportWork() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Datos"))
        val diag = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Ventas Chen", diagramType = "Chen ER"))
        SampleUmlModelFactory.populateStarterDiagram(repo, diag)

        val snap = DiagramRenderSnapshot.fromBundle(repo.loadDiagramBundle(diag.diagramId))
        val cliente = snap.elementsById.values.first { it.objectType == "ChenEntity" && it.name == "CLIENTE" }
        val compra = snap.elementsById.values.first { it.objectType == "ChenRelationship" && it.name == "compra" }
        assertEquals("N:M", compra.stereotype)

        val clientePinIds = ChenErGeometry.collectAttachedAttributeIds(
            parentObjectIds = setOf(cliente.objectId),
            connectors = snap.connectors,
            elementsById = snap.elementsById,
        )
        assertEquals(5, clientePinIds.size)
        val clientePins = clientePinIds.mapNotNull { snap.elementsById[it] }
        assertTrue(clientePins.any { it.name == "CodCliente" && ChenErGeometry.isPrimaryKeyAttribute(it.stereotype) })
        assertTrue(clientePins.any { it.name == "Nombre" && !ChenErGeometry.isFilledFkOrKeyAttribute(it.stereotype) })

        // Starter ChenLink connectors must have blank labels by default (never hardcoded 'es comprado')
        val chenLinks = snap.connectors.filter { it.connectorType == "ChenLink" }
        assertEquals(2, chenLinks.size)
        assertTrue(chenLinks.all { it.name.isEmpty() })

        val svg = DiagramSvgExporter.exportToSvg(
            snapshot = snap,
            diagramName = "Ventas Chen",
            routingMode = ConnectorRoutingMode.Orthogonal,
            fontSpec = DiagramFontSpec(familyName = "Verdana", fontSizePt = 14),
        )
        assertTrue(svg.contains("'Verdana'"))
        assertTrue(svg.contains("CLIENTE"))
        assertTrue(svg.contains("PRODUCTO"))
        assertFalse(svg.contains("es comprado"))
        assertTrue(svg.contains("r=\"8\""))
        assertTrue(svg.contains("text-decoration=\"underline\""))
        assertTrue(svg.contains("(1,n)"))
        assertTrue(svg.contains("N:M"))
    }

    @Test
    fun workspaceStateHolderAddsAndRemovesChenAntennaAttributes() {
        val holder = WorkspaceStateHolder()
        holder.createDiagramDirectly(
            diagramType = "Chen ER",
            customName = "Esquema Chen",
            requestedPkgId = null,
            seedBlueprint = false,
            fallbackProjName = "__unit_test_chen_unit__",
        )
        val activeDiag = holder.repo.getDiagram(holder.selectedDiagramId)!!
        // Blank canvas has 0 objects initially
        assertEquals(0, holder.loadActiveDiagramSnapshot().diagramObjects.size)

        holder.addPrimaryElementToActiveDiagram(activeDiag, holder.loadActiveDiagramSnapshot())
        val snapWithEntity = holder.loadActiveDiagramSnapshot()
        assertEquals(1, snapWithEntity.diagramObjects.size)
        val entityId = snapWithEntity.diagramObjects.single().objectId
        assertEquals("ChenEntity", snapWithEntity.elementsById[entityId]?.objectType)

        // Add 1 FK filled antenna pin and 1 common hollow antenna pin
        holder.addChenAntennaAttribute(activeDiag, snapWithEntity, entityId, "id_cliente_fk", isFkFilled = true)
        holder.addChenAntennaAttribute(activeDiag, holder.loadActiveDiagramSnapshot(), entityId, "correo", isFkFilled = false)

        val snapAfterPins = holder.loadActiveDiagramSnapshot()
        assertEquals(3, snapAfterPins.diagramObjects.size)
        assertEquals(2, snapAfterPins.connectors.count { it.connectorType == "ChenAttrLink" })

        val fkPin = snapAfterPins.elementsById.values.first { it.name == "id_cliente_fk" }
        val commonPin = snapAfterPins.elementsById.values.first { it.name == "correo" }
        assertTrue(ChenErGeometry.isFilledFkOrKeyAttribute(fkPin.stereotype))
        assertFalse(ChenErGeometry.isFilledFkOrKeyAttribute(commonPin.stereotype))

        // Delete one antenna pin
        holder.deleteChenAntennaAttribute(snapAfterPins, commonPin.objectId)
        assertEquals(2, holder.loadActiveDiagramSnapshot().diagramObjects.size)

        // Verify CodeEngineering SQL DDL generates CREATE TABLE from ChenEntity + attached FK antenna pin
        val sql = com.example.komposearkiv.codegen.CodeEngineering.generatePackageSource(
            repo = holder.repo,
            packageId = activeDiag.packageId,
            language = com.example.komposearkiv.codegen.CodeLanguage.SQL_DDL,
        )
        assertTrue(sql.contains("CREATE TABLE"))
        assertTrue(sql.contains("id_cliente_fk"))

        // Verify Auto-Layout keeps attached ChenAttribute pin anchored relative to its ChenEntity
        val beforeSnap = holder.loadActiveDiagramSnapshot()
        val beforeEntity = beforeSnap.diagramObjects.first { it.objectId == entityId }
        val beforePin = beforeSnap.diagramObjects.first { it.objectId == fkPin.objectId }
        val relDxBefore = beforePin.rectLeft - beforeEntity.rectLeft
        val relDyBefore = beforePin.rectTop - beforeEntity.rectTop

        holder.runAutoLayout(activeDiag, beforeSnap, directionLr = true)
        val afterSnap = holder.loadActiveDiagramSnapshot()
        val afterEntity = afterSnap.diagramObjects.first { it.objectId == entityId }
        val afterPin = afterSnap.diagramObjects.first { it.objectId == fkPin.objectId }
        assertEquals(relDxBefore, afterPin.rectLeft - afterEntity.rectLeft)
        assertEquals(relDyBefore, afterPin.rectTop - afterEntity.rectTop)
        val scratchPath = holder.activeProjectPath
        holder.dispose()
        if (scratchPath.isNotEmpty()) {
            runCatching {
                java.io.File(scratchPath).let { f ->
                    java.io.File(f.parentFile, "${f.name}-wal").delete()
                    java.io.File(f.parentFile, "${f.name}-shm").delete()
                    f.delete()
                }
            }
        }
    }

    @Test
    fun canonicalBilingualUmlTerminologyAndLanguageSwitchWork() {
        val diagramTypes = listOf(
            "Logical", "Sequence", "Use Case", "Data Modeling", "Chen ER",
            "Component", "Deployment", "Activity", "Statechart", "Package", "Requirements", "C4",
        )
        diagramTypes.forEach { dType ->
            val enCats = UmlToolboxCatalog.categoriesForDiagramType(dType, AppLanguage.EN)
            val esCats = UmlToolboxCatalog.categoriesForDiagramType(dType, AppLanguage.ES)
            assertTrue(enCats.isNotEmpty(), "EN toolbox empty for $dType")
            assertEquals(enCats.size, esCats.size, "Category count mismatch for $dType")

            val enLabels = enCats.flatMap { it.items }.map { it.label }
            val esLabels = esCats.flatMap { it.items }.map { it.label }
            // Verify canonical UML 2.5 relationship nouns instead of informal verbs
            assertFalse(enLabels.any { it == "Associate" || it == "Generalize" || it == "Realize" })
            assertTrue(esLabels.isNotEmpty())
        }

        assertEquals("Interface Realization", UmlTerminology.connectorTypeLabel("Realisation", "", AppLanguage.EN))
        assertEquals("Realización de Interfaz", UmlTerminology.connectorTypeLabel("Realisation", "", AppLanguage.ES))
        assertEquals("Diagrama Conceptual ER de Chen", UmlTerminology.diagramTypeTitle("Chen ER", AppLanguage.ES))

        val esQuicklinks = QuicklinkCatalog.suggestionsFor("Logical", "Class", null, AppLanguage.ES)
        assertTrue(esQuicklinks.any { it.label.contains("Asociación") || it.label.contains("Generalización") })

        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES)
        assertEquals(AppLanguage.ES, holder.appLanguage)
        assertEquals("Sin proyecto activo", holder.activeProjectLabel)
        holder.setLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.EN, holder.appLanguage)
        assertEquals("No current project", holder.activeProjectLabel)
        holder.dispose()
    }

    @Test
    fun directArkSaveFolderNestingAndAppSettingsWork() {
        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)

        // Saving with no project opens New Project dialog cleanly without crashing
        assertFalse(holder.saveProject())
        assertTrue(holder.showNewProjectDialog)
        holder.showNewProjectDialog = false

        // Create an isolated temporary .ark project and verify direct Ctrl+S saveProject()
        val tempProj = ArkivProjectStorage.createNewProject("__unit_test_ark_save__", seedSampleModel = false)
        try {
            holder.switchProject(tempProj)
            val rootPkg = holder.resolvePrincipalRootPackage()!!
            assertEquals(0, rootPkg.parentId)

            // 1. Right-click on root/folder creates nested subfolder inside that folder
            val domainFolder = holder.addSubPackage(parentPackageId = rootPkg.packageId, customName = "Dominio")!!
            assertEquals(rootPkg.packageId, domainFolder.parentId)

            // 2. Right-click on 'Dominio' creates nested child inside 'Dominio'
            val entitiesFolder = holder.addSubPackage(parentPackageId = domainFolder.packageId, customName = "Entidades")!!
            assertEquals(domainFolder.packageId, entitiesFolder.parentId)

            // 3. Even while 'Entidades' is selected, right-clicking OUTSIDE folders creates nested under Principal Root!
            assertEquals(entitiesFolder.packageId, holder.selectedPackageId)
            val infraUnderRoot = holder.addSubPackageUnderPrincipalRoot(customName = "Infraestructura")!!
            assertEquals(rootPkg.packageId, infraUnderRoot.parentId)

            // 4. Even if selectedPackageId is invalid (-99), addSubPackage falls back to Principal Root (never parentId = 0)
            holder.selectedPackageId = -99
            val fallbackNested = holder.addSubPackage(customName = "Aplicacion")!!
            assertEquals(rootPkg.packageId, fallbackNested.parentId)

            // 5. Rename package & checkpoint save directly to .ark
            holder.renamePackage(infraUnderRoot.packageId, "Infraestructura Cloud")
            assertEquals("Infraestructura Cloud", holder.repo.getPackage(infraUnderRoot.packageId)?.name)
            assertTrue(holder.saveProject())

            // 6. Program UI Font & Scale settings update cleanly
            holder.setUiFontFamily("SansSerif")
            assertEquals("SansSerif", holder.appSettings.uiFontFamilyName)
            holder.setUiFontScalePercent(110)
            assertEquals(110, holder.appSettings.uiFontScalePercent)
            holder.resetSettingsToDefaults()
            assertEquals("", holder.appSettings.uiFontFamilyName)
            assertEquals(100, holder.appSettings.uiFontScalePercent)
        } finally {
            holder.dispose()
            // Clean up temporary .ark test file
            val reopenCleanup = OpenedArkProject(InMemoryModelRepository(), 0, "", tempProj.projectPath)
            runCatching {
                java.io.File(tempProj.projectPath).let { f ->
                    java.io.File(f.parentFile, "${f.name}-wal").delete()
                    java.io.File(f.parentFile, "${f.name}-shm").delete()
                    f.delete()
                }
            }
            assertTrue(reopenCleanup.projectPath.isNotEmpty())
        }
    }

    @Test
    fun xmlStringCatalogHasFullKeyParityAndFormattingWorks() {
        val enKeys = com.example.komposearkiv.i18n.XmlStringCatalog.keysFor(AppLanguage.EN)
        val esKeys = com.example.komposearkiv.i18n.XmlStringCatalog.keysFor(AppLanguage.ES)

        assertTrue(enKeys.size >= 840, "Expected full 840+ key XML catalog in values/strings.xml, got ${enKeys.size}")
        assertEquals(
            emptySet(),
            enKeys - esKeys,
            "Missing Spanish keys in values-es/strings.xml: ${enKeys - esKeys}",
        )
        assertEquals(
            emptySet(),
            esKeys - enKeys,
            "Extra Spanish keys not in values/strings.xml: ${esKeys - enKeys}",
        )

        // Ensure every single XML entry in both English and Spanish resolves to a non-blank string
        enKeys.forEach { key ->
            val enVal = com.example.komposearkiv.i18n.XmlStringCatalog.get(AppLanguage.EN, key)
            val esVal = com.example.komposearkiv.i18n.XmlStringCatalog.get(AppLanguage.ES, key)
            assertTrue(enVal.isNotBlank(), "Blank English string in values/strings.xml for key '$key'")
            assertTrue(esVal.isNotBlank(), "Blank Spanish string in values-es/strings.xml for key '$key'")
            assertFalse(enVal == key, "Key '$key' fell back to raw key name in EN")
            assertFalse(esVal == key, "Key '$key' fell back to raw key name in ES")
        }

        // Verify parameterized XML string formatting (%1$d, %1$s, and %%)
        assertEquals(
            "Class Diagram 4",
            com.example.komposearkiv.i18n.XmlStringCatalog.get(AppLanguage.EN, "diag_new_logical", 4),
        )
        assertEquals(
            "Diagrama de Clases 4",
            com.example.komposearkiv.i18n.XmlStringCatalog.get(AppLanguage.ES, "diag_new_logical", 4),
        )
        assertEquals(
            "Nueva Carpeta en «Dominio»...",
            com.example.komposearkiv.i18n.XmlStringCatalog.get(AppLanguage.ES, "ctx_new_folder_in_root", "Dominio"),
        )
        assertEquals(
            "Escala de texto del programa: 115%",
            com.example.komposearkiv.i18n.XmlStringCatalog.get(AppLanguage.ES, "ws_status_ui_font_scale", 115),
        )
    }

    @Test
    fun customProjectDirectoryCreationAndPreviewWork() {
        val tempRoot = java.nio.file.Files.createTempDirectory("arkiv_custom_dir_test").toFile()
        val folderA = java.io.File(tempRoot, "carpeta_a")
        val folderB = java.io.File(tempRoot, "carpeta_b")
        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
        try {
            val previewBeforeCreate = ArkivProjectStorage.previewTargetProjectFilePath(
                projectFileName = "__unit_test_custom_loc__",
                directoryPath = folderA.absolutePath,
            )
            assertTrue(previewBeforeCreate.startsWith(folderA.absolutePath))
            assertTrue(previewBeforeCreate.endsWith("__unit_test_custom_loc__.ark"))

            // 1. New Project modal saves directly inside folderA
            val createdA = holder.createNewProjectInDirectory(
                projectName = "__unit_test_custom_loc__",
                targetDirectoryPath = folderA.absolutePath,
                seedReference = false,
                openLauncherAfter = false,
            )
            assertEquals(folderA.absolutePath, java.io.File(createdA.projectPath).parentFile.absolutePath)
            assertTrue(java.io.File(createdA.projectPath).isFile)
            assertEquals(folderA.absolutePath, holder.effectiveProjectDirectory)

            // Unique suffix suggestion within folderA now resolves to -2
            assertEquals(
                "__unit_test_custom_loc__-2",
                ArkivProjectStorage.suggestUniqueProjectName("__unit_test_custom_loc__", folderA.absolutePath),
            )
            holder.dispose()

            // 2. Diagram Launcher auto-initializes .ark project directly inside folderB when no project is open
            val launcherHolder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
            try {
                launcherHolder.createDiagramDirectly(
                    diagramType = "Logical",
                    customName = "Clases Dominio",
                    requestedPkgId = null,
                    seedBlueprint = false,
                    fallbackProjName = "__unit_test_launcher_loc__",
                    targetProjectDir = folderB.absolutePath,
                )
                val activePath = launcherHolder.activeProjectPath
                assertEquals(folderB.absolutePath, java.io.File(activePath).parentFile.absolutePath)
                assertTrue(java.io.File(activePath).isFile)
                assertEquals(folderB.absolutePath, launcherHolder.effectiveProjectDirectory)
            } finally {
                launcherHolder.dispose()
            }
        } finally {
            holder.dispose()
            runCatching { tempRoot.deleteRecursively() }
        }
    }

    @Test
    fun userHomeDefaultBrowsePathAndFullAppSettingsPersistenceRoundTrip() {
        val expectedHome = java.io.File(System.getProperty("user.home")).absolutePath
        assertEquals(expectedHome, ArkivProjectStorage.userHomeDirectoryPath())
        assertEquals(expectedHome, ArkivProjectStorage.defaultProjectsDirectoryPath())
        assertEquals(expectedHome, ArkivProjectStorage.resolveExistingBrowseDirectoryPath(""))
        assertEquals(expectedHome, ArkivProjectStorage.resolveExistingBrowseDirectoryPath("/__non_existent_root_dir__/foo"))

        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
        try {
            holder.setLanguage(AppLanguage.EN)
            holder.setUiFontFamily("Georgia")
            holder.setUiFontScalePercent(115)
            holder.setDefaultDiagramFontFromSettings(DiagramFontSpec(familyName = "Verdana", fontSizePt = 14))
            holder.setAutoCheckpointOnEdit(false)
            holder.setDefaultProjectDirectory("/tmp/custom-arkiv-models")
            holder.selectPerspective(com.example.komposearkiv.model.EaPerspective.DataEngineering)
            holder.toggleGrid()
            holder.selectRoutingMode(ConnectorRoutingMode.Tree)
            holder.selectStylePreset(com.example.komposearkiv.model.ElementStylePreset.FluentBlueprint)
            holder.setBrowserPaneVisible(true)
            holder.setToolboxPaneVisible(true)
            holder.toggleRightDockTab("Notes")
            holder.togglePinProject("/home/user/arq-banco.ark")
            holder.togglePinProject("/home/user/erp-datos.ark")

            val serialized = holder.snapshotCurrentSettings().toPropertyMap(timestampEpochMs = 1765000000123L)
            val restored = com.example.komposearkiv.settings.AppSettings.fromPropertyMap(serialized)

            assertEquals(AppLanguage.EN, restored.language)
            assertEquals("Georgia", restored.uiFontFamilyName)
            assertEquals(115, restored.uiFontScalePercent)
            assertEquals("Verdana", restored.defaultDiagramFontSpec.familyName)
            assertEquals(14, restored.defaultDiagramFontSpec.fontSizePt)
            assertFalse(restored.autoCheckpointOnEdit)
            assertEquals("/tmp/custom-arkiv-models", restored.defaultProjectDirectory)
            assertEquals(com.example.komposearkiv.model.EaPerspective.DataEngineering, restored.activePerspective)
            assertFalse(restored.showGrid)
            assertEquals(ConnectorRoutingMode.Tree, restored.routingMode)
            assertEquals(com.example.komposearkiv.model.ElementStylePreset.FluentBlueprint, restored.activeStylePreset)
            assertTrue(restored.showBrowserPane)
            assertTrue(restored.showToolboxPane)
            assertTrue(restored.showPropertiesPane)
            assertEquals("Notes", restored.activeRightTab)
            assertEquals(setOf("/home/user/arq-banco.ark", "/home/user/erp-datos.ark"), restored.pinnedProjectPaths)
            assertEquals(1765000000123L, restored.savedAtEpochMs)

            // Verify a new WorkspaceStateHolder initialized from restored AppSettings hydrates every single preference
            val rehydrated = WorkspaceStateHolder(
                initialLanguage = restored.language,
                initialSettings = restored,
                persistSettings = false,
            )
            assertEquals(AppLanguage.EN, rehydrated.appLanguage)
            assertEquals("Georgia", rehydrated.appSettings.uiFontFamilyName)
            assertEquals(115, rehydrated.appSettings.uiFontScalePercent)
            assertEquals("Verdana", rehydrated.defaultDiagramFontSpec.familyName)
            assertEquals(com.example.komposearkiv.model.EaPerspective.DataEngineering, rehydrated.activePerspective)
            assertFalse(rehydrated.showGrid)
            assertEquals(ConnectorRoutingMode.Tree, rehydrated.routingMode)
            assertEquals(com.example.komposearkiv.model.ElementStylePreset.FluentBlueprint, rehydrated.activeStylePreset)
            assertTrue(rehydrated.showBrowserPane)
            assertTrue(rehydrated.showToolboxPane)
            assertTrue(rehydrated.showPropertiesPane)
            assertEquals("Notes", rehydrated.activeRightTab)
            assertEquals(setOf("/home/user/arq-banco.ark", "/home/user/erp-datos.ark"), rehydrated.pinnedProjectPaths)
            rehydrated.dispose()
        } finally {
            holder.dispose()
        }
    }

    @Test
    fun chenSpecializationHierarchyAndEditableConnectorLabelsWork() {
        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
        try {
            holder.createDiagramDirectly(
                diagramType = "Chen ER",
                customName = "Jerarquía Empleados",
                requestedPkgId = null,
                seedBlueprint = false,
                fallbackProjName = "__unit_test_chen_spec__",
            )
            val diag = holder.repo.getDiagram(holder.selectedDiagramId)!!

            // 1. Place EMPLEADO supertype entity
            val entityTool = UmlToolboxCatalog.categoriesForDiagramType("Chen ER", AppLanguage.ES)
                .flatMap { it.items }
                .filterIsInstance<com.example.komposearkiv.diagram.toolbox.ToolboxEntry.NodeTool>()
                .first { it.objectType == "ChenEntity" }
            holder.placeToolboxNodeAt(diag, holder.loadActiveDiagramSnapshot(), entityTool, Offset(400f, 90f))
            val empleadoId = holder.loadActiveDiagramSnapshot().diagramObjects.single().objectId
            holder.renameElement(empleadoId, "ENTIDAD_1", "EMPLEADO")

            // 2. Quicklink create a ChenRelationship and verify connector label is EMPTY by default (never 'es comprado')
            val relQl = QuicklinkCatalog.suggestionsFor("Chen ER", "ChenEntity", null, AppLanguage.ES)
                .first { it.targetObjectType == "ChenRelationship" }
            holder.quicklinkCreateAndConnect(diag, holder.loadActiveDiagramSnapshot(), empleadoId, Offset(660f, 90f), relQl)
            val relConn = holder.loadActiveDiagramSnapshot().connectors.first { it.connectorType == "ChenLink" }
            assertEquals("", relConn.name)

            // User renames connector label via double-click/F2, supports Undo/Redo and clearing back to ""
            holder.renameConnector(relConn.connectorId, "", "pertenece a")
            assertEquals("pertenece a", holder.repo.getConnector(relConn.connectorId)?.name)
            holder.runUndo()
            assertEquals("", holder.repo.getConnector(relConn.connectorId)?.name)
            holder.runRedo()
            assertEquals("pertenece a", holder.repo.getConnector(relConn.connectorId)?.name)
            holder.renameConnector(relConn.connectorId, "pertenece a", "")
            assertEquals("", holder.repo.getConnector(relConn.connectorId)?.name)

            // 3. Quicklink create ChenSpecialization ('Tipo') below EMPLEADO + 3 subtype entities: ASTRONAUTA, TÉCNICO, CIENTÍFICO
            val specQl = QuicklinkCatalog.suggestionsFor("Chen ER", "ChenEntity", null, AppLanguage.ES)
                .first { it.targetObjectType == "ChenSpecialization" }
            holder.quicklinkCreateAndConnect(diag, holder.loadActiveDiagramSnapshot(), empleadoId, Offset(400f, 200f), specQl)
            val specEl = holder.loadActiveDiagramSnapshot().elementsById.values.first { it.objectType == "ChenSpecialization" }
            assertEquals("Tipo", specEl.name)

            val subQl = QuicklinkCatalog.suggestionsFor("Chen ER", "ChenSpecialization", null, AppLanguage.ES)
                .first { it.targetObjectType == "ChenEntity" }
            listOf(
                "ASTRONAUTA" to Offset(180f, 340f),
                "TÉCNICO" to Offset(400f, 340f),
                "CIENTÍFICO" to Offset(620f, 340f),
            ).forEach { (subName, pos) ->
                val beforeIds = holder.loadActiveDiagramSnapshot().elementsById.keys.toSet()
                holder.quicklinkCreateAndConnect(diag, holder.loadActiveDiagramSnapshot(), specEl.objectId, pos, subQl)
                val newSubId = (holder.loadActiveDiagramSnapshot().elementsById.keys - beforeIds).single()
                val oldName = holder.repo.getElement(newSubId)?.name.orEmpty()
                holder.renameElement(newSubId, oldName, subName)
            }

            val finalSnap = holder.loadActiveDiagramSnapshot()
            val rectMap = finalSnap.diagramObjects.associate {
                it.objectId to Rect(it.rectLeft.toFloat(), it.rectTop.toFloat(), it.rectRight.toFloat(), it.rectBottom.toFloat())
            }
            assertTrue(rectMap.size >= 6)
            val specRect = rectMap.getValue(specEl.objectId)
            val subtypeCenters = ChenErGeometry.collectConnectedSubtypeCenters(
                specializationId = specEl.objectId,
                triangleRect = specRect,
                connectors = finalSnap.connectors,
                rectByObjectId = rectMap,
                elementsById = finalSnap.elementsById,
            )
            assertEquals(3, subtypeCenters.size)
            val arc = ChenErGeometry.computeSpecializationArc(specRect, subtypeCenters)
            assertTrue(arc != null && arc.sweepAngleDeg > 40f)

            val svg = DiagramSvgExporter.exportToSvg(
                snapshot = finalSnap,
                diagramName = "Jerarquía Empleados",
                routingMode = ConnectorRoutingMode.Orthogonal,
            )
            assertTrue(svg.contains("<polygon"))
            assertTrue(svg.contains("EMPLEADO"))
            assertTrue(svg.contains("Tipo"))
            assertTrue(svg.contains("ASTRONAUTA"))
            assertTrue(svg.contains("TÉCNICO"))
            assertTrue(svg.contains("CIENTÍFICO"))
        } finally {
            val scratchPath = holder.activeProjectPath
            holder.dispose()
            if (scratchPath.isNotEmpty()) {
                runCatching {
                    java.io.File(scratchPath).let { f ->
                        java.io.File(f.parentFile, "${f.name}-wal").delete()
                        java.io.File(f.parentFile, "${f.name}-shm").delete()
                        f.delete()
                    }
                }
            }
        }
    }

    @Test
    fun domainTerminologyNeverLeaksUmlStereotypesIntoErNotations() {
        // 1. Chen ER relationship cardinality is formatted as [N:M], never «N:M»
        assertEquals("[N:M]", UmlTerminology.elementQualifierBadge("ChenRelationship", "N:M", "", AppLanguage.ES))
        assertEquals("compra [N:M]", UmlTerminology.elementBrowserDisplayLabel("compra", "ChenRelationship", "N:M", "", AppLanguage.ES))

        // 2. Chen ER strong vs weak entities & specialization constraints
        assertEquals("", UmlTerminology.elementQualifierBadge("ChenEntity", "", "", AppLanguage.ES))
        assertEquals("(Débil)", UmlTerminology.elementQualifierBadge("ChenEntity", "weak", "", AppLanguage.ES))
        assertEquals("DEPENDIENTE (Débil)", UmlTerminology.elementBrowserDisplayLabel("DEPENDIENTE", "ChenEntity", "weak", "", AppLanguage.ES))
        assertEquals("[Exclusiva, Total]", UmlTerminology.elementQualifierBadge("ChenSpecialization", "disjoint,total", "", AppLanguage.ES))
        assertEquals("[Exclusive]", UmlTerminology.elementQualifierBadge("ChenSpecialization", "disjoint", "", AppLanguage.EN))

        // 3. Physical ERD tables omit redundant «table» and format views/associative tables cleanly
        assertEquals("", UmlTerminology.elementQualifierBadge("Table", "table", "", AppLanguage.ES))
        assertEquals("accounts", UmlTerminology.elementBrowserDisplayLabel("accounts", "Table", "table", "", AppLanguage.ES))
        assertEquals("[VISTA]", UmlTerminology.elementQualifierBadge("Table", "view", "", AppLanguage.ES))
        assertEquals("v_ventas [VISTA]", UmlTerminology.elementBrowserDisplayLabel("v_ventas", "Table", "view", "", AppLanguage.ES))
        assertEquals("[ASOC]", UmlTerminology.elementQualifierBadge("Table", "junction", "", AppLanguage.ES))

        // 4. True UML elements retain canonical UML guillemets «...»
        assertEquals("«interface» PaymentGateway", UmlTerminology.elementBrowserDisplayLabel("PaymentGateway", "Interface", "interface", "", AppLanguage.EN))
        assertEquals("Dependencia «include»", UmlTerminology.connectorTypeLabel("Dependency", "include", AppLanguage.ES))

        // 5. ER / Chen connectors never append UML «FK» or «(1,n)» guillemets
        assertFalse(UmlTerminology.connectorTypeLabel("EROneToMany", "FK", AppLanguage.ES).contains("«"))
        assertEquals("Enlace de Participación (1,n)", UmlTerminology.connectorTypeLabel("ChenLink", "(1,n)", AppLanguage.ES))

        // 6. Context-aware column labels
        assertEquals("Cardinalidad", UmlTerminology.stereotypeColumnLabelForType("ChenRelationship", AppLanguage.ES))
        assertEquals("Tipo de Objeto SQL", UmlTerminology.stereotypeColumnLabelForType("Table", AppLanguage.ES))
        assertEquals("Clasificación / Estereotipo", UmlTerminology.stereotypeColumnLabelForType(null, AppLanguage.ES))
        assertEquals("Estereotipo", UmlTerminology.stereotypeColumnLabelForType("Class", AppLanguage.ES))

        // 7. Document generator formats Chen & Table elements without <<N:M>> or <<table>>
        val docGen = com.example.komposearkiv.docsgen.EaDocumentGenerator()
        docGen.newDocument("Modelo ER")
        docGen.insertElement(com.example.komposearkiv.core.model.EaElement(objectId = 1, packageId = 1, objectType = "ChenRelationship", name = "compra", stereotype = "N:M"))
        docGen.insertElement(com.example.komposearkiv.core.model.EaElement(objectId = 2, packageId = 1, objectType = "Table", name = "accounts", stereotype = "table"))
        val html = docGen.save(com.example.komposearkiv.docsgen.DocumentFormat.HTML)
        assertTrue(html.contains("compra <small>(ChenRelationship [N:M])</small>"))
        assertTrue(html.contains("accounts <small>(Table)</small>"))
        assertFalse(html.contains("&lt;&lt;N:M&gt;&gt;"))
        assertFalse(html.contains("&lt;&lt;table&gt;&gt;"))
    }

    @Test
    fun connectorRelationshipPresetsRespectEndpointsAndPreventCrossNotationLeaks() {
        // 1. Chen ER: Entity <-> Diamond offers participation variants only (never NoteLink or UML Class options)
        val baseChenLink = EaConnector(
            connectorId = 10,
            connectorType = ChenErGeometry.CONN_CHEN_LINK,
            startObjectId = 1,
            endObjectId = 2,
            destCard = "(1,n)",
        )
        val chenRelOpts = ConnectorRelationshipPresets.optionsFor(
            diagramType = "Chen ER",
            connector = baseChenLink,
            sourceObjectType = ChenErGeometry.OBJ_CHEN_ENTITY,
            targetObjectType = ChenErGeometry.OBJ_CHEN_RELATIONSHIP,
            lang = AppLanguage.ES,
        )
        assertEquals(listOf("chen_1n", "chen_0n", "chen_11", "chen_01", "chen_plain"), chenRelOpts.map { it.id })
        assertEquals(listOf("chen_1n"), chenRelOpts.filter { it.isActive(baseChenLink) }.map { it.id })

        // Recovery test: even if a Chen connector had been saved as NoteLink, Chen endpoints keep it in Chen ER
        val trappedChenConn = baseChenLink.copy(connectorType = "NoteLink", destCard = "")
        val recoveredOpts = ConnectorRelationshipPresets.optionsFor(
            diagramType = "Chen ER",
            connector = trappedChenConn,
            sourceObjectType = ChenErGeometry.OBJ_CHEN_ENTITY,
            targetObjectType = ChenErGeometry.OBJ_CHEN_RELATIONSHIP,
            lang = AppLanguage.ES,
        )
        assertEquals(listOf("chen_1n", "chen_0n", "chen_11", "chen_01", "chen_plain"), recoveredOpts.map { it.id })
        val restored0n = recoveredOpts.first { it.id == "chen_0n" }.apply(trappedChenConn)
        assertEquals(ChenErGeometry.CONN_CHEN_LINK, restored0n.connectorType)
        assertEquals("(0,n)", restored0n.destCard)
        assertFalse(restored0n.destIsNavigable, "Chen ER participation lines must never carry arrowheads")
        assertEquals("Unspecified", restored0n.direction)

        // Even if a legacy ChenLink had destIsNavigable = true, SVG export must emit 0 arrow polygons (only 1 diamond polygon)
        val chenEntityA = EaElement(objectId = 101, packageId = 1, objectType = ChenErGeometry.OBJ_CHEN_ENTITY, name = "CLIENTE")
        val chenRel = EaElement(objectId = 102, packageId = 1, objectType = ChenErGeometry.OBJ_CHEN_RELATIONSHIP, name = "compra", stereotype = "N:M")
        val legacyArrowChenConn = EaConnector(
            connectorId = 103,
            connectorType = ChenErGeometry.CONN_CHEN_LINK,
            startObjectId = 101,
            endObjectId = 102,
            destCard = "(1,n)",
            destIsNavigable = true,
            direction = "Source -> Destination",
        )
        val chenNoArrowSvg = DiagramSvgExporter.exportToSvg(
            snapshot = DiagramRenderSnapshot(
                diagramObjects = listOf(
                    EaDiagramObject(11, 9, 101, 40, 80, 184, 140),
                    EaDiagramObject(12, 9, 102, 300, 70, 448, 152),
                ),
                elementsById = mapOf(101 to chenEntityA, 102 to chenRel),
                attributesByObjectId = emptyMap(),
                operationsByObjectId = emptyMap(),
                connectors = listOf(legacyArrowChenConn),
            ),
            diagramName = "Chen Sin Flechas",
            routingMode = ConnectorRoutingMode.Orthogonal,
        )
        val polygonCount = "<polygon ".toRegex().findAll(chenNoArrowSvg).count()
        assertEquals(1, polygonCount, "Only the relationship diamond polygon must be rendered, zero arrow polygons")

        // Chen ER endpoint-locked connectors: Specialization branch & Attribute antenna (including discriminator on ▽)
        val specOpts = ConnectorRelationshipPresets.optionsFor(
            diagramType = "Chen ER",
            connector = baseChenLink.copy(connectorType = ChenErGeometry.CONN_CHEN_SPEC_LINK),
            sourceObjectType = ChenErGeometry.OBJ_CHEN_ENTITY,
            targetObjectType = ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
            lang = AppLanguage.ES,
        )
        assertEquals(listOf("chen_spec_branch"), specOpts.map { it.id })

        val discrimAntennaOpts = ConnectorRelationshipPresets.optionsFor(
            diagramType = "Chen ER",
            connector = baseChenLink.copy(connectorType = ChenErGeometry.CONN_CHEN_ATTR_LINK),
            sourceObjectType = ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
            targetObjectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE,
            lang = AppLanguage.ES,
        )
        assertEquals(listOf("chen_attr_stem"), discrimAntennaOpts.map { it.id })

        val noteOpts = ConnectorRelationshipPresets.optionsFor(
            diagramType = "Chen ER",
            connector = baseChenLink.copy(connectorType = "NoteLink"),
            sourceObjectType = ChenErGeometry.OBJ_CHEN_ENTITY,
            targetObjectType = "Note",
            lang = AppLanguage.ES,
        )
        assertEquals(listOf("note_link"), noteOpts.map { it.id })

        // 2. Physical ERD (Data Modeling): switching relationship type updates sourceCard & destCard atomically
        var erConn = EaConnector(
            connectorId = 20,
            connectorType = "EROneToMany",
            startObjectId = 3,
            endObjectId = 4,
            sourceCard = "1",
            destCard = "0..*",
        )
        val erOpts = ConnectorRelationshipPresets.optionsFor("Data Modeling", erConn, "Table", "Table", AppLanguage.ES)
        assertEquals(listOf("er_1n", "er_0n", "er_11", "er_mn"), erOpts.map { it.id })
        assertEquals(listOf("er_0n"), erOpts.filter { it.isActive(erConn) }.map { it.id })

        erConn = erOpts.first { it.id == "er_11" }.apply(erConn)
        assertEquals("EROneToOne", erConn.connectorType)
        assertEquals("1", erConn.sourceCard)
        assertEquals("0..1", erConn.destCard)

        erConn = erOpts.first { it.id == "er_mn" }.apply(erConn)
        assertEquals("ERManyToMany", erConn.connectorType)
        assertEquals("0..*", erConn.sourceCard)
        assertEquals("0..*", erConn.destCard)

        erConn = erOpts.first { it.id == "er_0n" }.apply(erConn)
        assertEquals("ERZeroToMany", erConn.connectorType)
        assertEquals("1", erConn.sourceCard)
        assertEquals("0..*", erConn.destCard)

        // Verify ERZeroToMany renders Crow's Foot optional ring (<circle>) in SVG export
        val erDiagram = EaDiagram(diagramId = 5, packageId = 1, name = "Physical", diagramType = "Data Modeling")
        val t1 = EaElement(objectId = 3, packageId = 1, objectType = "Table", name = "customers", stereotype = "table")
        val t2 = EaElement(objectId = 4, packageId = 1, objectType = "Table", name = "orders", stereotype = "table")
        val erSnapshot = DiagramRenderSnapshot(
            diagramObjects = listOf(
                EaDiagramObject(1, 5, 3, 40, 60, 220, 160),
                EaDiagramObject(2, 5, 4, 340, 60, 520, 160),
            ),
            elementsById = mapOf(3 to t1, 4 to t2),
            attributesByObjectId = emptyMap(),
            operationsByObjectId = emptyMap(),
            connectors = listOf(erConn),
        )
        val erSvg = DiagramSvgExporter.exportToSvg(
            snapshot = erSnapshot,
            diagramName = erDiagram.name,
            routingMode = ConnectorRoutingMode.Orthogonal,
        )
        assertTrue(erSvg.contains("<circle"), "ERZeroToMany must render Crow's Foot zero-ring in SVG")

        // 3. Use Case, Sequence, Component, Deployment, Architecture, Requirements, Package, Logical
        val ucInclude = EaConnector(connectorId = 30, connectorType = "Include", stereotype = "include", startObjectId = 5, endObjectId = 6)
        val ucOpts = ConnectorRelationshipPresets.optionsFor("Use Case", ucInclude, "UseCase", "UseCase", AppLanguage.ES)
        assertEquals(listOf("uc_include"), ucOpts.filter { it.isActive(ucInclude) }.map { it.id })
        val ucGen = ucOpts.first { it.id == "uc_gen" }.apply(ucInclude)
        assertEquals("Generalization", ucGen.connectorType)
        assertEquals("", ucGen.stereotype, "Auto-managed «include» stereotype must be cleared when switching to Generalization")

        val seqCreate = EaConnector(connectorId = 31, connectorType = "Sequence", stereotype = "create", startObjectId = 7, endObjectId = 8)
        val seqOpts = ConnectorRelationshipPresets.optionsFor("Sequence", seqCreate, "Lifeline", "Lifeline", AppLanguage.ES)
        assertEquals(listOf("seq_create"), seqOpts.filter { it.isActive(seqCreate) }.map { it.id })
        val seqReturn = seqOpts.first { it.id == "seq_return" }.apply(seqCreate)
        assertEquals("ReturnMessage", seqReturn.connectorType)
        assertEquals("", seqReturn.stereotype)

        assertEquals(4, ConnectorRelationshipPresets.optionsFor("Component", ucGen, "Component", "Interface", AppLanguage.ES).size)
        assertEquals(3, ConnectorRelationshipPresets.optionsFor("Deployment", ucGen, "Node", "Artifact", AppLanguage.ES).size)
        assertEquals(3, ConnectorRelationshipPresets.optionsFor("Architecture", ucGen, "Component", "Database", AppLanguage.ES).size)
        assertEquals(5, ConnectorRelationshipPresets.optionsFor("Requirements", ucGen, "Requirement", "UseCase", AppLanguage.ES).size)
        assertEquals(4, ConnectorRelationshipPresets.optionsFor("Package", ucGen, "Package", "Package", AppLanguage.ES).size)
        val logicalOpts = ConnectorRelationshipPresets.optionsFor("Logical", ucGen, "Class", "Class", AppLanguage.ES)
        assertEquals(7, logicalOpts.size)
        val backToAssoc = logicalOpts.first { it.id == "cls_assoc" }.apply(ucGen)
        assertEquals("Association", backToAssoc.connectorType)
        assertFalse(backToAssoc.destIsNavigable, "Switching Generalization -> Association must default to Sin Flecha")
        assertEquals("Unspecified", backToAssoc.direction)

        // 4. Undo / Redo via UpdateConnectorCommand
        val repo = InMemoryModelRepository()
        val saved = repo.saveConnector(baseChenLink)
        val updated = chenRelOpts.first { it.id == "chen_11" }.apply(saved)
        val cmdManager = DiagramCommandManager()
        cmdManager.execute(UpdateConnectorCommand(saved, updated), repo)
        assertEquals("(1,1)", repo.getConnector(saved.connectorId)?.destCard)
        assertTrue(cmdManager.undo(repo))
        assertEquals("(1,n)", repo.getConnector(saved.connectorId)?.destCard)
        assertTrue(cmdManager.redo(repo))
        assertEquals("(1,1)", repo.getConnector(saved.connectorId)?.destCard)
    }
}
