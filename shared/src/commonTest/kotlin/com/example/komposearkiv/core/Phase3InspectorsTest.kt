package com.example.komposearkiv.core

import com.example.komposearkiv.core.data.EaSqlQueryEngine
import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.core.data.TraceabilityMatrixBuilder
import com.example.komposearkiv.core.model.EaTaggedValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Phase3InspectorsTest {

    @Test
    fun traceabilityMatrixFiltersAndMapsRelationships() {
        val (repo, _) = SampleUmlModelFactory.createSeededRepository()

        val fullMatrix = TraceabilityMatrixBuilder.build(repo)
        assertTrue(fullMatrix.rowElements.isNotEmpty())
        assertTrue(fullMatrix.cells.isNotEmpty())

        val ucMatrix = TraceabilityMatrixBuilder.build(
            repo = repo,
            sourceTypeFilter = "Actor",
            targetTypeFilter = "UseCase",
        )
        assertEquals(1, ucMatrix.rowElements.size)
        assertEquals(1, ucMatrix.colElements.size)
        val actorId = ucMatrix.rowElements.first().objectId
        val ucId = ucMatrix.colElements.first().objectId
        val links = ucMatrix.cells[actorId to ucId]
        assertNotNull(links)
        assertEquals("Association", links.single().connectorType)
    }

    @Test
    fun sqlQueryEngineExecutesSelectWhereOrderByAndLimit() {
        val (repo, _) = SampleUmlModelFactory.createSeededRepository()

        val classRes = EaSqlQueryEngine.execute(
            repo,
            "SELECT Object_ID, Name, Object_Type FROM t_object WHERE Object_Type = 'Class' ORDER BY Name ASC;",
        )
        assertNull(classRes.error)
        assertEquals(listOf("Object_ID", "Name", "Object_Type"), classRes.columns)
        assertEquals(2, classRes.rows.size)
        assertEquals("Order", classRes.rows[0][1])
        assertEquals("User", classRes.rows[1][1])

        val likeRes = EaSqlQueryEngine.execute(
            repo,
            "SELECT Name FROM t_object WHERE Name LIKE '%Payment%' LIMIT 1;",
        )
        assertNull(likeRes.error)
        assertEquals(1, likeRes.rows.size)
        assertTrue(likeRes.rows.first().first().contains("Payment"))

        val userId = repo.searchElements("User").first().objectId
        repo.saveTaggedValue(EaTaggedValue(objectId = userId, property = "table", value = "users"))
        val tagRes = EaSqlQueryEngine.execute(
            repo,
            "SELECT Property, Value FROM t_objectproperties WHERE Object_ID = $userId;",
        )
        assertNull(tagRes.error)
        assertEquals(listOf("table", "users"), tagRes.rows.single())

        val errRes = EaSqlQueryEngine.execute(repo, "SELECT * FROM t_nonexistent;")
        assertNotNull(errRes.error)
    }
}
