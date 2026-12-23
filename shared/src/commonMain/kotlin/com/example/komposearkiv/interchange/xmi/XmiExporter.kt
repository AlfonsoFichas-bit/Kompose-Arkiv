package com.example.komposearkiv.interchange.xmi

import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.interchange.ExportableModelSlice
import com.example.komposearkiv.interchange.xmi.SafeXmlParser.xmlEscape

/**
 * OMG XMI 2.5.1 / UML 2.5.1 serializer with `<xmi:Extension extender="Kompose-Arkiv">` layout preservation.
 */
internal object XmiExporter {

    fun export(slice: ExportableModelSlice): String {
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

    private fun elementXmiId(el: EaElement): String = "EAID_EL_${el.objectId}"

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

    private fun mapConnectorToUmlMetaType(connectorType: String): String = when (connectorType) {
        "Realisation", "Realization" -> "uml:Realization"
        "Dependency", "Include", "Extend" -> "uml:Dependency"
        "Abstraction" -> "uml:Abstraction"
        else -> "uml:Association"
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
}
