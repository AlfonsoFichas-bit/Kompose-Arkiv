package com.example.komposearkiv.interchange.mermaid

import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.interchange.ExportableModelSlice

/**
 * Mermaid (`.mmd`) serializer for `classDiagram`, `erDiagram`, and `sequenceDiagram`.
 */
internal object MermaidExporter {

    private val SEQ_TYPES = setOf("Lifeline", "Actor", "Fragment", "Note")
    private val ER_TYPES = setOf("Table", "ChenEntity", "ChenRelationship", "ChenAttribute", "ChenSpecialization")

    fun export(slice: ExportableModelSlice): String {
        val diagType = slice.diagram?.diagramType.orEmpty()
        val elemTypes = slice.elements.map { it.objectType }.toSet()
        return when {
            diagType == "Sequence" || (elemTypes.isNotEmpty() && elemTypes.all { it in SEQ_TYPES }) ->
                exportSequence(slice)
            diagType == "Data Modeling" || diagType == "Chen ER" ||
                (elemTypes.isNotEmpty() && elemTypes.all { it in ER_TYPES }) ->
                exportErDiagram(slice)
            else -> exportClassDiagram(slice)
        }
    }

    private fun exportSequence(slice: ExportableModelSlice): String {
        val sb = StringBuilder(1024)
        sb.appendLine("sequenceDiagram")
        val idMap = allocateMermaidIds(slice.elements)
        val orderedElements = slice.elements.sortedBy { el ->
            slice.placementsByObjectId[el.objectId]?.rectLeft ?: el.objectId
        }
        for (el in orderedElements) {
            if (el.objectType == "Note" || el.objectType == "Fragment") continue
            val mId = idMap[el.objectId] ?: continue
            val kw = if (el.objectType == "Actor") "actor" else "participant"
            val label = cleanLine(el.name.ifBlank { mId })
            if (label == mId) {
                sb.appendLine("    $kw $mId")
            } else {
                sb.appendLine("    $kw $mId as $label")
            }
        }
        val orderedConns = slice.connectors.sortedWith(
            compareBy({ if (it.ptStartY > 0) it.ptStartY else Int.MAX_VALUE }, { it.seqNo }, { it.connectorId }),
        )
        for (conn in orderedConns) {
            val src = idMap[conn.startObjectId] ?: continue
            val dst = idMap[conn.endObjectId] ?: continue
            val arrow = when (conn.connectorType) {
                "ReturnMessage" -> "-->>"
                "AsyncMessage" -> "-)"
                else -> "->>"
            }
            val msg = cleanLine(conn.name).ifEmpty { "call()" }
            sb.appendLine("    $src$arrow$dst: $msg")
        }
        return sb.toString()
    }

    private fun exportErDiagram(slice: ExportableModelSlice): String {
        val sb = StringBuilder(1536)
        sb.appendLine("erDiagram")
        val entityElements = slice.elements.filter {
            it.objectType == "Table" || it.objectType == "ChenEntity" || it.objectType == "Class"
        }
        val idMap = allocateMermaidIds(entityElements)

        // Collect Chen antenna attributes attached to ChenEntity nodes if exporting a Chen ER diagram
        val chenPinsByParent = HashMap<Int, MutableList<EaElement>>()
        val allById = slice.elements.associateBy { it.objectId }
        for (conn in slice.connectors) {
            if (conn.connectorType == "ChenAttrLink") {
                val srcEl = allById[conn.startObjectId]
                val dstEl = allById[conn.endObjectId]
                if (srcEl?.objectType == "ChenEntity" && dstEl?.objectType == "ChenAttribute") {
                    chenPinsByParent.getOrPut(srcEl.objectId) { mutableListOf() }.add(dstEl)
                } else if (dstEl?.objectType == "ChenEntity" && srcEl?.objectType == "ChenAttribute") {
                    chenPinsByParent.getOrPut(dstEl.objectId) { mutableListOf() }.add(srcEl)
                }
            }
        }

        for (el in entityElements) {
            val mId = idMap[el.objectId] ?: continue
            val tableAttrs = slice.attributesByObjectId[el.objectId].orEmpty()
            val chenPins = chenPinsByParent[el.objectId].orEmpty()
            if (tableAttrs.isEmpty() && chenPins.isEmpty()) {
                sb.appendLine("    $mId {")
                sb.appendLine("    }")
            } else {
                sb.appendLine("    $mId {")
                for (attr in tableAttrs) {
                    val colType = sanitizeMermaidToken(attr.type.ifBlank { "string" })
                    val colName = sanitizeMermaidToken(attr.name.ifBlank { "col" })
                    val keyTag = when {
                        attr.stereotype.contains("PK", ignoreCase = true) -> " PK"
                        attr.stereotype.contains("FK", ignoreCase = true) -> " FK"
                        attr.stereotype.contains("UK", ignoreCase = true) -> " UK"
                        else -> ""
                    }
                    sb.appendLine("        $colType $colName$keyTag")
                }
                for (pin in chenPins) {
                    val colName = sanitizeMermaidToken(pin.name.ifBlank { "attr" })
                    val keyTag = when {
                        pin.stereotype.equals("PK", ignoreCase = true) -> " PK"
                        pin.stereotype.equals("FK", ignoreCase = true) -> " FK"
                        else -> ""
                    }
                    sb.appendLine("        string $colName$keyTag")
                }
                sb.appendLine("    }")
            }
        }

        for (conn in slice.connectors) {
            val src = idMap[conn.startObjectId] ?: continue
            val dst = idMap[conn.endObjectId] ?: continue
            val arrow = when (conn.connectorType) {
                "EROneToOne" -> "||--||"
                "EROneToMany" -> "||--|{"
                "ERManyToMany" -> "}o--o{"
                else -> "||--o{"
            }
            val label = cleanLine(conn.name.ifBlank { conn.destRole }.ifBlank { "relates" }).replace('"', '\'')
            sb.appendLine("""    $src $arrow $dst : "$label"""")
        }
        return sb.toString()
    }

    private fun exportClassDiagram(slice: ExportableModelSlice): String {
        val sb = StringBuilder(2048)
        sb.appendLine("classDiagram")
        val idMap = allocateMermaidIds(slice.elements)

        for (el in slice.elements) {
            if (el.objectType == "Note" || el.objectType == "Boundary" || el.objectType == "ChenAttribute") continue
            val mId = idMap[el.objectId] ?: continue
            val attrs = slice.attributesByObjectId[el.objectId].orEmpty()
            val ops = slice.operationsByObjectId[el.objectId].orEmpty()
            val stereoTag = when {
                el.objectType == "Interface" -> "interface"
                el.objectType == "Enumeration" -> "enumeration"
                el.isAbstract -> "abstract"
                el.stereotype.isNotBlank() -> el.stereotype.trim()
                else -> ""
            }
            if (attrs.isEmpty() && ops.isEmpty() && stereoTag.isEmpty()) {
                sb.appendLine("    class $mId")
            } else {
                sb.appendLine("    class $mId {")
                if (stereoTag.isNotEmpty()) {
                    sb.appendLine("        <<$stereoTag>>")
                }
                for (attr in attrs) {
                    if (el.objectType == "Enumeration") {
                        sb.appendLine("        ${sanitizeMermaidToken(attr.name)}")
                    } else {
                        val vis = visibilitySymbol(attr.scope)
                        val t = attr.type.trim().ifBlank { "String" }
                        val stat = if (attr.isStatic) "$" else ""
                        sb.appendLine("        $vis$t ${attr.name}$stat")
                    }
                }
                for (op in ops) {
                    val vis = visibilitySymbol(op.scope)
                    val params = op.params.joinToString(", ") { p ->
                        if (p.type.isNotBlank()) "${p.type} ${p.name}" else p.name
                    }
                    val ret = op.returnType.trim().takeIf { it.isNotEmpty() && !it.equals("void", true) }?.let { " $it" }.orEmpty()
                    val mod = when {
                        op.isAbstract -> "*"
                        op.isStatic -> "$"
                        else -> ""
                    }
                    sb.appendLine("        $vis${op.name}($params)$ret$mod")
                }
                sb.appendLine("    }")
            }
        }

        for (conn in slice.connectors) {
            if (conn.connectorType == "NoteLink") continue
            val src = idMap[conn.startObjectId] ?: continue
            val dst = idMap[conn.endObjectId] ?: continue
            val lbl = cleanLine(conn.name).takeIf { it.isNotEmpty() }?.let { " : $it" }.orEmpty()
            when (conn.connectorType) {
                "Generalization" -> sb.appendLine("    $dst <|-- $src$lbl")
                "Realisation", "Realization" -> sb.appendLine("    $dst <|.. $src$lbl")
                "Composition" -> sb.appendLine("    $src *-- $dst$lbl")
                "Aggregation" -> sb.appendLine("    $src o-- $dst$lbl")
                "Dependency", "Include", "Extend", "Abstraction" -> sb.appendLine("    $src ..> $dst$lbl")
                else -> {
                    val sCard = conn.sourceCard.takeIf { it.isNotBlank() }?.let { """ "$it"""" }.orEmpty()
                    val dCard = conn.destCard.takeIf { it.isNotBlank() }?.let { """"$it" """ }.orEmpty()
                    val arrow = if (conn.destIsNavigable && conn.direction != "Unspecified") "-->" else "--"
                    sb.appendLine("    $src$sCard $arrow $dCard$dst$lbl")
                }
            }
        }
        return sb.toString()
    }

    private fun allocateMermaidIds(elements: List<EaElement>): Map<Int, String> {
        val used = HashSet<String>()
        val out = LinkedHashMap<Int, String>()
        for (el in elements) {
            val base = sanitizeMermaidToken(el.name)
            var candidate = base
            var i = 2
            while (!used.add(candidate)) {
                candidate = "${base}_$i"
                i++
            }
            out[el.objectId] = candidate
        }
        return out
    }

    private fun sanitizeMermaidToken(raw: String): String =
        raw.trim()
            .replace(Regex("[^A-Za-z0-9_]"), "_")
            .trim('_')
            .let { if (it.isEmpty() || it.first().isDigit()) "M_$it" else it }

    private fun visibilitySymbol(scope: String): String = when (scope.lowercase()) {
        "public" -> "+"
        "private" -> "-"
        "protected" -> "#"
        "package" -> "~"
        else -> "+"
    }

    private fun cleanLine(s: String): String = s.replace('\n', ' ').replace('\r', ' ').trim()
}
