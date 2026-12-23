package com.example.komposearkiv.interchange.plantuml

import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.interchange.ExportableModelSlice

/**
 * PlantUML (`@startuml ... @enduml`) serializer for UML structural, Physical ERD, and Sequence diagrams.
 */
internal object PlantUmlExporter {

    private val SEQUENCE_OBJECT_TYPES = setOf("Lifeline", "Actor", "Fragment", "Note")

    fun export(slice: ExportableModelSlice): String {
        val isSequence = slice.diagram?.diagramType == "Sequence" ||
            (slice.elements.isNotEmpty() && slice.elements.all { it.objectType in SEQUENCE_OBJECT_TYPES })
        return if (isSequence) {
            exportSequenceDiagram(slice)
        } else {
            exportStructuralDiagram(slice)
        }
    }

    private fun exportSequenceDiagram(slice: ExportableModelSlice): String {
        val sb = StringBuilder(1024)
        sb.appendLine("@startuml")
        val title = slice.diagram?.name?.takeIf { it.isNotBlank() } ?: slice.modelName
        if (title.isNotBlank()) {
            sb.appendLine("title ${sanitizeSingleLine(title)}")
        }
        val aliasById = allocateSafeAliases(slice.elements)
        val orderedElements = slice.elements.sortedBy { el ->
            slice.placementsByObjectId[el.objectId]?.rectLeft ?: el.objectId
        }
        for (el in orderedElements) {
            if (el.objectType == "Note" || el.objectType == "Fragment") continue
            val alias = aliasById[el.objectId] ?: continue
            val kw = if (el.objectType == "Actor") "actor" else "participant"
            val cleanName = sanitizeQuotes(el.name.ifBlank { alias })
            if (cleanName == alias) {
                sb.appendLine("$kw $alias")
            } else {
                sb.appendLine("""$kw "$cleanName" as $alias""")
            }
        }
        val orderedConnectors = slice.connectors.sortedWith(
            compareBy({ if (it.ptStartY > 0) it.ptStartY else Int.MAX_VALUE }, { it.seqNo }, { it.connectorId }),
        )
        for (conn in orderedConnectors) {
            val src = aliasById[conn.startObjectId] ?: continue
            val dst = aliasById[conn.endObjectId] ?: continue
            val arrow = when (conn.connectorType) {
                "ReturnMessage" -> "-->"
                "AsyncMessage" -> "->>"
                else -> "->"
            }
            val label = sanitizeSingleLine(conn.name)
            if (label.isNotEmpty()) {
                sb.appendLine("$src $arrow $dst : $label")
            } else {
                sb.appendLine("$src $arrow $dst")
            }
        }
        sb.appendLine("@enduml")
        return sb.toString()
    }

    private fun exportStructuralDiagram(slice: ExportableModelSlice): String {
        val sb = StringBuilder(2048)
        sb.appendLine("@startuml")
        val title = slice.diagram?.name?.takeIf { it.isNotBlank() } ?: slice.modelName
        if (title.isNotBlank()) {
            sb.appendLine("title ${sanitizeSingleLine(title)}")
        }

        val aliasById = allocateSafeAliases(slice.elements)
        for (el in slice.elements) {
            if (el.objectType == "Note" || el.objectType == "Boundary" || el.objectType == "ChenAttribute") continue
            val alias = aliasById[el.objectId] ?: continue
            val kw = when {
                el.objectType == "Interface" -> "interface"
                el.objectType == "Enumeration" -> "enum"
                el.objectType == "Table" || el.objectType == "ChenEntity" -> "entity"
                el.objectType == "Actor" -> "actor"
                el.objectType == "UseCase" -> "usecase"
                el.objectType == "Component" -> "component"
                el.objectType == "Node" || el.objectType == "Device" -> "node"
                el.isAbstract -> "abstract class"
                else -> "class"
            }
            val cleanName = sanitizeQuotes(el.name.ifBlank { alias })
            val nameHeader = if (cleanName == alias) alias else """"$cleanName" as $alias"""
            val stereoSuffix = el.stereotype.trim()
                .takeIf { it.isNotEmpty() && !it.equals("table", ignoreCase = true) }
                ?.let { " <<$it>>" }
                .orEmpty()

            val attrs = slice.attributesByObjectId[el.objectId].orEmpty()
            val ops = slice.operationsByObjectId[el.objectId].orEmpty()

            if (kw == "actor" || kw == "usecase" || (attrs.isEmpty() && ops.isEmpty())) {
                sb.appendLine("$kw $nameHeader$stereoSuffix")
            } else {
                sb.appendLine("$kw $nameHeader$stereoSuffix {")
                for (attr in attrs) {
                    if (el.objectType == "Enumeration") {
                        sb.appendLine("  ${attr.name}")
                    } else {
                        val vis = visibilitySymbol(attr.scope)
                        val stat = if (attr.isStatic) "{static} " else ""
                        val typePart = attr.type.takeIf { it.isNotBlank() }?.let { " : $it" }.orEmpty()
                        val defPart = attr.defaultValue.takeIf { it.isNotBlank() }?.let { " = $it" }.orEmpty()
                        val stPart = attr.stereotype.takeIf { it.isNotBlank() }?.let { " <<$it>>" }.orEmpty()
                        sb.appendLine("  $vis$stat${attr.name}$typePart$defPart$stPart")
                    }
                }
                for (op in ops) {
                    val vis = visibilitySymbol(op.scope)
                    val mods = buildString {
                        if (op.isStatic) append("{static} ")
                        if (op.isAbstract) append("{abstract} ")
                    }
                    val paramsStr = op.params.joinToString(", ") { p ->
                        if (p.type.isNotBlank()) "${p.name}: ${p.type}" else p.name
                    }
                    val retPart = op.returnType.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
                    sb.appendLine("  $vis$mods${op.name}($paramsStr)$retPart")
                }
                sb.appendLine("}")
            }
        }

        for (conn in slice.connectors) {
            if (conn.connectorType == "NoteLink" || conn.connectorType == "ChenAttrLink") continue
            val src = aliasById[conn.startObjectId] ?: continue
            val dst = aliasById[conn.endObjectId] ?: continue
            val labelSuffix = sanitizeSingleLine(conn.name).takeIf { it.isNotEmpty() }?.let { " : $it" }.orEmpty()

            when (conn.connectorType) {
                "Generalization" -> sb.appendLine("$dst <|-- $src$labelSuffix")
                "Realisation", "Realization" -> sb.appendLine("$dst <|.. $src$labelSuffix")
                "Composition" -> {
                    val sCard = quoteCard(conn.sourceCard)
                    val dCard = quoteCard(conn.destCard)
                    sb.appendLine("$src$sCard *--$dCard $dst$labelSuffix")
                }
                "Aggregation" -> {
                    val sCard = quoteCard(conn.sourceCard)
                    val dCard = quoteCard(conn.destCard)
                    sb.appendLine("$src$sCard o--$dCard $dst$labelSuffix")
                }
                "Dependency", "Include", "Extend", "Abstraction" -> {
                    val stereoLbl = conn.stereotype.takeIf { it.isNotBlank() && labelSuffix.isEmpty() }
                        ?.let { " : <<$it>>" }
                        ?: labelSuffix
                    sb.appendLine("$src ..> $dst$stereoLbl")
                }
                "EROneToMany" -> sb.appendLine("$src ||--|{ $dst$labelSuffix")
                "ERZeroToMany" -> sb.appendLine("$src ||--o{ $dst$labelSuffix")
                "EROneToOne" -> sb.appendLine("$src ||--|| $dst$labelSuffix")
                "ERManyToMany" -> sb.appendLine("$src }o--o{ $dst$labelSuffix")
                else -> {
                    val sCard = quoteCard(conn.sourceCard)
                    val dCard = quoteCard(conn.destCard)
                    val arrow = if (conn.destIsNavigable && conn.direction != "Unspecified") "-->" else "--"
                    sb.appendLine("$src$sCard $arrow$dCard $dst$labelSuffix")
                }
            }
        }

        sb.appendLine("@enduml")
        return sb.toString()
    }

    private fun allocateSafeAliases(elements: List<EaElement>): Map<Int, String> {
        val used = HashSet<String>()
        val result = LinkedHashMap<Int, String>()
        for (el in elements) {
            val base = el.name.trim()
                .replace(Regex("[^A-Za-z0-9_]"), "_")
                .trim('_')
                .let { if (it.isEmpty() || it.first().isDigit()) "E_$it" else it }
            var candidate = base
            var seq = 2
            while (!used.add(candidate)) {
                candidate = "${base}_$seq"
                seq++
            }
            result[el.objectId] = candidate
        }
        return result
    }

    private fun visibilitySymbol(scope: String): String = when (scope.lowercase()) {
        "public" -> "+"
        "private" -> "-"
        "protected" -> "#"
        "package" -> "~"
        else -> "+"
    }

    private fun quoteCard(card: String): String =
        card.trim().takeIf { it.isNotEmpty() }?.let { """ "$it"""" }.orEmpty()

    private fun sanitizeSingleLine(s: String): String =
        s.replace('\n', ' ').replace('\r', ' ').trim()

    private fun sanitizeQuotes(s: String): String =
        sanitizeSingleLine(s).replace('"', '\'')
}
