package com.example.komposearkiv.interchange

import com.example.komposearkiv.core.model.EaElement

/**
 * Mermaid (`.mmd`) exporter and importer supporting:
 * - `classDiagram` (UML 2.5 Classes, Interfaces, Enums, Attributes, Operations, Generalizations, Associations)
 * - `erDiagram` (Crow's Foot & Conceptual ER Entities, Typed PK/FK Columns, Cardinality Lines)
 * - `sequenceDiagram` (Actors, Participants, Sync/Async/Reply Messages)
 */
object MermaidInterchangeCodec : InterchangeCodec {

    override val format: InterchangeFormat = InterchangeFormat.MERMAID

    override fun export(slice: ExportableModelSlice): String {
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

    override fun parse(content: String): ParsedInterchangeModel {
        val rawLines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("%%") && !it.startsWith("```") }
            .toList()

        val header = rawLines.firstOrNull().orEmpty()
        val body = if (rawLines.isNotEmpty()) rawLines.drop(1) else emptyList()

        return when {
            header.startsWith("sequenceDiagram", ignoreCase = true) ->
                parseSequenceDiagram(body)
            header.startsWith("erDiagram", ignoreCase = true) ->
                parseErDiagram(body)
            header.startsWith("classDiagram", ignoreCase = true) ->
                parseClassDiagram(body)
            else -> parseClassDiagram(rawLines)
        }
    }

    private fun parseSequenceDiagram(lines: List<String>): ParsedInterchangeModel {
        val elements = LinkedHashMap<String, ParsedElementSpec>()
        val connectors = mutableListOf<ParsedConnectorSpec>()
        var seqNo = 0

        for (line in lines) {
            val partMatch = MERMAID_SEQ_PART_REGEX.matchEntire(line)
            if (partMatch != null) {
                val kw = partMatch.groupValues[1].lowercase()
                val id = partMatch.groupValues[2].trim()
                val label = partMatch.groupValues[3].trim().ifEmpty { id }
                elements[id] = ParsedElementSpec(
                    externalId = id,
                    name = label,
                    objectType = if (kw == "actor") "Actor" else "Lifeline",
                )
                continue
            }

            val msgMatch = MERMAID_SEQ_MSG_REGEX.matchEntire(line)
            if (msgMatch != null) {
                val src = msgMatch.groupValues[1].trim()
                val arrow = msgMatch.groupValues[2].trim()
                val dst = msgMatch.groupValues[3].trim()
                val msg = msgMatch.groupValues[4].trim()
                elements.getOrPut(src) { ParsedElementSpec(externalId = src, name = src, objectType = "Lifeline") }
                elements.getOrPut(dst) { ParsedElementSpec(externalId = dst, name = dst, objectType = "Lifeline") }
                val connType = when {
                    arrow.startsWith("--") -> "ReturnMessage"
                    arrow.endsWith(")") || arrow.endsWith("x") -> "AsyncMessage"
                    else -> "Sequence"
                }
                seqNo++
                val y = 64 + (seqNo - 1) * 44
                connectors += ParsedConnectorSpec(
                    sourceExternalId = src,
                    targetExternalId = dst,
                    connectorType = connType,
                    name = msg,
                    seqNo = seqNo,
                    ptStartY = y,
                    ptEndY = y,
                )
            }
        }
        return ParsedInterchangeModel(
            diagramName = "Imported Mermaid Sequence",
            diagramType = "Sequence",
            elements = elements.values.toList(),
            connectors = connectors,
        )
    }

    private fun parseErDiagram(lines: List<String>): ParsedInterchangeModel {
        val attrsByTable = LinkedHashMap<String, MutableList<ParsedAttributeSpec>>()
        val connectors = mutableListOf<ParsedConnectorSpec>()
        var activeEntity: String? = null

        for (line in lines) {
            if (activeEntity != null) {
                if (line == "}") {
                    activeEntity = null
                    continue
                }
                val colMatch = MERMAID_ER_COL_REGEX.matchEntire(line)
                if (colMatch != null) {
                    val cType = colMatch.groupValues[1].trim()
                    val cName = colMatch.groupValues[2].trim()
                    val keyFlag = colMatch.groupValues[3].trim().uppercase()
                    val comment = colMatch.groupValues[4].trim()
                    attrsByTable.getOrPut(activeEntity) { mutableListOf() } += ParsedAttributeSpec(
                        name = cName,
                        type = cType,
                        scope = "Public",
                        stereotype = keyFlag,
                        notes = comment,
                    )
                }
                continue
            }

            val blockOpen = MERMAID_ER_BLOCK_REGEX.matchEntire(line)
            if (blockOpen != null) {
                val ent = blockOpen.groupValues[1].trim().trim('"')
                attrsByTable.getOrPut(ent) { mutableListOf() }
                if (!line.endsWith("}")) {
                    activeEntity = ent
                }
                continue
            }

            val relMatch = MERMAID_ER_REL_REGEX.matchEntire(line)
            if (relMatch != null) {
                val left = relMatch.groupValues[1].trim().trim('"')
                val relToken = relMatch.groupValues[2].trim()
                val right = relMatch.groupValues[3].trim().trim('"')
                val label = relMatch.groupValues[4].trim().trim('"')
                attrsByTable.getOrPut(left) { mutableListOf() }
                attrsByTable.getOrPut(right) { mutableListOf() }

                val leftMany = relToken.startsWith("}")
                val rightMany = relToken.endsWith("{")
                val rightOptional = relToken.contains("o{") || relToken.contains("o|")
                val (src, dst, cType, sCard, dCard) = when {
                    leftMany && rightMany -> Quint(left, right, "ERManyToMany", "0..*", "0..*")
                    !leftMany && rightMany -> Quint(
                        left,
                        right,
                        if (rightOptional) "ERZeroToMany" else "EROneToMany",
                        "1",
                        if (rightOptional) "0..*" else "1..*",
                    )
                    leftMany && !rightMany -> Quint(
                        right,
                        left,
                        if (relToken.startsWith("}o")) "ERZeroToMany" else "EROneToMany",
                        "1",
                        if (relToken.startsWith("}o")) "0..*" else "1..*",
                    )
                    else -> Quint(left, right, "EROneToOne", "1", "0..1")
                }
                connectors += ParsedConnectorSpec(
                    sourceExternalId = src,
                    targetExternalId = dst,
                    connectorType = cType,
                    name = label,
                    sourceCard = sCard,
                    destCard = dCard,
                )
            }
        }

        val elements = attrsByTable.map { (name, cols) ->
            ParsedElementSpec(
                externalId = name,
                name = name,
                objectType = "Table",
                stereotype = "table",
                attributes = cols.toList(),
            )
        }
        return ParsedInterchangeModel(
            diagramName = "Imported Mermaid ERD",
            diagramType = "Data Modeling",
            elements = elements,
            connectors = connectors,
        )
    }

    private fun parseClassDiagram(lines: List<String>): ParsedInterchangeModel {
        class ClassAcc(
            val id: String,
            var objectType: String = "Class",
            var stereotype: String = "",
            var isAbstract: Boolean = false,
            val attrs: MutableList<ParsedAttributeSpec> = mutableListOf(),
            val ops: MutableList<ParsedOperationSpec> = mutableListOf(),
        )

        val classes = LinkedHashMap<String, ClassAcc>()
        val connectors = mutableListOf<ParsedConnectorSpec>()
        var current: ClassAcc? = null

        fun addClassMember(rawMember: String, target: ClassAcc) {
            parseMermaidMemberTokens(
                rawLine = rawMember,
                isEnum = target.objectType == "Enumeration",
                onStereotype = { st ->
                    applyClassStereotype(
                        rawStereo = st,
                        setType = { target.objectType = it },
                        setStereo = { target.stereotype = it },
                        setAbstract = { target.isAbstract = it },
                    )
                },
                onAttr = { target.attrs += it },
                onOp = { target.ops += it },
            )
        }

        for (line in lines) {
            if (line.startsWith("direction ", ignoreCase = true)) continue
            if (current != null) {
                if (line == "}") {
                    current = null
                    continue
                }
                addClassMember(line, current)
                continue
            }

            val clsHeader = MERMAID_CLASS_HEADER_REGEX.matchEntire(line)
            if (clsHeader != null) {
                val id = clsHeader.groupValues[1].trim()
                val opens = clsHeader.groupValues[2].contains("{")
                val acc = classes.getOrPut(id) { ClassAcc(id) }
                if (opens && !line.endsWith("}")) {
                    current = acc
                }
                continue
            }

            val inlineMember = MERMAID_INLINE_MEMBER_REGEX.matchEntire(line)
            if (inlineMember != null && MERMAID_CLASS_REL_REGEX.matchEntire(line) == null) {
                val id = inlineMember.groupValues[1].trim()
                val member = inlineMember.groupValues[2].trim()
                val acc = classes.getOrPut(id) { ClassAcc(id) }
                addClassMember(member, acc)
                continue
            }

            val relMatch = MERMAID_CLASS_REL_REGEX.matchEntire(line)
            if (relMatch != null) {
                val left = relMatch.groupValues[1].trim()
                val lCard = relMatch.groupValues[2].trim()
                val arrow = relMatch.groupValues[3].trim()
                val rCard = relMatch.groupValues[4].trim()
                val right = relMatch.groupValues[5].trim()
                val label = relMatch.groupValues[6].trim()
                classes.getOrPut(left) { ClassAcc(left) }
                classes.getOrPut(right) { ClassAcc(right) }

                val spec = when (arrow) {
                    "<|--" -> ParsedConnectorSpec(right, left, "Generalization", label)
                    "--|>" -> ParsedConnectorSpec(left, right, "Generalization", label)
                    "<|.." -> {
                        classes[left]?.let { if (it.objectType == "Class") it.objectType = "Interface" }
                        ParsedConnectorSpec(right, left, "Realisation", label)
                    }
                    "..|>" -> {
                        classes[right]?.let { if (it.objectType == "Class") it.objectType = "Interface" }
                        ParsedConnectorSpec(left, right, "Realisation", label)
                    }
                    "*--" -> ParsedConnectorSpec(left, right, "Composition", label, sourceCard = lCard, destCard = rCard)
                    "--*" -> ParsedConnectorSpec(right, left, "Composition", label, sourceCard = rCard, destCard = lCard)
                    "o--" -> ParsedConnectorSpec(left, right, "Aggregation", label, sourceCard = lCard, destCard = rCard)
                    "--o" -> ParsedConnectorSpec(right, left, "Aggregation", label, sourceCard = rCard, destCard = lCard)
                    "..>" -> ParsedConnectorSpec(left, right, "Dependency", label)
                    "<.." -> ParsedConnectorSpec(right, left, "Dependency", label)
                    "<--" -> ParsedConnectorSpec(right, left, "Association", label, sourceCard = rCard, destCard = lCard)
                    else -> ParsedConnectorSpec(left, right, "Association", label, sourceCard = lCard, destCard = rCard)
                }
                connectors += spec
            }
        }

        val elements = classes.values.map { acc ->
            ParsedElementSpec(
                externalId = acc.id,
                name = acc.id,
                objectType = acc.objectType,
                stereotype = acc.stereotype,
                isAbstract = acc.isAbstract,
                attributes = acc.attrs.toList(),
                operations = acc.ops.toList(),
            )
        }
        return ParsedInterchangeModel(
            diagramName = "Imported Mermaid Class Diagram",
            diagramType = "Logical",
            elements = elements,
            connectors = connectors,
        )
    }

    private fun applyClassStereotype(
        rawStereo: String,
        setType: (String) -> Unit,
        setStereo: (String) -> Unit,
        setAbstract: (Boolean) -> Unit,
    ) {
        when (rawStereo.lowercase()) {
            "interface" -> setType("Interface")
            "enumeration", "enum" -> setType("Enumeration")
            "abstract" -> setAbstract(true)
            else -> setStereo(rawStereo)
        }
    }

    private fun parseMermaidMemberTokens(
        rawLine: String,
        isEnum: Boolean,
        onStereotype: (String) -> Unit,
        onAttr: (ParsedAttributeSpec) -> Unit,
        onOp: (ParsedOperationSpec) -> Unit,
    ) {
        var work = rawLine.trim()
        if (work.isEmpty()) return
        if (work.startsWith("<<") && work.endsWith(">>")) {
            onStereotype(work.removePrefix("<<").removeSuffix(">>").trim())
            return
        }
        val scope = when (work.firstOrNull()) {
            '+' -> { work = work.drop(1).trim(); "Public" }
            '-' -> { work = work.drop(1).trim(); "Private" }
            '#' -> { work = work.drop(1).trim(); "Protected" }
            '~' -> { work = work.drop(1).trim(); "Package" }
            else -> if (work.contains('(')) "Public" else "Private"
        }
        val isStatic = work.endsWith("$")
        val isAbs = work.endsWith("*")
        work = work.trimEnd('$', '*').trim()

        if (isEnum && !work.contains('(')) {
            onAttr(ParsedAttributeSpec(name = work, type = "", scope = "Public", stereotype = "enum"))
            return
        }

        val openParen = work.indexOf('(')
        val closeParen = work.lastIndexOf(')')
        if (openParen > 0 && closeParen >= openParen) {
            val opName = work.substring(0, openParen).trim()
            val pText = work.substring(openParen + 1, closeParen).trim()
            val after = work.substring(closeParen + 1).trim().removePrefix(":").trim()
            val params = if (pText.isEmpty()) {
                emptyList()
            } else {
                pText.split(',').mapIndexedNotNull { idx, rawP ->
                    val p = rawP.trim()
                    if (p.isEmpty()) return@mapIndexedNotNull null
                    if (p.contains(':')) {
                        ParsedParamSpec(
                            name = p.substringBefore(':').trim().ifBlank { "p${idx + 1}" },
                            type = p.substringAfter(':').trim().ifBlank { "String" },
                        )
                    } else {
                        val parts = p.split(Regex("\\s+"))
                        if (parts.size >= 2) {
                            ParsedParamSpec(name = parts.last(), type = parts.dropLast(1).joinToString(" "))
                        } else {
                            ParsedParamSpec(name = parts.first(), type = "String")
                        }
                    }
                }
            }
            onOp(
                ParsedOperationSpec(
                    name = opName,
                    returnType = after.ifBlank { "void" },
                    scope = scope,
                    isAbstract = isAbs,
                    isStatic = isStatic,
                    params = params,
                ),
            )
        } else {
            val (aName, aType) = if (work.contains(':')) {
                work.substringBefore(':').trim() to work.substringAfter(':').trim().ifBlank { "String" }
            } else {
                val parts = work.split(Regex("\\s+"))
                if (parts.size >= 2) {
                    parts.last() to parts.dropLast(1).joinToString(" ")
                } else {
                    work to "String"
                }
            }
            if (aName.isNotEmpty()) {
                onAttr(
                    ParsedAttributeSpec(
                        name = aName,
                        type = aType,
                        scope = scope,
                        isStatic = isStatic,
                    ),
                )
            }
        }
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

    private data class Quint(
        val src: String,
        val dst: String,
        val connType: String,
        val srcCard: String,
        val dstCard: String,
    )

    private val SEQ_TYPES = setOf("Lifeline", "Actor", "Fragment", "Note")
    private val ER_TYPES = setOf("Table", "ChenEntity", "ChenRelationship", "ChenAttribute", "ChenSpecialization")

    private val MERMAID_SEQ_PART_REGEX = Regex(
        """^(participant|actor)\s+([\w.-]+)(?:\s+as\s+(.+))?$""",
        RegexOption.IGNORE_CASE,
    )
    private val MERMAID_SEQ_MSG_REGEX = Regex(
        """^([\w.-]+?)\s*(-->>|->>|-->|->|--\)|-\)|--x|-x)\s*([\w.-]+)\s*:\s*(.*)$""",
    )
    private val MERMAID_ER_BLOCK_REGEX = Regex("""^("[^"]+"|[\w.-]+)\s*\{\s*\}?$""")
    private val MERMAID_ER_COL_REGEX = Regex(
        """^([\w().,-]+)\s+([\w.-]+)(?:\s+(PK|FK|UK))?(?:\s+"([^"]*)")?$""",
        RegexOption.IGNORE_CASE,
    )
    private val MERMAID_ER_REL_REGEX = Regex(
        """^("[^"]+"|[\w.-]+)\s+([|o}{]+--[|o}{]+)\s+("[^"]+"|[\w.-]+)\s*:\s*(.+)$""",
    )
    private val MERMAID_CLASS_HEADER_REGEX = Regex("""^class\s+([\w.-]+)(?:~[^~]+~)?\s*(\{?\s*\}?)$""")
    private val MERMAID_INLINE_MEMBER_REGEX = Regex("""^([\w.-]+)\s*:\s*(.+)$""")
    private val MERMAID_CLASS_REL_REGEX = Regex(
        """^([\w.-]+)(?:\s+"([^"]*)")?\s+(<\|--|--\|>|<\|\.\.|\.\.\|>|\*--|--\*|o--|--o|\.\.>|<\.\.|-->|<--|--)\s+(?:"([^"]*)"\s+)?([\w.-]+)(?:\s*:\s*(.*))?$""",
    )
}
