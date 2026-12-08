package com.example.komposearkiv.diagram

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.komposearkiv.codegen.MdaModelTransformer
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.data.OpenedArkProject
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.canvas.ChangeZOrderCommand
import com.example.komposearkiv.diagram.canvas.ConnectorRouter
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DeleteConnectorCommand
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec
import com.example.komposearkiv.diagram.canvas.ReverseConnectorCommand
import com.example.komposearkiv.diagram.canvas.SmartAlignmentGuides
import com.example.komposearkiv.diagram.canvas.SpatialHitTester
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.export.DiagramSvgExporter
import com.example.komposearkiv.diagram.toolbox.QuicklinkCatalog
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.XmlStringCatalog
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.ui.components.QuicklinkConnectorGlyphKind
import com.example.komposearkiv.ui.components.computeChevronStepTarget
import com.example.komposearkiv.ui.components.computeFitViewport
import com.example.komposearkiv.ui.components.computeHorizontalWheelDeltaPx
import com.example.komposearkiv.ui.components.exceedsHorizontalDragSlop
import com.example.komposearkiv.ui.components.resolveQuicklinkGlyphKind
import com.example.komposearkiv.workspace.RibbonActionAvailability
import com.example.komposearkiv.workspace.WorkspaceStateHolder
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EnterpriseArchitectFeaturesTest {

    @Test
    fun waypointCodecEncodesDecodesSplitsAndRemovesWhilePreservingStyleTokens() {
        val initialStyle = "LFSP=1;Font=Inter;"
        val pts = listOf(Offset(140f, 95f), Offset(285.5f, 190f))
        val encoded = ConnectorWaypointCodec.encodeWaypoints(initialStyle, pts)
        assertTrue(encoded.contains("LFSP=1"))
        assertTrue(encoded.contains("Font=Inter"))
        assertTrue(encoded.contains("Waypoints="))

        val decoded = ConnectorWaypointCodec.decodeWaypoints(encoded)
        assertEquals(2, decoded.size)
        assertEquals(140f, decoded[0].x, 0.05f)
        assertEquals(95f, decoded[0].y, 0.05f)
        assertEquals(285.5f, decoded[1].x, 0.05f)
        assertEquals(190f, decoded[1].y, 0.05f)

        val hitIdx = ConnectorWaypointCodec.hitTestBendPoint(Offset(143f, 97f), decoded, radiusWorld = 10f)
        assertEquals(0, hitIdx)

        val fullPoly = listOf(Offset(40f, 95f), decoded[0], decoded[1], Offset(420f, 190f))
        val (afterInsert, newIdx) = ConnectorWaypointCodec.insertWaypointAtNearestSegment(
            existingManual = decoded,
            fullPolyline = fullPoly,
            worldPos = Offset(210f, 142f),
        )
        assertEquals(3, afterInsert.size)
        assertEquals(1, newIdx)

        val afterRemove = ConnectorWaypointCodec.removeNearestWaypoint(afterInsert, Offset(211f, 141f))
        assertEquals(2, afterRemove.size)

        val cleared = ConnectorWaypointCodec.clearWaypoints(encoded)
        assertFalse(cleared.contains("Waypoints="))
        assertTrue(cleared.contains("LFSP=1"))
        assertTrue(ConnectorWaypointCodec.decodeWaypoints(cleared).isEmpty())
    }

    @Test
    fun manualWaypointsAndParallelConnectorsSeparateWithoutOverlapAcrossRouters() {
        val rectA = Rect(60f, 100f, 200f, 180f)
        val rectB = Rect(420f, 100f, 560f, 180f)

        // 1. Opposite-direction parallel connectors (A -> B and B -> A) must NOT overlap
        val c1 = EaConnector(connectorId = 10, connectorType = "Association", startObjectId = 1, endObjectId = 2)
        val c2 = EaConnector(connectorId = 11, connectorType = "Dependency", startObjectId = 2, endObjectId = 1)
        val specs = ConnectorWaypointCodec.computeParallelSpecs(listOf(c1, c2))
        val spec1 = specs[10] ?: ParallelConnectorSpec.SINGLE
        val spec2 = specs[11] ?: ParallelConnectorSpec.SINGLE
        assertTrue(spec1.hasParallelSiblings)
        assertTrue(spec2.hasParallelSiblings)

        val poly1 = ConnectorRouter.computeWaypoints(
            source = rectA,
            target = rectB,
            mode = ConnectorRoutingMode.Orthogonal,
            connector = c1,
            parallelSpec = spec1,
        )
        val poly2 = ConnectorRouter.computeWaypoints(
            source = rectB,
            target = rectA,
            mode = ConnectorRoutingMode.Orthogonal,
            connector = c2,
            parallelSpec = spec2,
        )
        val mid1 = ConnectorRouter.connectorMidpoint(poly1)
        val mid2 = ConnectorRouter.connectorMidpoint(poly2)
        assertTrue(abs(mid1.y - mid2.y) >= 18f, "Parallel opposite connectors must separate vertically: $mid1 vs $mid2")

        // 2. Parallel self-loops stagger cleanly
        val self1 = EaConnector(connectorId = 21, connectorType = "Association", startObjectId = 1, endObjectId = 1)
        val self2 = EaConnector(connectorId = 22, connectorType = "Association", startObjectId = 1, endObjectId = 1)
        val selfSpecs = ConnectorWaypointCodec.computeParallelSpecs(listOf(self1, self2))
        val loop1 = ConnectorRouter.computeWaypoints(rectA, rectA, ConnectorRoutingMode.Orthogonal, self1, parallelSpec = selfSpecs.getValue(21))
        val loop2 = ConnectorRouter.computeWaypoints(rectA, rectA, ConnectorRoutingMode.Orthogonal, self2, parallelSpec = selfSpecs.getValue(22))
        assertNotEquals(loop1[1], loop2[1], "Multiple self-loops on the same element should stagger outer loop distances")

        // 3. Manual bend point routes directly through user waypoint and hit-tests accurately
        val bend = Offset(310f, 290f)
        val manualConn = c1.copy(
            connectorId = 30,
            styleEx = ConnectorWaypointCodec.encodeWaypoints("", listOf(bend)),
        )
        val manualPoly = ConnectorRouter.computeWaypoints(rectA, rectB, ConnectorRoutingMode.Orthogonal, manualConn)
        assertEquals(3, manualPoly.size)
        assertEquals(bend.x, manualPoly[1].x, 0.01f)
        assertEquals(bend.y, manualPoly[1].y, 0.01f)

        val hitTester = SpatialHitTester()
        val hit = hitTester.hitTestConnector(
            worldPos = Offset(310f, 286f),
            connectors = listOf(manualConn),
            rectByObjectId = mapOf(1 to rectA, 2 to rectB),
            routingMode = ConnectorRoutingMode.Orthogonal,
        )
        assertEquals(30, hit?.connectorId)
    }

    @Test
    fun mdaTransformsConceptualChenErWithEntitiesRelationshipsAndSpecializationIntoPhysicalErd() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Commerce", parentId = 0))
        val chenDiag = repo.saveDiagram(
            EaDiagram(packageId = pkg.packageId, name = "Conceptual Store", diagramType = ChenErGeometry.CHEN_DIAGRAM_TYPE),
        )

        // Entities: CUSTOMER (with PK customer_id + email), VIP_CUSTOMER (subtype), ORDER, PRODUCT
        val customer = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ENTITY, name = "CUSTOMER"))
        val vipCustomer = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ENTITY, name = "VIP_CUSTOMER"))
        val order = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ENTITY, name = "ORDER"))
        val product = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ENTITY, name = "PRODUCT"))

        val custPkPin = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE, name = "customer_id", stereotype = "PK"))
        val custEmailPin = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE, name = "email"))
        val orderPkPin = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE, name = "order_id", stereotype = "PK"))
        val prodPkPin = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE, name = "product_id", stereotype = "PK"))

        // 1:N Relationship: CUSTOMER --(1,1)-- places[1:N] --(0,n)-- ORDER
        val placesRel = repo.saveElement(
            EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_RELATIONSHIP, name = "places", stereotype = "1:N"),
        )

        // N:M Relationship: ORDER --(1,n)-- order_item[N:M] --(0,n)-- PRODUCT (with diamond attribute quantity)
        val itemsRel = repo.saveElement(
            EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_RELATIONSHIP, name = "order_item", stereotype = "N:M"),
        )
        val qtyPin = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE, name = "quantity_count"))

        // Specialization triangle: CUSTOMER -> ISA(tier_type) -> VIP_CUSTOMER
        val specIsa = repo.saveElement(
            EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_SPECIALIZATION, name = "tier_type", stereotype = "disjoint"),
        )

        listOf(
            customer to Rect(80f, 80f, 220f, 140f),
            vipCustomer to Rect(80f, 320f, 220f, 380f),
            specIsa to Rect(120f, 200f, 180f, 252f),
            order to Rect(420f, 80f, 560f, 140f),
            product to Rect(760f, 80f, 900f, 140f),
            placesRel to Rect(260f, 75f, 380f, 145f),
            itemsRel to Rect(590f, 75f, 720f, 145f),
            custPkPin to Rect(60f, 30f, 88f, 58f),
            custEmailPin to Rect(150f, 30f, 178f, 58f),
            orderPkPin to Rect(440f, 30f, 468f, 58f),
            prodPkPin to Rect(780f, 30f, 808f, 58f),
            qtyPin to Rect(640f, 20f, 668f, 48f),
        ).forEachIndexed { idx, (el, r) ->
            repo.saveDiagramObject(
                EaDiagramObject(
                    diagramId = chenDiag.diagramId,
                    objectId = el.objectId,
                    rectLeft = r.left.toInt(),
                    rectTop = r.top.toInt(),
                    rectRight = r.right.toInt(),
                    rectBottom = r.bottom.toInt(),
                    sequence = idx + 1,
                ),
            )
        }

        // Antenna links
        listOf(
            customer.objectId to custPkPin.objectId,
            customer.objectId to custEmailPin.objectId,
            order.objectId to orderPkPin.objectId,
            product.objectId to prodPkPin.objectId,
            itemsRel.objectId to qtyPin.objectId,
        ).forEach { (p, a) ->
            repo.saveConnector(
                EaConnector(
                    connectorType = ChenErGeometry.CONN_CHEN_ATTR_LINK,
                    startObjectId = p,
                    endObjectId = a,
                    diagramId = chenDiag.diagramId,
                ),
            )
        }

        // Participation & Specialization links
        repo.saveConnector(EaConnector(connectorType = ChenErGeometry.CONN_CHEN_LINK, startObjectId = customer.objectId, endObjectId = placesRel.objectId, destCard = "(1,1)", diagramId = chenDiag.diagramId))
        repo.saveConnector(EaConnector(connectorType = ChenErGeometry.CONN_CHEN_LINK, startObjectId = placesRel.objectId, endObjectId = order.objectId, destCard = "(0,n)", diagramId = chenDiag.diagramId))
        repo.saveConnector(EaConnector(connectorType = ChenErGeometry.CONN_CHEN_LINK, startObjectId = order.objectId, endObjectId = itemsRel.objectId, destCard = "(1,n)", diagramId = chenDiag.diagramId))
        repo.saveConnector(EaConnector(connectorType = ChenErGeometry.CONN_CHEN_LINK, startObjectId = itemsRel.objectId, endObjectId = product.objectId, destCard = "(0,n)", diagramId = chenDiag.diagramId))
        repo.saveConnector(EaConnector(connectorType = ChenErGeometry.CONN_CHEN_SPEC_LINK, startObjectId = customer.objectId, endObjectId = specIsa.objectId, diagramId = chenDiag.diagramId))
        repo.saveConnector(EaConnector(connectorType = ChenErGeometry.CONN_CHEN_SPEC_LINK, startObjectId = specIsa.objectId, endObjectId = vipCustomer.objectId, diagramId = chenDiag.diagramId))

        val result = MdaModelTransformer.transformToPhysicalErd(repo, chenDiag, "Store — Physical ERD")
        assertNotNull(result)
        assertEquals("Data Modeling", result.diagram.diagramType)
        // 4 entity tables + 1 associative junction table for N:M order_item = 5 tables
        assertEquals(5, result.tableCount)
        assertTrue(result.relationshipCount >= 4)

        val erdBundle = repo.loadDiagramBundle(result.diagram.diagramId)
        val tablesByName = erdBundle.elementsById.values.associateBy { it.name }
        assertTrue("customer" in tablesByName)
        assertTrue("vip_customer" in tablesByName)
        assertTrue("order" in tablesByName)
        assertTrue("product" in tablesByName)
        assertTrue(tablesByName.values.any { it.stereotype == "junction" }, "Expected an associative junction table for N:M diamond")

        // Verify supertype got discriminator column `tier_type`, order got FK `customer_id`, and junction table got `quantity_count`
        val customerCols = erdBundle.attributesByObjectId[tablesByName.getValue("customer").objectId].orEmpty()
        assertTrue(customerCols.any { it.name == "customer_id" && it.stereotype == "PK" })
        assertTrue(customerCols.any { it.name == "tier_type" })

        val orderCols = erdBundle.attributesByObjectId[tablesByName.getValue("order").objectId].orEmpty()
        assertTrue(orderCols.any { it.stereotype == "FK" && it.name.contains("customer") })

        val junctionTable = tablesByName.values.first { it.stereotype == "junction" }
        val junctionCols = erdBundle.attributesByObjectId[junctionTable.objectId].orEmpty()
        assertTrue(junctionCols.any { it.name == "quantity_count" })
    }

    @Test
    fun mdaTransformsLogicalUmlClassesIntoPhysicalErdWithJunctionAndForeignKeys() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Domain", parentId = 0))
        val umlDiag = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Domain Classes", diagramType = "Logical"))

        val author = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Class", name = "Author"))
        val book = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Class", name = "Book"))
        val tag = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Class", name = "Tag"))

        repo.saveAttribute(EaAttribute(objectId = author.objectId, name = "id", type = "UUID", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = author.objectId, name = "fullName", type = "String", pos = 2))
        repo.saveAttribute(EaAttribute(objectId = book.objectId, name = "isbn", type = "String", stereotype = "PK", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = tag.objectId, name = "label", type = "String", pos = 1))

        listOf(author, book, tag).forEachIndexed { i, el ->
            repo.saveDiagramObject(
                EaDiagramObject(
                    diagramId = umlDiag.diagramId,
                    objectId = el.objectId,
                    rectLeft = 80 + i * 240,
                    rectTop = 100,
                    rectRight = 250 + i * 240,
                    rectBottom = 210,
                    sequence = i + 1,
                ),
            )
        }

        // 1..* Composition: Author -> Book
        repo.saveConnector(
            EaConnector(
                connectorType = "Composition",
                startObjectId = author.objectId,
                endObjectId = book.objectId,
                sourceCard = "1",
                destCard = "1..*",
                diagramId = umlDiag.diagramId,
            ),
        )
        // *..* Association: Book <-> Tag
        repo.saveConnector(
            EaConnector(
                connectorType = "Association",
                startObjectId = book.objectId,
                endObjectId = tag.objectId,
                sourceCard = "0..*",
                destCard = "0..*",
                diagramId = umlDiag.diagramId,
            ),
        )

        val res = MdaModelTransformer.transformToPhysicalErd(repo, umlDiag, "Domain — Physical ERD")
        assertNotNull(res)
        assertEquals(4, res.tableCount) // author, book, tag + book_tag junction
        assertEquals(3, res.relationshipCount)
    }

    @Test
    fun modelNavigationFindsElementAcrossDiagramsAndManagesCompositeSubDiagramsAndSvgBadge() {
        val repo = InMemoryModelRepository()
        val rootPkg = repo.savePackage(EaPackage(name = "Architecture", parentId = 0))
        val subPkg = repo.savePackage(EaPackage(name = "Billing", parentId = rootPkg.packageId))

        val diag1 = repo.saveDiagram(EaDiagram(packageId = rootPkg.packageId, name = "System Context", diagramType = "Component"))
        val diag2 = repo.saveDiagram(EaDiagram(packageId = subPkg.packageId, name = "Billing Overview", diagramType = "Logical"))
        val diag3 = repo.saveDiagram(EaDiagram(packageId = subPkg.packageId, name = "Unrelated Diagram", diagramType = "Logical"))
        assertTrue(diag3.diagramId > 0)

        val paymentComp = repo.saveElement(EaElement(packageId = subPkg.packageId, objectType = "Component", name = "PaymentGateway"))
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag1.diagramId, objectId = paymentComp.objectId, rectLeft = 100, rectTop = 100, rectRight = 280, rectBottom = 190, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag2.diagramId, objectId = paymentComp.objectId, rectLeft = 140, rectTop = 120, rectRight = 320, rectBottom = 210, sequence = 1))

        val usages = ModelNavigationService.findDiagramsContainingElement(repo, paymentComp.objectId)
        assertEquals(2, usages.size)
        assertTrue(usages.any { it.diagram.diagramId == diag1.diagramId && it.packagePath == "Architecture" })
        assertTrue(usages.any { it.diagram.diagramId == diag2.diagramId && it.packagePath == "Architecture / Billing" })

        // Composite child sub-diagram lifecycle
        assertNull(ModelNavigationService.findCompositeChildDiagram(repo, paymentComp.objectId))
        val childDiag = ModelNavigationService.createCompositeChildDiagram(repo, paymentComp)
        assertEquals(paymentComp.objectId, childDiag.parentId)
        assertEquals("Component", childDiag.diagramType)

        val compositeIds = ModelNavigationService.computeCompositeElementIds(repo.getAllDiagrams())
        assertTrue(paymentComp.objectId in compositeIds)

        // Verify SVG export renders the composite chain-link glyph when compositeObjectIds is supplied
        val snapshot = DiagramRenderSnapshot.fromBundle(repo.loadDiagramBundle(diag1.diagramId))
        val svg = DiagramSvgExporter.exportToSvg(
            snapshot = snapshot,
            diagramName = diag1.name,
            compositeObjectIds = compositeIds,
        )
        assertTrue(svg.contains("<circle"), "Composite badge should render twin chain-link circles in exported SVG")

        assertTrue(ModelNavigationService.unlinkCompositeChildDiagram(repo, paymentComp.objectId))
        assertNull(ModelNavigationService.findCompositeChildDiagram(repo, paymentComp.objectId))
        assertNotNull(repo.getDiagram(childDiag.diagramId), "Unlinking must preserve the child diagram in repository")
    }

    @Test
    fun smartAlignmentGuidesMinimapFitAndZOrderReverseDeleteCommandsUndoCleanly() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Model", parentId = 0))
        val diag = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Layout Test", diagramType = "Logical"))
        val e1 = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Class", name = "Alpha"))
        val e2 = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Class", name = "Beta"))

        val p1 = repo.saveDiagramObject(EaDiagramObject(diagramId = diag.diagramId, objectId = e1.objectId, rectLeft = 100, rectTop = 100, rectRight = 260, rectBottom = 200, sequence = 1))
        val p2 = repo.saveDiagramObject(EaDiagramObject(diagramId = diag.diagramId, objectId = e2.objectId, rectLeft = 360, rectTop = 180, rectRight = 520, rectBottom = 280, sequence = 2))

        // 1. Smart Magnetic Alignment Guides: moving Beta by (-257, -76) brings Beta's left to 103 (within 7px of Alpha's 100)
        //    and Beta's top to 104 (within 7px of Alpha's 100) -> snaps cleanly to (-260, -80) with 2 guides!
        val snap = SmartAlignmentGuides.computeSnap(
            draggingObjects = listOf(p2),
            allObjects = listOf(p1, p2),
            elementsById = mapOf(e1.objectId to e1, e2.objectId to e2),
            rawDeltaWorld = Offset(-257f, -76f),
            thresholdWorld = 7f,
        )
        assertEquals(-260f, snap.snappedDeltaWorld.x, 0.01f)
        assertEquals(-80f, snap.snappedDeltaWorld.y, 0.01f)
        assertEquals(2, snap.guides.size)

        // 2. Minimap Fit Viewport calculation frames all objects cleanly
        val fitted = computeFitViewport(listOf(p1, p2), canvasWidthPx = 800f, canvasHeightPx = 600f)
        val vis = fitted.visibleWorldRect(800f, 600f)
        assertTrue(vis.left <= p1.rectLeft && vis.right >= p2.rectRight)
        assertTrue(vis.top <= p1.rectTop && vis.bottom >= p2.rectBottom)

        // 3. Z-Order, ReverseConnector, and DeleteConnector Undo/Redo
        val cmdMgr = DiagramCommandManager()
        cmdMgr.execute(ChangeZOrderCommand(listOf(p1), listOf(p1.copy(sequence = 5))), repo)
        assertEquals(5, repo.getDiagramObjects(diag.diagramId).first { it.objectId == e1.objectId }.sequence)
        assertTrue(cmdMgr.undo(repo))
        assertEquals(1, repo.getDiagramObjects(diag.diagramId).first { it.objectId == e1.objectId }.sequence)

        val conn = repo.saveConnector(
            EaConnector(
                connectorType = "Association",
                startObjectId = e1.objectId,
                endObjectId = e2.objectId,
                sourceCard = "1",
                destCard = "0..*",
                sourceRole = "owner",
                destRole = "items",
                styleEx = ConnectorWaypointCodec.encodeWaypoints("", listOf(Offset(280f, 120f), Offset(320f, 220f))),
                diagramId = diag.diagramId,
            ),
        )
        cmdMgr.execute(ReverseConnectorCommand(conn), repo)
        val reversed = repo.getConnector(conn.connectorId)!!
        assertEquals(e2.objectId, reversed.startObjectId)
        assertEquals(e1.objectId, reversed.endObjectId)
        assertEquals("0..*", reversed.sourceCard)
        assertEquals("1", reversed.destCard)
        assertEquals("items", reversed.sourceRole)
        assertEquals(320f, ConnectorWaypointCodec.decodeWaypoints(reversed.styleEx).first().x, 0.05f)

        assertTrue(cmdMgr.undo(repo))
        assertEquals(e1.objectId, repo.getConnector(conn.connectorId)!!.startObjectId)

        cmdMgr.execute(DeleteConnectorCommand(conn), repo)
        assertNull(repo.getConnector(conn.connectorId))
        assertTrue(cmdMgr.undo(repo))
        assertNotNull(repo.getConnector(conn.connectorId))
    }

    @Test
    fun ribbonAvailabilityLocksProjectAndDiagramActionsUntilLoadedAndRemovesFluentLabel() {
        // Verify "Fluent Edition" / "Edición Fluent" label has been removed from XML catalogs and footer
        assertFalse("app_fluent_edition" in XmlStringCatalog.keysFor(AppLanguage.EN))
        assertFalse("app_fluent_edition" in XmlStringCatalog.keysFor(AppLanguage.ES))
        assertFalse(XmlStringCatalog.get(AppLanguage.ES, "start_footer_version").contains("Fluent", ignoreCase = true))
        assertFalse(XmlStringCatalog.get(AppLanguage.EN, "start_footer_version").contains("Fluent", ignoreCase = true))

        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
        try {
            // Phase 1: Startup with NO active project open
            assertFalse(holder.hasActiveProject)
            val startupAvail = holder.resolveRibbonAvailability(
                activeDiagram = null,
                activeSnapshot = DiagramRenderSnapshot.EMPTY,
            )
            assertEquals(RibbonActionAvailability.NO_PROJECT_OPEN, startupAvail)

            // Loading / global actions remain available
            assertTrue(startupAvail.canOpenStartPage)
            assertTrue(startupAvail.canOpenProject)
            assertTrue(startupAvail.canCreateNewProject)
            assertTrue(startupAvail.canOpenSettings)
            assertTrue(startupAvail.canToggleLanguage)
            assertTrue(startupAvail.canToggleBrowserPane)

            // Every project- and diagram-dependent action is locked
            assertFalse(startupAvail.canSaveProject)
            assertFalse(startupAvail.canCreateDiagram)
            assertFalse(startupAvail.canAddPackage)
            assertFalse(startupAvail.canSearchModel)
            assertFalse(startupAvail.canOpenSpecificationManager)
            assertFalse(startupAvail.canOpenRelationshipMatrix)
            assertFalse(startupAvail.canOpenCodeEngineering)
            assertFalse(startupAvail.canGenerateReport)
            assertFalse(startupAvail.canOpenSimulation)
            assertFalse(startupAvail.canOpenMdgTechnologies)
            assertFalse(startupAvail.canOpenScripting)
            assertFalse(startupAvail.canOpenBaselines)
            assertFalse(startupAvail.canTogglePropertiesPane)
            assertFalse(startupAvail.canRunBenchmark)
            assertFalse(startupAvail.canToggleToolboxPane)
            assertFalse(startupAvail.canAddElementToDiagram)
            assertFalse(startupAvail.canExportDiagram)
            assertFalse(startupAvail.canEditDiagramFont)
            assertFalse(startupAvail.canEditDiagramStyle)
            assertFalse(startupAvail.canChangeRoutingMode)
            assertFalse(startupAvail.canResetZoom)
            assertFalse(startupAvail.canToggleGrid)
            assertFalse(startupAvail.canToggleMinimap)
            assertFalse(startupAvail.canAutoLayout)
            assertFalse(startupAvail.canTransformToPhysicalErd)
            assertFalse(startupAvail.canAlignElements)
            assertFalse(startupAvail.canUndo)
            assertFalse(startupAvail.canRedo)
            assertFalse(startupAvail.canDeleteSelection)
            assertFalse(startupAvail.canFindInDiagrams)

            // Only Start and Configure have active commands when no project is open
            assertTrue(startupAvail.hasAnyEnabledActionInTab(RibbonTab.Start))
            assertTrue(startupAvail.hasAnyEnabledActionInTab(RibbonTab.Configure))
            listOf(
                RibbonTab.Design,
                RibbonTab.Layout,
                RibbonTab.Develop,
                RibbonTab.Publish,
                RibbonTab.Simulate,
                RibbonTab.Specialize,
                RibbonTab.Construct,
                RibbonTab.Execute,
            ).forEach { tab ->
                assertFalse(startupAvail.hasAnyEnabledActionInTab(tab), "Expected $tab to be dimmed when no project is open")
            }

            // Phase 2: Open a project (without an open diagram — Start Page active)
            val memRepo = InMemoryModelRepository()
            val rootPkg = memRepo.savePackage(EaPackage(name = "Repositorio Empresarial", parentId = 0))
            holder.switchProject(
                OpenedArkProject(
                    repository = memRepo,
                    initialDiagramId = 0,
                    projectLabel = "Demo",
                    projectPath = "/tmp/demo.ark",
                ),
            )
            assertTrue(holder.hasActiveProject)

            val projectOnlyAvail = holder.resolveRibbonAvailability(
                activeDiagram = null,
                activeSnapshot = DiagramRenderSnapshot.EMPTY,
            )
            assertTrue(projectOnlyAvail.canSaveProject)
            assertTrue(projectOnlyAvail.canCreateDiagram)
            assertTrue(projectOnlyAvail.canAddPackage)
            assertTrue(projectOnlyAvail.canSearchModel)
            assertTrue(projectOnlyAvail.canOpenSpecificationManager)
            assertTrue(projectOnlyAvail.canOpenRelationshipMatrix)
            assertTrue(projectOnlyAvail.canOpenCodeEngineering)
            assertTrue(projectOnlyAvail.canGenerateReport)
            assertTrue(projectOnlyAvail.canOpenSimulation)
            assertTrue(projectOnlyAvail.canOpenMdgTechnologies)
            assertTrue(projectOnlyAvail.canOpenScripting)
            assertTrue(projectOnlyAvail.canOpenBaselines)
            assertTrue(projectOnlyAvail.canTogglePropertiesPane)
            assertTrue(projectOnlyAvail.hasAnyEnabledActionInTab(RibbonTab.Design))
            assertFalse(projectOnlyAvail.hasAnyEnabledActionInTab(RibbonTab.Layout))

            // Diagram-canvas actions stay locked until a diagram is open
            assertFalse(projectOnlyAvail.canAddElementToDiagram)
            assertFalse(projectOnlyAvail.canExportDiagram)
            assertFalse(projectOnlyAvail.canToggleToolboxPane)
            assertFalse(projectOnlyAvail.canEditDiagramFont)
            assertFalse(projectOnlyAvail.canEditDiagramStyle)
            assertFalse(projectOnlyAvail.canResetZoom)
            assertFalse(projectOnlyAvail.canAutoLayout)

            // Phase 3: Open a Chen ER diagram and verify canvas + selection gating
            val chenDiag = memRepo.saveDiagram(
                EaDiagram(packageId = rootPkg.packageId, name = "Conceptual", diagramType = "Chen ER"),
            )
            holder.openDiagramInEditor(chenDiag)
            val emptySnap = holder.loadActiveDiagramSnapshot()
            val emptyDiagAvail = holder.resolveRibbonAvailability(chenDiag, emptySnap)

            assertTrue(emptyDiagAvail.hasActiveDiagram)
            assertTrue(emptyDiagAvail.hasAnyEnabledActionInTab(RibbonTab.Layout))
            assertTrue(emptyDiagAvail.canAddElementToDiagram)
            assertTrue(emptyDiagAvail.canExportDiagram)
            assertTrue(emptyDiagAvail.canToggleToolboxPane)
            assertTrue(emptyDiagAvail.canEditDiagramFont)
            assertTrue(emptyDiagAvail.canEditDiagramStyle)
            assertTrue(emptyDiagAvail.canResetZoom)
            assertTrue(emptyDiagAvail.canTransformToPhysicalErd)
            assertFalse(emptyDiagAvail.canAutoLayout)
            assertFalse(emptyDiagAvail.canAlignElements)
            assertFalse(emptyDiagAvail.canDeleteSelection)

            // Add two elements, select both, and execute an undoable command
            val el1 = memRepo.saveElement(EaElement(packageId = rootPkg.packageId, objectType = "Entity", name = "Cliente"))
            val el2 = memRepo.saveElement(EaElement(packageId = rootPkg.packageId, objectType = "Entity", name = "Pedido"))
            val obj1 = memRepo.saveDiagramObject(EaDiagramObject(diagramId = chenDiag.diagramId, objectId = el1.objectId, rectLeft = 60, rectTop = 60, rectRight = 200, rectBottom = 120, sequence = 1))
            memRepo.saveDiagramObject(EaDiagramObject(diagramId = chenDiag.diagramId, objectId = el2.objectId, rectLeft = 280, rectTop = 60, rectRight = 420, rectBottom = 120, sequence = 2))
            holder.commandManager.execute(ChangeZOrderCommand(listOf(obj1), listOf(obj1.copy(sequence = 3))), memRepo)
            holder.selectedObjectIds = setOf(el1.objectId, el2.objectId)

            val populatedSnap = holder.loadActiveDiagramSnapshot()
            val fullAvail = holder.resolveRibbonAvailability(chenDiag, populatedSnap)
            assertTrue(fullAvail.canAutoLayout)
            assertTrue(fullAvail.canAlignElements)
            assertTrue(fullAvail.canDeleteSelection)
            assertTrue(fullAvail.canFindInDiagrams)
            assertTrue(fullAvail.canUndo)
            assertFalse(fullAvail.canRedo)
        } finally {
            holder.dispose()
        }
    }

    @Test
    fun quicklinkConnectUsesCleanRelationshipLabelsAndDistinctConnectorGlyphsAcrossAllDiagrams() {
        val allDiagramTypes = listOf(
            "Logical",
            "Use Case",
            "Sequence",
            "Data Modeling",
            "Chen ER",
            "Activity",
            "Statechart",
            "Component",
            "Deployment",
            "Architecture",
            "Requirements",
            "Package",
        )

        // 1. Sequence diagram: connecting two existing Lifelines uses clean relationship names
        //    without "→ Línea de Vida" and resolves 4 visually distinct connector glyphs.
        val seqConnectEs = QuicklinkCatalog.suggestionsFor("Sequence", "Lifeline", "Lifeline", AppLanguage.ES)
        assertEquals(
            listOf(
                "Mensaje Síncrono",
                "Mensaje Asíncrono",
                "Mensaje de Retorno",
                "Mensaje de Creación («create»)",
            ),
            seqConnectEs.map { it.label },
        )
        assertEquals(
            listOf(
                QuicklinkConnectorGlyphKind.SyncMessage,
                QuicklinkConnectorGlyphKind.AsyncMessage,
                QuicklinkConnectorGlyphKind.ReturnMessage,
                QuicklinkConnectorGlyphKind.CreateMessage,
            ),
            seqConnectEs.map { resolveQuicklinkGlyphKind(it) },
        )

        // Dropping onto empty canvas (targetObjectType == null) preserves "→ Línea de Vida" creation labels
        val seqCreateEs = QuicklinkCatalog.suggestionsFor("Sequence", "Lifeline", null, AppLanguage.ES)
        assertTrue(seqCreateEs.any { it.label.contains("→ Línea de Vida") })

        // 2. Exhaustive audit across all 12 diagram types, all allowed endpoint pairs, and both languages:
        //    connect-existing suggestions must NEVER include "→ <Target>" creation suffixes or duplicate labels,
        //    and any Note endpoint must strictly offer NoteLink.
        for (lang in listOf(AppLanguage.EN, AppLanguage.ES)) {
            for (diagramType in allDiagramTypes) {
                val allowed = UmlToolboxCatalog.allowedObjectTypesForDiagram(diagramType)
                for (srcType in allowed) {
                    for (dstType in allowed) {
                        val connectOptions = QuicklinkCatalog.suggestionsFor(diagramType, srcType, dstType, lang)
                        assertTrue(
                            connectOptions.isNotEmpty(),
                            "Expected non-empty connect options for $diagramType ($srcType -> $dstType, $lang)",
                        )
                        assertTrue(
                            connectOptions.none { it.label.contains("→") },
                            "Connect-existing Quicklink in $diagramType ($srcType -> $dstType, $lang) leaked '→' target suffix: ${connectOptions.map { it.label }}",
                        )
                        val labels = connectOptions.map { it.label }
                        assertEquals(
                            labels.distinct().size,
                            labels.size,
                            "Duplicate Quicklink labels in $diagramType ($srcType -> $dstType, $lang): $labels",
                        )
                        if (srcType == "Note" || dstType == "Note") {
                            assertEquals(1, connectOptions.size)
                            assertEquals("NoteLink", connectOptions.single().connectorType)
                        }
                    }
                }
            }
        }

        // 3. Class -> Interface offers Realisation, Dependency, and Association; Interface -> Interface uses Generalization
        val clsToIface = QuicklinkCatalog.suggestionsFor("Logical", "Class", "Interface", AppLanguage.ES)
        assertTrue(clsToIface.any { it.connectorType == "Realisation" })
        assertTrue(clsToIface.any { it.connectorType == "Dependency" })
        assertTrue(clsToIface.any { it.connectorType == "Association" })

        val ifaceToIface = QuicklinkCatalog.suggestionsFor("Logical", "Interface", "Interface", AppLanguage.ES)
        assertTrue(ifaceToIface.any { it.connectorType == "Generalization" })
        assertFalse(ifaceToIface.any { it.connectorType == "Realisation" })

        // 4. Chen ER quicklinkConnect preserves the exact chosen participation cardinality and stays undirected
        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
        try {
            val memRepo = InMemoryModelRepository()
            val rootPkg = memRepo.savePackage(EaPackage(name = "Conceptual", parentId = 0))
            holder.switchProject(
                OpenedArkProject(
                    repository = memRepo,
                    initialDiagramId = 0,
                    projectLabel = "ChenTest",
                    projectPath = "/tmp/chentest.ark",
                ),
            )
            val chenDiag = memRepo.saveDiagram(EaDiagram(packageId = rootPkg.packageId, name = "ER Chen", diagramType = "Chen ER"))
            val ent = memRepo.saveElement(EaElement(packageId = rootPkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ENTITY, name = "CLIENTE"))
            val rel = memRepo.saveElement(EaElement(packageId = rootPkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_RELATIONSHIP, name = "solicita"))
            memRepo.saveDiagramObject(EaDiagramObject(diagramId = chenDiag.diagramId, objectId = ent.objectId, rectLeft = 60, rectTop = 80, rectRight = 200, rectBottom = 140, sequence = 1))
            memRepo.saveDiagramObject(EaDiagramObject(diagramId = chenDiag.diagramId, objectId = rel.objectId, rectLeft = 280, rectTop = 70, rectRight = 420, rectBottom = 150, sequence = 2))
            holder.openDiagramInEditor(chenDiag)

            val chen0n = QuicklinkCatalog.suggestionsFor("Chen ER", ChenErGeometry.OBJ_CHEN_ENTITY, ChenErGeometry.OBJ_CHEN_RELATIONSHIP, AppLanguage.ES)
                .first { it.defaultDestCard == "(0,n)" }
            holder.quicklinkConnect(chenDiag, holder.loadActiveDiagramSnapshot(), ent.objectId, rel.objectId, chen0n)

            val createdConn = holder.loadActiveDiagramSnapshot().connectors.single()
            assertEquals(ChenErGeometry.CONN_CHEN_LINK, createdConn.connectorType)
            assertEquals("(0,n)", createdConn.destCard)
            assertFalse(createdConn.destIsNavigable)
            assertEquals("Unspecified", createdConn.direction)
        } finally {
            holder.dispose()
        }
    }

    @Test
    fun horizontalRibbonGestureAndWheelScrollMathWorks() {
        // 1. Two-finger touchpad horizontal delta takes precedence over vertical noise
        assertEquals(104f, computeHorizontalWheelDeltaPx(Offset(2f, 0.5f)), 0.01f)
        assertEquals(-78f, computeHorizontalWheelDeltaPx(Offset(-1.5f, 0.2f)), 0.01f)

        // 2. Standard vertical mouse wheel over Ribbon translates cleanly into horizontal scroll
        assertEquals(56f, computeHorizontalWheelDeltaPx(Offset(0f, 1f)), 0.01f)
        assertEquals(-56f, computeHorizontalWheelDeltaPx(Offset(0f, -1f)), 0.01f)
        assertEquals(0f, computeHorizontalWheelDeltaPx(Offset.Zero), 0.01f)

        // 3. Drag slop: normal single-click jitter (< 6px) and vertical dropdown movement do NOT hijack button clicks
        assertFalse(exceedsHorizontalDragSlop(accumulatedDx = 3.5f, accumulatedDy = 1f, slopPx = 6f))
        assertFalse(exceedsHorizontalDragSlop(accumulatedDx = -5.9f, accumulatedDy = 0f, slopPx = 6f))
        assertFalse(exceedsHorizontalDragSlop(accumulatedDx = 8f, accumulatedDy = 18f, slopPx = 6f))

        // Deliberate horizontal swipe (> 6px) engages drag scrolling in both left and right directions
        assertTrue(exceedsHorizontalDragSlop(accumulatedDx = -14f, accumulatedDy = 2f, slopPx = 6f))
        assertTrue(exceedsHorizontalDragSlop(accumulatedDx = 18f, accumulatedDy = -3f, slopPx = 6f))

        // 4. Left/right overflow chevron step targets clamp safely inside [0, maxValue]
        assertEquals(260, computeChevronStepTarget(currentValue = 0, maxValue = 420, directionForward = true, stepPx = 260))
        assertEquals(420, computeChevronStepTarget(currentValue = 260, maxValue = 420, directionForward = true, stepPx = 260))
        assertEquals(160, computeChevronStepTarget(currentValue = 420, maxValue = 420, directionForward = false, stepPx = 260))
        assertEquals(0, computeChevronStepTarget(currentValue = 110, maxValue = 420, directionForward = false, stepPx = 260))
        assertEquals(0, computeChevronStepTarget(currentValue = 0, maxValue = 0, directionForward = true, stepPx = 260))
    }
}
