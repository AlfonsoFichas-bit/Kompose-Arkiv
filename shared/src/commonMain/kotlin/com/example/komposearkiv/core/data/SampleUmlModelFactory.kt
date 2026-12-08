package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage

object SampleUmlModelFactory {
    /**
     * Core seeded repository preserving exact element counts expected by unit tests,
     * while ALSO populating Sequence, Data Modeling (ERD), Activity, and Architecture diagrams
     * using dedicated element types (`Lifeline`, `Table`, `Database`, `Requirement`, `Action`).
     */
    fun createSeededRepository(): Pair<InMemoryModelRepository, Int> {
        val repo = InMemoryModelRepository()

        val root = repo.savePackage(EaPackage(name = "Model", parentId = 0, tpos = 1))
        val domainPkg = repo.savePackage(EaPackage(name = "Domain Model", parentId = root.packageId, tpos = 1))
        val servicesPkg = repo.savePackage(EaPackage(name = "Application Services", parentId = root.packageId, tpos = 2))
        val useCasePkg = repo.savePackage(EaPackage(name = "Use Cases", parentId = root.packageId, tpos = 3))
        val dataPkg = repo.savePackage(EaPackage(name = "Data & Persistence", parentId = root.packageId, tpos = 4))
        val archPkg = repo.savePackage(EaPackage(name = "Architecture & Requirements", parentId = root.packageId, tpos = 5))

        // 1. Domain classes (kept as exact 2 Class elements: User, Order)
        val user = repo.saveElement(
            EaElement(packageId = domainPkg.packageId, objectType = "Class", name = "User", stereotype = "entity"),
        )
        repo.saveAttribute(EaAttribute(objectId = user.objectId, name = "id", type = "UUID", scope = "Private", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = user.objectId, name = "email", type = "String", scope = "Private", pos = 2))
        repo.saveOperation(
            EaOperation(
                objectId = user.objectId,
                name = "authenticate",
                returnType = "Boolean",
                scope = "Public",
                params = listOf(EaOperationParam(0, "password", "String")),
            ),
        )

        val order = repo.saveElement(
            EaElement(packageId = domainPkg.packageId, objectType = "Class", name = "Order", stereotype = "aggregate"),
        )
        repo.saveAttribute(EaAttribute(objectId = order.objectId, name = "orderNumber", type = "String", scope = "Private", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = order.objectId, name = "total", type = "Decimal", scope = "Private", pos = 2))
        repo.saveOperation(EaOperation(objectId = order.objectId, name = "calculateTotal", returnType = "Decimal", scope = "Public"))

        val orderStatus = repo.saveElement(
            EaElement(packageId = domainPkg.packageId, objectType = "Enumeration", name = "OrderStatus", stereotype = "enumeration"),
        )
        repo.saveAttribute(EaAttribute(objectId = orderStatus.objectId, name = "PENDING", type = "OrderStatus", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = orderStatus.objectId, name = "PAID", type = "OrderStatus", pos = 2))
        repo.saveAttribute(EaAttribute(objectId = orderStatus.objectId, name = "SHIPPED", type = "OrderStatus", pos = 3))

        val paymentGateway = repo.saveElement(
            EaElement(packageId = servicesPkg.packageId, objectType = "Interface", name = "PaymentGateway", stereotype = "interface"),
        )
        repo.saveOperation(
            EaOperation(
                objectId = paymentGateway.objectId,
                name = "charge",
                returnType = "Receipt",
                scope = "Public",
                params = listOf(EaOperationParam(0, "amount", "Decimal")),
            ),
        )

        val stripeAdapter = repo.saveElement(
            EaElement(packageId = servicesPkg.packageId, objectType = "Component", name = "StripeGatewayAdapter", stereotype = "service"),
        )

        val archNote = repo.saveElement(
            EaElement(
                packageId = domainPkg.packageId,
                objectType = "Note",
                name = "Aggregate Root",
                note = "Order owns OrderItems and delegates checkout charging to PaymentGateway.",
            ),
        )

        // Main Class Diagram
        val classDiagram = repo.saveDiagram(
            EaDiagram(packageId = domainPkg.packageId, name = "Domain Class Diagram", diagramType = "Logical"),
        )
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = user.objectId, rectLeft = 70, rectTop = 80, rectRight = 275, rectBottom = 225, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = order.objectId, rectLeft = 365, rectTop = 80, rectRight = 575, rectBottom = 225, sequence = 2))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = orderStatus.objectId, rectLeft = 660, rectTop = 80, rectRight = 835, rectBottom = 215, sequence = 3))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = paymentGateway.objectId, rectLeft = 365, rectTop = 310, rectRight = 575, rectBottom = 420, sequence = 4))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = stripeAdapter.objectId, rectLeft = 660, rectTop = 315, rectRight = 855, rectBottom = 420, sequence = 5))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = archNote.objectId, rectLeft = 70, rectTop = 310, rectRight = 275, rectBottom = 410, sequence = 6))

        val c1 = repo.saveConnector(
            EaConnector(
                connectorType = "Association",
                name = "places",
                sourceCard = "1",
                destCard = "0..*",
                startObjectId = user.objectId,
                endObjectId = order.objectId,
                diagramId = classDiagram.diagramId,
            ),
        )
        val cStatus = repo.saveConnector(
            EaConnector(
                connectorType = "Dependency",
                stereotype = "status",
                startObjectId = order.objectId,
                endObjectId = orderStatus.objectId,
                diagramId = classDiagram.diagramId,
            ),
        )
        val c2 = repo.saveConnector(EaConnector(connectorType = "Dependency", stereotype = "uses", startObjectId = order.objectId, endObjectId = paymentGateway.objectId, diagramId = classDiagram.diagramId))
        val c3 = repo.saveConnector(EaConnector(connectorType = "Realisation", startObjectId = stripeAdapter.objectId, endObjectId = paymentGateway.objectId, diagramId = classDiagram.diagramId))
        val c4 = repo.saveConnector(EaConnector(connectorType = "NoteLink", startObjectId = archNote.objectId, endObjectId = order.objectId, diagramId = classDiagram.diagramId))

        listOf(c1, cStatus, c2, c3, c4).forEach {
            repo.saveDiagramLink(EaDiagramLink(diagramId = classDiagram.diagramId, connectorId = it.connectorId))
        }

        // 2. Use Case Diagram (1 Actor, 1 UseCase to preserve exact matrix filter test)
        val customer = repo.saveElement(EaElement(packageId = useCasePkg.packageId, objectType = "Actor", name = "Customer"))
        val checkout = repo.saveElement(EaElement(packageId = useCasePkg.packageId, objectType = "UseCase", name = "Checkout Order"))
        val sysBoundary = repo.saveElement(EaElement(packageId = useCasePkg.packageId, objectType = "Boundary", name = "Commerce Checkout Scope", stereotype = "system"))
        val ucDiagram = repo.saveDiagram(EaDiagram(packageId = useCasePkg.packageId, name = "Checkout Use Cases", diagramType = "Use Case"))
        repo.saveDiagramObject(EaDiagramObject(diagramId = ucDiagram.diagramId, objectId = sysBoundary.objectId, rectLeft = 265, rectTop = 85, rectRight = 560, rectBottom = 295, sequence = 0))
        repo.saveDiagramObject(EaDiagramObject(diagramId = ucDiagram.diagramId, objectId = customer.objectId, rectLeft = 95, rectTop = 140, rectRight = 185, rectBottom = 255, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = ucDiagram.diagramId, objectId = checkout.objectId, rectLeft = 325, rectTop = 155, rectRight = 505, rectBottom = 240, sequence = 2))
        val ucConn = repo.saveConnector(EaConnector(connectorType = "Association", startObjectId = customer.objectId, endObjectId = checkout.objectId, diagramId = ucDiagram.diagramId))
        repo.saveDiagramLink(EaDiagramLink(diagramId = ucDiagram.diagramId, connectorId = ucConn.connectorId))

        // 3. Sequence Diagram (Lifelines + Combined Fragment + Sync/Return Messages)
        val seqDiagram = repo.saveDiagram(EaDiagram(packageId = servicesPkg.packageId, name = "Checkout Sequence Flow", diagramType = "Sequence"))
        val lfClient = repo.saveElement(EaElement(packageId = servicesPkg.packageId, objectType = "Lifeline", name = "WebClient", stereotype = "boundary"))
        val lfController = repo.saveElement(EaElement(packageId = servicesPkg.packageId, objectType = "Lifeline", name = "OrderController", stereotype = "control"))
        val lfGateway = repo.saveElement(EaElement(packageId = servicesPkg.packageId, objectType = "Lifeline", name = "StripeService", stereotype = "entity"))
        val altFrag = repo.saveElement(
            EaElement(
                packageId = servicesPkg.packageId,
                objectType = "Fragment",
                name = "cardAuthorized == true",
                stereotype = "alt",
                note = "[authorized]",
            ),
        )
        repo.saveDiagramObject(EaDiagramObject(diagramId = seqDiagram.diagramId, objectId = lfClient.objectId, rectLeft = 80, rectTop = 60, rectRight = 215, rectBottom = 410, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = seqDiagram.diagramId, objectId = lfController.objectId, rectLeft = 300, rectTop = 60, rectRight = 445, rectBottom = 410, sequence = 2))
        repo.saveDiagramObject(EaDiagramObject(diagramId = seqDiagram.diagramId, objectId = lfGateway.objectId, rectLeft = 535, rectTop = 60, rectRight = 680, rectBottom = 410, sequence = 3))
        repo.saveDiagramObject(EaDiagramObject(diagramId = seqDiagram.diagramId, objectId = altFrag.objectId, rectLeft = 65, rectTop = 215, rectRight = 700, rectBottom = 380, sequence = 4))

        val m1 = repo.saveConnector(EaConnector(connectorType = "Sequence", name = "submitCheckout(cartId)", seqNo = 1, ptStartY = 145, startObjectId = lfClient.objectId, endObjectId = lfController.objectId, diagramId = seqDiagram.diagramId))
        val m2 = repo.saveConnector(EaConnector(connectorType = "Sequence", name = "authorizeCard(amount)", seqNo = 2, ptStartY = 195, startObjectId = lfController.objectId, endObjectId = lfGateway.objectId, diagramId = seqDiagram.diagramId))
        val m3 = repo.saveConnector(EaConnector(connectorType = "ReturnMessage", name = "authToken: String", seqNo = 3, ptStartY = 260, startObjectId = lfGateway.objectId, endObjectId = lfController.objectId, diagramId = seqDiagram.diagramId))
        val m4 = repo.saveConnector(EaConnector(connectorType = "ReturnMessage", name = "200 OrderConfirmed", seqNo = 4, ptStartY = 335, startObjectId = lfController.objectId, endObjectId = lfClient.objectId, diagramId = seqDiagram.diagramId))
        listOf(m1, m2, m3, m4).forEach {
            repo.saveDiagramLink(EaDiagramLink(diagramId = seqDiagram.diagramId, connectorId = it.connectorId))
        }

        // 4. ER Data Modeling Diagram (Tables + Crow's Foot 1:N)
        val erDiagram = repo.saveDiagram(EaDiagram(packageId = dataPkg.packageId, name = "Commerce Database ERD", diagramType = "Data Modeling"))
        val tblUsers = repo.saveElement(EaElement(packageId = dataPkg.packageId, objectType = "Table", name = "users", stereotype = "table"))
        repo.saveAttribute(EaAttribute(objectId = tblUsers.objectId, name = "id", type = "UUID", stereotype = "PK", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = tblUsers.objectId, name = "email", type = "VARCHAR(255)", stereotype = "UQ", pos = 2))
        repo.saveAttribute(EaAttribute(objectId = tblUsers.objectId, name = "created_at", type = "TIMESTAMPTZ", pos = 3))

        val tblOrders = repo.saveElement(EaElement(packageId = dataPkg.packageId, objectType = "Table", name = "orders", stereotype = "table"))
        repo.saveAttribute(EaAttribute(objectId = tblOrders.objectId, name = "id", type = "UUID", stereotype = "PK", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = tblOrders.objectId, name = "user_id", type = "UUID", stereotype = "FK", pos = 2))
        repo.saveAttribute(EaAttribute(objectId = tblOrders.objectId, name = "total_cents", type = "BIGINT", pos = 3))
        repo.saveAttribute(EaAttribute(objectId = tblOrders.objectId, name = "status", type = "VARCHAR(32)", pos = 4))

        val tblItems = repo.saveElement(EaElement(packageId = dataPkg.packageId, objectType = "Table", name = "order_items", stereotype = "table"))
        repo.saveAttribute(EaAttribute(objectId = tblItems.objectId, name = "id", type = "UUID", stereotype = "PK", pos = 1))
        repo.saveAttribute(EaAttribute(objectId = tblItems.objectId, name = "order_id", type = "UUID", stereotype = "FK", pos = 2))
        repo.saveAttribute(EaAttribute(objectId = tblItems.objectId, name = "sku", type = "VARCHAR(64)", pos = 3))
        repo.saveAttribute(EaAttribute(objectId = tblItems.objectId, name = "qty", type = "INT", pos = 4))

        repo.saveDiagramObject(EaDiagramObject(diagramId = erDiagram.diagramId, objectId = tblUsers.objectId, rectLeft = 75, rectTop = 100, rectRight = 295, rectBottom = 245, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = erDiagram.diagramId, objectId = tblOrders.objectId, rectLeft = 385, rectTop = 95, rectRight = 615, rectBottom = 260, sequence = 2))
        repo.saveDiagramObject(EaDiagramObject(diagramId = erDiagram.diagramId, objectId = tblItems.objectId, rectLeft = 705, rectTop = 95, rectRight = 930, rectBottom = 260, sequence = 3))

        val er1 = repo.saveConnector(EaConnector(connectorType = "EROneToMany", name = "places", sourceCard = "1", destCard = "0..*", startObjectId = tblUsers.objectId, endObjectId = tblOrders.objectId, diagramId = erDiagram.diagramId))
        val er2 = repo.saveConnector(EaConnector(connectorType = "EROneToMany", name = "contains", sourceCard = "1", destCard = "1..*", startObjectId = tblOrders.objectId, endObjectId = tblItems.objectId, diagramId = erDiagram.diagramId))
        repo.saveDiagramLink(EaDiagramLink(diagramId = erDiagram.diagramId, connectorId = er1.connectorId))
        repo.saveDiagramLink(EaDiagramLink(diagramId = erDiagram.diagramId, connectorId = er2.connectorId))

        // 5. Architecture & Requirements Diagram
        val archDiagram = repo.saveDiagram(EaDiagram(packageId = archPkg.packageId, name = "System Architecture & Specs", diagramType = "Architecture"))
        val reqPci = repo.saveElement(
            EaElement(
                packageId = archPkg.packageId,
                objectType = "Requirement",
                name = "REQ-101 Tokenized Payments",
                stereotype = "non-functional",
                status = "Approved",
                note = "All card data must be tokenized via TLS 1.3 without raw PAN storage.",
            ),
        )
        val k8sNode = repo.saveElement(EaElement(packageId = archPkg.packageId, objectType = "Node", name = "Checkout Pod Cluster", stereotype = "k8s-node"))
        val pgDb = repo.saveElement(EaElement(packageId = archPkg.packageId, objectType = "Database", name = "Orders PostgreSQL", stereotype = "postgres"))
        repo.saveDiagramObject(EaDiagramObject(diagramId = archDiagram.diagramId, objectId = reqPci.objectId, rectLeft = 80, rectTop = 95, rectRight = 315, rectBottom = 210, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = archDiagram.diagramId, objectId = k8sNode.objectId, rectLeft = 400, rectTop = 90, rectRight = 610, rectBottom = 225, sequence = 2))
        repo.saveDiagramObject(EaDiagramObject(diagramId = archDiagram.diagramId, objectId = pgDb.objectId, rectLeft = 695, rectTop = 95, rectRight = 870, rectBottom = 215, sequence = 3))
        val a1 = repo.saveConnector(EaConnector(connectorType = "Realisation", stereotype = "satisfy", startObjectId = k8sNode.objectId, endObjectId = reqPci.objectId, diagramId = archDiagram.diagramId))
        val a2 = repo.saveConnector(EaConnector(connectorType = "CommunicationPath", stereotype = "JDBC/TLS", startObjectId = k8sNode.objectId, endObjectId = pgDb.objectId, diagramId = archDiagram.diagramId))
        repo.saveDiagramLink(EaDiagramLink(diagramId = archDiagram.diagramId, connectorId = a1.connectorId))
        repo.saveDiagramLink(EaDiagramLink(diagramId = archDiagram.diagramId, connectorId = a2.connectorId))

        return repo to classDiagram.diagramId
    }

    /**
     * Populates a newly created [diagram] with 2–4 clean native elements and connectors
     * matching its UML / Software Engineering diagram type when the user chooses "Starter Blueprint"
     * in the Fluent Diagram Launcher.
     */
    fun populateStarterDiagram(repo: ModelRepository, diagram: EaDiagram) {
        val pkgId = diagram.packageId
        val diagId = diagram.diagramId

        fun place(el: EaElement, l: Int, t: Int, r: Int, b: Int, seq: Int): EaElement {
            val saved = repo.saveElement(el)
            repo.saveDiagramObject(
                EaDiagramObject(
                    diagramId = diagId,
                    objectId = saved.objectId,
                    rectLeft = l,
                    rectTop = t,
                    rectRight = r,
                    rectBottom = b,
                    sequence = seq,
                ),
            )
            return saved
        }

        fun link(conn: EaConnector) {
            val saved = repo.saveConnector(conn.copy(diagramId = diagId))
            repo.saveDiagramLink(EaDiagramLink(diagramId = diagId, connectorId = saved.connectorId))
        }

        when (diagram.diagramType) {
            "Logical" -> {
                val service = place(
                    EaElement(packageId = pkgId, objectType = "Interface", name = "DomainService", stereotype = "interface"),
                    80, 90, 285, 200, 1,
                )
                repo.saveOperation(EaOperation(objectId = service.objectId, name = "execute", returnType = "Result", scope = "Public"))

                val entity = place(
                    EaElement(packageId = pkgId, objectType = "Class", name = "AggregateRoot", stereotype = "entity"),
                    390, 85, 605, 225, 2,
                )
                repo.saveAttribute(EaAttribute(objectId = entity.objectId, name = "id", type = "UUID", scope = "Private", pos = 1))
                repo.saveAttribute(EaAttribute(objectId = entity.objectId, name = "createdAt", type = "Instant", scope = "Private", pos = 2))
                repo.saveOperation(EaOperation(objectId = entity.objectId, name = "validate", returnType = "Boolean", scope = "Public"))

                link(EaConnector(connectorType = "Dependency", stereotype = "manages", startObjectId = service.objectId, endObjectId = entity.objectId))
            }

            "Sequence" -> {
                val client = place(EaElement(packageId = pkgId, objectType = "Lifeline", name = "ApiGateway", stereotype = "boundary"), 90, 65, 225, 390, 1)
                val handler = place(EaElement(packageId = pkgId, objectType = "Lifeline", name = "CommandHandler", stereotype = "control"), 320, 65, 465, 390, 2)
                val store = place(EaElement(packageId = pkgId, objectType = "Lifeline", name = "Repository", stereotype = "entity"), 560, 65, 695, 390, 3)
                link(EaConnector(connectorType = "Sequence", name = "dispatch(cmd)", seqNo = 1, ptStartY = 145, startObjectId = client.objectId, endObjectId = handler.objectId))
                link(EaConnector(connectorType = "Sequence", name = "save(entity)", seqNo = 2, ptStartY = 205, startObjectId = handler.objectId, endObjectId = store.objectId))
                link(EaConnector(connectorType = "ReturnMessage", name = "200 OK", seqNo = 3, ptStartY = 270, startObjectId = handler.objectId, endObjectId = client.objectId))
            }

            "Data Modeling" -> {
                val accounts = place(EaElement(packageId = pkgId, objectType = "Table", name = "accounts", stereotype = "table"), 85, 95, 305, 240, 1)
                repo.saveAttribute(EaAttribute(objectId = accounts.objectId, name = "id", type = "UUID", stereotype = "PK", pos = 1))
                repo.saveAttribute(EaAttribute(objectId = accounts.objectId, name = "email", type = "VARCHAR(255)", stereotype = "UQ", pos = 2))

                val sessions = place(EaElement(packageId = pkgId, objectType = "Table", name = "sessions", stereotype = "table"), 415, 95, 645, 245, 2)
                repo.saveAttribute(EaAttribute(objectId = sessions.objectId, name = "id", type = "UUID", stereotype = "PK", pos = 1))
                repo.saveAttribute(EaAttribute(objectId = sessions.objectId, name = "account_id", type = "UUID", stereotype = "FK", pos = 2))
                repo.saveAttribute(EaAttribute(objectId = sessions.objectId, name = "expires_at", type = "TIMESTAMPTZ", pos = 3))

                link(EaConnector(connectorType = "EROneToMany", name = "owns", sourceCard = "1", destCard = "0..*", startObjectId = accounts.objectId, endObjectId = sessions.objectId))
            }

            "Chen ER" -> {
                var seq = 1
                fun placePin(parentId: Int, pinName: String, cx: Int, cy: Int, stereotype: String = "") {
                    val pin = place(
                        EaElement(
                            packageId = pkgId,
                            objectType = "ChenAttribute",
                            name = pinName,
                            stereotype = stereotype,
                        ),
                        cx - 14, cy - 14, cx + 14, cy + 14, seq++,
                    )
                    link(EaConnector(connectorType = "ChenAttrLink", startObjectId = parentId, endObjectId = pin.objectId))
                }

                val cliente = place(
                    EaElement(packageId = pkgId, objectType = "ChenEntity", name = "CLIENTE"),
                    120, 180, 264, 240, seq++,
                )
                placePin(cliente.objectId, "CodCliente", 78, 122, stereotype = "PK")
                placePin(cliente.objectId, "Nombre", 192, 118)
                placePin(cliente.objectId, "Dirección", 316, 122)
                placePin(cliente.objectId, "Edad", 62, 276)
                placePin(cliente.objectId, "Teléfono", 164, 316)

                val compra = place(
                    EaElement(packageId = pkgId, objectType = "ChenRelationship", name = "compra", stereotype = "N:M"),
                    390, 169, 538, 251, seq++,
                )
                placePin(compra.objectId, "Cantidad", 464, 314)

                val producto = place(
                    EaElement(packageId = pkgId, objectType = "ChenEntity", name = "PRODUCTO"),
                    660, 180, 804, 240, seq++,
                )
                placePin(producto.objectId, "CodProducto", 616, 122, stereotype = "PK")
                placePin(producto.objectId, "Nombre", 732, 118)
                placePin(producto.objectId, "Descripción", 848, 122)
                placePin(producto.objectId, "Precio_unidad", 862, 304)

                link(
                    EaConnector(
                        connectorType = "ChenLink",
                        name = "",
                        destCard = "(1,n)",
                        destIsNavigable = false,
                        direction = "Unspecified",
                        startObjectId = compra.objectId,
                        endObjectId = cliente.objectId,
                    ),
                )
                link(
                    EaConnector(
                        connectorType = "ChenLink",
                        name = "",
                        destCard = "(1,n)",
                        destIsNavigable = false,
                        direction = "Unspecified",
                        startObjectId = compra.objectId,
                        endObjectId = producto.objectId,
                    ),
                )
            }

            "Use Case" -> {
                place(EaElement(packageId = pkgId, objectType = "Boundary", name = "Application Boundary", stereotype = "system"), 255, 75, 585, 305, 0)
                val actor = place(EaElement(packageId = pkgId, objectType = "Actor", name = "Primary User"), 90, 140, 180, 255, 1)
                val ucMain = place(EaElement(packageId = pkgId, objectType = "UseCase", name = "Authenticate Session"), 315, 115, 515, 190, 2)
                val ucSub = place(EaElement(packageId = pkgId, objectType = "UseCase", name = "Verify MFA Token"), 315, 220, 515, 285, 3)
                link(EaConnector(connectorType = "Association", startObjectId = actor.objectId, endObjectId = ucMain.objectId))
                link(EaConnector(connectorType = "Include", stereotype = "include", startObjectId = ucMain.objectId, endObjectId = ucSub.objectId))
            }

            "Activity" -> {
                val init = place(EaElement(packageId = pkgId, objectType = "InitialState", name = "Start"), 105, 145, 135, 175, 1)
                val step1 = place(EaElement(packageId = pkgId, objectType = "Action", name = "Validate Input"), 210, 128, 375, 192, 2)
                val decision = place(EaElement(packageId = pkgId, objectType = "Decision", name = "Valid?"), 450, 132, 510, 188, 3)
                val step2 = place(EaElement(packageId = pkgId, objectType = "Action", name = "Persist Record"), 590, 128, 755, 192, 4)
                val fin = place(EaElement(packageId = pkgId, objectType = "FinalState", name = "Done"), 825, 143, 859, 177, 5)
                link(EaConnector(connectorType = "ControlFlow", startObjectId = init.objectId, endObjectId = step1.objectId))
                link(EaConnector(connectorType = "ControlFlow", startObjectId = step1.objectId, endObjectId = decision.objectId))
                link(EaConnector(connectorType = "ControlFlow", name = "[yes]", startObjectId = decision.objectId, endObjectId = step2.objectId))
                link(EaConnector(connectorType = "ControlFlow", startObjectId = step2.objectId, endObjectId = fin.objectId))
            }

            "Statechart" -> {
                val init = place(EaElement(packageId = pkgId, objectType = "InitialState", name = "Init"), 85, 145, 115, 175, 1)
                val idle = place(EaElement(packageId = pkgId, objectType = "State", name = "Pending"), 195, 118, 365, 205, 2)
                val active = place(EaElement(packageId = pkgId, objectType = "State", name = "Confirmed"), 465, 118, 640, 205, 3)
                val fin = place(EaElement(packageId = pkgId, objectType = "FinalState", name = "Closed"), 730, 143, 764, 177, 4)
                link(EaConnector(connectorType = "StateFlow", startObjectId = init.objectId, endObjectId = idle.objectId))
                link(EaConnector(connectorType = "StateFlow", name = "confirm()", startObjectId = idle.objectId, endObjectId = active.objectId))
                link(EaConnector(connectorType = "StateFlow", name = "complete()", startObjectId = active.objectId, endObjectId = fin.objectId))
            }

            "Component" -> {
                val api = place(EaElement(packageId = pkgId, objectType = "Component", name = "REST API Module", stereotype = "component"), 85, 105, 285, 210, 1)
                val iface = place(EaElement(packageId = pkgId, objectType = "Interface", name = "BillingPort", stereotype = "interface"), 370, 110, 545, 205, 2)
                val worker = place(EaElement(packageId = pkgId, objectType = "Component", name = "BillingEngine", stereotype = "service"), 630, 105, 830, 210, 3)
                link(EaConnector(connectorType = "Dependency", stereotype = "uses", startObjectId = api.objectId, endObjectId = iface.objectId))
                link(EaConnector(connectorType = "Realisation", startObjectId = worker.objectId, endObjectId = iface.objectId))
            }

            "Deployment" -> {
                val ingress = place(EaElement(packageId = pkgId, objectType = "Device", name = "Edge Load Balancer", stereotype = "device"), 85, 100, 290, 225, 1)
                val cluster = place(EaElement(packageId = pkgId, objectType = "Node", name = "App Server Cluster", stereotype = "executionEnv"), 390, 100, 610, 228, 2)
                val artifact = place(EaElement(packageId = pkgId, objectType = "Artifact", name = "checkout-service.jar", stereotype = "artifact"), 700, 112, 885, 210, 3)
                link(EaConnector(connectorType = "CommunicationPath", stereotype = "HTTPS/TLS", startObjectId = ingress.objectId, endObjectId = cluster.objectId))
                link(EaConnector(connectorType = "Deployment", stereotype = "deploy", startObjectId = artifact.objectId, endObjectId = cluster.objectId))
            }

            "Architecture" -> {
                place(EaElement(packageId = pkgId, objectType = "Boundary", name = "Commerce Platform", stereotype = "system"), 60, 65, 895, 250, 0)
                val spa = place(EaElement(packageId = pkgId, objectType = "Component", name = "Web Application", stereotype = "Container"), 90, 115, 285, 220, 1)
                val backend = place(EaElement(packageId = pkgId, objectType = "Component", name = "Core API Service", stereotype = "Container"), 380, 115, 590, 220, 2)
                val db = place(EaElement(packageId = pkgId, objectType = "Database", name = "Relational Store", stereotype = "Database"), 685, 115, 865, 220, 3)
                link(EaConnector(connectorType = "Dependency", name = "JSON / HTTPS", startObjectId = spa.objectId, endObjectId = backend.objectId))
                link(EaConnector(connectorType = "Dependency", name = "SQL / JDBC", startObjectId = backend.objectId, endObjectId = db.objectId))
            }

            "Requirements" -> {
                val req1 = place(
                    EaElement(
                        packageId = pkgId,
                        objectType = "Requirement",
                        name = "REQ-001 Response Latency < 150ms",
                        stereotype = "non-functional",
                        status = "Approved",
                        note = "P95 API latency under nominal load must remain below 150ms.",
                    ),
                    85, 95, 355, 210, 1,
                )
                val testSpec = place(
                    EaElement(
                        packageId = pkgId,
                        objectType = "Requirement",
                        name = "TC-001 Load Benchmark Suite",
                        stereotype = "testCase",
                        status = "Validated",
                    ),
                    455, 100, 685, 205, 2,
                )
                link(EaConnector(connectorType = "Dependency", stereotype = "verify", startObjectId = testSpec.objectId, endObjectId = req1.objectId))
            }

            "Package" -> {
                val uiPkg = place(EaElement(packageId = pkgId, objectType = "Package", name = "presentation"), 90, 95, 285, 215, 1)
                val appPkg = place(EaElement(packageId = pkgId, objectType = "Package", name = "application"), 375, 95, 570, 215, 2)
                val domPkg = place(EaElement(packageId = pkgId, objectType = "Package", name = "domain"), 660, 95, 855, 215, 3)
                link(EaConnector(connectorType = "Dependency", stereotype = "import", startObjectId = uiPkg.objectId, endObjectId = appPkg.objectId))
                link(EaConnector(connectorType = "Dependency", stereotype = "import", startObjectId = appPkg.objectId, endObjectId = domPkg.objectId))
            }
        }
    }
}

