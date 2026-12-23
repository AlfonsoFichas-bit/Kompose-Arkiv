package com.example.komposearkiv.interchange.xmi

import com.example.komposearkiv.interchange.ParsedAttributeSpec
import com.example.komposearkiv.interchange.ParsedConnectorSpec
import com.example.komposearkiv.interchange.ParsedElementSpec
import com.example.komposearkiv.interchange.ParsedInterchangeModel
import com.example.komposearkiv.interchange.ParsedOperationSpec
import com.example.komposearkiv.interchange.ParsedParamSpec
import com.example.komposearkiv.interchange.ParsedPlacementSpec

/**
 * OMG XMI 2.x / EA UML 1.x model importer built atop [SafeXmlParser].
 */
internal object XmiImporter {

    fun parse(content: String): ParsedInterchangeModel {
        val roots = SafeXmlParser.parseSafeXml(content)
        val elementsByExtId = LinkedHashMap<String, ParsedElementSpec>()
        val connectors = mutableListOf<ParsedConnectorSpec>()
        val importedConnIds = HashSet<String>()
        var diagramName = "Imported XMI Model"
        var diagramType = ""

        fun walkModelNodes(node: SafeXmlNode) {
            val local = node.localName
            val xmiType = node.attr("xmi:type").ifBlank { node.attr("xsi:type") }

            if (local == "Model" && node.attr("name").isNotBlank() && diagramName == "Imported XMI Model") {
                diagramName = node.attr("name")
            }

            val isElementTag = (local == "packagedElement" && isClassifierXmiType(xmiType)) ||
                (node.tagName.startsWith("UML:", ignoreCase = true) && local in EA_UML1_CLASSIFIER_TAGS)

            if (isElementTag) {
                val extId = node.attr("xmi:id").ifBlank { "ANON_${elementsByExtId.size + 1}" }
                val rawName = node.attr("name").ifBlank { local }
                val explicitObjType = node.attr("arkiv:objectType")
                val objType = explicitObjType.ifBlank {
                    mapUmlMetaTypeToObjectType(xmiType.ifBlank { local })
                }
                val stereo = node.attr("arkiv:stereotype").ifBlank { node.attr("stereotype") }
                val alias = node.attr("arkiv:alias")
                val vis = normalizeScope(node.attr("visibility"), defaultScope = "Public")
                val isAbs = node.attr("isAbstract").equals("true", ignoreCase = true)

                val commentBody = node.children
                    .firstOrNull { it.localName == "ownedComment" }
                    ?.children
                    ?.firstOrNull { it.localName == "body" }
                    ?.text
                    ?.trim()
                    .orEmpty()

                val attrs = mutableListOf<ParsedAttributeSpec>()
                val ops = mutableListOf<ParsedOperationSpec>()

                for (child in node.children) {
                    when (child.localName) {
                        "ownedAttribute", "Attribute" -> {
                            val aName = child.attr("name").trim()
                            if (aName.isNotEmpty() && child.attr("association").isBlank()) {
                                val aType = resolveXmlTypeName(child, elementsByExtId)
                                val aScope = normalizeScope(child.attr("visibility"), defaultScope = "Private")
                                val aStereo = child.attr("arkiv:stereotype").ifBlank { child.attr("stereotype") }
                                val aStatic = child.attr("isStatic").equals("true", ignoreCase = true)
                                val defVal = child.children
                                    .firstOrNull { it.localName == "defaultValue" }
                                    ?.attr("value")
                                    .orEmpty()
                                attrs += ParsedAttributeSpec(
                                    name = aName,
                                    type = aType,
                                    scope = aScope,
                                    stereotype = aStereo,
                                    defaultValue = defVal,
                                    isStatic = aStatic,
                                )
                            }
                        }
                        "ownedLiteral" -> {
                            val litName = child.attr("name").trim()
                            if (litName.isNotEmpty()) {
                                attrs += ParsedAttributeSpec(
                                    name = litName,
                                    type = "",
                                    scope = "Public",
                                    stereotype = "enum",
                                )
                            }
                        }
                        "ownedOperation", "Operation" -> {
                            val opName = child.attr("name").trim()
                            if (opName.isNotEmpty()) {
                                var retType = child.attr("arkiv:returnType").ifBlank { child.attr("type") }
                                val params = mutableListOf<ParsedParamSpec>()
                                for (pNode in child.children.filter { it.localName == "ownedParameter" || it.localName == "Parameter" }) {
                                    val dir = pNode.attr("direction").ifBlank { pNode.attr("kind") }.ifBlank { "in" }
                                    val pType = resolveXmlTypeName(pNode, elementsByExtId)
                                    if (dir.equals("return", ignoreCase = true)) {
                                        if (retType.isBlank()) retType = pType
                                    } else {
                                        val pName = pNode.attr("name").ifBlank { "arg${params.size + 1}" }
                                        params += ParsedParamSpec(name = pName, type = pType, kind = dir)
                                    }
                                }
                                ops += ParsedOperationSpec(
                                    name = opName,
                                    returnType = retType.ifBlank { "void" },
                                    scope = normalizeScope(child.attr("visibility"), defaultScope = "Public"),
                                    stereotype = child.attr("arkiv:stereotype"),
                                    isAbstract = child.attr("isAbstract").equals("true", ignoreCase = true),
                                    isStatic = child.attr("isStatic").equals("true", ignoreCase = true),
                                    params = params,
                                )
                            }
                        }
                        "generalization", "Generalization" -> {
                            val generalId = child.attr("general").ifBlank { child.attr("parent") }
                            if (generalId.isNotBlank()) {
                                val cid = child.attr("xmi:id")
                                if (cid.isNotBlank()) importedConnIds += cid
                                connectors += ParsedConnectorSpec(
                                    sourceExternalId = extId,
                                    targetExternalId = generalId,
                                    connectorType = "Generalization",
                                )
                            }
                        }
                        "interfaceRealization" -> {
                            val supplier = child.attr("supplier").ifBlank { child.attr("contract") }
                            if (supplier.isNotBlank()) {
                                val cid = child.attr("xmi:id")
                                if (cid.isNotBlank()) importedConnIds += cid
                                connectors += ParsedConnectorSpec(
                                    sourceExternalId = extId,
                                    targetExternalId = supplier,
                                    connectorType = "Realisation",
                                )
                            }
                        }
                    }
                }

                elementsByExtId[extId] = ParsedElementSpec(
                    externalId = extId,
                    name = rawName,
                    objectType = objType,
                    stereotype = stereo,
                    alias = alias,
                    note = commentBody,
                    scope = vis,
                    isAbstract = isAbs,
                    attributes = attrs,
                    operations = ops,
                )
            } else if (isRelationshipNode(local, xmiType)) {
                parseUmlRelationshipNode(node, xmiType, local)?.let { (cid, spec) ->
                    if (cid.isNotBlank()) importedConnIds += cid
                    connectors += spec
                }
            }

            // Recurse into packages / models / namespaces (but skip extension blocks handled separately)
            if (local != "Extension") {
                node.children.forEach(::walkModelNodes)
            }
        }

        roots.forEach(::walkModelNodes)

        // Apply Kompose-Arkiv <xmi:Extension> metadata (exact EA types, colors, coordinates, & diagram connectors)
        fun walkExtensions(node: SafeXmlNode) {
            if (node.localName == "Extension") {
                val diagNode = node.children.firstOrNull { it.localName == "diagram" }
                if (diagNode != null) {
                    diagNode.attr("name").takeIf { it.isNotBlank() }?.let { diagramName = it }
                    diagNode.attr("diagramType").takeIf { it.isNotBlank() }?.let { diagramType = it }
                    for (child in diagNode.children) {
                        when (child.localName) {
                            "element" -> {
                                val idRef = child.attr("xmi:idref")
                                val existing = elementsByExtId[idRef] ?: continue
                                val left = child.attr("left").toIntOrNull()
                                val top = child.attr("top").toIntOrNull()
                                val right = child.attr("right").toIntOrNull()
                                val bottom = child.attr("bottom").toIntOrNull()
                                val placement = if (left != null && top != null && right != null && bottom != null) {
                                    ParsedPlacementSpec(
                                        left = left,
                                        top = top,
                                        right = right,
                                        bottom = bottom,
                                        sequence = child.attr("seq").toIntOrNull() ?: 0,
                                    )
                                } else {
                                    existing.placement
                                }
                                elementsByExtId[idRef] = existing.copy(
                                    objectType = child.attr("objectType").ifBlank { existing.objectType },
                                    stereotype = child.attr("stereotype").ifBlank { existing.stereotype },
                                    backcolor = child.attr("backcolor").toIntOrNull() ?: existing.backcolor,
                                    bordercolor = child.attr("bordercolor").toIntOrNull() ?: existing.bordercolor,
                                    fontcolor = child.attr("fontcolor").toIntOrNull() ?: existing.fontcolor,
                                    placement = placement,
                                )
                            }
                            "connector" -> {
                                val idRef = child.attr("xmi:idref")
                                val src = child.attr("source")
                                val dst = child.attr("target")
                                if (src.isNotBlank() && dst.isNotBlank()) {
                                    val extSpec = ParsedConnectorSpec(
                                        sourceExternalId = src,
                                        targetExternalId = dst,
                                        connectorType = child.attr("connectorType").ifBlank { "Association" },
                                        name = child.attr("name"),
                                        stereotype = child.attr("stereotype"),
                                        sourceCard = child.attr("sourceCard"),
                                        destCard = child.attr("destCard"),
                                        sourceRole = child.attr("sourceRole"),
                                        destRole = child.attr("destRole"),
                                        seqNo = child.attr("seqNo").toIntOrNull() ?: 0,
                                        ptStartY = child.attr("ptStartY").toIntOrNull() ?: 0,
                                        ptEndY = child.attr("ptEndY").toIntOrNull() ?: 0,
                                    )
                                    if (idRef.isNotBlank() && idRef in importedConnIds) {
                                        val idx = connectors.indexOfFirst {
                                            it.sourceExternalId == src && it.targetExternalId == dst
                                        }
                                        if (idx >= 0) connectors[idx] = extSpec
                                    } else {
                                        if (idRef.isNotBlank()) importedConnIds += idRef
                                        connectors += extSpec
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                node.children.forEach(::walkExtensions)
            }
        }
        roots.forEach(::walkExtensions)

        val resolvedType = diagramType.ifBlank {
            inferParsedDiagramType(elementsByExtId.values.toList(), connectors)
        }
        return ParsedInterchangeModel(
            diagramName = diagramName,
            diagramType = resolvedType,
            elements = elementsByExtId.values.toList(),
            connectors = connectors,
        )
    }

    private fun mapUmlMetaTypeToObjectType(metaType: String): String {
        val clean = metaType.substringAfter(':')
        return when (clean) {
            "Interface" -> "Interface"
            "Enumeration" -> "Enumeration"
            "DataType", "PrimitiveType" -> "DataType"
            "Actor" -> "Actor"
            "UseCase" -> "UseCase"
            "Component" -> "Component"
            "Node" -> "Node"
            "Device" -> "Device"
            "Artifact" -> "Artifact"
            "Activity", "OpaqueAction", "CallBehaviorAction" -> "Action"
            "State", "StateMachine" -> "State"
            "Lifeline" -> "Lifeline"
            else -> "Class"
        }
    }

    private fun isClassifierXmiType(xmiType: String): Boolean =
        xmiType.substringAfter(':') in UML2_CLASSIFIER_TYPES

    private fun isRelationshipNode(localName: String, xmiType: String): Boolean =
        xmiType.substringAfter(':') in UML2_RELATIONSHIP_TYPES || localName in EA_UML1_RELATIONSHIP_TAGS

    private fun parseUmlRelationshipNode(
        node: SafeXmlNode,
        xmiType: String,
        localName: String,
    ): Pair<String, ParsedConnectorSpec>? {
        val cid = node.attr("xmi:id")
        val cleanMeta = xmiType.substringAfter(':').ifBlank { localName }
        val explicitConnType = node.attr("arkiv:connectorType")
        val name = node.attr("name")
        val stereo = node.attr("arkiv:stereotype").ifBlank { node.attr("stereotype") }

        if (cleanMeta in setOf("Dependency", "Realization", "InterfaceRealization", "Abstraction", "Usage")) {
            val src = node.attr("client")
            val dst = node.attr("supplier").ifBlank { node.attr("contract") }
            if (src.isBlank() || dst.isBlank()) return null
            val cType = explicitConnType.ifBlank {
                when (cleanMeta) {
                    "Realization", "InterfaceRealization" -> "Realisation"
                    "Abstraction" -> "Abstraction"
                    else -> "Dependency"
                }
            }
            return cid to ParsedConnectorSpec(
                sourceExternalId = src,
                targetExternalId = dst,
                connectorType = cType,
                name = name,
                stereotype = stereo,
            )
        }

        if (cleanMeta == "Generalization") {
            val src = node.attr("child").ifBlank { node.attr("specific") }
            val dst = node.attr("parent").ifBlank { node.attr("general") }
            if (src.isBlank() || dst.isBlank()) return null
            return cid to ParsedConnectorSpec(
                sourceExternalId = src,
                targetExternalId = dst,
                connectorType = "Generalization",
                name = name,
            )
        }

        // Association (UML 2 ownedEnd or UML 1.x Association.connection / AssociationEnd)
        val ends = node.children.filter { it.localName == "ownedEnd" || it.localName == "AssociationEnd" } +
            node.children.filter { it.localName == "Association.connection" }
                .flatMap { it.children.filter { e -> e.localName == "AssociationEnd" } }
        if (ends.size >= 2) {
            val e0 = ends[0]
            val e1 = ends[1]
            val src = e0.attr("type").ifBlank { e0.attr("participant") }
            val dst = e1.attr("type").ifBlank { e1.attr("participant") }
            if (src.isNotBlank() && dst.isNotBlank()) {
                val agg0 = e0.attr("aggregation")
                val agg1 = e1.attr("aggregation")
                val inferredType = explicitConnType.ifBlank {
                    when {
                        agg0.equals("composite", true) || agg1.equals("composite", true) -> "Composition"
                        agg0.equals("shared", true) || agg1.equals("shared", true) -> "Aggregation"
                        else -> "Association"
                    }
                }
                return cid to ParsedConnectorSpec(
                    sourceExternalId = src,
                    targetExternalId = dst,
                    connectorType = inferredType,
                    name = name,
                    stereotype = stereo,
                    sourceRole = e0.attr("name"),
                    destRole = e1.attr("name"),
                    sourceCard = e0.attr("arkiv:cardinality"),
                    destCard = e1.attr("arkiv:cardinality"),
                )
            }
        }
        return null
    }

    private fun resolveXmlTypeName(
        node: SafeXmlNode,
        knownElements: Map<String, ParsedElementSpec>,
    ): String {
        node.attr("arkiv:typeName").takeIf { it.isNotBlank() }?.let { return it }
        val directType = node.attr("type")
        if (directType.isNotBlank()) {
            knownElements[directType]?.name?.let { return it }
            if (!directType.startsWith("EAID_")) return directType
        }
        val typeChild = node.children.firstOrNull { it.localName == "type" }
        val href = typeChild?.attr("href").orEmpty()
        if (href.contains('#')) {
            return href.substringAfterLast('#').ifBlank { "String" }
        }
        val idRef = typeChild?.attr("xmi:idref").orEmpty()
        if (idRef.isNotBlank()) {
            knownElements[idRef]?.name?.let { return it }
        }
        return "String"
    }

    private fun normalizeScope(raw: String, defaultScope: String): String = when (raw.trim().lowercase()) {
        "public", "+" -> "Public"
        "private", "-" -> "Private"
        "protected", "#" -> "Protected"
        "package", "~" -> "Package"
        else -> defaultScope
    }

    private fun inferParsedDiagramType(
        elements: List<ParsedElementSpec>,
        connectors: List<ParsedConnectorSpec>,
    ): String {
        val types = elements.map { it.objectType }.toSet()
        val connTypes = connectors.map { it.connectorType }.toSet()
        return when {
            "ChenEntity" in types || "ChenRelationship" in types -> "Chen ER"
            "Table" in types || connTypes.any { it.startsWith("ER") } -> "Data Modeling"
            "Lifeline" in types || "Sequence" in connTypes -> "Sequence"
            "UseCase" in types -> "Use Case"
            else -> "Logical"
        }
    }

    private val UML2_CLASSIFIER_TYPES = setOf(
        "Class",
        "Interface",
        "Enumeration",
        "DataType",
        "PrimitiveType",
        "Actor",
        "UseCase",
        "Component",
        "Node",
        "Device",
        "Artifact",
        "Activity",
        "State",
        "StateMachine",
        "Lifeline",
    )

    private val UML2_RELATIONSHIP_TYPES = setOf(
        "Association",
        "Dependency",
        "Realization",
        "InterfaceRealization",
        "Abstraction",
        "Usage",
        "Generalization",
    )

    private val EA_UML1_CLASSIFIER_TAGS = setOf(
        "Class",
        "Interface",
        "Actor",
        "UseCase",
        "Component",
        "Node",
        "DataType",
        "Enumeration",
    )

    private val EA_UML1_RELATIONSHIP_TAGS = setOf(
        "Association",
        "Generalization",
        "Dependency",
    )
}
