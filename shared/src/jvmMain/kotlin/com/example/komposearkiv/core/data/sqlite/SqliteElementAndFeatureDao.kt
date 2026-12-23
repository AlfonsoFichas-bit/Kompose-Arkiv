package com.example.komposearkiv.core.data.sqlite

import com.example.komposearkiv.core.data.SqliteRowMappers
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.core.model.EaXRef

/**
 * Data Access Object for `t_object`, `t_attribute`, `t_operation`, `t_operationparams`,
 * `t_objectproperties` (Tagged Values), and `t_xref`.
 */
internal class SqliteElementAndFeatureDao(private val session: JdbcSessionHelper) {

    // Elements
    fun getElement(objectId: Int): EaElement? =
        session.queryOne("SELECT * FROM t_object WHERE Object_ID = ?", { it.setInt(1, objectId) }, SqliteRowMappers::mapElement)

    fun getElementsByPackage(packageId: Int): List<EaElement> =
        session.queryList("SELECT * FROM t_object WHERE Package_ID = ? ORDER BY TPos, Object_ID", { it.setInt(1, packageId) }, SqliteRowMappers::mapElement)

    fun getAllElements(): List<EaElement> =
        session.queryList("SELECT * FROM t_object ORDER BY Object_ID", {}, SqliteRowMappers::mapElement)

    fun searchElements(query: String): List<EaElement> {
        val q = "%${query.trim()}%"
        return session.queryList(
            "SELECT * FROM t_object WHERE Name LIKE ? OR Alias LIKE ? OR Stereotype LIKE ? OR Note LIKE ? ORDER BY Name",
            {
                it.setString(1, q)
                it.setString(2, q)
                it.setString(3, q)
                it.setString(4, q)
            },
            SqliteRowMappers::mapElement,
        )
    }

    fun saveElement(element: EaElement): EaElement {
        val guid = element.eaGuid.ifBlank { session.newGuid() }
        return if (element.objectId > 0 && getElement(element.objectId) != null) {
            session.execUpdate(
                """
                UPDATE t_object SET Package_ID=?, ParentID=?, Object_Type=?, Name=?, Alias=?, Stereotype=?,
                Note=?, Scope=?, Visibility=?, Abstract=?, Status=?, Backcolor=?, Bordercolor=?, Fontcolor=?,
                BorderWidth=?, TPos=?, ea_guid=? WHERE Object_ID=?
                """.trimIndent(),
            ) { ps ->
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
            }
            element.copy(eaGuid = guid)
        } else {
            val id = session.insertGeneratingId(
                """
                INSERT INTO t_object (Package_ID, ParentID, Object_Type, Name, Alias, Stereotype, Note,
                Scope, Visibility, Abstract, Status, Backcolor, Bordercolor, Fontcolor, BorderWidth, TPos, ea_guid)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """.trimIndent(),
            ) { ps ->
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
            }
            element.copy(objectId = id, eaGuid = guid)
        }
    }

    fun deleteElement(
        objectId: Int,
        deleteConnectorsForObject: (Int) -> Unit,
    ): Boolean = session.runInTransaction {
        val existing = getElement(objectId) ?: return@runInTransaction false
        session.execUpdate("DELETE FROM t_attribute WHERE Object_ID = ?") { it.setInt(1, objectId) }
        getOperations(objectId).forEach { deleteOperation(it.operationId) }
        deleteConnectorsForObject(objectId)
        session.execUpdate("DELETE FROM t_diagramobjects WHERE Object_ID = ?") { it.setInt(1, objectId) }
        session.execUpdate("DELETE FROM t_objectproperties WHERE Object_ID = ?") { it.setInt(1, objectId) }
        if (existing.eaGuid.isNotBlank()) {
            session.execUpdate("DELETE FROM t_xref WHERE Client = ?") { it.setString(1, existing.eaGuid) }
        }
        session.execUpdate("DELETE FROM t_object WHERE Object_ID = ?") { it.setInt(1, objectId) } > 0
    }

    // Attributes
    fun getAttributes(objectId: Int): List<EaAttribute> =
        session.queryList("SELECT * FROM t_attribute WHERE Object_ID = ? ORDER BY Pos, ID", { it.setInt(1, objectId) }, SqliteRowMappers::mapAttribute)

    fun getAllAttributes(): List<EaAttribute> =
        session.queryList("SELECT * FROM t_attribute ORDER BY ID", {}, SqliteRowMappers::mapAttribute)

    fun saveAttribute(attribute: EaAttribute): EaAttribute {
        val guid = attribute.eaGuid.ifBlank { session.newGuid() }
        return if (attribute.id > 0) {
            session.execUpdate(
                "UPDATE t_attribute SET Object_ID=?, Name=?, Type=?, Scope=?, Stereotype=?, \"Default\"=?, Pos=?, Notes=?, ea_guid=? WHERE ID=?",
            ) { ps ->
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
            val id = session.insertGeneratingId(
                "INSERT INTO t_attribute (Object_ID, Name, Type, Scope, Stereotype, \"Default\", Pos, Notes, ea_guid) VALUES (?,?,?,?,?,?,?,?,?)",
            ) { ps ->
                ps.setInt(1, attribute.objectId)
                ps.setString(2, attribute.name)
                ps.setString(3, attribute.type)
                ps.setString(4, attribute.scope)
                ps.setString(5, attribute.stereotype)
                ps.setString(6, attribute.defaultValue)
                ps.setInt(7, attribute.pos)
                ps.setString(8, attribute.notes)
                ps.setString(9, guid)
            }
            attribute.copy(id = id, eaGuid = guid)
        }
    }

    fun deleteAttribute(attributeId: Int): Boolean =
        session.execUpdate("DELETE FROM t_attribute WHERE ID = ?") { it.setInt(1, attributeId) } > 0

    // Operations & Params
    fun getOperations(objectId: Int): List<EaOperation> {
        val ops = session.queryList("SELECT * FROM t_operation WHERE Object_ID = ? ORDER BY Pos, OperationID", { it.setInt(1, objectId) }, SqliteRowMappers::mapOperation)
        if (ops.isEmpty()) return emptyList()
        val paramsByOp = session.queryList(
            """
            SELECT p.* FROM t_operationparams p
            INNER JOIN t_operation op ON op.OperationID = p.OperationID
            WHERE op.Object_ID = ?
            ORDER BY p.Pos
            """.trimIndent(),
            { it.setInt(1, objectId) },
            SqliteRowMappers::mapOperationParam,
        ).groupBy { it.operationId }
        return ops.map { op -> op.copy(params = paramsByOp[op.operationId].orEmpty()) }
    }

    fun getAllOperations(): List<EaOperation> {
        val ops = session.queryList("SELECT * FROM t_operation ORDER BY OperationID", {}, SqliteRowMappers::mapOperation)
        if (ops.isEmpty()) return emptyList()
        val paramsByOp = session.queryList("SELECT * FROM t_operationparams ORDER BY Pos", {}, SqliteRowMappers::mapOperationParam)
            .groupBy { it.operationId }
        return ops.map { op -> op.copy(params = paramsByOp[op.operationId].orEmpty()) }
    }

    private fun getOperationParams(operationId: Int): List<EaOperationParam> =
        session.queryList("SELECT * FROM t_operationparams WHERE OperationID = ? ORDER BY Pos", { it.setInt(1, operationId) }, SqliteRowMappers::mapOperationParam)

    fun saveOperation(operation: EaOperation): EaOperation = session.runInTransaction {
        val guid = operation.eaGuid.ifBlank { session.newGuid() }
        val opId = if (operation.operationId > 0) {
            session.execUpdate(
                "UPDATE t_operation SET Object_ID=?, Name=?, Type=?, Scope=?, Stereotype=?, Abstract=?, Pos=?, Notes=?, ea_guid=? WHERE OperationID=?",
            ) { ps ->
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
            session.insertGeneratingId(
                "INSERT INTO t_operation (Object_ID, Name, Type, Scope, Stereotype, Abstract, Pos, Notes, ea_guid) VALUES (?,?,?,?,?,?,?,?,?)",
            ) { ps ->
                ps.setInt(1, operation.objectId)
                ps.setString(2, operation.name)
                ps.setString(3, operation.returnType)
                ps.setString(4, operation.scope)
                ps.setString(5, operation.stereotype)
                ps.setString(6, if (operation.isAbstract) "1" else "0")
                ps.setInt(7, operation.pos)
                ps.setString(8, operation.notes)
                ps.setString(9, guid)
            }
        }
        operation.params.forEach { saveOperationParam(it.copy(operationId = opId)) }
        operation.copy(operationId = opId, eaGuid = guid, params = getOperationParams(opId))
    }

    fun deleteOperation(operationId: Int): Boolean = session.runInTransaction {
        session.execUpdate("DELETE FROM t_operationparams WHERE OperationID = ?") { it.setInt(1, operationId) }
        session.execUpdate("DELETE FROM t_operation WHERE OperationID = ?") { it.setInt(1, operationId) } > 0
    }

    fun saveOperationParam(param: EaOperationParam): EaOperationParam {
        val guid = param.eaGuid.ifBlank { session.newGuid() }
        session.execUpdate(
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

    fun deleteOperationParam(operationId: Int, name: String): Boolean =
        session.execUpdate("DELETE FROM t_operationparams WHERE OperationID = ? AND Name = ?") {
            it.setInt(1, operationId)
            it.setString(2, name)
        } > 0

    // Tagged Values & XRefs
    fun getTaggedValues(objectId: Int): List<EaTaggedValue> =
        session.queryList("SELECT * FROM t_objectproperties WHERE Object_ID = ? ORDER BY PropertyID", { it.setInt(1, objectId) }, SqliteRowMappers::mapTaggedValue)

    fun getAllTaggedValues(): List<EaTaggedValue> =
        session.queryList("SELECT * FROM t_objectproperties ORDER BY PropertyID", {}, SqliteRowMappers::mapTaggedValue)

    fun saveTaggedValue(taggedValue: EaTaggedValue): EaTaggedValue {
        val guid = taggedValue.eaGuid.ifBlank { session.newGuid() }
        return if (taggedValue.propertyId > 0) {
            session.execUpdate(
                "UPDATE t_objectproperties SET Object_ID=?, Property=?, Value=?, Notes=?, ea_guid=? WHERE PropertyID=?",
            ) { ps ->
                ps.setInt(1, taggedValue.objectId)
                ps.setString(2, taggedValue.property)
                ps.setString(3, taggedValue.value)
                ps.setString(4, taggedValue.notes)
                ps.setString(5, guid)
                ps.setInt(6, taggedValue.propertyId)
            }
            taggedValue.copy(eaGuid = guid)
        } else {
            val id = session.insertGeneratingId(
                "INSERT INTO t_objectproperties (Object_ID, Property, Value, Notes, ea_guid) VALUES (?,?,?,?,?)",
            ) { ps ->
                ps.setInt(1, taggedValue.objectId)
                ps.setString(2, taggedValue.property)
                ps.setString(3, taggedValue.value)
                ps.setString(4, taggedValue.notes)
                ps.setString(5, guid)
            }
            taggedValue.copy(propertyId = id, eaGuid = guid)
        }
    }

    fun deleteTaggedValue(propertyId: Int): Boolean =
        session.execUpdate("DELETE FROM t_objectproperties WHERE PropertyID = ?") { it.setInt(1, propertyId) } > 0

    fun getXRefsForClient(clientGuid: String): List<EaXRef> =
        session.queryList("SELECT * FROM t_xref WHERE Client = ?", { it.setString(1, clientGuid) }, SqliteRowMappers::mapXRef)

    fun getAllXRefs(): List<EaXRef> =
        session.queryList("SELECT * FROM t_xref", {}, SqliteRowMappers::mapXRef)

    fun saveXRef(xref: EaXRef): EaXRef {
        val id = xref.xrefId.ifBlank { session.newGuid() }
        session.execUpdate("INSERT OR REPLACE INTO t_xref (XrefID, Name, Type, Client, Supplier, Description) VALUES (?,?,?,?,?,?)") { ps ->
            ps.setString(1, id)
            ps.setString(2, xref.name)
            ps.setString(3, xref.type)
            ps.setString(4, xref.client)
            ps.setString(5, xref.supplier)
            ps.setString(6, xref.description)
        }
        return xref.copy(xrefId = id)
    }

    fun deleteXRef(xrefId: String): Boolean =
        session.execUpdate("DELETE FROM t_xref WHERE XrefID = ?") { it.setString(1, xrefId) } > 0
}
