package com.example.komposearkiv.diagram

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.canvas.AddElementToDiagramCommand
import com.example.komposearkiv.diagram.canvas.ConnectorRouter
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.MoveDiagramObjectsCommand
import com.example.komposearkiv.diagram.canvas.RenameElementCommand
import com.example.komposearkiv.diagram.canvas.SpatialHitTester
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.quicklinkHandleCenter
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.layout.CLayoutManager
import com.example.komposearkiv.diagram.layout.LayoutRect
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.komposearkiv.diagram.toolbox.QuicklinkCatalog
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.ui.components.applyForwardDelete
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiagramEngineTest {

    @Test
    fun viewportRoundTripAndZoomAtPivotStayInvariant() {
        val vp = ViewportState(panX = 120f, panY = -40f, zoom = 1.5f)
        val world = Offset(240f, 180f)
        val screen = vp.worldToScreen(world)
        val back = vp.screenToWorld(screen)
        assertEquals(world.x, back.x, 0.01f)
        assertEquals(world.y, back.y, 0.01f)

        val pivot = Offset(400f, 300f)
        val worldAtPivotBefore = vp.screenToWorld(pivot)
        val zoomed = vp.zoomAt(pivot, 1.25f)
        val worldAtPivotAfter = zoomed.screenToWorld(pivot)
        assertEquals(worldAtPivotBefore.x, worldAtPivotAfter.x, 0.05f)
        assertEquals(worldAtPivotBefore.y, worldAtPivotAfter.y, 0.05f)
    }

    @Test
    fun spatialHitTesterHandlesZOrderAndThousandNodes() {
        val tester = SpatialHitTester()
        val objects = (0 until 1000).map { i ->
            val col = i % 40
            val row = i / 40
            val x = 40 + col * 210
            val y = 40 + row * 140
            EaDiagramObject(
                instanceId = i + 1,
                diagramId = 1,
                objectId = i + 1,
                rectLeft = x,
                rectTop = y,
                rectRight = x + 170,
                rectBottom = y + 100,
                sequence = i,
            )
        }
        tester.rebuild(objects)

        val visible = tester.queryVisible(Rect(0f, 0f, 500f, 350f))
        assertTrue(visible.isNotEmpty())
        assertTrue(visible.size < 20)

        val hit = tester.hitTestObject(Offset(80f, 80f))
        assertNotNull(hit)
        assertEquals(1, hit.objectId)
        assertNull(tester.hitTestObject(Offset(-100f, -100f)))
    }

    @Test
    fun connectorRouterProducesClippedOrthogonalWaypoints() {
        val src = Rect(100f, 100f, 260f, 200f)
        val dst = Rect(420f, 260f, 580f, 360f)
        val pts = ConnectorRouter.computeWaypoints(src, dst, ConnectorRoutingMode.Orthogonal)
        assertEquals(4, pts.size)
        assertEquals(260f, pts.first().x, 0.1f)
        assertEquals(420f, pts.last().x, 0.1f)
    }

    @Test
    fun cLayoutManagerLaysOutHierarchyAndExcludesPorts() {
        val lm = CLayoutManager()
        lm.initialize()
        lm.setDocumentSize(1200, 900)
        lm.addObject(1L, 0, true, "Parent", LayoutRect(100, 100, 260, 200), "Class")
        lm.addObject(2L, 1, true, "Child", LayoutRect(100, 100, 260, 200), "Class")
        lm.addObject(3L, 2, true, "Port1", LayoutRect(250, 140, 270, 160), "Port")
        lm.addLink(10L, 0, 1, "extends", 2L, 1L)

        assertTrue(lm.doLayout("Hierarchical"))
        val parentRes = lm.getObject(0)!!
        val childRes = lm.getObject(1)!!
        val portRes = lm.getObject(2)!!

        // Child is placed in layer 1 below Parent (layer 0)
        assertTrue(parentRes.rect.top > childRes.rect.bottom)
        // Port is excluded from layout repositioning
        assertEquals(250, portRes.rect.left)
        assertTrue(lm.getLink(0)!!.waypoints.size >= 2)
    }

    @Test
    fun diagramCommandManagerSupportsUndoAndRedo() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Root"))
        val diagram = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Main", diagramType = "Logical"))
        val mgr = DiagramCommandManager()

        val addCmd = AddElementToDiagramCommand(
            diagramId = diagram.diagramId,
            initialElement = EaElement(packageId = pkg.packageId, objectType = "Class", name = "Invoice"),
            initialPlacement = EaDiagramObject(diagramId = diagram.diagramId, objectId = 0, rectLeft = 50, rectTop = 50, rectRight = 220, rectBottom = 160),
        )
        mgr.execute(addCmd, repo)
        val placed = repo.getDiagramObjects(diagram.diagramId).single()

        val moved = placed.copy(rectLeft = 200, rectTop = 200, rectRight = 370, rectBottom = 310)
        mgr.execute(MoveDiagramObjectsCommand(listOf(placed), listOf(moved)), repo)
        assertEquals(200, repo.getDiagramObjects(diagram.diagramId).single().rectLeft)

        mgr.execute(RenameElementCommand(placed.objectId, "Invoice", "Receipt"), repo)
        assertEquals("Receipt", repo.getElement(placed.objectId)?.name)

        assertTrue(mgr.undo(repo))
        assertEquals("Invoice", repo.getElement(placed.objectId)?.name)
        assertTrue(mgr.undo(repo))
        assertEquals(50, repo.getDiagramObjects(diagram.diagramId).single().rectLeft)
        assertTrue(mgr.redo(repo))
        assertEquals(200, repo.getDiagramObjects(diagram.diagramId).single().rectLeft)
    }

    @Test
    fun toolboxCatalogAdaptsStrictlyByDiagramType() {
        val classNodes = UmlToolboxCatalog.allowedObjectTypesForDiagram("Logical")
        assertTrue("Class" in classNodes && "Interface" in classNodes && "Enumeration" in classNodes)
        assertTrue("Package" !in classNodes && "Requirement" !in classNodes && "UseCase" !in classNodes)

        val ucItems = UmlToolboxCatalog.categoriesForDiagramType("Use Case").flatMap { it.items }
        val ucNodes = UmlToolboxCatalog.allowedObjectTypesForDiagram("Use Case")
        assertTrue(ucItems.any { it.label == "System Boundary" })
        assertTrue(ucItems.any { it.label == "Actor" })
        assertTrue(ucItems.any { it.label == "Use Case" })
        assertEquals(setOf("Boundary", "Actor", "UseCase", "Note"), ucNodes)
        assertTrue(ucItems.none { it.label == "Package" || it.label == "Requirement" || it.label == "Realize" })

        assertEquals(setOf("Lifeline", "Fragment", "Note"), UmlToolboxCatalog.allowedObjectTypesForDiagram("Sequence"))
        assertEquals(setOf("Table", "Enumeration", "Note"), UmlToolboxCatalog.allowedObjectTypesForDiagram("Data Modeling"))
        assertTrue("Database" !in UmlToolboxCatalog.allowedObjectTypesForDiagram("Component"))
        assertTrue("Package" !in UmlToolboxCatalog.allowedObjectTypesForDiagram("Component"))
        assertEquals(setOf("Node", "Device", "Artifact", "Boundary", "Note"), UmlToolboxCatalog.allowedObjectTypesForDiagram("Deployment"))
        assertEquals(setOf("Boundary", "Actor", "Component", "Database", "Note"), UmlToolboxCatalog.allowedObjectTypesForDiagram("Architecture"))
        assertEquals(setOf("Requirement", "Note"), UmlToolboxCatalog.allowedObjectTypesForDiagram("Requirements"))
        assertEquals(setOf("Package", "Note"), UmlToolboxCatalog.allowedObjectTypesForDiagram("Package"))

        // Verify Quicklink suggestions across all 12 diagram types only create valid elements for that diagram
        val allTypes = listOf(
            "Logical", "Use Case", "Sequence", "Data Modeling", "Chen ER", "Activity",
            "Statechart", "Component", "Deployment", "Architecture", "Requirements", "Package",
        )
        for (diagramType in allTypes) {
            val allowed = UmlToolboxCatalog.allowedObjectTypesForDiagram(diagramType)
            for (srcType in allowed) {
                val suggestions = QuicklinkCatalog.suggestionsFor(diagramType, srcType)
                assertTrue(
                    suggestions.all { it.targetObjectType in allowed },
                    "Quicklink in '$diagramType' from '$srcType' suggested disallowed target: $suggestions",
                )
            }
        }
    }

    @Test
    fun spatialHitTesterSelectsUseCasesInsideSystemBoundary() {
        val tester = SpatialHitTester()
        val boundaryEl = EaElement(objectId = 10, packageId = 1, objectType = "Boundary", name = "System Boundary")
        val ucEl = EaElement(objectId = 11, packageId = 1, objectType = "UseCase", name = "Place Order")
        // Even if Boundary was added AFTER UseCase (higher sequence), inner UseCase remains selectable
        val ucPlacement = EaDiagramObject(instanceId = 1, diagramId = 1, objectId = 11, rectLeft = 240, rectTop = 160, rectRight = 410, rectBottom = 245, sequence = 1)
        val boundaryPlacement = EaDiagramObject(instanceId = 2, diagramId = 1, objectId = 10, rectLeft = 180, rectTop = 90, rectRight = 520, rectBottom = 340, sequence = 5)

        tester.rebuild(
            objects = listOf(ucPlacement, boundaryPlacement),
            elementsById = mapOf(10 to boundaryEl, 11 to ucEl),
        )

        val hitInnerUseCase = tester.hitTestObject(Offset(310f, 200f))
        assertNotNull(hitInnerUseCase)
        assertEquals(11, hitInnerUseCase.objectId)

        val hitBoundaryHeader = tester.hitTestObject(Offset(220f, 108f))
        assertNotNull(hitBoundaryHeader)
        assertEquals(10, hitBoundaryHeader.objectId)
    }

    @Test
    fun quicklinkCatalogAndHandleHitTestWork() {
        val ucActorSuggestions = QuicklinkCatalog.suggestionsFor("Use Case", "Actor")
        assertTrue(ucActorSuggestions.any { it.connectorType == "Association" && it.targetObjectType == "UseCase" })

        val ucIncludeSuggestions = QuicklinkCatalog.suggestionsFor("Use Case", "UseCase", "UseCase")
        assertTrue(ucIncludeSuggestions.any { it.stereotype == "include" })
        assertTrue(ucIncludeSuggestions.any { it.stereotype == "extend" })

        val tester = SpatialHitTester()
        val obj = EaDiagramObject(instanceId = 1, diagramId = 1, objectId = 1, rectLeft = 100, rectTop = 100, rectRight = 280, rectBottom = 220)
        val handleCenter = quicklinkHandleCenter(obj.toRect())
        assertTrue(tester.hitTestQuicklinkHandle(handleCenter, obj))
    }

    @Test
    fun sequenceLifelineSelfConnectorAndAlignmentToolsWork() {
        val lifeA = Rect(80f, 60f, 210f, 380f)
        val lifeB = Rect(320f, 60f, 450f, 380f)
        val seqPts = ConnectorRouter.computeWaypoints(
            source = lifeA,
            target = lifeB,
            isLifelinePair = true,
            messageIndex = 1,
        )
        assertEquals(2, seqPts.size)
        assertEquals(seqPts[0].y, seqPts[1].y, 0.01f)

        val selfPts = ConnectorRouter.computeWaypoints(lifeA, lifeA, ConnectorRoutingMode.Orthogonal)
        assertTrue(selfPts.size >= 4)

        val a = EaDiagramObject(instanceId = 1, diagramId = 1, objectId = 1, rectLeft = 40, rectTop = 60, rectRight = 140, rectBottom = 140)
        val b = EaDiagramObject(instanceId = 2, diagramId = 1, objectId = 2, rectLeft = 220, rectTop = 180, rectRight = 400, rectBottom = 290)
        val alignedLeft = com.example.komposearkiv.diagram.canvas.DiagramAlignmentHelper.apply(
            listOf(a, b),
            com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction.AlignLeft,
        )
        assertEquals(40, alignedLeft[0].rectLeft)
        assertEquals(40, alignedLeft[1].rectLeft)

        val matchedSize = com.example.komposearkiv.diagram.canvas.DiagramAlignmentHelper.apply(
            listOf(a, b),
            com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction.MatchBothSizes,
        )
        assertEquals(matchedSize[0].rectRight - matchedSize[0].rectLeft, matchedSize[1].rectRight - matchedSize[1].rectLeft)

        // Verify ERD, Sequence, Architecture toolboxes
        assertTrue(UmlToolboxCatalog.categoriesForDiagramType("Sequence").flatMap { it.items }.any { it.label == "Lifeline" })
        assertTrue(UmlToolboxCatalog.categoriesForDiagramType("Data Modeling").flatMap { it.items }.any { it.label == "Table" })
        assertTrue(UmlToolboxCatalog.categoriesForDiagramType("Architecture").flatMap { it.items }.any { it.label.contains("Container") })
    }

    @Test
    fun forwardDeleteSuprRemovesCharactersAndSelectionsCleanly() {
        // 1. Caret in middle of word ("Actor|1" -> "Actor|")
        val mid = TextFieldValue(text = "Actor1", selection = TextRange(5))
        val afterMid = applyForwardDelete(mid)
        assertEquals("Actor", afterMid.text)
        assertEquals(TextRange(5), afterMid.selection)

        // 2. Caret at start ("|UseCase" -> "|seCase")
        val start = TextFieldValue(text = "UseCase", selection = TextRange(0))
        val afterStart = applyForwardDelete(start)
        assertEquals("seCase", afterStart.text)
        assertEquals(TextRange(0), afterStart.selection)

        // 3. Active selection range ("System |Boundary|" -> "System |")
        val selected = TextFieldValue(text = "System Boundary", selection = TextRange(7, 15))
        val afterSelected = applyForwardDelete(selected)
        assertEquals("System ", afterSelected.text)
        assertEquals(TextRange(7), afterSelected.selection)

        // 4. Ctrl+Delete forward word removal ("|System Boundary" -> "| Boundary")
        val ctrlWord = applyForwardDelete(TextFieldValue(text = "System Boundary", selection = TextRange(0)), ctrlPressed = true)
        assertEquals(" Boundary", ctrlWord.text)
        assertEquals(TextRange(0), ctrlWord.selection)

        // 5. Caret already at end stays safe no-op
        val atEnd = TextFieldValue(text = "Cliente", selection = TextRange(7))
        assertEquals(atEnd, applyForwardDelete(atEnd))
    }

    @Test
    fun workspaceStateHolderPreservesPerTabViewportAndCapsOpenTabs() {
        val holder = com.example.komposearkiv.workspace.WorkspaceStateHolder(maxOpenTabs = 4)
        val d1 = EaDiagram(diagramId = 1, packageId = 1, name = "D1", diagramType = "Logical")
        val d2 = EaDiagram(diagramId = 2, packageId = 1, name = "D2", diagramType = "Use Case")
        val d3 = EaDiagram(diagramId = 3, packageId = 1, name = "D3", diagramType = "Sequence")
        val d4 = EaDiagram(diagramId = 4, packageId = 1, name = "D4", diagramType = "Data Modeling")
        val d5 = EaDiagram(diagramId = 5, packageId = 1, name = "D5", diagramType = "Architecture")

        holder.openDiagramInEditor(d1)
        holder.updateViewport(ViewportState(panX = 110f, panY = 15f, zoom = 1.1f))

        holder.openDiagramInEditor(d2)
        assertEquals(ViewportState(), holder.viewport)
        holder.updateViewport(ViewportState(panX = -240f, panY = 85f, zoom = 1.4f))

        holder.openDiagramInEditor(d3)
        holder.updateViewport(ViewportState(panX = 40f, panY = -120f, zoom = 0.85f))

        holder.openDiagramInEditor(d4)
        holder.updateViewport(ViewportState(panX = 320f, panY = 210f, zoom = 1.75f))

        // Opening 5th tab when maxOpenTabs=4 evicts oldest tab D1 and its cached viewport
        holder.openDiagramInEditor(d5)
        holder.updateViewport(ViewportState(panX = -50f, panY = -60f, zoom = 1.25f))

        assertEquals(listOf(2, 3, 4, 5), holder.openDiagramIds)
        assertNull(holder.cachedViewportFor(1))

        // Switching back to D2 restores D2's exact camera zoom and pan
        holder.selectDiagramTab(2)
        assertEquals(ViewportState(panX = -240f, panY = 85f, zoom = 1.4f), holder.viewport)

        // Switching to D4 restores D4's exact camera zoom and pan
        holder.selectDiagramTab(4)
        assertEquals(ViewportState(panX = 320f, panY = 210f, zoom = 1.75f), holder.viewport)

        // Closing D4 falls back to D5 and restores D5's viewport while cleaning D4's cached viewport
        holder.closeDiagramTab(4)
        assertNull(holder.cachedViewportFor(4))
        assertEquals(5, holder.selectedDiagramId)
        assertEquals(ViewportState(panX = -50f, panY = -60f, zoom = 1.25f), holder.viewport)
    }

    @Test
    fun crossPaneDragAndDropMapsCoordinatesAndPlacesElementsCleanly() {
        val canvasBounds = Rect(left = 260f, top = 140f, right = 1060f, bottom = 740f)
        val vp = ViewportState(panX = 100f, panY = 50f, zoom = 2.0f)

        // Outside canvas bounds returns null
        assertNull(com.example.komposearkiv.ui.components.computeDropWorldPosition(Offset(120f, 300f), canvasBounds, vp))

        // Inside canvas at window (560, 340) -> local (300, 200) -> world ((300-100)/2, (200-50)/2) = (100, 75)
        val dropWorld = com.example.komposearkiv.ui.components.computeDropWorldPosition(Offset(560f, 340f), canvasBounds, vp)
        assertNotNull(dropWorld)
        assertEquals(100f, dropWorld.x, 0.01f)
        assertEquals(75f, dropWorld.y, 0.01f)

        // End-to-end WorkspaceStateHolder drag-and-drop from Toolbox & Project Browser
        val holder = com.example.komposearkiv.workspace.WorkspaceStateHolder()
        val pkg = holder.repo.savePackage(EaPackage(name = "Domain"))
        val ucDiag = holder.repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Orders UC", diagramType = "Use Case"))
        holder.openDiagramInEditor(ucDiag)
        holder.canvasBoundsInWindowPx = canvasBounds
        holder.updateViewport(vp)

        val useCaseTool = UmlToolboxCatalog.categoriesForDiagramType("Use Case")
            .flatMap { it.items }
            .filterIsInstance<com.example.komposearkiv.diagram.toolbox.ToolboxEntry.NodeTool>()
            .first { it.objectType == "UseCase" }

        holder.startCanvasDrag(
            payload = com.example.komposearkiv.ui.components.CanvasDragPayload.ToolboxNode(useCaseTool),
            windowPosPx = Offset(120f, 220f),
        )
        holder.updateCanvasDrag(Offset(560f, 340f))
        holder.completeCanvasDrag(
            windowPosPx = Offset(560f, 340f),
            activeDiagram = ucDiag,
            activeSnapshot = holder.loadActiveDiagramSnapshot(),
        )

        val placedAfterToolboxDrop = holder.repo.getDiagramObjects(ucDiag.diagramId)
        assertEquals(1, placedAfterToolboxDrop.size)
        val placedUc = placedAfterToolboxDrop.single()
        // Centered around world (100, 75)
        val centerX = (placedUc.rectLeft + placedUc.rectRight) * 0.5f
        val centerY = (placedUc.rectTop + placedUc.rectBottom) * 0.5f
        assertEquals(100f, centerX, 1.0f)
        assertEquals(75f, centerY, 1.0f)
        assertTrue(placedUc.objectId in holder.selectedObjectIds)

        // Dragging an existing compatible Actor from Project Browser places it at drop point
        val existingActor = holder.repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Actor", name = "Customer"))
        holder.startCanvasDrag(
            payload = com.example.komposearkiv.ui.components.CanvasDragPayload.RepositoryElement(existingActor),
            windowPosPx = Offset(80f, 260f),
        )
        holder.completeCanvasDrag(
            windowPosPx = Offset(760f, 440f), // local (500, 300) -> world (200, 125)
            activeDiagram = ucDiag,
            activeSnapshot = holder.loadActiveDiagramSnapshot(),
        )
        assertEquals(2, holder.repo.getDiagramObjects(ucDiag.diagramId).size)

        // Dragging an incompatible Table onto a Use Case diagram is rejected cleanly
        val incompatibleTable = holder.repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Table", name = "invoices"))
        holder.startCanvasDrag(
            payload = com.example.komposearkiv.ui.components.CanvasDragPayload.RepositoryElement(incompatibleTable),
            windowPosPx = Offset(80f, 300f),
        )
        holder.completeCanvasDrag(
            windowPosPx = Offset(760f, 440f),
            activeDiagram = ucDiag,
            activeSnapshot = holder.loadActiveDiagramSnapshot(),
        )
        assertEquals(2, holder.repo.getDiagramObjects(ucDiag.diagramId).size)
    }
}


