package com.example.komposearkiv.interchange

import com.example.komposearkiv.core.model.EaElement

/**
 * PlantUML (`.puml` — `@startuml ... @enduml`) exporter and importer supporting:
 * - UML Class / Interface / Enum / Component / Use Case & Physical ERD (`entity`) diagrams
 * - UML Sequence diagrams (`participant`, `actor`, `->`, `->>`, `-->`)
 */
object PlantUmlInterchangeCodec : InterchangeCodec {

    override val format: InterchangeFormat = InterchangeFormat.PLANTUML

    override fun export(slice: ExportableModelSlice): String {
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

    override fun parse(content: String): ParsedInterchangeModel {
        val cleanedLines = preprocessLines(content)
        var title = "Imported PlantUML Diagram"
        val bodyLines = mutableListOf<String>()

        for (line in cleanedLines) {
            when {
                line.startsWith("@startuml", ignoreCase = true) -> {
                    val inlineTitle = line.removePrefix("@startuml").removePrefix("@STARTUML").trim()
                    if (inlineTitle.isNotEmpty()) title = inlineTitle.trim('"')
                }
                line.startsWith("@enduml", ignoreCase = true) -> Unit
                line.startsWith("title ", ignoreCase = true) -> {
                    val t = line.substring(6).trim().trim('"')
                    if (t.isNotEmpty()) title = t
                }
                isFormattingDirective(line) -> Unit
                else -> bodyLines += line
            }
        }

        val looksLikeSequence = detectSequenceSyntax(bodyLines)
        return if (looksLikeSequence) {
            parseSequenceLines(title, bodyLines)
        } else {
            parseStructuralLines(title, bodyLines)
        }
    }

    private fun parseSequenceLines(title: String, lines: List<String>): ParsedInterchangeModel {
        val elements = LinkedHashMap<String, ParsedElementSpec>()
        val connectors = mutableListOf<ParsedConnectorSpec>()
        var msgIndex = 0

        for (line in lines) {
            val partMatch = PARTICIPANT_DECL_REGEX.matchEntire(line)
            if (partMatch != null) {
                val kw = partMatch.groupValues[1].lowercase()
                val rawName = partMatch.groupValues[2].trim().trim('"')
                val alias = partMatch.groupValues[3].trim().ifEmpty { rawName }
                val objType = if (kw == "actor") "Actor" else "Lifeline"
                elements[alias] = ParsedElementSpec(
                    externalId = alias,
                    name = rawName,
                    objectType = objType,
                )
                continue
            }

            val msgMatch = SEQ_MSG_REGEX.matchEntire(line)
            if (msgMatch != null) {
                val leftRaw = msgMatch.groupValues[1].trim().trim('"')
                val arrow = msgMatch.groupValues[2].trim()
                val rightRaw = msgMatch.groupValues[3].trim().trim('"')
                val label = msgMatch.groupValues[4].trim()

                elements.getOrPut(leftRaw) {
                    ParsedElementSpec(externalId = leftRaw, name = leftRaw, objectType = "Lifeline")
                }
                elements.getOrPut(rightRaw) {
                    ParsedElementSpec(externalId = rightRaw, name = rightRaw, objectType = "Lifeline")
                }

                val reversed = arrow.startsWith("<")
                val src = if (reversed) rightRaw else leftRaw
                val dst = if (reversed) leftRaw else rightRaw
                val connType = when {
                    arrow.contains("--") -> "ReturnMessage"
                    arrow.contains(">>") || arrow.contains("<<") -> "AsyncMessage"
                    else -> "Sequence"
                }
                msgIndex++
                val y = 64 + (msgIndex - 1) * 44
                connectors += ParsedConnectorSpec(
                    sourceExternalId = src,
                    targetExternalId = dst,
                    connectorType = connType,
                    name = label,
                    seqNo = msgIndex,
                    ptStartY = y,
                    ptEndY = y,
                )
            }
        }

        return ParsedInterchangeModel(
            diagramName = title,
            diagramType = "Sequence",
            elements = elements.values.toList(),
            connectors = connectors,
        )
    }

    private fun parseStructuralLines(title: String, lines: List<String>): ParsedInterchangeModel {
        data class MutableElementBuilder(
            val externalId: String,
            var name: String,
            var objectType: String,
            var stereotype: String = "",
            var isAbstract: Boolean = false,
            val attributes: MutableList<ParsedAttributeSpec> = mutableListOf(),
            val operations: MutableList<ParsedOperationSpec> = mutableListOf(),
        )

        val builders = LinkedHashMap<String, MutableElementBuilder>()
        val connectors = mutableListOf<ParsedConnectorSpec>()
        var currentBlock: MutableElementBuilder? = null

        for (line in lines) {
            if (currentBlock != null) {
                if (line == "}") {
                    currentBlock = null
                    continue
                }
                if (line == "--" || line == ".." || line == "==") continue
                parseMemberLine(
                    rawLine = line,
                    attributes = currentBlock.attributes,
                    operations = currentBlock.operations,
                    isEnum = currentBlock.objectType == "Enumeration",
                )
                continue
            }

            val headerMatch = CLASSIFIER_HEADER_REGEX.matchEntire(line)
            if (headerMatch != null) {
                val kw = headerMatch.groupValues[1].lowercase().replace(Regex("\\s+"), " ").trim()
                val quotedName = headerMatch.groupValues[2]
                val bareName = headerMatch.groupValues[3]
                val asAlias = headerMatch.groupValues[4].trim()
                val stereo = headerMatch.groupValues[5].trim()
                val opensBrace = headerMatch.groupValues[6].contains("{")

                val displayName = quotedName.ifEmpty { bareName }.trim()
                val extId = asAlias.ifEmpty { displayName }
                val (objType, defaultStereo, isAbs) = when (kw) {
                    "interface" -> Triple("Interface", "", false)
                    "enum" -> Triple("Enumeration", "", false)
                    "entity" -> Triple("Table", "table", false)
                    "abstract class", "abstract" -> Triple("Class", "", true)
                    "actor" -> Triple("Actor", "", false)
                    "usecase" -> Triple("UseCase", "", false)
                    "component" -> Triple("Component", "", false)
                    "node" -> Triple("Node", "", false)
                    "database" -> Triple("Database", "", false)
                    else -> Triple("Class", "", false)
                }
                val builder = builders.getOrPut(extId) {
                    MutableElementBuilder(
                        externalId = extId,
                        name = displayName,
                        objectType = objType,
                        stereotype = stereo.ifEmpty { defaultStereo },
                        isAbstract = isAbs,
                    )
                }.also {
                    it.name = displayName
                    it.objectType = objType
                    if (stereo.isNotEmpty() || it.stereotype.isEmpty()) {
                        it.stereotype = stereo.ifEmpty { defaultStereo }
                    }
                    it.isAbstract = isAbs
                }
                if (opensBrace) {
                    currentBlock = builder
                }
                continue
            }

            // Inline member syntax: `Order : +total : BigDecimal` or `Order : +submit()`
            val inlineMember = INLINE_MEMBER_REGEX.matchEntire(line)
            if (inlineMember != null && !containsRelationshipArrow(line)) {
                val targetId = inlineMember.groupValues[1].trim().trim('"')
                val memberText = inlineMember.groupValues[2].trim()
                val builder = builders.getOrPut(targetId) {
                    MutableElementBuilder(externalId = targetId, name = targetId, objectType = "Class")
                }
                parseMemberLine(
                    rawLine = memberText,
                    attributes = builder.attributes,
                    operations = builder.operations,
                    isEnum = builder.objectType == "Enumeration",
                )
                continue
            }

            // Relationship line
            parseRelationshipLine(line)?.let { rel ->
                val isEr = rel.connectorType.startsWith("ER")
                val defaultObjType = if (isEr) "Table" else "Class"
                val defaultStereo = if (isEr) "table" else ""
                builders.getOrPut(rel.sourceExternalId) {
                    MutableElementBuilder(
                        externalId = rel.sourceExternalId,
                        name = rel.sourceExternalId,
                        objectType = defaultObjType,
                        stereotype = defaultStereo,
                    )
                }
                builders.getOrPut(rel.targetExternalId) {
                    val tgtType = if (rel.connectorType == "Realisation") "Interface" else defaultObjType
                    val tgtStereo = if (tgtType == "Table") "table" else ""
                    MutableElementBuilder(
                        externalId = rel.targetExternalId,
                        name = rel.targetExternalId,
                        objectType = tgtType,
                        stereotype = tgtStereo,
                    )
                }
                connectors += rel
            }
        }

        val parsedElements = builders.values.map { b ->
            ParsedElementSpec(
                externalId = b.externalId,
                name = b.name,
                objectType = b.objectType,
                stereotype = b.stereotype,
                isAbstract = b.isAbstract,
                attributes = b.attributes.toList(),
                operations = b.operations.toList(),
            )
        }
        val types = parsedElements.map { it.objectType }.toSet()
        val diagramType = when {
            types.isNotEmpty() && types.all { it == "Table" } -> "Data Modeling"
            "UseCase" in types -> "Use Case"
            "Component" in types && "Class" !in types -> "Component"
            else -> "Logical"
        }

        return ParsedInterchangeModel(
            diagramName = title,
            diagramType = diagramType,
            elements = parsedElements,
            connectors = connectors,
        )
    }

    private fun parseMemberLine(
        rawLine: String,
        attributes: MutableList<ParsedAttributeSpec>,
        operations: MutableList<ParsedOperationSpec>,
        isEnum: Boolean,
    ) {
        var work = rawLine.trim().trimStart('*').trim()
        if (work.isEmpty()) return

        var stereo = ""
        STEREOTYPE_TAG_REGEX.find(work)?.let { m ->
            stereo = m.groupValues[1].trim()
            work = work.removeRange(m.range).trim()
        }

        var isStatic = false
        var isAbstract = false
        if (work.contains("{static}", ignoreCase = true)) {
            isStatic = true
            work = work.replace(Regex("\\{static\\}", RegexOption.IGNORE_CASE), "").trim()
        }
        if (work.contains("{abstract}", ignoreCase = true)) {
            isAbstract = true
            work = work.replace(Regex("\\{abstract\\}", RegexOption.IGNORE_CASE), "").trim()
        }

        val scope = when (work.firstOrNull()) {
            '+' -> {
                work = work.drop(1).trim()
                "Public"
            }
            '-' -> {
                work = work.drop(1).trim()
                "Private"
            }
            '#' -> {
                work = work.drop(1).trim()
                "Protected"
            }
            '~' -> {
                work = work.drop(1).trim()
                "Package"
            }
            else -> if (work.contains('(')) "Public" else "Private"
        }

        if (isEnum && !work.contains('(')) {
            val lit = work.substringBefore(':').substringBefore(',').trim()
            if (lit.isNotEmpty()) {
                attributes += ParsedAttributeSpec(name = lit, type = "", scope = "Public", stereotype = "enum")
            }
            return
        }

        val openParen = work.indexOf('(')
        val closeParen = work.lastIndexOf(')')
        if (openParen > 0 && closeParen >= openParen) {
            val opName = work.substring(0, openParen).trim()
            val paramsRaw = work.substring(openParen + 1, closeParen).trim()
            val afterParen = work.substring(closeParen + 1).trim()
            val retType = if (afterParen.startsWith(":")) {
                afterParen.drop(1).trim().ifBlank { "void" }
            } else {
                afterParen.ifBlank { "void" }
            }
            val params = if (paramsRaw.isEmpty()) {
                emptyList()
            } else {
                paramsRaw.split(',').mapIndexedNotNull { idx, token ->
                    val clean = token.trim()
                    if (clean.isEmpty()) return@mapIndexedNotNull null
                    if (clean.contains(':')) {
                        val pName = clean.substringBefore(':').trim().ifBlank { "arg${idx + 1}" }
                        val pType = clean.substringAfter(':').trim().ifBlank { "String" }
                        ParsedParamSpec(name = pName, type = pType)
                    } else {
                        val parts = clean.split(Regex("\\s+"))
                        if (parts.size >= 2) {
                            ParsedParamSpec(name = parts.last(), type = parts.dropLast(1).joinToString(" "))
                        } else {
                            ParsedParamSpec(name = parts.first(), type = "String")
                        }
                    }
                }
            }
            operations += ParsedOperationSpec(
                name = opName,
                returnType = retType,
                scope = scope,
                stereotype = stereo,
                isAbstract = isAbstract,
                isStatic = isStatic,
                params = params,
            )
        } else {
            var defaultVal = ""
            if (work.contains('=')) {
                defaultVal = work.substringAfter('=').trim()
                work = work.substringBefore('=').trim()
            }
            val (attrName, attrType) = if (work.contains(':')) {
                work.substringBefore(':').trim() to work.substringAfter(':').trim().ifBlank { "String" }
            } else {
                val parts = work.split(Regex("\\s+"))
                if (parts.size >= 2) {
                    parts[1].trim() to parts[0].trim()
                } else {
                    work.trim() to "String"
                }
            }
            if (attrName.isNotEmpty()) {
                attributes += ParsedAttributeSpec(
                    name = attrName,
                    type = attrType,
                    scope = scope,
                    stereotype = stereo,
                    defaultValue = defaultVal,
                    isStatic = isStatic,
                )
            }
        }
    }

    private fun parseRelationshipLine(line: String): ParsedConnectorSpec? {
        val m = REL_LINE_REGEX.matchEntire(line) ?: return null
        val leftId = m.groupValues[1].trim().trim('"')
        val leftCard = m.groupValues[2].trim()
        val arrowRaw = m.groupValues[3].trim()
        val rightCard = m.groupValues[4].trim()
        val rightId = m.groupValues[5].trim().trim('"')
        val rawLabel = m.groupValues[6].trim().removePrefix("<").removeSuffix(">").trim()
        if (leftId.isEmpty() || rightId.isEmpty()) return null

        // Normalize PlantUML direction tokens like `-up->`, `-down-|>`, `.right.|>` -> `-->`, `--|>`, `..|>`
        val arrow = arrowRaw.replace(Regex("(up|down|left|right|u|d|l|r)"), "")

        return when {
            arrow.contains("<|") && arrow.contains(".") -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "Realisation",
                name = rawLabel,
            )
            arrow.contains("|>") && arrow.contains(".") -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "Realisation",
                name = rawLabel,
            )
            arrow.contains("<|") -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "Generalization",
                name = rawLabel,
            )
            arrow.contains("|>") -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "Generalization",
                name = rawLabel,
            )
            arrow.startsWith("*") -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "Composition",
                name = rawLabel,
                sourceCard = leftCard,
                destCard = rightCard,
            )
            arrow.endsWith("*") -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "Composition",
                name = rawLabel,
                sourceCard = rightCard,
                destCard = leftCard,
            )
            arrow.startsWith("o") -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "Aggregation",
                name = rawLabel,
                sourceCard = leftCard,
                destCard = rightCard,
            )
            arrow.endsWith("o") -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "Aggregation",
                name = rawLabel,
                sourceCard = rightCard,
                destCard = leftCard,
            )
            arrow == "||--o{" || arrow == "|o--o{" -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "ERZeroToMany",
                name = rawLabel,
                sourceCard = "1",
                destCard = "0..*",
            )
            arrow == "}o--||" || arrow == "}o--o|" -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "ERZeroToMany",
                name = rawLabel,
                sourceCard = "1",
                destCard = "0..*",
            )
            arrow == "||--|{" -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "EROneToMany",
                name = rawLabel,
                sourceCard = "1",
                destCard = "1..*",
            )
            arrow == "}|--||" -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "EROneToMany",
                name = rawLabel,
                sourceCard = "1",
                destCard = "1..*",
            )
            arrow == "||--||" || arrow == "||--o|" || arrow == "|o--||" -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "EROneToOne",
                name = rawLabel,
                sourceCard = "1",
                destCard = "0..1",
            )
            arrow.contains("}o--o{") || arrow.contains("}|--|{") -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "ERManyToMany",
                name = rawLabel,
                sourceCard = "0..*",
                destCard = "0..*",
            )
            arrow.contains(".") && arrow.startsWith("<") -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "Dependency",
                name = rawLabel,
            )
            arrow.contains(".") -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "Dependency",
                name = rawLabel,
            )
            arrow.startsWith("<") && !arrow.endsWith(">") -> ParsedConnectorSpec(
                sourceExternalId = rightId,
                targetExternalId = leftId,
                connectorType = "Association",
                name = rawLabel,
                sourceCard = rightCard,
                destCard = leftCard,
            )
            else -> ParsedConnectorSpec(
                sourceExternalId = leftId,
                targetExternalId = rightId,
                connectorType = "Association",
                name = rawLabel,
                sourceCard = leftCard,
                destCard = rightCard,
            )
        }
    }

    private fun preprocessLines(raw: String): List<String> {
        val noBlockComments = raw.replace(Regex("/'[\\s\\S]*?'/"), "")
        return noBlockComments.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("'") }
            .toList()
    }

    private fun isFormattingDirective(line: String): Boolean {
        val lower = line.lowercase()
        return lower.startsWith("skinparam ") ||
            lower.startsWith("hide ") ||
            lower.startsWith("show ") ||
            lower.startsWith("scale ") ||
            lower.startsWith("!theme ") ||
            lower.startsWith("!pragma ") ||
            lower == "left to right direction" ||
            lower == "top to bottom direction" ||
            lower == "autonumber"
    }

    private fun detectSequenceSyntax(lines: List<String>): Boolean {
        if (lines.any { it.startsWith("participant ", ignoreCase = true) }) return true
        val hasClassSyntax = lines.any { l ->
            CLASSIFIER_HEADER_REGEX.matches(l) &&
                !l.startsWith("actor ", ignoreCase = true)
        } || lines.any { l ->
            l.contains("<|--") || l.contains("--|>") || l.contains("*--") || l.contains("o--") || l.contains("||--")
        }
        if (hasClassSyntax) return false
        return lines.any { l ->
            SEQ_MSG_REGEX.matches(l) && (l.contains("->") || l.contains("<-"))
        }
    }

    private fun containsRelationshipArrow(line: String): Boolean =
        REL_ARROW_TOKENS.any { line.contains(it) }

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

    private val SEQUENCE_OBJECT_TYPES = setOf("Lifeline", "Actor", "Fragment", "Note")
    private val STEREOTYPE_TAG_REGEX = Regex("<<\\s*([^>]+?)\\s*>>")
    private val PARTICIPANT_DECL_REGEX = Regex(
        """^(participant|actor|boundary|control|entity|database)\s+("[^"]+"|[\w.:-]+)(?:\s+as\s+([\w.-]+))?.*$""",
        RegexOption.IGNORE_CASE,
    )
    private val SEQ_MSG_REGEX = Regex(
        """^("[^"]+"|[\w.:-]+?)\s*(<?-{1,2}>{1,2}|<{1,2}-{1,2})\s*("[^"]+"|[\w.:-]+)(?:\s*:\s*(.*))?$""",
    )
    private val CLASSIFIER_HEADER_REGEX = Regex(
        """^(abstract\s+class|abstract|class|interface|enum|entity|actor|usecase|component|node|database)\s+(?:"([^"]+)"|([\w.:-]+))(?:\s+as\s+([\w.-]+))?(?:\s*<<\s*([^>]+?)\s*>>)?\s*(\{?)$""",
        RegexOption.IGNORE_CASE,
    )
    private val INLINE_MEMBER_REGEX = Regex("""^("[^"]+"|[\w.-]+)\s*:\s*(.+)$""")
    private val REL_LINE_REGEX = Regex(
        """^("[^"]+"|[\w.-]+)(?:\s+"([^"]*)")?\s+([<|.*o}{=-]+-[<|.*o}{=>-]*|[<|.*o]+?\.\.[<|.*o>]*)\s+(?:"([^"]*)"\s+)?("[^"]+"|[\w.-]+)(?:\s*:\s*(.*))?$""",
    )
    private val REL_ARROW_TOKENS = listOf("<|--", "--|>", "<|..", "..|>", "*--", "--*", "o--", "--o", "..>", "<..", "-->", "<--", "||--", "}o--", "}|--")
}
