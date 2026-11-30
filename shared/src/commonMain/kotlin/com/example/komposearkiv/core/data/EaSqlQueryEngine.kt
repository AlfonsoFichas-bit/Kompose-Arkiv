package com.example.komposearkiv.core.data

data class SqlQueryResult(
    val columns: List<String>,
    val rows: List<List<String>>,
    val error: String? = null,
)

/**
 * Lightweight SQL query engine over EA `t_*` tables in [ModelRepository] (`commonMain`).
 * Supports: `SELECT <cols|*> FROM <table> [WHERE <cond> (AND|OR <cond>)*] [ORDER BY <col> [ASC|DESC]] [LIMIT <n>]`
 */
object EaSqlQueryEngine {
    private val headerRegex = Regex(
        """^\s*SELECT\s+(.+?)\s+FROM\s+([A-Za-z_][A-Za-z0-9_]*)(.*)$""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val whereKeyword = Regex("""\s+WHERE\s+""", RegexOption.IGNORE_CASE)
    private val orderByKeyword = Regex("""\s+ORDER\s+BY\s+""", RegexOption.IGNORE_CASE)
    private val limitKeyword = Regex("""\s+LIMIT\s+""", RegexOption.IGNORE_CASE)

    fun execute(repo: ModelRepository, sql: String): SqlQueryResult {
        val cleaned = sql.trim().removeSuffix(";").trim()
        val match = headerRegex.matchEntire(cleaned)
            ?: return SqlQueryResult(
                columns = emptyList(),
                rows = emptyList(),
                error = "Unsupported SQL syntax. Use: SELECT <cols|*> FROM <table> [WHERE ...] [ORDER BY ...] [LIMIT n]",
            )

        val projectionRaw = match.groupValues[1].trim()
        val tableName = match.groupValues[2].trim().lowercase()
        var tail = match.groupValues[3]

        var limitVal: Int? = null
        limitKeyword.findAll(tail).lastOrNull()?.let { limMatch ->
            val afterLimit = tail.substring(limMatch.range.last + 1).trim()
            val parsed = afterLimit.toIntOrNull()
                ?: return SqlQueryResult(emptyList(), emptyList(), "Invalid LIMIT value: $afterLimit")
            limitVal = parsed
            tail = tail.substring(0, limMatch.range.first)
        }

        var orderByClause = ""
        orderByKeyword.findAll(tail).lastOrNull()?.let { ordMatch ->
            orderByClause = tail.substring(ordMatch.range.last + 1).trim()
            tail = tail.substring(0, ordMatch.range.first)
        }

        var whereClause = ""
        whereKeyword.find(tail)?.let { whereMatch ->
            whereClause = tail.substring(whereMatch.range.last + 1).trim()
            tail = tail.substring(0, whereMatch.range.first)
        }

        if (tail.isNotBlank()) {
            return SqlQueryResult(emptyList(), emptyList(), "Unexpected SQL clause: ${tail.trim()}")
        }

        val tableData = loadTable(repo, tableName)
            ?: return SqlQueryResult(emptyList(), emptyList(), "Unknown table: $tableName")

        val allColumns = tableData.first
        var records = tableData.second

        if (whereClause.isNotEmpty()) {
            val predicate = parseWhereClause(whereClause)
                ?: return SqlQueryResult(emptyList(), emptyList(), "Invalid WHERE clause: $whereClause")
            records = records.filter(predicate)
        }

        if (orderByClause.isNotEmpty()) {
            val parts = orderByClause.split(Regex("\\s+"))
            val orderCol = allColumns.firstOrNull { it.equals(parts[0], ignoreCase = true) }
                ?: return SqlQueryResult(emptyList(), emptyList(), "Unknown ORDER BY column: ${parts[0]}")
            val desc = parts.getOrNull(1)?.equals("DESC", ignoreCase = true) == true
            records = records.sortedWith { a, b ->
                val va = a[orderCol].orEmpty()
                val vb = b[orderCol].orEmpty()
                val na = va.toDoubleOrNull()
                val nb = vb.toDoubleOrNull()
                val cmp = if (na != null && nb != null) na.compareTo(nb) else va.compareTo(vb, ignoreCase = true)
                if (desc) -cmp else cmp
            }
        }

        if (limitVal != null) {
            records = records.take(limitVal)
        }

        val selectedColumns = if (projectionRaw == "*") {
            allColumns
        } else {
            val requested = projectionRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            val resolved = mutableListOf<String>()
            for (req in requested) {
                val exact = allColumns.firstOrNull { it.equals(req, ignoreCase = true) }
                    ?: return SqlQueryResult(emptyList(), emptyList(), "Unknown column '$req' in $tableName")
                resolved += exact
            }
            resolved
        }

        val rows = records.map { row ->
            selectedColumns.map { col -> row[col].orEmpty() }
        }
        return SqlQueryResult(columns = selectedColumns, rows = rows)
    }

    private fun parseWhereClause(where: String): ((Map<String, String>) -> Boolean)? {
        // Split by OR at top level, then AND
        val orParts = where.split(Regex("""\s+OR\s+""", RegexOption.IGNORE_CASE))
        val orPredicates = mutableListOf<(Map<String, String>) -> Boolean>()

        for (orPart in orParts) {
            val andParts = orPart.split(Regex("""\s+AND\s+""", RegexOption.IGNORE_CASE))
            val andPredicates = mutableListOf<(Map<String, String>) -> Boolean>()
            for (cond in andParts) {
                val p = parseCondition(cond.trim()) ?: return null
                andPredicates += p
            }
            orPredicates += { row -> andPredicates.all { it(row) } }
        }
        return { row -> orPredicates.any { it(row) } }
    }

    private fun parseCondition(cond: String): ((Map<String, String>) -> Boolean)? {
        val likeRegex = Regex("""^([A-Za-z_][A-Za-z0-9_]*)\s+LIKE\s+'(.*)'$""", RegexOption.IGNORE_CASE)
        likeRegex.matchEntire(cond)?.let { m ->
            val col = m.groupValues[1]
            val pattern = m.groupValues[2]
            val regexStr = buildString {
                append('^')
                for (ch in pattern) {
                    when (ch) {
                        '%' -> append(".*")
                        '_' -> append('.')
                        else -> append(Regex.escape(ch.toString()))
                    }
                }
                append('$')
            }
            val regexPattern = Regex(regexStr, RegexOption.IGNORE_CASE)
            return { row ->
                val actual = row.entries.firstOrNull { it.key.equals(col, ignoreCase = true) }?.value.orEmpty()
                regexPattern.matches(actual)
            }
        }

        val compRegex = Regex("""^([A-Za-z_][A-Za-z0-9_]*)\s*(=|!=|<>|>=|<=|>|<)\s*(.+)$""")
        val m = compRegex.matchEntire(cond) ?: return null
        val col = m.groupValues[1]
        val op = m.groupValues[2]
        val rawVal = m.groupValues[3].trim().removeSurrounding("'").removeSurrounding("\"")

        return { row ->
            val actual = row.entries.firstOrNull { it.key.equals(col, ignoreCase = true) }?.value.orEmpty()
            val numActual = actual.toDoubleOrNull()
            val numTarget = rawVal.toDoubleOrNull()
            when (op) {
                "=" -> actual.equals(rawVal, ignoreCase = true)
                "!=", "<>" -> !actual.equals(rawVal, ignoreCase = true)
                ">" -> if (numActual != null && numTarget != null) numActual > numTarget else actual > rawVal
                "<" -> if (numActual != null && numTarget != null) numActual < numTarget else actual < rawVal
                ">=" -> if (numActual != null && numTarget != null) numActual >= numTarget else actual >= rawVal
                "<=" -> if (numActual != null && numTarget != null) numActual <= numTarget else actual <= rawVal
                else -> false
            }
        }
    }

    private fun loadTable(repo: ModelRepository, tableName: String): Pair<List<String>, List<Map<String, String>>>? =
        when (tableName) {
            "t_package" -> listOf("Package_ID", "Parent_ID", "Name", "UMLVersion", "Version", "ea_guid") to
                repo.getAllPackages().map {
                    mapOf(
                        "Package_ID" to it.packageId.toString(),
                        "Parent_ID" to it.parentId.toString(),
                        "Name" to it.name,
                        "UMLVersion" to it.umlVersion,
                        "Version" to it.version,
                        "ea_guid" to it.eaGuid,
                    )
                }

            "t_object" -> listOf("Object_ID", "Name", "Object_Type", "Stereotype", "Package_ID", "Status", "Scope", "Note", "ea_guid") to
                repo.getAllElements().map {
                    mapOf(
                        "Object_ID" to it.objectId.toString(),
                        "Name" to it.name,
                        "Object_Type" to it.objectType,
                        "Stereotype" to it.stereotype,
                        "Package_ID" to it.packageId.toString(),
                        "Status" to it.status,
                        "Scope" to it.scope,
                        "Note" to it.note,
                        "ea_guid" to it.eaGuid,
                    )
                }

            "t_attribute" -> listOf("ID", "Object_ID", "Name", "Type", "Scope", "Stereotype", "Default") to
                repo.getAllAttributes().map {
                    mapOf(
                        "ID" to it.id.toString(),
                        "Object_ID" to it.objectId.toString(),
                        "Name" to it.name,
                        "Type" to it.type,
                        "Scope" to it.scope,
                        "Stereotype" to it.stereotype,
                        "Default" to it.defaultValue,
                    )
                }

            "t_operation" -> listOf("OperationID", "Object_ID", "Name", "Type", "Scope", "Stereotype") to
                repo.getAllOperations().map {
                    mapOf(
                        "OperationID" to it.operationId.toString(),
                        "Object_ID" to it.objectId.toString(),
                        "Name" to it.name,
                        "Type" to it.returnType,
                        "Scope" to it.scope,
                        "Stereotype" to it.stereotype,
                    )
                }

            "t_connector" -> listOf("Connector_ID", "Connector_Type", "Name", "Start_Object_ID", "End_Object_ID", "DiagramID", "Stereotype") to
                repo.getAllConnectors().map {
                    mapOf(
                        "Connector_ID" to it.connectorId.toString(),
                        "Connector_Type" to it.connectorType,
                        "Name" to it.name,
                        "Start_Object_ID" to it.startObjectId.toString(),
                        "End_Object_ID" to it.endObjectId.toString(),
                        "DiagramID" to it.diagramId.toString(),
                        "Stereotype" to it.stereotype,
                    )
                }

            "t_diagram" -> listOf("Diagram_ID", "Package_ID", "Name", "Diagram_Type", "cx", "cy", "Scale") to
                repo.getAllDiagrams().map {
                    mapOf(
                        "Diagram_ID" to it.diagramId.toString(),
                        "Package_ID" to it.packageId.toString(),
                        "Name" to it.name,
                        "Diagram_Type" to it.diagramType,
                        "cx" to it.cx.toString(),
                        "cy" to it.cy.toString(),
                        "Scale" to it.scale.toString(),
                    )
                }

            "t_objectproperties", "t_taggedvalue" -> listOf("PropertyID", "Object_ID", "Property", "Value", "Notes") to
                repo.getAllTaggedValues().map {
                    mapOf(
                        "PropertyID" to it.propertyId.toString(),
                        "Object_ID" to it.objectId.toString(),
                        "Property" to it.property,
                        "Value" to it.value,
                        "Notes" to it.notes,
                    )
                }

            "t_xref" -> listOf("XrefID", "Name", "Type", "Client", "Supplier", "Description") to
                repo.getAllXRefs().map {
                    mapOf(
                        "XrefID" to it.xrefId,
                        "Name" to it.name,
                        "Type" to it.type,
                        "Client" to it.client,
                        "Supplier" to it.supplier,
                        "Description" to it.description,
                    )
                }

            "t_objecttypes" -> listOf("Object_Type", "Description", "DesignObject", "ImageID") to
                repo.getObjectTypes().map {
                    mapOf(
                        "Object_Type" to it.objectType,
                        "Description" to it.description,
                        "DesignObject" to it.designObject.toString(),
                        "ImageID" to it.imageId.toString(),
                    )
                }

            "t_diagramtypes" -> listOf("Diagram_Type", "Name", "Package_ID") to
                repo.getDiagramTypes().map {
                    mapOf(
                        "Diagram_Type" to it.diagramType,
                        "Name" to it.name,
                        "Package_ID" to it.packageId.toString(),
                    )
                }

            "t_connectortypes" -> listOf("Connector_Type", "Description") to
                repo.getConnectorTypes().map {
                    mapOf(
                        "Connector_Type" to it.connectorType,
                        "Description" to it.description,
                    )
                }

            else -> null
        }
}
