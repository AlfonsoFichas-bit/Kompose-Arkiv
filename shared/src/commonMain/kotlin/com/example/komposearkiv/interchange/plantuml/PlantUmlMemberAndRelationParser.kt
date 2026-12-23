package com.example.komposearkiv.interchange.plantuml

import com.example.komposearkiv.interchange.ParsedAttributeSpec
import com.example.komposearkiv.interchange.ParsedConnectorSpec
import com.example.komposearkiv.interchange.ParsedOperationSpec
import com.example.komposearkiv.interchange.ParsedParamSpec

/**
 * Parses PlantUML classifier member lines (attributes, enum literals, operations) and
 * relationship arrows (UML 2.5 associations/inheritances & Crow's Foot ER notation).
 */
internal object PlantUmlMemberAndRelationParser {

    private val STEREOTYPE_TAG_REGEX = Regex("<<\\s*([^>]+?)\\s*>>")
    private val REL_LINE_REGEX = Regex(
        """^("[^"]+"|[\w.-]+)(?:\s+"([^"]*)")?\s+([<|.*o}{=-]+-[<|.*o}{=>-]*|[<|.*o]+?\.\.[<|.*o>]*)\s+(?:"([^"]*)"\s+)?("[^"]+"|[\w.-]+)(?:\s*:\s*(.*))?$""",
    )
    private val REL_ARROW_TOKENS = listOf(
        "<|--", "--|>", "<|..", "..|>", "*--", "--*", "o--", "--o",
        "..>", "<..", "-->", "<--", "||--", "}o--", "}|--",
    )

    fun containsRelationshipArrow(line: String): Boolean =
        REL_ARROW_TOKENS.any { line.contains(it) }

    fun parseMemberLine(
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

    fun parseRelationshipLine(line: String): ParsedConnectorSpec? {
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
}
