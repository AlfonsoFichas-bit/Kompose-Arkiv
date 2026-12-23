package com.example.komposearkiv.interchange.plantuml

import com.example.komposearkiv.interchange.ParsedAttributeSpec
import com.example.komposearkiv.interchange.ParsedConnectorSpec
import com.example.komposearkiv.interchange.ParsedElementSpec
import com.example.komposearkiv.interchange.ParsedInterchangeModel
import com.example.komposearkiv.interchange.ParsedOperationSpec

/**
 * PlantUML (`@startuml ... @enduml`) importer for Sequence, Class/Component/UseCase, and Physical ERD diagrams.
 */
internal object PlantUmlImporter {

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

    fun parse(content: String): ParsedInterchangeModel {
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
                PlantUmlMemberAndRelationParser.parseMemberLine(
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
            if (inlineMember != null && !PlantUmlMemberAndRelationParser.containsRelationshipArrow(line)) {
                val targetId = inlineMember.groupValues[1].trim().trim('"')
                val memberText = inlineMember.groupValues[2].trim()
                val builder = builders.getOrPut(targetId) {
                    MutableElementBuilder(externalId = targetId, name = targetId, objectType = "Class")
                }
                PlantUmlMemberAndRelationParser.parseMemberLine(
                    rawLine = memberText,
                    attributes = builder.attributes,
                    operations = builder.operations,
                    isEnum = builder.objectType == "Enumeration",
                )
                continue
            }

            // Relationship line
            PlantUmlMemberAndRelationParser.parseRelationshipLine(line)?.let { rel ->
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
}
