package com.example.komposearkiv.core

import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.OpenedArkProject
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
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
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

    @Test
    fun blankProjectHasOnlySingleRootPackageAndProjectsStayStrictlyIsolated() {
        val baseStem = "test-aislamiento-${System.currentTimeMillis()}"
        var proj1: OpenedArkProject? = null
        var proj2: OpenedArkProject? = null
        val createdFiles = mutableListOf<File>()

        try {
            proj1 = ArkivProjectStorage.createNewProject(baseStem, seedSampleModel = false)
            createdFiles += File(proj1.projectPath)

            // Blank project must have ONLY 1 root package named after the project, 0 diagrams, 0 elements
            val p1Packages = proj1.repository.getAllPackages()
            assertEquals(1, p1Packages.size)
            assertEquals(baseStem, p1Packages.single().name)
            assertEquals(0, p1Packages.single().parentId)
            assertTrue(proj1.repository.getAllDiagrams().isEmpty())
            assertTrue(proj1.repository.getAllElements().isEmpty())

            // Add Use Case diagram and Actor exclusively to Project 1
            val rootPkg1 = p1Packages.single()
            val ucDiag = proj1.repository.saveDiagram(
                EaDiagram(packageId = rootPkg1.packageId, name = "Ventas CU", diagramType = "Use Case"),
            )
            val actor1 = proj1.repository.saveElement(
                EaElement(packageId = rootPkg1.packageId, objectType = "Actor", name = "Cliente"),
            )
            proj1.repository.saveDiagramObject(
                EaDiagramObject(diagramId = ucDiag.diagramId, objectId = actor1.objectId, rectLeft = 40, rectTop = 60, rectRight = 120, rectBottom = 170),
            )
            ArkivProjectStorage.closeProject(proj1)

            // Create a second project using the SAME requested name — must NOT collide or inherit Project 1 data
            proj2 = ArkivProjectStorage.createNewProject(baseStem, seedSampleModel = false)
            createdFiles += File(proj2.projectPath)
            assertNotEquals(proj1.projectPath, proj2.projectPath)

            val p2Tree = proj2.repository.loadPackageTree()
            assertEquals(1, p2Tree.size)
            assertTrue(p2Tree.single().children.isEmpty())
            assertTrue(p2Tree.single().diagrams.isEmpty())
            assertTrue(p2Tree.single().elements.isEmpty())
            assertFalse(proj2.repository.getAllDiagrams().any { it.name == "Ventas CU" })

            // Add Sequence diagram exclusively to Project 2
            val rootPkg2 = p2Tree.single().pkg
            proj2.repository.saveDiagram(
                EaDiagram(packageId = rootPkg2.packageId, name = "Pagos Secuencia", diagramType = "Sequence"),
            )
            ArkivProjectStorage.closeProject(proj2)

            // Reopen Project 1 and verify it ONLY has "Ventas CU" and NEVER "Pagos Secuencia"
            val reopened1 = ArkivProjectStorage.openProjectAtPath(proj1.projectPath)
            assertNotNull(reopened1)
            proj1 = reopened1
            assertEquals(listOf("Ventas CU"), reopened1.repository.getAllDiagrams().map { it.name })
            assertEquals(listOf("Cliente"), reopened1.repository.getAllElements().map { it.name })
            ArkivProjectStorage.closeProject(reopened1)
        } finally {
            ArkivProjectStorage.closeProject(proj1)
            ArkivProjectStorage.closeProject(proj2)
            createdFiles.forEach { f ->
                File(f.parentFile, "${f.name}-wal").delete()
                File(f.parentFile, "${f.name}-shm").delete()
                File(f.parentFile, "${f.name}-journal").delete()
                f.delete()
            }
        }
    }

    @Test
    fun loadDiagramBundleAndTransactionsWorkCleanly() {
        val tempFile = File.createTempFile("kompose-bundle-", ".ark")
        tempFile.deleteOnExit()
        if (tempFile.exists()) tempFile.delete()

        SqliteModelRepository(tempFile).use { repo ->
            val root = repo.savePackage(EaPackage(name = "Architecture", parentId = 0))
            val domain = repo.savePackage(EaPackage(name = "Domain", parentId = root.packageId))
            val infra = repo.savePackage(EaPackage(name = "Infrastructure", parentId = root.packageId))

            val diag = repo.saveDiagram(EaDiagram(packageId = domain.packageId, name = "Domain Classes", diagramType = "Logical"))

            val createdIds = repo.runInTransaction {
                (1..10).map { i ->
                    val el = repo.saveElement(EaElement(packageId = domain.packageId, objectType = "Class", name = "Entity$i"))
                    repo.saveAttribute(EaAttribute(objectId = el.objectId, name = "id", type = "UUID", pos = 1))
                    repo.saveOperation(
                        EaOperation(
                            objectId = el.objectId,
                            name = "validate$i",
                            returnType = "Boolean",
                            params = listOf(
                                EaOperationParam(0, "strict", "Boolean", pos = 1),
                                EaOperationParam(0, "ctx", "Context", pos = 2),
                            ),
                        ),
                    )
                    repo.saveDiagramObject(
                        EaDiagramObject(
                            diagramId = diag.diagramId,
                            objectId = el.objectId,
                            rectLeft = i * 40,
                            rectTop = 40,
                            rectRight = i * 40 + 160,
                            rectBottom = 150,
                            sequence = i,
                        ),
                    )
                    el.objectId
                }
            }

            // Off-diagram element in infra package connected to Entity1 (should NOT appear in diag bundle connectors)
            val offDiagEl = repo.saveElement(EaElement(packageId = infra.packageId, objectType = "Component", name = "SqlAdapter"))
            repo.saveConnector(EaConnector(connectorType = "Association", startObjectId = createdIds[0], endObjectId = createdIds[1], diagramId = diag.diagramId))
            repo.saveConnector(EaConnector(connectorType = "Dependency", startObjectId = offDiagEl.objectId, endObjectId = createdIds[0]))

            val bundle = repo.loadDiagramBundle(diag.diagramId)
            assertEquals(10, bundle.diagramObjects.size)
            assertEquals(10, bundle.elementsById.size)
            assertEquals("UUID", bundle.attributesByObjectId[createdIds[0]]?.single()?.type)
            assertEquals(listOf("strict", "ctx"), bundle.operationsByObjectId[createdIds[4]]?.single()?.params?.map { it.name })
            assertEquals(1, bundle.connectors.size)
            assertEquals("Association", bundle.connectors.single().connectorType)

            // Verify bulk loadPackageTree preserves nested hierarchy
            val tree = repo.loadPackageTree()
            assertEquals(1, tree.size)
            assertEquals(listOf("Domain", "Infrastructure"), tree.single().children.map { it.pkg.name })

            // Verify transaction rollback on failure leaves repository clean
            val countBefore = repo.getAllElements().size
            var threw = false
            try {
                repo.runInTransaction {
                    repo.saveElement(EaElement(packageId = domain.packageId, objectType = "Class", name = "ShouldRollback"))
                    throw IllegalStateException("Simulated failure")
                }
            } catch (_: IllegalStateException) {
                threw = true
            }
            assertTrue(threw)
            assertEquals(countBefore, repo.getAllElements().size)
        }
    }
}


