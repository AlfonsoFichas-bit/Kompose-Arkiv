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
import com.example.komposearkiv.diagram.toolbox.QuicklinkCatalog
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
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
    fun toolboxCatalogAdaptsByDiagramType() {
        val classTools = UmlToolboxCatalog.categoriesForDiagramType("Logical").flatMap { it.items }
        val ucTools = UmlToolboxCatalog.categoriesForDiagramType("Use Case").flatMap { it.items }
        assertTrue(classTools.any { it.label == "Class" })
        assertTrue(ucTools.any { it.label == "Actor" })
        assertTrue(ucTools.any { it.label == "Use Case" })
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
}
