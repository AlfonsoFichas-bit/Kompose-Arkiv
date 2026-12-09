package com.example.komposearkiv.diagram

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.OpenedArkProject
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.clipboard.DiagramClipboardService
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.clipboard.PastePreparationResult
import com.example.komposearkiv.interchange.InterchangeFormat
import com.example.komposearkiv.interchange.ModelInterchangeService
import com.example.komposearkiv.workspace.WorkspaceStateHolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ClipboardAndInterchangeTest {

    @Test
    fun pasteAsNewClonesAttributesOperationsConnectorsAndSupportsUndoRedo() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Domain", parentId = 0))
        val diag = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Domain Classes", diagramType = "Logical"))

        val customer = repo.saveElement(
            EaElement(packageId = pkg.packageId, objectType = "Class", name = "Customer", stereotype = "Entity"),
        )
        repo.saveAttribute(
            EaAttribute(objectId = customer.objectId, name = "customerId", type = "UUID", scope = "Private", stereotype = "PK"),
        )
        val op = repo.saveOperation(
            EaOperation(objectId = customer.objectId, name = "placeOrder", returnType = "Order", scope = "Public"),
        )
        repo.saveOperationParam(EaOperationParam(operationId = op.operationId, name = "sku", type = "String"))
        repo.saveTaggedValue(EaTaggedValue(objectId = customer.objectId, property = "owner", value = "sales"))

        val order = repo.saveElement(
            EaElement(packageId = pkg.packageId, objectType = "Class", name = "Order"),
        )
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag.diagramId, objectId = customer.objectId, rectLeft = 60, rectTop = 80, rectRight = 240, rectBottom = 190, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag.diagramId, objectId = order.objectId, rectLeft = 340, rectTop = 80, rectRight = 520, rectBottom = 190, sequence = 2))

        val styleWithBend = ConnectorWaypointCodec.encodeWaypoints("", listOf(Offset(290f, 120f)))
        repo.saveConnector(
            EaConnector(
                connectorType = "Association",
                name = "places",
                startObjectId = customer.objectId,
                endObjectId = order.objectId,
                diagramId = diag.diagramId,
                sourceCard = "1",
                destCard = "0..*",
                styleEx = styleWithBend,
            ),
        )

        val snapshot = DiagramRenderSnapshot.fromBundle(repo.loadDiagramBundle(diag.diagramId))
        val payload = DiagramClipboardService.captureSelection(
            repo = repo,
            sourceDiagram = diag,
            snapshot = snapshot,
            selectedObjectIds = setOf(customer.objectId, order.objectId),
        )
        assertNotNull(payload)
        assertEquals(2, payload.entries.size)
        assertEquals(1, payload.internalConnectors.size)

        val prep = DiagramClipboardService.preparePaste(
            payload = payload,
            targetDiagram = diag,
            targetSnapshot = snapshot,
            mode = PasteMode.AsNew,
            pasteStep = 1,
        )
        val ready = assertIs<PastePreparationResult.Ready>(prep)
        val cmdManager = DiagramCommandManager()
        cmdManager.execute(ready.command, repo)

        assertEquals(4, repo.getElementsByPackage(pkg.packageId).size)
        assertEquals(4, repo.getDiagramObjects(diag.diagramId).size)
        val pastedIds = ready.command.pastedObjectIds
        assertEquals(2, pastedIds.size)
        assertFalse(customer.objectId in pastedIds)
        assertFalse(order.objectId in pastedIds)

        val clonedCustomer = pastedIds.mapNotNull { repo.getElement(it) }.first { it.name.startsWith("Customer_") }
        assertEquals("Customer_Copy", clonedCustomer.name)
        assertEquals("Entity", clonedCustomer.stereotype)
        assertEquals(1, repo.getAttributes(clonedCustomer.objectId).size)
        assertEquals("customerId", repo.getAttributes(clonedCustomer.objectId).single().name)
        val clonedOps = repo.getOperations(clonedCustomer.objectId)
        assertEquals(1, clonedOps.size)
        assertEquals("sku", clonedOps.single().params.single().name)
        assertEquals("sales", repo.getTaggedValues(clonedCustomer.objectId).single().value)

        // Internal connector was cloned and bend points were translated by (+28, +28)
        val clonedConns = repo.getConnectorsForObject(clonedCustomer.objectId)
        assertEquals(1, clonedConns.size)
        val shiftedPts = ConnectorWaypointCodec.decodeWaypoints(clonedConns.single().styleEx)
        assertEquals(1, shiftedPts.size)
        assertEquals(318f, shiftedPts.single().x)
        assertEquals(148f, shiftedPts.single().y)

        // Undo removes cloned elements, attributes, operations, placements, and connectors
        assertTrue(cmdManager.undo(repo))
        assertEquals(2, repo.getElementsByPackage(pkg.packageId).size)
        assertEquals(2, repo.getDiagramObjects(diag.diagramId).size)
        assertEquals(1, repo.getAllConnectors().size)

        // Redo restores exact cloned objectIds and connectors
        assertTrue(cmdManager.redo(repo))
        assertEquals(4, repo.getElementsByPackage(pkg.packageId).size)
        assertEquals(4, repo.getDiagramObjects(diag.diagramId).size)
        assertNotNull(repo.getElement(clonedCustomer.objectId))
        assertEquals(2, repo.getAllConnectors().size)
    }

    @Test
    fun pasteAsLinkReusesRepositoryElementsAcrossDiagramsAndValidatesNotation() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Architecture", parentId = 0))
        val diag1 = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Core View", diagramType = "Logical"))
        val diag2 = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Overview", diagramType = "Logical"))
        val chenDiag = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "Conceptual ER", diagramType = "Chen ER"))

        val paymentSvc = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Class", name = "PaymentService"))
        val gatewayIface = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = "Interface", name = "PaymentGateway"))
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag1.diagramId, objectId = paymentSvc.objectId, rectLeft = 50, rectTop = 50, rectRight = 230, rectBottom = 150, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag1.diagramId, objectId = gatewayIface.objectId, rectLeft = 310, rectTop = 50, rectRight = 490, rectBottom = 150, sequence = 2))
        repo.saveConnector(
            EaConnector(
                connectorType = "Realisation",
                startObjectId = paymentSvc.objectId,
                endObjectId = gatewayIface.objectId,
                diagramId = diag1.diagramId,
            ),
        )

        val snap1 = DiagramRenderSnapshot.fromBundle(repo.loadDiagramBundle(diag1.diagramId))
        val payload = DiagramClipboardService.captureSelection(
            repo = repo,
            sourceDiagram = diag1,
            snapshot = snap1,
            selectedObjectIds = setOf(paymentSvc.objectId, gatewayIface.objectId),
        )
        assertNotNull(payload)

        // Paste as Link onto same diagram where elements already exist is rejected cleanly
        val sameDiagAttempt = DiagramClipboardService.preparePaste(
            payload = payload,
            targetDiagram = diag1,
            targetSnapshot = snap1,
            mode = PasteMode.AsLink,
        )
        assertIs<PastePreparationResult.AllElementsAlreadyOnDiagram>(sameDiagAttempt)

        // Paste UML Class/Interface onto strict Chen ER diagram is rejected by metamodel filter
        val chenSnap = DiagramRenderSnapshot.fromBundle(repo.loadDiagramBundle(chenDiag.diagramId))
        val incompatibleAttempt = DiagramClipboardService.preparePaste(
            payload = payload,
            targetDiagram = chenDiag,
            targetSnapshot = chenSnap,
            mode = PasteMode.AsLink,
        )
        assertIs<PastePreparationResult.NoCompatibleElements>(incompatibleAttempt)

        // Paste as Link onto second Logical diagram reuses exact objectIds without duplicating elements
        val snap2 = DiagramRenderSnapshot.fromBundle(repo.loadDiagramBundle(diag2.diagramId))
        val linkPrep = DiagramClipboardService.preparePaste(
            payload = payload,
            targetDiagram = diag2,
            targetSnapshot = snap2,
            mode = PasteMode.AsLink,
            targetWorldOrigin = Offset(120f, 140f),
        )
        val ready = assertIs<PastePreparationResult.Ready>(linkPrep)
        val cmdManager = DiagramCommandManager()
        cmdManager.execute(ready.command, repo)

        assertEquals(2, repo.getAllElements().size)
        val diag2Bundle = repo.loadDiagramBundle(diag2.diagramId)
        assertEquals(setOf(paymentSvc.objectId, gatewayIface.objectId), diag2Bundle.elementsById.keys)
        // Shared repository relationship automatically resolves on the second diagram
        assertEquals(1, diag2Bundle.connectors.size)
        assertEquals("Realisation", diag2Bundle.connectors.single().connectorType)

        // Undo removes placements from diag2 while preserving underlying elements on diag1
        assertTrue(cmdManager.undo(repo))
        assertEquals(0, repo.getDiagramObjects(diag2.diagramId).size)
        assertEquals(2, repo.getAllElements().size)
        assertEquals(2, repo.getDiagramObjects(diag1.diagramId).size)
    }

    @Test
    fun duplicateChenEntityAutomaticallyClonesAttachedAntennaAttributesAndWorkspaceAvailabilityUpdates() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "Conceptual", parentId = 0))
        val chenDiag = repo.saveDiagram(EaDiagram(packageId = pkg.packageId, name = "ER Chen", diagramType = "Chen ER"))

        val entity = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ENTITY, name = "CLIENT"))
        val pkPin = repo.saveElement(EaElement(packageId = pkg.packageId, objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE, name = "clientId", stereotype = "PK"))
        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiag.diagramId, objectId = entity.objectId, rectLeft = 180, rectTop = 180, rectRight = 324, rectBottom = 240, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiag.diagramId, objectId = pkPin.objectId, rectLeft = 220, rectTop = 110, rectRight = 248, rectBottom = 138, sequence = 2))
        repo.saveConnector(
            EaConnector(
                connectorType = ChenErGeometry.CONN_CHEN_ATTR_LINK,
                startObjectId = entity.objectId,
                endObjectId = pkPin.objectId,
                diagramId = chenDiag.diagramId,
            ),
        )

        val state = WorkspaceStateHolder()
        state.switchProject(
            OpenedArkProject(
                repository = repo,
                initialDiagramId = chenDiag.diagramId,
                projectLabel = "chen.ark",
                projectPath = "/tmp/chen.ark",
            ),
        )
        state.openDiagramInEditor(chenDiag)
        var snap = state.loadActiveDiagramSnapshot()

        val availBeforeSelect = state.resolveRibbonAvailability(chenDiag, snap)
        assertFalse(availBeforeSelect.canCopySelection)
        assertFalse(availBeforeSelect.canPasteClipboard)
        assertTrue(availBeforeSelect.canOpenInterchange)

        // Select ONLY the ChenEntity (without manually selecting the antenna pin)
        state.selectedObjectIds = setOf(entity.objectId)
        val availSelected = state.resolveRibbonAvailability(chenDiag, snap)
        assertTrue(availSelected.canCopySelection)
        assertTrue(availSelected.canDuplicateSelection)

        assertTrue(state.copySelectionToClipboard(chenDiag, snap))
        assertTrue(state.resolveRibbonAvailability(chenDiag, snap).canPasteClipboard)

        assertTrue(state.duplicateSelection(chenDiag, snap))
        snap = state.loadActiveDiagramSnapshot()
        // Both CLIENT_Copy and its attached clientId PK antenna pin + ChenAttrLink were duplicated
        assertEquals(4, snap.diagramObjects.size)
        assertEquals(2, snap.connectors.count { it.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK })
    }

    @Test
    fun xmiExportImportRoundTripsModelAndIgnoresExternalDtdEntitiesSafely() {
        val repo = InMemoryModelRepository()
        val srcPkg = repo.savePackage(EaPackage(name = "Billing", parentId = 0))
        val dstPkg = repo.savePackage(EaPackage(name = "ImportedXmi", parentId = 0))
        val diag = repo.saveDiagram(EaDiagram(packageId = srcPkg.packageId, name = "Billing Model", diagramType = "Logical"))

        val baseEntity = repo.saveElement(EaElement(packageId = srcPkg.packageId, objectType = "Class", name = "AuditableEntity", isAbstract = true))
        val invoice = repo.saveElement(
            EaElement(
                packageId = srcPkg.packageId,
                objectType = "Class",
                name = "Invoice",
                stereotype = "Aggregate",
                note = "Core billing aggregate",
                backcolor = 0xEFF6FF,
            ),
        )
        val statusEnum = repo.saveElement(EaElement(packageId = srcPkg.packageId, objectType = "Enumeration", name = "InvoiceStatus"))
        repo.saveAttribute(EaAttribute(objectId = invoice.objectId, name = "amountCents", type = "Long", scope = "Private", defaultValue = "0"))
        val approveOp = repo.saveOperation(EaOperation(objectId = invoice.objectId, name = "approve", returnType = "Boolean", scope = "Public"))
        repo.saveOperationParam(EaOperationParam(operationId = approveOp.operationId, name = "approverId", type = "UUID"))
        repo.saveAttribute(EaAttribute(objectId = statusEnum.objectId, name = "PAID", type = "", scope = "Public"))

        repo.saveDiagramObject(EaDiagramObject(diagramId = diag.diagramId, objectId = baseEntity.objectId, rectLeft = 80, rectTop = 40, rectRight = 270, rectBottom = 130, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag.diagramId, objectId = invoice.objectId, rectLeft = 80, rectTop = 210, rectRight = 290, rectBottom = 340, sequence = 2))
        repo.saveDiagramObject(EaDiagramObject(diagramId = diag.diagramId, objectId = statusEnum.objectId, rectLeft = 360, rectTop = 210, rectRight = 520, rectBottom = 320, sequence = 3))

        repo.saveConnector(EaConnector(connectorType = "Generalization", startObjectId = invoice.objectId, endObjectId = baseEntity.objectId, diagramId = diag.diagramId))
        repo.saveConnector(EaConnector(connectorType = "Association", name = "status", startObjectId = invoice.objectId, endObjectId = statusEnum.objectId, diagramId = diag.diagramId, sourceCard = "1", destCard = "1"))

        val xmiXml = ModelInterchangeService.exportDiagram(repo, diag.diagramId, InterchangeFormat.XMI_2_5)
        assertTrue(xmiXml.contains("<xmi:XMI"))
        assertTrue(xmiXml.contains("uml:Class"))
        assertEquals(InterchangeFormat.XMI_2_5, ModelInterchangeService.detectFormat(xmiXml))

        val imported = ModelInterchangeService.importIntoPackage(
            repo = repo,
            targetPackageId = dstPkg.packageId,
            content = xmiXml,
            format = InterchangeFormat.XMI_2_5,
        )
        assertEquals(3, imported.elementCount)
        assertEquals(2, imported.connectorCount)

        val importedElements = repo.getElementsByPackage(dstPkg.packageId)
        val impInvoice = importedElements.first { it.name == "Invoice" }
        assertEquals("Aggregate", impInvoice.stereotype)
        assertEquals("Core billing aggregate", impInvoice.note)
        assertEquals(0xEFF6FF, impInvoice.backcolor)
        assertEquals("Long", repo.getAttributes(impInvoice.objectId).single().type)
        assertEquals("approverId", repo.getOperations(impInvoice.objectId).single().params.single().name)
        val impPlacement = repo.getDiagramObjects(imported.createdDiagram.diagramId).first { it.objectId == impInvoice.objectId }
        assertEquals(80, impPlacement.rectLeft)
        assertEquals(210, impPlacement.rectTop)

        // Verify standard external OMG UML XMI with a DOCTYPE/ENTITY block imports cleanly with zero XXE expansion
        val externalXmiWithDoctype = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE xmi:XMI [
              <!ENTITY xxe SYSTEM "file:///etc/passwd">
            ]>
            <xmi:XMI xmi:version="2.5.1" xmlns:xmi="http://www.omg.org/spec/XMI/20131001" xmlns:uml="http://www.omg.org/spec/UML/20131001">
              <uml:Model xmi:type="uml:Model" xmi:id="M1" name="ExternalModel">
                <packagedElement xmi:type="uml:Interface" xmi:id="I_REPO" name="OrderRepository">
                  <ownedOperation xmi:type="uml:Operation" xmi:id="OP1" name="findById">
                    <ownedParameter xmi:type="uml:Parameter" xmi:id="P1" name="id" direction="in" type="UUID"/>
                    <ownedParameter xmi:type="uml:Parameter" xmi:id="P_RET" direction="return" type="Order"/>
                  </ownedOperation>
                </packagedElement>
                <packagedElement xmi:type="uml:Class" xmi:id="C_IMPL" name="SqlOrderRepository">
                  <interfaceRealization xmi:id="REL1" supplier="I_REPO"/>
                </packagedElement>
              </uml:Model>
            </xmi:XMI>
        """.trimIndent()

        val extPkg = repo.savePackage(EaPackage(name = "ExtOmg", parentId = 0))
        val extResult = ModelInterchangeService.importIntoPackage(repo, extPkg.packageId, externalXmiWithDoctype)
        assertEquals(2, extResult.elementCount)
        assertEquals(1, extResult.connectorCount)
        val extObjs = repo.getDiagramObjects(extResult.createdDiagram.diagramId)
        assertEquals(2, extObjs.size)
        // Auto-layout assigned distinct non-overlapping bounding boxes
        assertNotEquals(extObjs[0].rectLeft to extObjs[0].rectTop, extObjs[1].rectLeft to extObjs[1].rectTop)
    }

    @Test
    fun plantUmlClassAndSequenceDiagramsImportAndExportCleanly() {
        val repo = InMemoryModelRepository()
        val pkg = repo.savePackage(EaPackage(name = "PlantUmlPkg", parentId = 0))

        val classPuml = """
            @startuml
            title Checkout Domain
            interface PaymentPort {
              +authorize(amount: BigDecimal): Boolean
            }
            abstract class BaseOrder {
              #createdAt : Instant
            }
            class CheckoutOrder <<Aggregate>> {
              -orderId : UUID <<PK>>
              +confirm(): void
            }
            class OrderLine {
              -qty : Int = 1
            }
            BaseOrder <|-- CheckoutOrder
            PaymentPort <|.. CheckoutOrder
            CheckoutOrder "1" *-- "1..*" OrderLine : contains
            @enduml
        """.trimIndent()

        val classRes = ModelInterchangeService.importIntoPackage(repo, pkg.packageId, classPuml, InterchangeFormat.PLANTUML)
        assertEquals("Logical", classRes.createdDiagram.diagramType)
        assertEquals("Checkout Domain", classRes.createdDiagram.name)
        assertEquals(4, classRes.elementCount)
        assertEquals(3, classRes.connectorCount)

        val bundle = repo.loadDiagramBundle(classRes.createdDiagram.diagramId)
        val checkout = bundle.elementsById.values.first { it.name == "CheckoutOrder" }
        assertEquals("Aggregate", checkout.stereotype)
        assertEquals("PK", bundle.attributesByObjectId[checkout.objectId]?.single()?.stereotype)
        val compConn = bundle.connectors.first { it.connectorType == "Composition" }
        assertEquals(checkout.objectId, compConn.startObjectId)
        assertEquals("1..*", compConn.destCard)

        val reExportedPuml = ModelInterchangeService.exportDiagram(repo, classRes.createdDiagram.diagramId, InterchangeFormat.PLANTUML)
        assertTrue(reExportedPuml.contains("@startuml"))
        assertTrue(reExportedPuml.contains("CheckoutOrder"))
        assertTrue(reExportedPuml.contains("<|--"))

        // Sequence PlantUML import
        val seqPuml = """
            @startuml
            title Order Checkout Flow
            actor Customer
            participant "Order API" as OrderApi
            participant "Payment Service" as PaySvc
            Customer -> OrderApi : POST /orders
            OrderApi ->> PaySvc : chargeAsync(orderId)
            PaySvc --> OrderApi : 202 Accepted
            @enduml
        """.trimIndent()

        val seqPkg = repo.savePackage(EaPackage(name = "SeqPkg", parentId = 0))
        val seqRes = ModelInterchangeService.importIntoPackage(repo, seqPkg.packageId, seqPuml, InterchangeFormat.PLANTUML)
        assertEquals("Sequence", seqRes.createdDiagram.diagramType)
        assertEquals(3, seqRes.elementCount)
        assertEquals(3, seqRes.connectorCount)
        val seqBundle = repo.loadDiagramBundle(seqRes.createdDiagram.diagramId)
        assertTrue(seqBundle.elementsById.values.any { it.objectType == "Actor" && it.name == "Customer" })
        assertTrue(seqBundle.connectors.any { it.connectorType == "AsyncMessage" })
        assertTrue(seqBundle.connectors.any { it.connectorType == "ReturnMessage" })
    }

    @Test
    fun mermaidClassErAndSequenceDiagramsImportAndExportCleanly() {
        val repo = InMemoryModelRepository()
        val erPkg = repo.savePackage(EaPackage(name = "MermaidErd", parentId = 0))

        val erMmd = """
            erDiagram
                CUSTOMER ||--o{ SALES_ORDER : "places"
                CUSTOMER {
                    uuid customer_id PK
                    varchar email UK
                }
                SALES_ORDER {
                    uuid order_id PK
                    uuid customer_id FK
                    decimal total_amount
                }
        """.trimIndent()

        assertEquals(InterchangeFormat.MERMAID, ModelInterchangeService.detectFormat(erMmd))
        val erRes = ModelInterchangeService.importIntoPackage(repo, erPkg.packageId, erMmd)
        assertEquals("Data Modeling", erRes.createdDiagram.diagramType)
        assertEquals(2, erRes.elementCount)
        assertEquals(1, erRes.connectorCount)

        val erBundle = repo.loadDiagramBundle(erRes.createdDiagram.diagramId)
        val orderTable = erBundle.elementsById.values.first { it.name == "SALES_ORDER" }
        assertEquals("Table", orderTable.objectType)
        assertEquals(3, erBundle.attributesByObjectId[orderTable.objectId]?.size)
        assertEquals("ERZeroToMany", erBundle.connectors.single().connectorType)

        val exportedErMmd = ModelInterchangeService.exportDiagram(repo, erRes.createdDiagram.diagramId, InterchangeFormat.MERMAID)
        assertTrue(exportedErMmd.startsWith("erDiagram"))
        assertTrue(exportedErMmd.contains("||--o{"))

        // Mermaid Class + Sequence import verification
        val classMmd = """
            classDiagram
                class Repository~Order~ {
                    <<interface>>
                    +save(Order entity) Boolean
                }
                class SqlOrderRepo {
                    -String connectionUrl
                    +save(Order entity) Boolean
                }
                Repository <.. SqlOrderRepo : uses
        """.trimIndent()
        val clsPkg = repo.savePackage(EaPackage(name = "MermaidCls", parentId = 0))
        val clsRes = ModelInterchangeService.importIntoPackage(repo, clsPkg.packageId, classMmd)
        assertEquals("Logical", clsRes.createdDiagram.diagramType)
        assertEquals(2, clsRes.elementCount)
        assertEquals(1, clsRes.connectorCount)

        val seqMmd = """
            sequenceDiagram
                actor User as End User
                participant Gateway as API Gateway
                User->>Gateway: login(credentials)
                Gateway-->>User: jwtToken
        """.trimIndent()
        val seqPkg = repo.savePackage(EaPackage(name = "MermaidSeq", parentId = 0))
        val seqRes = ModelInterchangeService.importIntoPackage(repo, seqPkg.packageId, seqMmd)
        assertEquals("Sequence", seqRes.createdDiagram.diagramType)
        assertEquals(2, seqRes.elementCount)
        assertEquals(2, seqRes.connectorCount)
        val exportedSeqMmd = ModelInterchangeService.exportDiagram(repo, seqRes.createdDiagram.diagramId, InterchangeFormat.MERMAID)
        assertTrue(exportedSeqMmd.startsWith("sequenceDiagram"))
        assertTrue(exportedSeqMmd.contains("-->>"))
    }
}
