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
    fun createSeededRepository(): Pair<InMemoryModelRepository, Int> {
        val repo = InMemoryModelRepository()

        val root = repo.savePackage(EaPackage(name = "Model", parentId = 0, tpos = 1))
        val domainPkg = repo.savePackage(EaPackage(name = "Domain Model", parentId = root.packageId, tpos = 1))
        val servicesPkg = repo.savePackage(EaPackage(name = "Application Services", parentId = root.packageId, tpos = 2))
        val useCasePkg = repo.savePackage(EaPackage(name = "Use Cases", parentId = root.packageId, tpos = 3))

        // Domain classes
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
            EaElement(packageId = servicesPkg.packageId, objectType = "Component", name = "StripePaymentAdapter"),
        )

        val archNote = repo.saveElement(
            EaElement(
                packageId = domainPkg.packageId,
                objectType = "Note",
                name = "Aggregate Root",
                note = "Order owns OrderItems and delegates payment to PaymentGateway.",
            ),
        )

        // Main Class Diagram
        val classDiagram = repo.saveDiagram(
            EaDiagram(packageId = domainPkg.packageId, name = "Domain Class Diagram", diagramType = "Logical"),
        )
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = user.objectId, rectLeft = 80, rectTop = 90, rectRight = 270, rectBottom = 230, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = order.objectId, rectLeft = 360, rectTop = 90, rectRight = 560, rectBottom = 230, sequence = 2))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = paymentGateway.objectId, rectLeft = 360, rectTop = 310, rectRight = 560, rectBottom = 420, sequence = 3))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = stripeAdapter.objectId, rectLeft = 650, rectTop = 315, rectRight = 840, rectBottom = 415, sequence = 4))
        repo.saveDiagramObject(EaDiagramObject(diagramId = classDiagram.diagramId, objectId = archNote.objectId, rectLeft = 80, rectTop = 310, rectRight = 270, rectBottom = 405, sequence = 5))

        val c1 = repo.saveConnector(EaConnector(connectorType = "Association", name = "places", startObjectId = user.objectId, endObjectId = order.objectId, diagramId = classDiagram.diagramId))
        val c2 = repo.saveConnector(EaConnector(connectorType = "Dependency", stereotype = "uses", startObjectId = order.objectId, endObjectId = paymentGateway.objectId, diagramId = classDiagram.diagramId))
        val c3 = repo.saveConnector(EaConnector(connectorType = "Realisation", startObjectId = stripeAdapter.objectId, endObjectId = paymentGateway.objectId, diagramId = classDiagram.diagramId))
        val c4 = repo.saveConnector(EaConnector(connectorType = "NoteLink", startObjectId = archNote.objectId, endObjectId = order.objectId, diagramId = classDiagram.diagramId))

        listOf(c1, c2, c3, c4).forEach {
            repo.saveDiagramLink(EaDiagramLink(diagramId = classDiagram.diagramId, connectorId = it.connectorId))
        }

        // Use Case Diagram
        val customer = repo.saveElement(EaElement(packageId = useCasePkg.packageId, objectType = "Actor", name = "Customer"))
        val checkout = repo.saveElement(EaElement(packageId = useCasePkg.packageId, objectType = "UseCase", name = "Checkout Order"))
        val ucDiagram = repo.saveDiagram(EaDiagram(packageId = useCasePkg.packageId, name = "Checkout Use Cases", diagramType = "Use Case"))
        repo.saveDiagramObject(EaDiagramObject(diagramId = ucDiagram.diagramId, objectId = customer.objectId, rectLeft = 110, rectTop = 140, rectRight = 195, rectBottom = 250, sequence = 1))
        repo.saveDiagramObject(EaDiagramObject(diagramId = ucDiagram.diagramId, objectId = checkout.objectId, rectLeft = 310, rectTop = 150, rectRight = 480, rectBottom = 235, sequence = 2))
        val ucConn = repo.saveConnector(EaConnector(connectorType = "Association", startObjectId = customer.objectId, endObjectId = checkout.objectId, diagramId = ucDiagram.diagramId))
        repo.saveDiagramLink(EaDiagramLink(diagramId = ucDiagram.diagramId, connectorId = ucConn.connectorId))

        return repo to classDiagram.diagramId
    }
}
