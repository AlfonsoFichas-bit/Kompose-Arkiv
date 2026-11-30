package com.example.komposearkiv.core

import com.example.komposearkiv.core.data.EaSchemaSql
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.core.model.EaXRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoreModelRepositoryTest {

    @Test
    fun schemaSqlIncludesCoreTablesAndReferenceSeeds() {
        val ddl = EaSchemaSql.createTableStatements.joinToString("\n")
        val requiredTables = listOf(
            "t_package",
            "t_object",
            "t_attribute",
            "t_operation",
            "t_operationparams",
            "t_connector",
            "t_diagram",
            "t_diagramobjects",
            "t_diagramlinks",
            "t_objectproperties",
            "t_xref",
            "t_objecttypes",
            "t_diagramtypes",
            "t_connectortypes",
        )
        requiredTables.forEach { table ->
            assertTrue(ddl.contains("CREATE TABLE IF NOT EXISTS $table"), "Missing DDL for $table")
        }
        assertTrue(EaSchemaSql.createIndexStatements.isNotEmpty())
        val seeds = EaSchemaSql.seedReferenceTablesSql()
        assertTrue(seeds.any { it.contains("INSERT OR IGNORE INTO t_objecttypes") && it.contains("'Class'") })
        assertTrue(seeds.any { it.contains("INSERT OR IGNORE INTO t_diagramtypes") && it.contains("'Logical'") })
        assertTrue(seeds.any { it.contains("INSERT OR IGNORE INTO t_connectortypes") && it.contains("'Association'") })
    }

    @Test
    fun packageTreeAndCrudWorkEndToEnd() {
        val repo = InMemoryModelRepository()

        val root = repo.savePackage(EaPackage(name = "Model", parentId = 0, tpos = 1))
        val domain = repo.savePackage(EaPackage(name = "Domain", parentId = root.packageId, tpos = 1))
        val ui = repo.savePackage(EaPackage(name = "UI", parentId = root.packageId, tpos = 2))

        val userClass = repo.saveElement(
            EaElement(
                packageId = domain.packageId,
                objectType = "Class",
                name = "User",
                stereotype = "entity",
            ),
        )
        val orderClass = repo.saveElement(
            EaElement(
                packageId = domain.packageId,
                objectType = "Class",
                name = "Order",
            ),
        )

        repo.saveAttribute(
            EaAttribute(
                objectId = userClass.objectId,
                name = "email",
                type = "String",
                scope = "Private",
            ),
        )
        repo.saveOperation(
            EaOperation(
                objectId = userClass.objectId,
                name = "authenticate",
                returnType = "Boolean",
                params = listOf(
                    EaOperationParam(operationId = 0, name = "password", type = "String"),
                ),
            ),
        )

        val diagram = repo.saveDiagram(
            EaDiagram(
                packageId = domain.packageId,
                name = "Domain Class Diagram",
                diagramType = "Logical",
            ),
        )
        val obj1 = repo.saveDiagramObject(
            EaDiagramObject(
                diagramId = diagram.diagramId,
                objectId = userClass.objectId,
                rectLeft = 100,
                rectTop = 100,
                rectRight = 280,
                rectBottom = 220,
            ),
        )
        val obj2 = repo.saveDiagramObject(
            EaDiagramObject(
                diagramId = diagram.diagramId,
                objectId = orderClass.objectId,
                rectLeft = 400,
                rectTop = 100,
                rectRight = 580,
                rectBottom = 220,
            ),
        )
        val conn = repo.saveConnector(
            EaConnector(
                connectorType = "Association",
                startObjectId = userClass.objectId,
                endObjectId = orderClass.objectId,
                diagramId = diagram.diagramId,
                destCard = "0..*",
            ),
        )
        val link = repo.saveDiagramLink(
            EaDiagramLink(
                diagramId = diagram.diagramId,
                connectorId = conn.connectorId,
            ),
        )

        repo.saveTaggedValue(EaTaggedValue(objectId = userClass.objectId, property = "table", value = "users"))
        repo.saveXRef(EaXRef(xrefId = "{XREF-1}", name = "Stereotypes", client = userClass.eaGuid, description = "@STEREO;Name=entity;"))

        val tree = repo.loadPackageTree()
        assertEquals(1, tree.size)
        assertEquals("Model", tree.first().pkg.name)
        assertEquals(2, tree.first().children.size)

        val domainNode = tree.first().children.first { it.pkg.packageId == domain.packageId }
        assertEquals(2, domainNode.elements.size)
        assertEquals(1, domainNode.diagrams.size)
        assertEquals(1, repo.getAttributes(userClass.objectId).size)
        assertEquals(1, repo.getOperations(userClass.objectId).single().params.size)
        assertEquals(2, repo.getDiagramObjects(diagram.diagramId).size)
        assertEquals(1, repo.getDiagramLinks(diagram.diagramId).size)
        assertEquals(1, repo.getTaggedValues(userClass.objectId).size)
        assertEquals(1, repo.getXRefsForClient(userClass.eaGuid).size)
        assertEquals(1, repo.searchElements("entity").size)

        // Cascade delete on element removes dependent attributes, ops, connectors, diagram objects, tags, xrefs
        assertTrue(repo.deleteElement(userClass.objectId))
        assertNull(repo.getElement(userClass.objectId))
        assertTrue(repo.getAttributes(userClass.objectId).isEmpty())
        assertTrue(repo.getOperations(userClass.objectId).isEmpty())
        assertNull(repo.getConnector(conn.connectorId))
        assertEquals(1, repo.getDiagramObjects(diagram.diagramId).size)
        assertEquals(obj2.instanceId, repo.getDiagramObjects(diagram.diagramId).single().instanceId)
        assertTrue(repo.getDiagramLinks(diagram.diagramId).isEmpty())
        assertTrue(repo.getTaggedValues(userClass.objectId).isEmpty())
        assertTrue(repo.getXRefsForClient(userClass.eaGuid).isEmpty())
        assertNotNull(repo.getPackage(ui.packageId))
        assertTrue(obj1.instanceId > 0)
        assertTrue(link.instanceId > 0)
    }
}
