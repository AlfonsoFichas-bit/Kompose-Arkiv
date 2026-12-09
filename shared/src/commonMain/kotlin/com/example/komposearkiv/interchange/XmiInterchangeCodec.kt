package com.example.komposearkiv.interchange

import com.example.komposearkiv.core.model.EaElement

/**
 * Pure-Kotlin OMG XMI 2.5 / UML 2.5 serializer and XXE-safe XML importer.
 *
 * Security note: Uses an in-memory character scanner that strips `<!DOCTYPE ...>` and `<!ENTITY ...>`
 * declarations without external entity resolution or network/filesystem access.
 */
object XmiInterchangeCodec : InterchangeCodec {

    override val format: InterchangeFormat = InterchangeFormat.XMI_2_5

    override fun export(slice: ExportableModelSlice): String {
        val sb = StringBuilder(4096)
        val pkgXmiId = "EAID_PKG_${slice.rootPackage.packageId}"
        val modelName = xmlEscape(slice.modelName.ifBlank { slice.rootPackage.name })
        val pkgName = xmlEscape(slice.rootPackage.name.ifBlank { "Model" })

        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine(
            """<xmi:XMI xmi:version="2.5.1" xmlns:xmi="http://www.omg.org/spec/XMI/20131001" """ +
                """xmlns:uml="http://www.omg.org/spec/UML/20131001" """ +
                """xmlns:arkiv="http://kompose-arkiv.org/xmi/ext/1.0">""",
        )
        sb.appendLine("""  <xmi:Documentation exporter="Kompose-Arkiv" exporterVersion="2.0"/>""")
        sb.appendLine("""  <uml:Model xmi:type="uml:Model" xmi:id="EAID_MODEL_ROOT" name="$modelName">""")
        sb.appendLine("""    <packagedElement xmi:type="uml:Package" xmi:id="$pkgXmiId" name="$pkgName">""")

        val elemIds = slice.elements.map { it.objectId }.toSet()
        val generalizationsBySrc = slice.connectors
            .filter { it.connectorType == "Generalization" && it.startObjectId in elemIds && it.endObjectId in elemIds }
            .groupBy { it.startObjectId }

        for (el in slice.elements) {
            val elXmiId = elementXmiId(el)
            val umlType = mapObjectTypeToUmlMetaType(el.objectType)
            val vis = el.scope.lowercase().ifBlank { "public" }
            sb.append("""      <packagedElement xmi:type="$umlType" xmi:id="$elXmiId" name="${xmlEscape(el.name)}" visibility="$vis"""")
            if (el.isAbstract) sb.append(""" isAbstract="true"""")
            sb.append(""" arkiv:objectType="${xmlEscape(el.objectType)}"""")
            if (el.stereotype.isNotBlank()) sb.append(""" arkiv:stereotype="${xmlEscape(el.stereotype)}"""")
            if (el.alias.isNotBlank()) sb.append(""" arkiv:alias="${xmlEscape(el.alias)}"""")
            sb.appendLine(">")

            if (el.note.isNotBlank()) {
                sb.appendLine("""        <ownedComment xmi:type="uml:Comment" xmi:id="${elXmiId}_NOTE">""")
                sb.appendLine("""          <body>${xmlEscape(el.note)}</body>""")
                sb.appendLine("""        </ownedComment>""")
            }

            if (el.objectType == "Enumeration") {
                slice.attributesByObjectId[el.objectId].orEmpty().forEachIndexed { idx, attr ->
                    sb.appendLine(
                        """        <ownedLiteral xmi:type="uml:EnumerationLiteral" xmi:id="${elXmiId}_LIT_$idx" name="${xmlEscape(attr.name)}"/>""",
                    )
                }
            } else {
                slice.attributesByObjectId[el.objectId].orEmpty().forEachIndexed { idx, attr ->
                    val attrVis = attr.scope.lowercase().ifBlank { "private" }
                    sb.append(
                        """        <ownedAttribute xmi:type="uml:Property" xmi:id="${elXmiId}_ATTR_${attr.id.takeIf { it > 0 } ?: idx}" """ +
                            """name="${xmlEscape(attr.name)}" visibility="$attrVis" arkiv:typeName="${xmlEscape(attr.type)}"""",
                    )
                    if (attr.stereotype.isNotBlank()) sb.append(""" arkiv:stereotype="${xmlEscape(attr.stereotype)}"""")
                    if (attr.isStatic) sb.append(""" isStatic="true"""")
                    if (attr.defaultValue.isNotBlank()) {
                        sb.appendLine(">")
                        sb.appendLine(
                            """          <defaultValue xmi:type="uml:LiteralString" value="${xmlEscape(attr.defaultValue)}"/>""",
                        )
                        sb.appendLine("""        </ownedAttribute>""")
                    } else {
                        sb.appendLine("/>")
                    }
                }
            }

            slice.operationsByObjectId[el.objectId].orEmpty().forEachIndexed { idx, op ->
                val opId = "${elXmiId}_OP_${op.operationId.takeIf { it > 0 } ?: idx}"
                val opVis = op.scope.lowercase().ifBlank { "public" }
                sb.append(
                    """        <ownedOperation xmi:type="uml:Operation" xmi:id="$opId" name="${xmlEscape(op.name)}" """ +
                        """visibility="$opVis" arkiv:returnType="${xmlEscape(op.returnType)}"""",
                )
                if (op.isAbstract) sb.append(""" isAbstract="true"""")
                if (op.isStatic) sb.append(""" isStatic="true"""")
                if (op.stereotype.isNotBlank()) sb.append(""" arkiv:stereotype="${xmlEscape(op.stereotype)}"""")
                sb.appendLine(">")
                if (op.returnType.isNotBlank() && !op.returnType.equals("void", ignoreCase = true)) {
                    sb.appendLine(
                        """          <ownedParameter xmi:type="uml:Parameter" xmi:id="${opId}_RET" name="return" direction="return" arkiv:typeName="${xmlEscape(op.returnType)}"/>""",
                    )
                }
                op.params.forEachIndexed { pIdx, p ->
                    sb.appendLine(
                        """          <ownedParameter xmi:type="uml:Parameter" xmi:id="${opId}_P_$pIdx" name="${xmlEscape(p.name)}" direction="${xmlEscape(p.kind.ifBlank { "in" })}" arkiv:typeName="${xmlEscape(p.type)}"/>""",
                    )
                }
                sb.appendLine("""        </ownedOperation>""")
            }

            generalizationsBySrc[el.objectId].orEmpty().forEach { gen ->
                val targetEl = slice.elements.firstOrNull { it.objectId == gen.endObjectId }
                if (targetEl != null) {
                    sb.appendLine(
                        """        <generalization xmi:type="uml:Generalization" xmi:id="EAID_CONN_${gen.connectorId}" general="${elementXmiId(targetEl)}"/>""",
                    )
                }
            }

            sb.appendLine("""      </packagedElement>""")
        }

        val elemById = slice.elements.associateBy { it.objectId }
        for (conn in slice.connectors) {
            if (conn.connectorType == "Generalization") continue
            val srcEl = elemById[conn.startObjectId] ?: continue
            val dstEl = elemById[conn.endObjectId] ?: continue
            val connXmiId = "EAID_CONN_${conn.connectorId}"
            val srcId = elementXmiId(srcEl)
            val dstId = elementXmiId(dstEl)
            val umlRelType = mapConnectorToUmlMetaType(conn.connectorType)
            if (umlRelType == "uml:Dependency" || umlRelType == "uml:Realization" || umlRelType == "uml:Abstraction") {
                sb.appendLine(
                    """      <packagedElement xmi:type="$umlRelType" xmi:id="$connXmiId" name="${xmlEscape(conn.name)}" """ +
                        """client="$srcId" supplier="$dstId" arkiv:connectorType="${xmlEscape(conn.connectorType)}" """ +
                        """arkiv:stereotype="${xmlEscape(conn.stereotype)}"/>""",
                )
            } else {
                sb.appendLine(
                    """      <packagedElement xmi:type="uml:Association" xmi:id="$connXmiId" name="${xmlEscape(conn.name)}" """ +
                        """memberEnd="${connXmiId}_SRC ${connXmiId}_DST" arkiv:connectorType="${xmlEscape(conn.connectorType)}" """ +
                        """arkiv:stereotype="${xmlEscape(conn.stereotype)}">""",
                )
                sb.appendLine(
                    """        <ownedEnd xmi:type="uml:Property" xmi:id="${connXmiId}_SRC" name="${xmlEscape(conn.sourceRole)}" type="$srcId" arkiv:cardinality="${xmlEscape(conn.sourceCard)}"/>""",
                )
                sb.appendLine(
                    """        <ownedEnd xmi:type="uml:Property" xmi:id="${connXmiId}_DST" name="${xmlEscape(conn.destRole)}" type="$dstId" arkiv:cardinality="${xmlEscape(conn.destCard)}"/>""",
                )
                sb.appendLine("""      </packagedElement>""")
            }
        }

        sb.appendLine("""    </packagedElement>""")
        sb.appendLine("""  </uml:Model>""")

        val diagName = xmlEscape(slice.diagram?.name ?: "${slice.rootPackage.name} Diagram")
        val diagType = xmlEscape(slice.diagram?.diagramType ?: inferDiagramTypeFromElements(slice.elements))
        val cx = slice.diagram?.cx ?: 1200
        val cy = slice.diagram?.cy ?: 900
        sb.appendLine("""  <xmi:Extension extender="Kompose-Arkiv" extenderID="2.0">""")
        sb.appendLine("""    <diagram name="$diagName" diagramType="$diagType" cx="$cx" cy="$cy">""")
        for (el in slice.elements) {
            val pl = slice.placementsByObjectId[el.objectId]
            val idRef = elementXmiId(el)
            sb.append("""      <element xmi:idref="$idRef" objectType="${xmlEscape(el.objectType)}" stereotype="${xmlEscape(el.stereotype)}"""")
            if (el.backcolor != -1) sb.append(""" backcolor="${el.backcolor}"""")
            if (el.bordercolor != -1) sb.append(""" bordercolor="${el.bordercolor}"""")
            if (el.fontcolor != -1) sb.append(""" fontcolor="${el.fontcolor}"""")
            if (pl != null) {
                sb.append(
                    """ left="${pl.rectLeft}" top="${pl.rectTop}" right="${pl.rectRight}" bottom="${pl.rectBottom}" seq="${pl.sequence}"""",
                )
            }
            sb.appendLine("/>")
        }
        for (conn in slice.connectors) {
            val srcEl = elemById[conn.startObjectId] ?: continue
            val dstEl = elemById[conn.endObjectId] ?: continue
            sb.append(
                """      <connector xmi:idref="EAID_CONN_${conn.connectorId}" connectorType="${xmlEscape(conn.connectorType)}" """ +
                    """source="${elementXmiId(srcEl)}" target="${elementXmiId(dstEl)}" name="${xmlEscape(conn.name)}" """ +
                    """stereotype="${xmlEscape(conn.stereotype)}" sourceCard="${xmlEscape(conn.sourceCard)}" destCard="${xmlEscape(conn.destCard)}" """ +
                    """sourceRole="${xmlEscape(conn.sourceRole)}" destRole="${xmlEscape(conn.destRole)}" """ +
                    """seqNo="${conn.seqNo}" ptStartY="${conn.ptStartY}" ptEndY="${conn.ptEndY}"/>""",
            )
            sb.appendLine()
        }
        sb.appendLine("""    </diagram>""")
        sb.appendLine("""  </xmi:Extension>""")
        sb.appendLine("""</xmi:XMI>""")
        return sb.toString()
    }

    override fun parse(content: String): ParsedInterchangeModel {
        val roots = parseSafeXml(content)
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

    private fun elementXmiId(el: EaElement): String =
        "EAID_EL_${el.objectId}"

    private fun mapObjectTypeToUmlMetaType(objectType: String): String = when (objectType) {
        "Interface" -> "uml:Interface"
        "Enumeration" -> "uml:Enumeration"
        "DataType" -> "uml:DataType"
        "Actor" -> "uml:Actor"
        "UseCase" -> "uml:UseCase"
        "Component" -> "uml:Component"
        "Node" -> "uml:Node"
        "Device" -> "uml:Device"
        "Artifact" -> "uml:Artifact"
        "Activity", "Action" -> "uml:Activity"
        "State", "StateNode" -> "uml:State"
        "Lifeline" -> "uml:Lifeline"
        "Package" -> "uml:Package"
        else -> "uml:Class"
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

    private fun mapConnectorToUmlMetaType(connectorType: String): String = when (connectorType) {
        "Realisation", "Realization" -> "uml:Realization"
        "Dependency", "Include", "Extend" -> "uml:Dependency"
        "Abstraction" -> "uml:Abstraction"
        else -> "uml:Association"
    }

    private fun isClassifierXmiType(xmiType: String): Boolean {
        val clean = xmiType.substringAfter(':')
        return clean in UML2_CLASSIFIER_TYPES
    }

    private fun isRelationshipNode(localName: String, xmiType: String): Boolean {
        val clean = xmiType.substringAfter(':')
        return clean in UML2_RELATIONSHIP_TYPES || localName in EA_UML1_RELATIONSHIP_TAGS
    }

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

    private fun inferDiagramTypeFromElements(elements: List<EaElement>): String {
        val types = elements.map { it.objectType }.toSet()
        return when {
            "ChenEntity" in types || "ChenRelationship" in types -> "Chen ER"
            "Table" in types -> "Data Modeling"
            "Lifeline" in types -> "Sequence"
            "UseCase" in types -> "Use Case"
            else -> "Logical"
        }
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

    private fun xmlEscape(value: String): String {
        if (value.isEmpty()) return ""
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun xmlUnescape(raw: String): String {
        if (!raw.contains('&')) return raw
        return raw
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
    }

    private class SafeXmlNode(
        val tagName: String,
        val attributes: Map<String, String>,
        val children: MutableList<SafeXmlNode> = mutableListOf(),
        var text: String = "",
    ) {
        val localName: String = tagName.substringAfter(':')
        fun attr(name: String): String = attributes[name].orEmpty()
    }

    /**
     * Lightweight pure-Kotlin XML parser that skips XML declarations, comments, CDATA,
     * and strictly ignores `<!DOCTYPE ...>` / `<!ENTITY ...>` blocks (zero XXE attack surface).
     */
    private fun parseSafeXml(xml: String): List<SafeXmlNode> {
        val roots = mutableListOf<SafeXmlNode>()
        val stack = ArrayDeque<SafeXmlNode>()
        var i = 0
        val n = xml.length

        while (i < n) {
            val lt = xml.indexOf('<', i)
            if (lt < 0) {
                if (stack.isNotEmpty()) {
                    stack.last().text += xmlUnescape(xml.substring(i))
                }
                break
            }
            if (lt > i && stack.isNotEmpty()) {
                val chunk = xml.substring(i, lt)
                if (chunk.isNotBlank()) {
                    stack.last().text += xmlUnescape(chunk)
                }
            }

            if (xml.startsWith("<!--", lt)) {
                val endComment = xml.indexOf("-->", lt + 4)
                i = if (endComment < 0) n else endComment + 3
                continue
            }
            if (xml.startsWith("<![CDATA[", lt)) {
                val endCdata = xml.indexOf("]]>", lt + 9)
                val body = if (endCdata < 0) xml.substring(lt + 9) else xml.substring(lt + 9, endCdata)
                if (stack.isNotEmpty()) stack.last().text += body
                i = if (endCdata < 0) n else endCdata + 3
                continue
            }
            if (xml.startsWith("<?", lt)) {
                val endPi = xml.indexOf("?>", lt + 2)
                i = if (endPi < 0) n else endPi + 2
                continue
            }
            if (xml.startsWith("<!", lt)) {
                // Safely skip <!DOCTYPE ...> (including internal subset [...]) without evaluating entities
                var cursor = lt + 2
                var bracketDepth = 0
                while (cursor < n) {
                    val c = xml[cursor]
                    if (c == '[') bracketDepth++
                    else if (c == ']' && bracketDepth > 0) bracketDepth--
                    else if (c == '>' && bracketDepth == 0) {
                        cursor++
                        break
                    }
                    cursor++
                }
                i = cursor
                continue
            }

            // Find closing '>' outside quoted attribute values
            var gt = lt + 1
            var inQuote: Char? = null
            while (gt < n) {
                val c = xml[gt]
                if (inQuote != null) {
                    if (c == inQuote) inQuote = null
                } else if (c == '"' || c == '\'') {
                    inQuote = c
                } else if (c == '>') {
                    break
                }
                gt++
            }
            if (gt >= n) break

            val rawInside = xml.substring(lt + 1, gt).trim()
            i = gt + 1
            if (rawInside.isEmpty()) continue

            if (rawInside.startsWith("/")) {
                val closeTag = rawInside.substring(1).trim()
                val closeLocal = closeTag.substringAfter(':')
                while (stack.isNotEmpty()) {
                    val popped = stack.removeLast()
                    if (popped.tagName == closeTag || popped.localName == closeLocal) break
                }
            } else {
                val selfClosing = rawInside.endsWith("/")
                val cleanBody = if (selfClosing) rawInside.dropLast(1).trim() else rawInside
                val (tagName, attrs) = parseTagHeader(cleanBody)
                if (tagName.isNotEmpty()) {
                    val node = SafeXmlNode(tagName = tagName, attributes = attrs)
                    if (stack.isEmpty()) {
                        roots += node
                    } else {
                        stack.last().children += node
                    }
                    if (!selfClosing) {
                        stack.addLast(node)
                    }
                }
            }
        }
        return roots
    }

    private fun parseTagHeader(header: String): Pair<String, Map<String, String>> {
        var idx = 0
        val len = header.length
        while (idx < len && !header[idx].isWhitespace()) idx++
        val tagName = header.substring(0, idx)
        if (idx >= len) return tagName to emptyMap()

        val attrs = LinkedHashMap<String, String>()
        while (idx < len) {
            while (idx < len && header[idx].isWhitespace()) idx++
            if (idx >= len) break
            val nameStart = idx
            while (idx < len && header[idx] != '=' && !header[idx].isWhitespace()) idx++
            val attrName = header.substring(nameStart, idx)
            while (idx < len && header[idx].isWhitespace()) idx++
            if (idx >= len || header[idx] != '=') continue
            idx++ // skip '='
            while (idx < len && header[idx].isWhitespace()) idx++
            if (idx >= len) break
            val quote = header[idx]
            if (quote == '"' || quote == '\'') {
                idx++
                val valStart = idx
                while (idx < len && header[idx] != quote) idx++
                val rawVal = header.substring(valStart, idx)
                if (idx < len) idx++
                if (attrName.isNotEmpty()) {
                    attrs[attrName] = xmlUnescape(rawVal)
                }
            } else {
                val valStart = idx
                while (idx < len && !header[idx].isWhitespace()) idx++
                val rawVal = header.substring(valStart, idx)
                if (attrName.isNotEmpty()) {
                    attrs[attrName] = xmlUnescape(rawVal)
                }
            }
        }
        return tagName to attrs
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
