package com.example.komposearkiv.core

import com.example.komposearkiv.core.data.SqliteModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaTaggedValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SqliteModelRepositoryTest {

    @Test
    fun sqliteArkFilePersistsFullDiagramAcrossReopen() {
        val tempFile = File.createTempFile("kompose-test-", ".ark")
        tempFile.deleteOnExit()
        if (tempFile.exists()) tempFile.delete()

        val diagramId: Int
        val userId: Int

        SqliteModelRepository(tempFile).use { repo ->
            val root = repo.savePackage(EaPackage(name = "Model", parentId = 0))
            val user = repo.saveElement(EaElement(packageId = root.packageId, objectType = "Class", name = "User", stereotype = "entity"))
            val order = repo.saveElement(EaElement(packageId = root.packageId, objectType = "Class", name = "Order"))
            userId = user.objectId

            repo.saveAttribute(EaAttribute(objectId = user.objectId, name = "email", type = "String"))
            repo.saveOperation(
                EaOperation(
                    objectId = user.objectId,
                    name = "login",
                    returnType = "Boolean",
                    params = listOf(EaOperationParam(0, "pw", "String")),
                ),
            )
            repo.saveTaggedValue(EaTaggedValue(objectId = user.objectId, property = "table", value = "users"))

            val diagram = repo.saveDiagram(EaDiagram(packageId = root.packageId, name = "Main", diagramType = "Logical"))
            diagramId = diagram.diagramId
            repo.saveDiagramObject(EaDiagramObject(diagramId = diagramId, objectId = user.objectId, rectLeft = 50, rectTop = 50, rectRight = 220, rectBottom = 180))
            repo.saveDiagramObject(EaDiagramObject(diagramId = diagramId, objectId = order.objectId, rectLeft = 320, rectTop = 50, rectRight = 490, rectBottom = 180))
            repo.saveConnector(EaConnector(connectorType = "Association", startObjectId = user.objectId, endObjectId = order.objectId, diagramId = diagramId))
        }

        assertTrue(tempFile.exists() && tempFile.length() > 0)

        // Reopen from disk and verify everything survived
        SqliteModelRepository(tempFile).use { reopened ->
            val tree = reopened.loadPackageTree()
            assertEquals(1, tree.size)
            assertEquals("Model", tree.first().pkg.name)
            assertEquals(2, tree.first().elements.size)

            val loadedUser = reopened.getElement(userId)
            assertNotNull(loadedUser)
            assertEquals("entity", loadedUser.stereotype)
            assertEquals("email", reopened.getAttributes(userId).single().name)
            assertEquals("pw", reopened.getOperations(userId).single().params.single().name)
            assertEquals("users", reopened.getTaggedValues(userId).single().value)
            assertEquals(2, reopened.getDiagramObjects(diagramId).size)
            assertEquals(1, reopened.getConnectorsForObject(userId).size)
        }
    }
}
