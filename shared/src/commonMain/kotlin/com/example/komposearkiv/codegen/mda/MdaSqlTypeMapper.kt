package com.example.komposearkiv.codegen.mda

import com.example.komposearkiv.core.model.EaElement

internal data class MdaColumnSpec(
    val name: String,
    val sqlType: String,
    val stereotype: String = "",
)

internal data class MdaTableDraft(
    val sourceElementId: Int,
    val tableName: String,
    val stereotype: String = "table",
    val columns: MutableList<MdaColumnSpec> = mutableListOf(),
    var savedElement: EaElement? = null,
    val sourceCenterX: Int = 200,
    val sourceCenterY: Int = 180,
) {
    fun primaryKeyColumn(): MdaColumnSpec =
        columns.firstOrNull { it.stereotype.equals("PK", ignoreCase = true) }
            ?: MdaColumnSpec("${tableName}_id", "BIGINT", "PK").also { columns.add(0, it) }

    fun addColumnIfAbsent(name: String, sqlType: String, stereotype: String = ""): MdaColumnSpec {
        val clean = MdaSqlTypeMapper.toSnakeCase(name).ifBlank { "col_${columns.size + 1}" }
        val existing = columns.firstOrNull { it.name.equals(clean, ignoreCase = true) }
        if (existing != null) return existing
        val spec = MdaColumnSpec(clean, sqlType, stereotype)
        if (stereotype.equals("PK", ignoreCase = true)) {
            val firstNonPk = columns.indexOfFirst { !it.stereotype.equals("PK", ignoreCase = true) }
            if (firstNonPk >= 0) columns.add(firstNonPk, spec) else columns.add(spec)
        } else {
            columns.add(spec)
        }
        return spec
    }
}

internal data class MdaPendingErLink(
    val connectorType: String,
    val startTable: MdaTableDraft,
    val endTable: MdaTableDraft,
    val name: String = "",
    val sourceCard: String = "1",
    val destCard: String = "0..*",
    val destRole: String = "",
)

/**
 * Naming normalization (`snake_case`), SQL DDL type inference, FK column naming,
 * and cardinality helpers for MDA PIM → Physical ERD transformations.
 */
internal object MdaSqlTypeMapper {

    fun resolveForeignKeyColumnName(
        parent: MdaTableDraft,
        child: MdaTableDraft,
        parentPkName: String,
        roleHint: String,
    ): String {
        val baseFk = if (parentPkName.equals("id", ignoreCase = true)) {
            "${parent.tableName}_id"
        } else {
            parentPkName
        }
        if (parent === child) {
            val slug = toSnakeCase(roleHint).ifBlank { "parent" }
            return "${slug}_$baseFk"
        }
        return baseFk
    }

    fun isManyParticipation(card: String): Boolean {
        val norm = card.trim().uppercase()
        return "*" in norm || "N" in norm || "M" in norm
    }

    fun isOptionalParticipation(card: String): Boolean {
        val norm = card.trim()
        return norm.isEmpty() || "0" in norm
    }

    fun toSnakeCase(raw: String): String {
        if (raw.isBlank()) return ""
        val ascii = raw.trim()
            .replace('á', 'a').replace('Á', 'A')
            .replace('é', 'e').replace('É', 'E')
            .replace('í', 'i').replace('Í', 'I')
            .replace('ó', 'o').replace('Ó', 'O')
            .replace('ú', 'u').replace('Ú', 'U')
            .replace('ü', 'u').replace('Ü', 'U')
            .replace('ñ', 'n').replace('Ñ', 'N')
        val sb = StringBuilder(ascii.length + 6)
        var prevUnderscore = false
        ascii.forEachIndexed { i, ch ->
            when {
                ch.isLetterOrDigit() -> {
                    val isCamelBoundary = ch.isUpperCase() && i > 0 && (
                        ascii[i - 1].isLowerCase() ||
                            (ascii[i - 1].isUpperCase() && i + 1 < ascii.length && ascii[i + 1].isLowerCase())
                        )
                    if (isCamelBoundary && !prevUnderscore && sb.isNotEmpty()) {
                        sb.append('_')
                    }
                    sb.append(ch.lowercaseChar())
                    prevUnderscore = false
                }
                else -> {
                    if (!prevUnderscore && sb.isNotEmpty()) {
                        sb.append('_')
                        prevUnderscore = true
                    }
                }
            }
        }
        return sb.toString().trim('_')
    }

    fun inferSqlType(columnName: String, isKey: Boolean): String {
        val n = columnName.lowercase()
        return when {
            "uuid" in n || "guid" in n -> "VARCHAR(36)"
            isKey || n == "id" || n.endsWith("_id") || n.startsWith("id_") || n.startsWith("cod_") || n.startsWith("codigo") -> "BIGINT"
            "timestamp" in n || "created_at" in n || "updated_at" in n || "fecha_hora" in n -> "TIMESTAMP"
            "fecha" in n || "date" in n || "nacimiento" in n -> "DATE"
            "monto" in n || "precio" in n || "total" in n || "saldo" in n || "importe" in n || "salario" in n || "price" in n || "amount" in n || "cost" in n -> "DECIMAL(12,2)"
            "cantidad" in n || "stock" in n || "edad" in n || "numero" in n || "count" in n || "qty" in n || "orden" in n -> "INT"
            n.startsWith("es_") || n.startsWith("is_") || n.startsWith("has_") || "activo" in n || "enabled" in n -> "BOOLEAN"
            "email" in n || "correo" in n -> "VARCHAR(160)"
            "descripcion" in n || "detalle" in n || "nota" in n || "notes" in n -> "TEXT"
            else -> "VARCHAR(120)"
        }
    }

    fun mapLogicalTypeToSql(rawType: String, columnName: String, isKey: Boolean): String {
        val t = rawType.trim().substringBefore('<').substringBefore('?').lowercase()
        return when (t) {
            "int", "integer", "short", "byte" -> "INT"
            "long", "bigint", "int64" -> "BIGINT"
            "double", "float", "bigdecimal", "decimal", "number", "currency", "money" -> "DECIMAL(12,2)"
            "boolean", "bool" -> "BOOLEAN"
            "localdate", "date" -> "DATE"
            "localdatetime", "instant", "offsetdatetime", "zoneddatetime", "datetime", "timestamp" -> "TIMESTAMP"
            "uuid", "guid" -> "VARCHAR(36)"
            "text", "clob" -> "TEXT"
            "string", "charsequence", "" -> inferSqlType(columnName, isKey)
            else -> if (isKey) "BIGINT" else "VARCHAR(120)"
        }
    }
}
