package com.example.komposearkiv.codegen

import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam

enum class CodeLanguage(val label: String, val extension: String) {
    KOTLIN("Kotlin", "kt"),
    JAVA("Java", "java"),
    TYPESCRIPT("TypeScript", "ts"),
    PYTHON("Python", "py"),
    SQL_DDL("PostgreSQL DDL", "sql"),
}

/**
 * Forward & Reverse Code Engineering aligned with `docs/10-pseudocode.md` Section 9 (`MineCode`).
 * Supports Kotlin, Java, TypeScript, Python, and PostgreSQL DDL (`CREATE TABLE` + PK/FK reverse engineering).
 */
object CodeEngineering {

    fun generateSource(
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
        language: CodeLanguage = CodeLanguage.KOTLIN,
        repo: ModelRepository? = null,
    ): String {
        val effectiveAttributes = if (attributes.isNotEmpty() || repo == null) {
            attributes
        } else if (element.objectType == "ChenEntity" || element.objectType == "ChenRelationship") {
            synthesizeChenAttributes(repo, element)
        } else {
            attributes
        }
        return when (language) {
            CodeLanguage.KOTLIN -> generateKotlin(element, effectiveAttributes, operations)
            CodeLanguage.JAVA -> generateJava(element, effectiveAttributes, operations)
            CodeLanguage.TYPESCRIPT -> generateTypeScript(element, effectiveAttributes, operations)
            CodeLanguage.PYTHON -> generatePython(element, effectiveAttributes, operations)
            CodeLanguage.SQL_DDL -> generateSqlDdl(element, effectiveAttributes)
        }
    }

    fun generatePackageSource(
        repo: ModelRepository,
        packageId: Int,
        language: CodeLanguage,
    ): String {
        val baseCodeTypes = setOf("Class", "Interface", "Enumeration", "DataType", "Entity", "Table", "ChenEntity")
        val includeNmJoinTables = language == CodeLanguage.SQL_DDL
        fun eligible(el: EaElement): Boolean {
            if (el.objectType in baseCodeTypes) return true
            if (includeNmJoinTables && el.objectType == "ChenRelationship") {
                val ratio = el.stereotype.ifBlank { el.multiplicity }.uppercase()
                return "N:M" in ratio || "M:N" in ratio
            }
            return false
        }
        val elements = repo.getElementsByPackage(packageId)
            .filter(::eligible)
            .ifEmpty { repo.getAllElements().filter(::eligible) }
        return elements.joinToString("\n\n") { el ->
            generateSource(
                element = el,
                attributes = repo.getAttributes(el.objectId),
                operations = repo.getOperations(el.objectId),
                language = language,
                repo = repo,
            ).trimEnd()
        }
    }

    private fun synthesizeChenAttributes(
        repo: ModelRepository,
        parent: EaElement,
    ): List<EaAttribute> {
        val conns = repo.getConnectorsForObject(parent.objectId)
        val result = mutableListOf<EaAttribute>()
        var pos = 1

        // For N:M ChenRelationship join tables, include FK columns for linked ChenEntity tables first
        if (parent.objectType == "ChenRelationship") {
            for (c in conns) {
                if (c.connectorType != "ChenLink") continue
                val otherId = if (c.startObjectId == parent.objectId) c.endObjectId else c.startObjectId
                val other = repo.getElement(otherId) ?: continue
                if (other.objectType == "ChenEntity") {
                    val fkCol = "${toSnakeCase(other.name)}_id"
                    result += EaAttribute(
                        objectId = parent.objectId,
                        name = fkCol,
                        type = "UUID",
                        stereotype = "FK",
                        scope = "Public",
                        pos = pos++,
                    )
                }
            }
        }

        // Attached ChenAttribute antenna pins (● FK vs ○ common value)
        for (c in conns) {
            val otherId = if (c.startObjectId == parent.objectId) c.endObjectId else c.startObjectId
            val pin = repo.getElement(otherId) ?: continue
            if (pin.objectType != "ChenAttribute") continue
            val normStereo = pin.stereotype.trim().uppercase()
            val isKey = normStereo in setOf("FK", "PK", "KEY", "CLAVE")
            result += EaAttribute(
                objectId = parent.objectId,
                name = pin.name,
                type = if (isKey) "VARCHAR(64)" else "VARCHAR(255)",
                stereotype = if (normStereo == "PK") "PK" else if (isKey) "FK" else "",
                scope = "Public",
                pos = pos++,
            )
        }
        return result
    }

    private fun generateKotlin(
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
    ): String = buildString {
        if (element.objectType == "Enumeration") {
            appendLine("enum class ${element.name} {")
            if (attributes.isEmpty()) {
                appendLine("    DEFAULT;")
            } else {
                attributes.forEachIndexed { idx, attr ->
                    val suffix = if (idx == attributes.lastIndex) ";" else ","
                    appendLine("    ${attr.name}$suffix")
                }
            }
            appendLine("}")
            return@buildString
        }
        val kind = if (element.objectType == "Interface") "interface" else "class"
        val abstractMod = if (element.isAbstract && kind == "class") "abstract " else ""
        appendLine("${abstractMod}$kind ${element.name} {")
        for (attr in attributes) {
            val vis = when (attr.scope.lowercase()) {
                "private" -> "private "
                "protected" -> "protected "
                else -> ""
            }
            appendLine("    ${vis}var ${attr.name}: ${attr.type}")
        }
        if (attributes.isNotEmpty() && operations.isNotEmpty()) appendLine()
        for (op in operations) {
            val vis = when (op.scope.lowercase()) {
                "private" -> "private "
                "protected" -> "protected "
                else -> ""
            }
            val params = op.params.joinToString(", ") { "${it.name}: ${it.type}" }
            val ret = if (op.returnType.equals("void", ignoreCase = true) || op.returnType == "Unit") "" else ": ${op.returnType}"
            if (kind == "interface") {
                appendLine("    fun ${op.name}($params)$ret")
            } else {
                appendLine("    ${vis}fun ${op.name}($params)$ret {")
                appendLine("        TODO(\"Generated by Kompose-Arkiv\")")
                appendLine("    }")
            }
        }
        appendLine("}")
    }

    private fun generateJava(
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
    ): String = buildString {
        if (element.objectType == "Enumeration") {
            appendLine("public enum ${element.name} {")
            if (attributes.isNotEmpty()) {
                appendLine("    " + attributes.joinToString(", ") { it.name } + ";")
            }
            appendLine("}")
            return@buildString
        }
        val kind = if (element.objectType == "Interface") "interface" else "class"
        val abstractMod = if (element.isAbstract && kind == "class") "abstract " else ""
        appendLine("public ${abstractMod}$kind ${element.name} {")
        for (attr in attributes) {
            val vis = attr.scope.lowercase().ifBlank { "private" }
            appendLine("    $vis ${attr.type} ${attr.name};")
        }
        if (attributes.isNotEmpty() && operations.isNotEmpty()) appendLine()
        for (op in operations) {
            val vis = op.scope.lowercase().ifBlank { "public" }
            val params = op.params.joinToString(", ") { "${it.type} ${it.name}" }
            if (kind == "interface") {
                appendLine("    ${op.returnType} ${op.name}($params);")
            } else {
                appendLine("    $vis ${op.returnType} ${op.name}($params) {")
                appendLine("        throw new UnsupportedOperationException();")
                appendLine("    }")
            }
        }
        appendLine("}")
    }

    private fun generateTypeScript(
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
    ): String = buildString {
        if (element.objectType == "Enumeration") {
            appendLine("export enum ${element.name} {")
            attributes.forEach { attr ->
                appendLine("  ${attr.name} = '${attr.name}',")
            }
            appendLine("}")
            return@buildString
        }
        val isIface = element.objectType == "Interface"
        val absMod = if (element.isAbstract && !isIface) "abstract " else ""
        val kw = if (isIface) "interface" else "class"
        appendLine("export ${absMod}$kw ${element.name} {")
        for (attr in attributes) {
            val vis = if (isIface) "" else when (attr.scope.lowercase()) {
                "private" -> "private "
                "protected" -> "protected "
                else -> "public "
            }
            appendLine("  $vis${attr.name}: ${mapToTsType(attr.type)};")
        }
        if (attributes.isNotEmpty() && operations.isNotEmpty()) appendLine()
        for (op in operations) {
            val params = op.params.joinToString(", ") { "${it.name}: ${mapToTsType(it.type)}" }
            val ret = mapToTsType(op.returnType)
            if (isIface) {
                appendLine("  ${op.name}($params): $ret;")
            } else {
                val vis = when (op.scope.lowercase()) {
                    "private" -> "private "
                    "protected" -> "protected "
                    else -> "public "
                }
                appendLine("  $vis${op.name}($params): $ret {")
                appendLine("    throw new Error('Not implemented');")
                appendLine("  }")
            }
        }
        appendLine("}")
    }

    private fun generatePython(
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
    ): String = buildString {
        if (element.objectType == "Enumeration") {
            appendLine("from enum import Enum")
            appendLine()
            appendLine("class ${element.name}(Enum):")
            if (attributes.isEmpty()) {
                appendLine("    PASS = 'PASS'")
            } else {
                attributes.forEach { attr -> appendLine("    ${attr.name} = '${attr.name}'") }
            }
            return@buildString
        }
        val bases = if (element.objectType == "Interface" || element.isAbstract) "(ABC)" else ""
        if (bases.isNotEmpty()) {
            appendLine("from abc import ABC, abstractmethod")
            appendLine()
        } else if (attributes.isNotEmpty()) {
            appendLine("from dataclasses import dataclass")
            appendLine()
            appendLine("@dataclass")
        }
        appendLine("class ${element.name}$bases:")
        if (attributes.isEmpty() && operations.isEmpty()) {
            appendLine("    pass")
            return@buildString
        }
        for (attr in attributes) {
            val prefix = if (attr.scope.equals("Private", ignoreCase = true)) "_" else ""
            appendLine("    $prefix${attr.name}: ${mapToPythonType(attr.type)}")
        }
        if (attributes.isNotEmpty() && operations.isNotEmpty()) appendLine()
        for (op in operations) {
            if (bases.isNotEmpty()) appendLine("    @abstractmethod")
            val params = listOf("self") + op.params.map { "${it.name}: ${mapToPythonType(it.type)}" }
            val ret = mapToPythonType(op.returnType)
            appendLine("    def ${op.name}(${params.joinToString(", ")}) -> $ret:")
            appendLine("        raise NotImplementedError()")
        }
    }

    private fun generateSqlDdl(
        element: EaElement,
        attributes: List<EaAttribute>,
    ): String = buildString {
        val tableName = toSnakeCase(element.name)
        appendLine("CREATE TABLE $tableName (")
        val lines = mutableListOf<String>()
        val pkCols = mutableListOf<String>()

        if (attributes.isEmpty()) {
            lines += "    id UUID PRIMARY KEY"
        } else {
            for (attr in attributes) {
                val colName = toSnakeCase(attr.name)
                val sqlType = mapToSqlType(attr.type)
                val stereo = attr.stereotype.uppercase()
                val constraints = buildList {
                    if ("PK" in stereo) pkCols += colName
                    if ("UQ" in stereo || "UNIQUE" in stereo) add("UNIQUE")
                    if (!attr.type.endsWith("?") && ("PK" in stereo || "FK" in stereo || "NOT NULL" in sqlType.uppercase())) {
                        if ("NOT NULL" !in sqlType.uppercase()) add("NOT NULL")
                    }
                }.joinToString(" ")
                lines += if (constraints.isNotBlank()) {
                    "    $colName $sqlType $constraints"
                } else {
                    "    $colName $sqlType"
                }
            }
        }
        if (pkCols.isNotEmpty()) {
            lines += "    PRIMARY KEY (${pkCols.joinToString(", ")})"
        }
        appendLine(lines.joinToString(",\n"))
        appendLine(");")
    }

    /**
     * Reverse-engineers Kotlin or Java class/interface source code into [ModelRepository].
     */
    fun reverseEngineerKotlin(
        source: String,
        packageId: Int,
        repo: ModelRepository,
    ): List<EaElement> {
        val classRegex = Regex("""(abstract\s+)?(class|interface)\s+([A-Za-z_][A-Za-z0-9_]*)\s*\{([^}]*)\}""", RegexOption.DOT_MATCHES_ALL)
        val propRegex = Regex("""(?:(private|protected|public)\s+)?(?:val|var)\s+([A-Za-z_][A-Za-z0-9_]*)\s*:\s*([A-Za-z0-9_<>?]+)""")
        val funRegex = Regex("""(?:(private|protected|public)\s+)?fun\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(([^)]*)\)(?:\s*:\s*([A-Za-z0-9_<>?]+))?""")

        val created = mutableListOf<EaElement>()
        for (clsMatch in classRegex.findAll(source)) {
            val isAbs = clsMatch.groupValues[1].isNotBlank()
            val kind = clsMatch.groupValues[2]
            val name = clsMatch.groupValues[3]
            val body = clsMatch.groupValues[4]

            val el = repo.saveElement(
                EaElement(
                    packageId = packageId,
                    objectType = if (kind == "interface") "Interface" else "Class",
                    name = name,
                    isAbstract = isAbs,
                ),
            )

            propRegex.findAll(body).forEachIndexed { idx, pm ->
                val scope = pm.groupValues[1].ifBlank { "Public" }.replaceFirstChar { it.uppercase() }
                repo.saveAttribute(
                    EaAttribute(
                        objectId = el.objectId,
                        name = pm.groupValues[2],
                        type = pm.groupValues[3],
                        scope = scope,
                        pos = idx + 1,
                    ),
                )
            }

            funRegex.findAll(body).forEachIndexed { idx, fm ->
                val scope = fm.groupValues[1].ifBlank { "Public" }.replaceFirstChar { it.uppercase() }
                val opName = fm.groupValues[2]
                val rawParams = fm.groupValues[3].trim()
                val retType = fm.groupValues[4].ifBlank { "Unit" }
                val params = if (rawParams.isEmpty()) {
                    emptyList()
                } else {
                    rawParams.split(",").mapIndexedNotNull { pIdx, pStr ->
                        val parts = pStr.trim().split(":")
                        if (parts.size < 2) null
                        else EaOperationParam(
                            operationId = 0,
                            name = parts[0].trim(),
                            type = parts[1].trim(),
                            pos = pIdx + 1,
                        )
                    }
                }
                repo.saveOperation(
                    EaOperation(
                        objectId = el.objectId,
                        name = opName,
                        returnType = retType,
                        scope = scope,
                        pos = idx + 1,
                        params = params,
                    ),
                )
            }
            created += el
        }
        return created
    }

    /**
     * Reverse-engineers SQL `CREATE TABLE` DDL statements into `Table` elements with `PK`/`FK`/`UQ` attributes
     * and creates `EROneToMany` connectors for `REFERENCES target_table(...)` foreign keys.
     */
    fun reverseEngineerSqlDdl(
        sql: String,
        packageId: Int,
        repo: ModelRepository,
    ): List<EaElement> {
        val tableRegex = Regex(
            """CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?([A-Za-z_][A-Za-z0-9_.]*)\s*\((.*?)\)\s*;""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        val createdByName = linkedMapOf<String, EaElement>()
        val pendingForeignKeys = mutableListOf<Triple<EaElement, String, String>>() // childTable, colName, parentTableName

        for (match in tableRegex.findAll(sql)) {
            val rawTableName = match.groupValues[1].substringAfterLast('.')
            val body = match.groupValues[2]

            val tableEl = repo.saveElement(
                EaElement(
                    packageId = packageId,
                    objectType = "Table",
                    name = rawTableName,
                    stereotype = "table",
                ),
            )
            createdByName[rawTableName.lowercase()] = tableEl

            val rawLines = splitSqlColumns(body)
            val tableLevelPkCols = mutableSetOf<String>()

            // First pass for table-level PRIMARY KEY (...)
            for (line in rawLines) {
                val trimmed = line.trim()
                val pkMatch = Regex("""PRIMARY\s+KEY\s*\(([^)]+)\)""", RegexOption.IGNORE_CASE).find(trimmed)
                if (pkMatch != null && trimmed.uppercase().startsWith("PRIMARY")) {
                    pkMatch.groupValues[1].split(",").forEach { col ->
                        tableLevelPkCols += col.trim().trim('"', '`').lowercase()
                    }
                }
            }

            var pos = 1
            for (line in rawLines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                val upper = trimmed.uppercase()
                if (upper.startsWith("PRIMARY ") || upper.startsWith("CONSTRAINT ") || upper.startsWith("FOREIGN ") || upper.startsWith("UNIQUE ") || upper.startsWith("CHECK ")) {
                    val fkConstraint = Regex(
                        """FOREIGN\s+KEY\s*\(([^)]+)\)\s*REFERENCES\s+([A-Za-z_][A-Za-z0-9_.]*)""",
                        RegexOption.IGNORE_CASE,
                    ).find(trimmed)
                    if (fkConstraint != null) {
                        val fkCol = fkConstraint.groupValues[1].trim().trim('"', '`')
                        val targetTbl = fkConstraint.groupValues[2].substringAfterLast('.')
                        pendingForeignKeys += Triple(tableEl, fkCol, targetTbl)
                    }
                    continue
                }

                val tokens = trimmed.split(Regex("""\s+"""))
                if (tokens.size < 2) continue
                val colName = tokens[0].trim('"', '`')
                val colType = tokens[1].uppercase()
                val isPk = "PRIMARY KEY" in upper || colName.lowercase() in tableLevelPkCols
                val refMatch = Regex("""REFERENCES\s+([A-Za-z_][A-Za-z0-9_.]*)""", RegexOption.IGNORE_CASE).find(trimmed)
                val isFk = refMatch != null
                val isUnique = "UNIQUE" in upper && !isPk

                if (refMatch != null) {
                    pendingForeignKeys += Triple(tableEl, colName, refMatch.groupValues[1].substringAfterLast('.'))
                }

                val stereo = when {
                    isPk -> "PK"
                    isFk -> "FK"
                    isUnique -> "UQ"
                    else -> ""
                }

                repo.saveAttribute(
                    EaAttribute(
                        objectId = tableEl.objectId,
                        name = colName,
                        type = colType,
                        stereotype = stereo,
                        scope = "Public",
                        pos = pos++,
                    ),
                )
            }
        }

        // Wire EROneToMany connectors for foreign keys (parent 1 -> N child)
        for ((childTable, colName, parentName) in pendingForeignKeys) {
            val parentEl = createdByName[parentName.lowercase()]
                ?: repo.getAllElements().firstOrNull { it.objectType == "Table" && it.name.equals(parentName, ignoreCase = true) }
            if (parentEl != null) {
                repo.saveConnector(
                    EaConnector(
                        name = colName,
                        connectorType = "EROneToMany",
                        startObjectId = parentEl.objectId,
                        endObjectId = childTable.objectId,
                        sourceCard = "1",
                        destCard = "0..*",
                    ),
                )
            }
        }

        return createdByName.values.toList()
    }

    private fun splitSqlColumns(body: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var depth = 0
        for (ch in body) {
            when (ch) {
                '(' -> {
                    depth++
                    sb.append(ch)
                }
                ')' -> {
                    depth = (depth - 1).coerceAtLeast(0)
                    sb.append(ch)
                }
                ',' -> {
                    if (depth == 0) {
                        result += sb.toString()
                        sb.clear()
                    } else {
                        sb.append(ch)
                    }
                }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotBlank()) result += sb.toString()
        return result
    }

    private fun mapToTsType(raw: String): String = when (raw.trim().removeSuffix("?").lowercase()) {
        "int", "integer", "long", "double", "float", "bigdecimal", "numeric", "number" -> "number"
        "boolean", "bool" -> "boolean"
        "string", "uuid", "varchar", "text" -> "string"
        "unit", "void" -> "void"
        else -> raw
    }

    private fun mapToPythonType(raw: String): String = when (raw.trim().removeSuffix("?").lowercase()) {
        "int", "integer", "long" -> "int"
        "double", "float", "bigdecimal", "numeric" -> "float"
        "boolean", "bool" -> "bool"
        "string", "varchar", "text", "uuid" -> "str"
        "unit", "void" -> "None"
        else -> raw
    }

    private fun mapToSqlType(raw: String): String {
        val clean = raw.trim().removeSuffix("?")
        val upper = clean.uppercase()
        if (upper.startsWith("VARCHAR") || upper.startsWith("NUMERIC") || upper.startsWith("DECIMAL") || upper in setOf("UUID", "TIMESTAMPTZ", "TIMESTAMP", "TEXT", "INTEGER", "BIGINT", "BOOLEAN", "JSONB", "DATE")) {
            return upper
        }
        return when (clean.lowercase()) {
            "string" -> "VARCHAR(255)"
            "int", "integer" -> "INTEGER"
            "long" -> "BIGINT"
            "double", "float", "bigdecimal" -> "NUMERIC(12,2)"
            "boolean", "bool" -> "BOOLEAN"
            else -> "VARCHAR(255)"
        }
    }

    private fun toSnakeCase(input: String): String =
        input.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2").lowercase()
}
