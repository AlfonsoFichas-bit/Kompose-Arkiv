package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.ConnectorTypeInfo
import com.example.komposearkiv.core.model.DiagramTypeInfo
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaReferenceCatalog
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.core.model.EaXRef
import com.example.komposearkiv.core.model.ObjectTypeInfo
import com.example.komposearkiv.core.model.PackageTreeNode
import java.io.Closeable
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.sql.Statement
import java.util.UUID

/**
 * Simple SQLite-backed [ModelRepository] storing UML projects in `.ark` files.
 */
class SqliteModelRepository(val databaseFile: File) : ModelRepository, Closeable {
    private val conn: Connection

    init {
        databaseFile.parentFile?.mkdirs()
        conn = DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
        conn.createStatement().use { st ->
            st.execute("PRAGMA journal_mode=WAL;")
            st.execute("PRAGMA synchronous=NORMAL;")
            EaSchemaSql.createTableStatements.forEach { st.execute(it) }
            EaSchemaSql.createIndexStatements.forEach { st.execute(it) }
            EaSchemaSql.seedReferenceTablesSql().forEach { st.execute(it) }
        }
    }

    override fun close() {
        if (!conn.isClosed) conn.close()
    }

    override fun getObjectTypes(): List<ObjectTypeInfo> = EaReferenceCatalog.objectTypes
    override fun getDiagramTypes(): List<DiagramTypeInfo> = EaReferenceCatalog.diagramTypes
    override fun getConnectorTypes(): List<ConnectorTypeInfo> = EaReferenceCatalog.connectorTypes

    // Packages
    override fun getPackage(packageId: Int): EaPackage? =
        queryOne("SELECT * FROM t_package WHERE Package_ID = ?", { it.setInt(1, packageId) }, ::mapPackage)

    override fun getChildPackages(parentId: Int): List<EaPackage> =
        queryList("SELECT * FROM t_package WHERE Parent_ID = ? ORDER BY TPos, Package_ID", { it.setInt(1, parentId) }, ::mapPackage)

    override fun getAllPackages(): List<EaPackage> =
        queryList("SELECT * FROM t_package ORDER BY TPos, Package_ID", {}, ::mapPackage)

    override fun savePackage(pkg: EaPackage): EaPackage {
        val guid = pkg.eaGuid.ifBlank { newGuid() }
        return if (pkg.packageId > 0 && getPackage(pkg.packageId) != null) {
            conn.prepareStatement(
                "UPDATE t_package SET Parent_ID=?, Name=?, Notes=?, TPos=?, UMLVersion=?, Version=?, ea_guid=? WHERE Package_ID=?",
            ).use { ps ->
                ps.setInt(1, pkg.parentId)
                ps.setString(2, pkg.name)
                ps.setString(3, pkg.notes)
                ps.setInt(4, pkg.tpos)
                ps.setString(5, pkg.umlVersion)
                ps.setString(6, pkg.version)
                ps.setString(7, guid)
                ps.setInt(8, pkg.packageId)
                ps.executeUpdate()
            }
            pkg.copy(eaGuid = guid)
        } else {
            val id = conn.prepareStatement(
                "INSERT INTO t_package (Parent_ID, Name, Notes, TPos, UMLVersion, Version, ea_guid) VALUES (?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, pkg.parentId)
                ps.setString(2, pkg.name)
                ps.setString(3, pkg.notes)
                ps.setInt(4, pkg.tpos)
                ps.setString(5, pkg.umlVersion)
                ps.setString(6, pkg.version)
                ps.setString(7, guid)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            pkg.copy(packageId = id, eaGuid = guid)
        }
    }

    override fun deletePackage(packageId: Int): Boolean {
        if (getPackage(packageId) == null) return false
        getChildPackages(packageId).forEach { deletePackage(it.packageId) }
        getElementsByPackage(packageId).forEach { deleteElement(it.objectId) }
        getDiagramsByPackage(packageId).forEach { deleteDiagram(it.diagramId) }
        return execUpdate("DELETE FROM t_package WHERE Package_ID = ?") { it.setInt(1, packageId) } > 0
    }

    override fun loadPackageTree(rootParentId: Int): List<PackageTreeNode> =
        getChildPackages(rootParentId).map { pkg ->
            PackageTreeNode(
                pkg = pkg,
                children = loadPackageTree(pkg.packageId),
                elements = getElementsByPackage(pkg.packageId),
                diagrams = getDiagramsByPackage(pkg.packageId),
            )
        }

    // Elements
    override fun getElement(objectId: Int): EaElement? =
        queryOne("SELECT * FROM t_object WHERE Object_ID = ?", { it.setInt(1, objectId) }, ::mapElement)

    override fun getElementsByPackage(packageId: Int): List<EaElement> =
        queryList("SELECT * FROM t_object WHERE Package_ID = ? ORDER BY TPos, Object_ID", { it.setInt(1, packageId) }, ::mapElement)

    override fun getAllElements(): List<EaElement> =
        queryList("SELECT * FROM t_object ORDER BY Object_ID", {}, ::mapElement)

    override fun searchElements(query: String): List<EaElement> {
        val q = "%${query.trim()}%"
        return queryList(
            "SELECT * FROM t_object WHERE Name LIKE ? OR Alias LIKE ? OR Stereotype LIKE ? OR Note LIKE ? ORDER BY Name",
            {
                it.setString(1, q)
                it.setString(2, q)
                it.setString(3, q)
                it.setString(4, q)
            },
            ::mapElement,
        )
    }

    override fun saveElement(element: EaElement): EaElement {
        val guid = element.eaGuid.ifBlank { newGuid() }
        return if (element.objectId > 0 && getElement(element.objectId) != null) {
            conn.prepareStatement(
                """
                UPDATE t_object SET Package_ID=?, ParentID=?, Object_Type=?, Name=?, Alias=?, Stereotype=?,
                Note=?, Scope=?, Visibility=?, Abstract=?, Status=?, Backcolor=?, Bordercolor=?, Fontcolor=?,
                BorderWidth=?, TPos=?, ea_guid=? WHERE Object_ID=?
                """.trimIndent(),
            ).use { ps ->
                ps.setInt(1, element.packageId)
                ps.setInt(2, element.parentId)
                ps.setString(3, element.objectType)
                ps.setString(4, element.name)
                ps.setString(5, element.alias)
                ps.setString(6, element.stereotype)
                ps.setString(7, element.note)
                ps.setString(8, element.scope)
                ps.setString(9, element.visibility)
                ps.setString(10, if (element.isAbstract) "1" else "0")
                ps.setString(11, element.status)
                ps.setInt(12, element.backcolor)
                ps.setInt(13, element.bordercolor)
                ps.setInt(14, element.fontcolor)
                ps.setInt(15, element.borderWidth)
                ps.setInt(16, element.tpos)
                ps.setString(17, guid)
                ps.setInt(18, element.objectId)
                ps.executeUpdate()
            }
            element.copy(eaGuid = guid)
        } else {
            val id = conn.prepareStatement(
                """
                INSERT INTO t_object (Package_ID, ParentID, Object_Type, Name, Alias, Stereotype, Note,
                Scope, Visibility, Abstract, Status, Backcolor, Bordercolor, Fontcolor, BorderWidth, TPos, ea_guid)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """.trimIndent(),
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, element.packageId)
                ps.setInt(2, element.parentId)
                ps.setString(3, element.objectType)
                ps.setString(4, element.name)
                ps.setString(5, element.alias)
                ps.setString(6, element.stereotype)
                ps.setString(7, element.note)
                ps.setString(8, element.scope)
                ps.setString(9, element.visibility)
                ps.setString(10, if (element.isAbstract) "1" else "0")
                ps.setString(11, element.status)
                ps.setInt(12, element.backcolor)
                ps.setInt(13, element.bordercolor)
                ps.setInt(14, element.fontcolor)
                ps.setInt(15, element.borderWidth)
                ps.setInt(16, element.tpos)
                ps.setString(17, guid)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            element.copy(objectId = id, eaGuid = guid)
        }
    }

    override fun deleteElement(objectId: Int): Boolean {
        val existing = getElement(objectId) ?: return false
        execUpdate("DELETE FROM t_attribute WHERE Object_ID = ?") { it.setInt(1, objectId) }
        getOperations(objectId).forEach { deleteOperation(it.operationId) }
        getConnectorsForObject(objectId).forEach { deleteConnector(it.connectorId) }
        execUpdate("DELETE FROM t_diagramobjects WHERE Object_ID = ?") { it.setInt(1, objectId) }
        execUpdate("DELETE FROM t_objectproperties WHERE Object_ID = ?") { it.setInt(1, objectId) }
        if (existing.eaGuid.isNotBlank()) {
            execUpdate("DELETE FROM t_xref WHERE Client = ?") { it.setString(1, existing.eaGuid) }
        }
        return execUpdate("DELETE FROM t_object WHERE Object_ID = ?") { it.setInt(1, objectId) } > 0
    }

    // Attributes
    override fun getAttributes(objectId: Int): List<EaAttribute> =
        queryList("SELECT * FROM t_attribute WHERE Object_ID = ? ORDER BY Pos, ID", { it.setInt(1, objectId) }, ::mapAttribute)

    override fun getAllAttributes(): List<EaAttribute> =
        queryList("SELECT * FROM t_attribute ORDER BY ID", {}, ::mapAttribute)

    override fun saveAttribute(attribute: EaAttribute): EaAttribute {
        val guid = attribute.eaGuid.ifBlank { newGuid() }
        return if (attribute.id > 0) {
            execUpdate("UPDATE t_attribute SET Object_ID=?, Name=?, Type=?, Scope=?, Stereotype=?, \"Default\"=?, Pos=?, Notes=?, ea_guid=? WHERE ID=?") { ps ->
                ps.setInt(1, attribute.objectId)
                ps.setString(2, attribute.name)
                ps.setString(3, attribute.type)
                ps.setString(4, attribute.scope)
                ps.setString(5, attribute.stereotype)
                ps.setString(6, attribute.defaultValue)
                ps.setInt(7, attribute.pos)
                ps.setString(8, attribute.notes)
                ps.setString(9, guid)
                ps.setInt(10, attribute.id)
            }
            attribute.copy(eaGuid = guid)
        } else {
            val id = conn.prepareStatement(
                "INSERT INTO t_attribute (Object_ID, Name, Type, Scope, Stereotype, \"Default\", Pos, Notes, ea_guid) VALUES (?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, attribute.objectId)
                ps.setString(2, attribute.name)
                ps.setString(3, attribute.type)
                ps.setString(4, attribute.scope)
                ps.setString(5, attribute.stereotype)
                ps.setString(6, attribute.defaultValue)
                ps.setInt(7, attribute.pos)
                ps.setString(8, attribute.notes)
                ps.setString(9, guid)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            attribute.copy(id = id, eaGuid = guid)
        }
    }

    override fun deleteAttribute(attributeId: Int): Boolean =
        execUpdate("DELETE FROM t_attribute WHERE ID = ?") { it.setInt(1, attributeId) } > 0

    // Operations & Params
    override fun getOperations(objectId: Int): List<EaOperation> =
        queryList("SELECT * FROM t_operation WHERE Object_ID = ? ORDER BY Pos, OperationID", { it.setInt(1, objectId) }, ::mapOperation)
            .map { op -> op.copy(params = getOperationParams(op.operationId)) }

    override fun getAllOperations(): List<EaOperation> =
        queryList("SELECT * FROM t_operation ORDER BY OperationID", {}, ::mapOperation)
            .map { op -> op.copy(params = getOperationParams(op.operationId)) }

    private fun getOperationParams(operationId: Int): List<EaOperationParam> =
        queryList("SELECT * FROM t_operationparams WHERE OperationID = ? ORDER BY Pos", { it.setInt(1, operationId) }) { rs ->
            EaOperationParam(
                operationId = rs.getInt("OperationID"),
                name = rs.getString("Name"),
                type = rs.getString("Type"),
                kind = rs.getString("Kind"),
                defaultValue = rs.getString("Default").orEmpty(),
                pos = rs.getInt("Pos"),
                eaGuid = rs.getString("ea_guid"),
            )
        }

    override fun saveOperation(operation: EaOperation): EaOperation {
        val guid = operation.eaGuid.ifBlank { newGuid() }
        val opId = if (operation.operationId > 0) {
            execUpdate("UPDATE t_operation SET Object_ID=?, Name=?, Type=?, Scope=?, Stereotype=?, Abstract=?, Pos=?, Notes=?, ea_guid=? WHERE OperationID=?") { ps ->
                ps.setInt(1, operation.objectId)
                ps.setString(2, operation.name)
                ps.setString(3, operation.returnType)
                ps.setString(4, operation.scope)
                ps.setString(5, operation.stereotype)
                ps.setString(6, if (operation.isAbstract) "1" else "0")
                ps.setInt(7, operation.pos)
                ps.setString(8, operation.notes)
                ps.setString(9, guid)
                ps.setInt(10, operation.operationId)
            }
            operation.operationId
        } else {
            conn.prepareStatement(
                "INSERT INTO t_operation (Object_ID, Name, Type, Scope, Stereotype, Abstract, Pos, Notes, ea_guid) VALUES (?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, operation.objectId)
                ps.setString(2, operation.name)
                ps.setString(3, operation.returnType)
                ps.setString(4, operation.scope)
                ps.setString(5, operation.stereotype)
                ps.setString(6, if (operation.isAbstract) "1" else "0")
                ps.setInt(7, operation.pos)
                ps.setString(8, operation.notes)
                ps.setString(9, guid)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
        }
        operation.params.forEach { saveOperationParam(it.copy(operationId = opId)) }
        return operation.copy(operationId = opId, eaGuid = guid, params = getOperationParams(opId))
    }

    override fun deleteOperation(operationId: Int): Boolean {
        execUpdate("DELETE FROM t_operationparams WHERE OperationID = ?") { it.setInt(1, operationId) }
        return execUpdate("DELETE FROM t_operation WHERE OperationID = ?") { it.setInt(1, operationId) } > 0
    }

    override fun saveOperationParam(param: EaOperationParam): EaOperationParam {
        val guid = param.eaGuid.ifBlank { newGuid() }
        execUpdate(
            """
            INSERT OR REPLACE INTO t_operationparams (OperationID, Name, Type, Kind, "Default", Pos, ea_guid)
            VALUES (?,?,?,?,?,?,?)
            """.trimIndent(),
        ) { ps ->
            ps.setInt(1, param.operationId)
            ps.setString(2, param.name)
            ps.setString(3, param.type)
            ps.setString(4, param.kind)
            ps.setString(5, param.defaultValue)
            ps.setInt(6, param.pos)
            ps.setString(7, guid)
        }
        return param.copy(eaGuid = guid)
    }

    override fun deleteOperationParam(operationId: Int, name: String): Boolean =
        execUpdate("DELETE FROM t_operationparams WHERE OperationID = ? AND Name = ?") {
            it.setInt(1, operationId)
            it.setString(2, name)
        } > 0

    // Connectors
    override fun getConnector(connectorId: Int): EaConnector? =
        queryOne("SELECT * FROM t_connector WHERE Connector_ID = ?", { it.setInt(1, connectorId) }, ::mapConnector)

    override fun getConnectorsForObject(objectId: Int): List<EaConnector> =
        queryList(
            "SELECT * FROM t_connector WHERE Start_Object_ID = ? OR End_Object_ID = ?",
            {
                it.setInt(1, objectId)
                it.setInt(2, objectId)
            },
            ::mapConnector,
        )

    override fun getAllConnectors(): List<EaConnector> =
        queryList("SELECT * FROM t_connector ORDER BY Connector_ID", {}, ::mapConnector)

    override fun saveConnector(connector: EaConnector): EaConnector {
        val guid = connector.eaGuid.ifBlank { newGuid() }
        return if (connector.connectorId > 0 && getConnector(connector.connectorId) != null) {
            execUpdate(
                """
                UPDATE t_connector SET Connector_Type=?, Name=?, Notes=?, Start_Object_ID=?, End_Object_ID=?,
                DiagramID=?, Direction=?, Stereotype=?, SourceCard=?, DestCard=?, DestIsNavigable=?,
                LineStyle=?, RouteStyle=?, ea_guid=? WHERE Connector_ID=?
                """.trimIndent(),
            ) { ps ->
                ps.setString(1, connector.connectorType)
                ps.setString(2, connector.name)
                ps.setString(3, connector.notes)
                ps.setInt(4, connector.startObjectId)
                ps.setInt(5, connector.endObjectId)
                ps.setInt(6, connector.diagramId)
                ps.setString(7, connector.direction)
                ps.setString(8, connector.stereotype)
                ps.setString(9, connector.sourceCard)
                ps.setString(10, connector.destCard)
                ps.setInt(11, if (connector.destIsNavigable) 1 else 0)
                ps.setInt(12, connector.lineStyle)
                ps.setInt(13, connector.routeStyle)
                ps.setString(14, guid)
                ps.setInt(15, connector.connectorId)
            }
            connector.copy(eaGuid = guid)
        } else {
            val id = conn.prepareStatement(
                """
                INSERT INTO t_connector (Connector_Type, Name, Notes, Start_Object_ID, End_Object_ID,
                DiagramID, Direction, Stereotype, SourceCard, DestCard, DestIsNavigable, LineStyle, RouteStyle, ea_guid)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """.trimIndent(),
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setString(1, connector.connectorType)
                ps.setString(2, connector.name)
                ps.setString(3, connector.notes)
                ps.setInt(4, connector.startObjectId)
                ps.setInt(5, connector.endObjectId)
                ps.setInt(6, connector.diagramId)
                ps.setString(7, connector.direction)
                ps.setString(8, connector.stereotype)
                ps.setString(9, connector.sourceCard)
                ps.setString(10, connector.destCard)
                ps.setInt(11, if (connector.destIsNavigable) 1 else 0)
                ps.setInt(12, connector.lineStyle)
                ps.setInt(13, connector.routeStyle)
                ps.setString(14, guid)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            connector.copy(connectorId = id, eaGuid = guid)
        }
    }

    override fun deleteConnector(connectorId: Int): Boolean {
        execUpdate("DELETE FROM t_diagramlinks WHERE ConnectorID = ?") { it.setInt(1, connectorId) }
        return execUpdate("DELETE FROM t_connector WHERE Connector_ID = ?") { it.setInt(1, connectorId) } > 0
    }

    // Diagrams & Placements
    override fun getDiagram(diagramId: Int): EaDiagram? =
        queryOne("SELECT * FROM t_diagram WHERE Diagram_ID = ?", { it.setInt(1, diagramId) }, ::mapDiagram)

    override fun getDiagramsByPackage(packageId: Int): List<EaDiagram> =
        queryList("SELECT * FROM t_diagram WHERE Package_ID = ? ORDER BY TPos, Diagram_ID", { it.setInt(1, packageId) }, ::mapDiagram)

    override fun getAllDiagrams(): List<EaDiagram> =
        queryList("SELECT * FROM t_diagram ORDER BY Diagram_ID", {}, ::mapDiagram)

    override fun saveDiagram(diagram: EaDiagram): EaDiagram {
        val guid = diagram.eaGuid.ifBlank { newGuid() }
        return if (diagram.diagramId > 0 && getDiagram(diagram.diagramId) != null) {
            execUpdate(
                "UPDATE t_diagram SET Package_ID=?, ParentID=?, Name=?, Diagram_Type=?, cx=?, cy=?, Scale=?, Notes=?, TPos=?, ea_guid=? WHERE Diagram_ID=?",
            ) { ps ->
                ps.setInt(1, diagram.packageId)
                ps.setInt(2, diagram.parentId)
                ps.setString(3, diagram.name)
                ps.setString(4, diagram.diagramType)
                ps.setInt(5, diagram.cx)
                ps.setInt(6, diagram.cy)
                ps.setInt(7, diagram.scale)
                ps.setString(8, diagram.notes)
                ps.setInt(9, diagram.tpos)
                ps.setString(10, guid)
                ps.setInt(11, diagram.diagramId)
            }
            diagram.copy(eaGuid = guid)
        } else {
            val id = conn.prepareStatement(
                "INSERT INTO t_diagram (Package_ID, ParentID, Name, Diagram_Type, cx, cy, Scale, Notes, TPos, ea_guid) VALUES (?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, diagram.packageId)
                ps.setInt(2, diagram.parentId)
                ps.setString(3, diagram.name)
                ps.setString(4, diagram.diagramType)
                ps.setInt(5, diagram.cx)
                ps.setInt(6, diagram.cy)
                ps.setInt(7, diagram.scale)
                ps.setString(8, diagram.notes)
                ps.setInt(9, diagram.tpos)
                ps.setString(10, guid)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            diagram.copy(diagramId = id, eaGuid = guid)
        }
    }

    override fun deleteDiagram(diagramId: Int): Boolean {
        execUpdate("DELETE FROM t_diagramobjects WHERE Diagram_ID = ?") { it.setInt(1, diagramId) }
        execUpdate("DELETE FROM t_diagramlinks WHERE DiagramID = ?") { it.setInt(1, diagramId) }
        return execUpdate("DELETE FROM t_diagram WHERE Diagram_ID = ?") { it.setInt(1, diagramId) } > 0
    }

    override fun getDiagramObjects(diagramId: Int): List<EaDiagramObject> =
        queryList("SELECT * FROM t_diagramobjects WHERE Diagram_ID = ? ORDER BY Sequence, Instance_ID", { it.setInt(1, diagramId) }, ::mapDiagramObject)

    override fun saveDiagramObject(diagramObject: EaDiagramObject): EaDiagramObject {
        val exists = diagramObject.instanceId > 0 &&
            queryOne("SELECT * FROM t_diagramobjects WHERE Instance_ID = ?", { it.setInt(1, diagramObject.instanceId) }, ::mapDiagramObject) != null
        return if (exists) {
            execUpdate(
                "UPDATE t_diagramobjects SET Diagram_ID=?, Object_ID=?, RectLeft=?, RectTop=?, RectRight=?, RectBottom=?, Sequence=?, ObjectStyle=? WHERE Instance_ID=?",
            ) { ps ->
                ps.setInt(1, diagramObject.diagramId)
                ps.setInt(2, diagramObject.objectId)
                ps.setInt(3, diagramObject.rectLeft)
                ps.setInt(4, diagramObject.rectTop)
                ps.setInt(5, diagramObject.rectRight)
                ps.setInt(6, diagramObject.rectBottom)
                ps.setInt(7, diagramObject.sequence)
                ps.setString(8, diagramObject.objectStyle)
                ps.setInt(9, diagramObject.instanceId)
            }
            diagramObject
        } else {
            val id = conn.prepareStatement(
                "INSERT INTO t_diagramobjects (Diagram_ID, Object_ID, RectLeft, RectTop, RectRight, RectBottom, Sequence, ObjectStyle) VALUES (?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, diagramObject.diagramId)
                ps.setInt(2, diagramObject.objectId)
                ps.setInt(3, diagramObject.rectLeft)
                ps.setInt(4, diagramObject.rectTop)
                ps.setInt(5, diagramObject.rectRight)
                ps.setInt(6, diagramObject.rectBottom)
                ps.setInt(7, diagramObject.sequence)
                ps.setString(8, diagramObject.objectStyle)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            diagramObject.copy(instanceId = id)
        }
    }

    override fun deleteDiagramObject(instanceId: Int): Boolean =
        execUpdate("DELETE FROM t_diagramobjects WHERE Instance_ID = ?") { it.setInt(1, instanceId) } > 0

    override fun getDiagramLinks(diagramId: Int): List<EaDiagramLink> =
        queryList("SELECT * FROM t_diagramlinks WHERE DiagramID = ? ORDER BY Instance_ID", { it.setInt(1, diagramId) }, ::mapDiagramLink)

    override fun saveDiagramLink(diagramLink: EaDiagramLink): EaDiagramLink {
        val exists = diagramLink.instanceId > 0 &&
            queryOne("SELECT * FROM t_diagramlinks WHERE Instance_ID = ?", { it.setInt(1, diagramLink.instanceId) }, ::mapDiagramLink) != null
        return if (exists) {
            execUpdate(
                "UPDATE t_diagramlinks SET DiagramID=?, ConnectorID=?, Geometry=?, Path=?, Style=?, Hidden=? WHERE Instance_ID=?",
            ) { ps ->
                ps.setInt(1, diagramLink.diagramId)
                ps.setInt(2, diagramLink.connectorId)
                ps.setString(3, diagramLink.geometry)
                ps.setString(4, diagramLink.path)
                ps.setString(5, diagramLink.style)
                ps.setInt(6, if (diagramLink.hidden) 1 else 0)
                ps.setInt(7, diagramLink.instanceId)
            }
            diagramLink
        } else {
            val id = conn.prepareStatement(
                "INSERT INTO t_diagramlinks (DiagramID, ConnectorID, Geometry, Path, Style, Hidden) VALUES (?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, diagramLink.diagramId)
                ps.setInt(2, diagramLink.connectorId)
                ps.setString(3, diagramLink.geometry)
                ps.setString(4, diagramLink.path)
                ps.setString(5, diagramLink.style)
                ps.setInt(6, if (diagramLink.hidden) 1 else 0)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            diagramLink.copy(instanceId = id)
        }
    }

    override fun deleteDiagramLink(instanceId: Int): Boolean =
        execUpdate("DELETE FROM t_diagramlinks WHERE Instance_ID = ?") { it.setInt(1, instanceId) } > 0

    // Tagged Values & XRefs
    override fun getTaggedValues(objectId: Int): List<EaTaggedValue> =
        queryList("SELECT * FROM t_objectproperties WHERE Object_ID = ? ORDER BY PropertyID", { it.setInt(1, objectId) }, ::mapTaggedValue)

    override fun getAllTaggedValues(): List<EaTaggedValue> =
        queryList("SELECT * FROM t_objectproperties ORDER BY PropertyID", {}, ::mapTaggedValue)

    override fun saveTaggedValue(taggedValue: EaTaggedValue): EaTaggedValue {
        val guid = taggedValue.eaGuid.ifBlank { newGuid() }
        return if (taggedValue.propertyId > 0) {
            execUpdate("UPDATE t_objectproperties SET Object_ID=?, Property=?, Value=?, Notes=?, ea_guid=? WHERE PropertyID=?") { ps ->
                ps.setInt(1, taggedValue.objectId)
                ps.setString(2, taggedValue.property)
                ps.setString(3, taggedValue.value)
                ps.setString(4, taggedValue.notes)
                ps.setString(5, guid)
                ps.setInt(6, taggedValue.propertyId)
            }
            taggedValue.copy(eaGuid = guid)
        } else {
            val id = conn.prepareStatement(
                "INSERT INTO t_objectproperties (Object_ID, Property, Value, Notes, ea_guid) VALUES (?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS,
            ).use { ps ->
                ps.setInt(1, taggedValue.objectId)
                ps.setString(2, taggedValue.property)
                ps.setString(3, taggedValue.value)
                ps.setString(4, taggedValue.notes)
                ps.setString(5, guid)
                ps.executeUpdate()
                readGeneratedId(ps)
            }
            taggedValue.copy(propertyId = id, eaGuid = guid)
        }
    }

    override fun deleteTaggedValue(propertyId: Int): Boolean =
        execUpdate("DELETE FROM t_objectproperties WHERE PropertyID = ?") { it.setInt(1, propertyId) } > 0

    override fun getXRefsForClient(clientGuid: String): List<EaXRef> =
        queryList("SELECT * FROM t_xref WHERE Client = ?", { it.setString(1, clientGuid) }, ::mapXRef)

    override fun getAllXRefs(): List<EaXRef> =
        queryList("SELECT * FROM t_xref", {}, ::mapXRef)

    override fun saveXRef(xref: EaXRef): EaXRef {
        val id = xref.xrefId.ifBlank { newGuid() }
        execUpdate("INSERT OR REPLACE INTO t_xref (XrefID, Name, Type, Client, Supplier, Description) VALUES (?,?,?,?,?,?)") { ps ->
            ps.setString(1, id)
            ps.setString(2, xref.name)
            ps.setString(3, xref.type)
            ps.setString(4, xref.client)
            ps.setString(5, xref.supplier)
            ps.setString(6, xref.description)
        }
        return xref.copy(xrefId = id)
    }

    override fun deleteXRef(xrefId: String): Boolean =
        execUpdate("DELETE FROM t_xref WHERE XrefID = ?") { it.setString(1, xrefId) } > 0

    // Helpers
    private fun <T> queryOne(
        sql: String,
        bind: (java.sql.PreparedStatement) -> Unit,
        mapper: (ResultSet) -> T,
    ): T? = queryList(sql, bind, mapper).firstOrNull()

    private fun <T> queryList(
        sql: String,
        bind: (java.sql.PreparedStatement) -> Unit,
        mapper: (ResultSet) -> T,
    ): List<T> = conn.prepareStatement(sql).use { ps ->
        bind(ps)
        ps.executeQuery().use { rs ->
            val out = mutableListOf<T>()
            while (rs.next()) out += mapper(rs)
            out
        }
    }

    private fun execUpdate(sql: String, bind: (java.sql.PreparedStatement) -> Unit): Int =
        conn.prepareStatement(sql).use { ps ->
            bind(ps)
            ps.executeUpdate()
        }

    private fun readGeneratedId(ps: java.sql.PreparedStatement): Int =
        ps.generatedKeys.use { rs -> if (rs.next()) rs.getInt(1) else 0 }

    private fun newGuid(): String = "{${UUID.randomUUID().toString().uppercase()}}"

    private fun mapPackage(rs: ResultSet) = EaPackage(
        packageId = rs.getInt("Package_ID"),
        parentId = rs.getInt("Parent_ID"),
        name = rs.getString("Name"),
        notes = rs.getString("Notes").orEmpty(),
        tpos = rs.getInt("TPos"),
        umlVersion = rs.getString("UMLVersion").orEmpty(),
        version = rs.getString("Version").orEmpty(),
        eaGuid = rs.getString("ea_guid"),
    )

    private fun mapElement(rs: ResultSet) = EaElement(
        objectId = rs.getInt("Object_ID"),
        packageId = rs.getInt("Package_ID"),
        parentId = rs.getInt("ParentID"),
        objectType = rs.getString("Object_Type"),
        name = rs.getString("Name"),
        alias = rs.getString("Alias").orEmpty(),
        stereotype = rs.getString("Stereotype").orEmpty(),
        note = rs.getString("Note").orEmpty(),
        scope = rs.getString("Scope").orEmpty(),
        visibility = rs.getString("Visibility").orEmpty(),
        isAbstract = rs.getString("Abstract") == "1",
        status = rs.getString("Status").orEmpty(),
        backcolor = rs.getInt("Backcolor"),
        bordercolor = rs.getInt("Bordercolor"),
        fontcolor = rs.getInt("Fontcolor"),
        borderWidth = rs.getInt("BorderWidth"),
        tpos = rs.getInt("TPos"),
        eaGuid = rs.getString("ea_guid"),
    )

    private fun mapAttribute(rs: ResultSet) = EaAttribute(
        id = rs.getInt("ID"),
        objectId = rs.getInt("Object_ID"),
        name = rs.getString("Name"),
        type = rs.getString("Type").orEmpty(),
        scope = rs.getString("Scope").orEmpty(),
        stereotype = rs.getString("Stereotype").orEmpty(),
        defaultValue = rs.getString("Default").orEmpty(),
        pos = rs.getInt("Pos"),
        notes = rs.getString("Notes").orEmpty(),
        eaGuid = rs.getString("ea_guid"),
    )

    private fun mapOperation(rs: ResultSet) = EaOperation(
        operationId = rs.getInt("OperationID"),
        objectId = rs.getInt("Object_ID"),
        name = rs.getString("Name"),
        returnType = rs.getString("Type").orEmpty(),
        scope = rs.getString("Scope").orEmpty(),
        stereotype = rs.getString("Stereotype").orEmpty(),
        isAbstract = rs.getString("Abstract") == "1",
        pos = rs.getInt("Pos"),
        notes = rs.getString("Notes").orEmpty(),
        eaGuid = rs.getString("ea_guid"),
    )

    private fun mapConnector(rs: ResultSet) = EaConnector(
        connectorId = rs.getInt("Connector_ID"),
        connectorType = rs.getString("Connector_Type"),
        name = rs.getString("Name").orEmpty(),
        notes = rs.getString("Notes").orEmpty(),
        startObjectId = rs.getInt("Start_Object_ID"),
        endObjectId = rs.getInt("End_Object_ID"),
        diagramId = rs.getInt("DiagramID"),
        direction = rs.getString("Direction").orEmpty(),
        stereotype = rs.getString("Stereotype").orEmpty(),
        sourceCard = rs.getString("SourceCard").orEmpty(),
        destCard = rs.getString("DestCard").orEmpty(),
        destIsNavigable = rs.getInt("DestIsNavigable") != 0,
        lineStyle = rs.getInt("LineStyle"),
        routeStyle = rs.getInt("RouteStyle"),
        eaGuid = rs.getString("ea_guid"),
    )

    private fun mapDiagram(rs: ResultSet) = EaDiagram(
        diagramId = rs.getInt("Diagram_ID"),
        packageId = rs.getInt("Package_ID"),
        parentId = rs.getInt("ParentID"),
        name = rs.getString("Name"),
        diagramType = rs.getString("Diagram_Type"),
        cx = rs.getInt("cx"),
        cy = rs.getInt("cy"),
        scale = rs.getInt("Scale"),
        notes = rs.getString("Notes").orEmpty(),
        tpos = rs.getInt("TPos"),
        eaGuid = rs.getString("ea_guid"),
    )

    private fun mapDiagramObject(rs: ResultSet) = EaDiagramObject(
        instanceId = rs.getInt("Instance_ID"),
        diagramId = rs.getInt("Diagram_ID"),
        objectId = rs.getInt("Object_ID"),
        rectLeft = rs.getInt("RectLeft"),
        rectTop = rs.getInt("RectTop"),
        rectRight = rs.getInt("RectRight"),
        rectBottom = rs.getInt("RectBottom"),
        sequence = rs.getInt("Sequence"),
        objectStyle = rs.getString("ObjectStyle").orEmpty(),
    )

    private fun mapDiagramLink(rs: ResultSet) = EaDiagramLink(
        instanceId = rs.getInt("Instance_ID"),
        diagramId = rs.getInt("DiagramID"),
        connectorId = rs.getInt("ConnectorID"),
        geometry = rs.getString("Geometry").orEmpty(),
        path = rs.getString("Path").orEmpty(),
        style = rs.getString("Style").orEmpty(),
        hidden = rs.getInt("Hidden") != 0,
    )

    private fun mapTaggedValue(rs: ResultSet) = EaTaggedValue(
        propertyId = rs.getInt("PropertyID"),
        objectId = rs.getInt("Object_ID"),
        property = rs.getString("Property"),
        value = rs.getString("Value").orEmpty(),
        notes = rs.getString("Notes").orEmpty(),
        eaGuid = rs.getString("ea_guid"),
    )

    private fun mapXRef(rs: ResultSet) = EaXRef(
        xrefId = rs.getString("XrefID"),
        name = rs.getString("Name").orEmpty(),
        type = rs.getString("Type").orEmpty(),
        client = rs.getString("Client").orEmpty(),
        supplier = rs.getString("Supplier").orEmpty(),
        description = rs.getString("Description").orEmpty(),
    )
}
