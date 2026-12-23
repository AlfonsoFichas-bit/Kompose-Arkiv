package com.example.komposearkiv.core.data.sqlite

import com.example.komposearkiv.core.data.DiagramModelBundle
import com.example.komposearkiv.core.data.SqliteRowMappers
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.PackageTreeNode

/**
 * Data Access Object for `t_package`, `t_diagram`, `t_diagramobjects`, `t_diagramlinks`,
 * and batch tree/bundle loading queries.
 */
internal class SqlitePackageAndDiagramDao(private val session: JdbcSessionHelper) {

    // Packages
    fun getPackage(packageId: Int): EaPackage? =
        session.queryOne("SELECT * FROM t_package WHERE Package_ID = ?", { it.setInt(1, packageId) }, SqliteRowMappers::mapPackage)

    fun getChildPackages(parentId: Int): List<EaPackage> =
        session.queryList("SELECT * FROM t_package WHERE Parent_ID = ? ORDER BY TPos, Package_ID", { it.setInt(1, parentId) }, SqliteRowMappers::mapPackage)

    fun getAllPackages(): List<EaPackage> =
        session.queryList("SELECT * FROM t_package ORDER BY TPos, Package_ID", {}, SqliteRowMappers::mapPackage)

    fun savePackage(pkg: EaPackage): EaPackage {
        val guid = pkg.eaGuid.ifBlank { session.newGuid() }
        return if (pkg.packageId > 0 && getPackage(pkg.packageId) != null) {
            session.execUpdate(
                "UPDATE t_package SET Parent_ID=?, Name=?, Notes=?, TPos=?, UMLVersion=?, Version=?, ea_guid=? WHERE Package_ID=?",
            ) { ps ->
                ps.setInt(1, pkg.parentId)
                ps.setString(2, pkg.name)
                ps.setString(3, pkg.notes)
                ps.setInt(4, pkg.tpos)
                ps.setString(5, pkg.umlVersion)
                ps.setString(6, pkg.version)
                ps.setString(7, guid)
                ps.setInt(8, pkg.packageId)
            }
            pkg.copy(eaGuid = guid)
        } else {
            val id = session.insertGeneratingId(
                "INSERT INTO t_package (Parent_ID, Name, Notes, TPos, UMLVersion, Version, ea_guid) VALUES (?,?,?,?,?,?,?)",
            ) { ps ->
                ps.setInt(1, pkg.parentId)
                ps.setString(2, pkg.name)
                ps.setString(3, pkg.notes)
                ps.setInt(4, pkg.tpos)
                ps.setString(5, pkg.umlVersion)
                ps.setString(6, pkg.version)
                ps.setString(7, guid)
            }
            pkg.copy(packageId = id, eaGuid = guid)
        }
    }

    fun deletePackage(
        packageId: Int,
        getElementsByPackage: (Int) -> List<EaElement>,
        deleteElement: (Int) -> Boolean,
    ): Boolean = session.runInTransaction {
        if (getPackage(packageId) == null) return@runInTransaction false
        getChildPackages(packageId).forEach { deletePackage(it.packageId, getElementsByPackage, deleteElement) }
        getElementsByPackage(packageId).forEach { deleteElement(it.objectId) }
        getDiagramsByPackage(packageId).forEach { deleteDiagram(it.diagramId) }
        session.execUpdate("DELETE FROM t_package WHERE Package_ID = ?") { it.setInt(1, packageId) } > 0
    }

    /**
     * Batch-loads the full package tree in 3 single table queries instead of recursive N+1 queries.
     */
    fun loadPackageTree(rootParentId: Int): List<PackageTreeNode> {
        val packagesByParent = getAllPackages().groupBy { it.parentId }
        val elementsByPkg = session.queryList("SELECT * FROM t_object ORDER BY TPos, Object_ID", {}, SqliteRowMappers::mapElement)
            .groupBy { it.packageId }
        val diagramsByPkg = session.queryList("SELECT * FROM t_diagram ORDER BY TPos, Diagram_ID", {}, SqliteRowMappers::mapDiagram)
            .groupBy { it.packageId }

        fun buildNodes(parentId: Int, visited: MutableSet<Int>): List<PackageTreeNode> =
            packagesByParent[parentId].orEmpty().mapNotNull { pkg ->
                if (!visited.add(pkg.packageId)) return@mapNotNull null
                PackageTreeNode(
                    pkg = pkg,
                    children = buildNodes(pkg.packageId, visited),
                    elements = elementsByPkg[pkg.packageId].orEmpty(),
                    diagrams = diagramsByPkg[pkg.packageId].orEmpty(),
                )
            }

        return buildNodes(rootParentId, HashSet())
    }

    /**
     * Batch-loads an entire diagram render snapshot in 6 indexed SQL JOIN queries instead of 4 * N individual queries.
     */
    fun loadDiagramBundle(diagramId: Int): DiagramModelBundle {
        val placements = getDiagramObjects(diagramId)
        if (placements.isEmpty()) return DiagramModelBundle.EMPTY

        val elements = session.queryList(
            """
            SELECT DISTINCT o.* FROM t_object o
            INNER JOIN t_diagramobjects do ON do.Object_ID = o.Object_ID
            WHERE do.Diagram_ID = ?
            """.trimIndent(),
            { it.setInt(1, diagramId) },
            SqliteRowMappers::mapElement,
        )
        val elementsById = elements.associateBy { it.objectId }
        if (elementsById.isEmpty()) return DiagramModelBundle.EMPTY

        val attrsByObj = session.queryList(
            """
            SELECT DISTINCT a.* FROM t_attribute a
            INNER JOIN t_diagramobjects do ON do.Object_ID = a.Object_ID
            WHERE do.Diagram_ID = ?
            ORDER BY a.Pos, a.ID
            """.trimIndent(),
            { it.setInt(1, diagramId) },
            SqliteRowMappers::mapAttribute,
        ).groupBy { it.objectId }

        val rawOps = session.queryList(
            """
            SELECT DISTINCT op.* FROM t_operation op
            INNER JOIN t_diagramobjects do ON do.Object_ID = op.Object_ID
            WHERE do.Diagram_ID = ?
            ORDER BY op.Pos, op.OperationID
            """.trimIndent(),
            { it.setInt(1, diagramId) },
            SqliteRowMappers::mapOperation,
        )

        val paramsByOpId = if (rawOps.isEmpty()) {
            emptyMap()
        } else {
            session.queryList(
                """
                SELECT DISTINCT p.* FROM t_operationparams p
                INNER JOIN t_operation op ON op.OperationID = p.OperationID
                INNER JOIN t_diagramobjects do ON do.Object_ID = op.Object_ID
                WHERE do.Diagram_ID = ?
                ORDER BY p.Pos
                """.trimIndent(),
                { it.setInt(1, diagramId) },
                SqliteRowMappers::mapOperationParam,
            ).groupBy { it.operationId }
        }

        val opsByObj = rawOps
            .map { op -> op.copy(params = paramsByOpId[op.operationId].orEmpty()) }
            .groupBy { it.objectId }

        val connectors = session.queryList(
            """
            SELECT DISTINCT c.* FROM t_connector c
            INNER JOIN t_diagramobjects s ON s.Object_ID = c.Start_Object_ID AND s.Diagram_ID = ?
            INNER JOIN t_diagramobjects e ON e.Object_ID = c.End_Object_ID AND e.Diagram_ID = ?
            ORDER BY c.Connector_ID
            """.trimIndent(),
            {
                it.setInt(1, diagramId)
                it.setInt(2, diagramId)
            },
            SqliteRowMappers::mapConnector,
        )

        return DiagramModelBundle(
            diagramObjects = placements,
            elementsById = elementsById,
            attributesByObjectId = attrsByObj,
            operationsByObjectId = opsByObj,
            connectors = connectors,
        )
    }

    // Diagrams & Placements
    fun getDiagram(diagramId: Int): EaDiagram? =
        session.queryOne("SELECT * FROM t_diagram WHERE Diagram_ID = ?", { it.setInt(1, diagramId) }, SqliteRowMappers::mapDiagram)

    fun getDiagramsByPackage(packageId: Int): List<EaDiagram> =
        session.queryList("SELECT * FROM t_diagram WHERE Package_ID = ? ORDER BY TPos, Diagram_ID", { it.setInt(1, packageId) }, SqliteRowMappers::mapDiagram)

    fun getAllDiagrams(): List<EaDiagram> =
        session.queryList("SELECT * FROM t_diagram ORDER BY Diagram_ID", {}, SqliteRowMappers::mapDiagram)

    fun saveDiagram(diagram: EaDiagram): EaDiagram {
        val guid = diagram.eaGuid.ifBlank { session.newGuid() }
        return if (diagram.diagramId > 0 && getDiagram(diagram.diagramId) != null) {
            session.execUpdate(
                "UPDATE t_diagram SET Package_ID=?, ParentID=?, Name=?, Diagram_Type=?, cx=?, cy=?, Scale=?, Notes=?, StyleEx=?, TPos=?, ea_guid=? WHERE Diagram_ID=?",
            ) { ps ->
                ps.setInt(1, diagram.packageId)
                ps.setInt(2, diagram.parentId)
                ps.setString(3, diagram.name)
                ps.setString(4, diagram.diagramType)
                ps.setInt(5, diagram.cx)
                ps.setInt(6, diagram.cy)
                ps.setInt(7, diagram.scale)
                ps.setString(8, diagram.notes)
                ps.setString(9, diagram.styleEx)
                ps.setInt(10, diagram.tpos)
                ps.setString(11, guid)
                ps.setInt(12, diagram.diagramId)
            }
            diagram.copy(eaGuid = guid)
        } else {
            val id = session.insertGeneratingId(
                "INSERT INTO t_diagram (Package_ID, ParentID, Name, Diagram_Type, cx, cy, Scale, Notes, StyleEx, TPos, ea_guid) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            ) { ps ->
                ps.setInt(1, diagram.packageId)
                ps.setInt(2, diagram.parentId)
                ps.setString(3, diagram.name)
                ps.setString(4, diagram.diagramType)
                ps.setInt(5, diagram.cx)
                ps.setInt(6, diagram.cy)
                ps.setInt(7, diagram.scale)
                ps.setString(8, diagram.notes)
                ps.setString(9, diagram.styleEx)
                ps.setInt(10, diagram.tpos)
                ps.setString(11, guid)
            }
            diagram.copy(diagramId = id, eaGuid = guid)
        }
    }

    fun deleteDiagram(diagramId: Int): Boolean = session.runInTransaction {
        session.execUpdate("DELETE FROM t_diagramobjects WHERE Diagram_ID = ?") { it.setInt(1, diagramId) }
        session.execUpdate("DELETE FROM t_diagramlinks WHERE DiagramID = ?") { it.setInt(1, diagramId) }
        session.execUpdate("DELETE FROM t_diagram WHERE Diagram_ID = ?") { it.setInt(1, diagramId) } > 0
    }

    fun getDiagramObjects(diagramId: Int): List<EaDiagramObject> =
        session.queryList("SELECT * FROM t_diagramobjects WHERE Diagram_ID = ? ORDER BY Sequence, Instance_ID", { it.setInt(1, diagramId) }, SqliteRowMappers::mapDiagramObject)

    fun saveDiagramObject(diagramObject: EaDiagramObject): EaDiagramObject {
        val updatedRows = if (diagramObject.instanceId > 0) {
            session.execUpdate(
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
        } else {
            0
        }
        return if (updatedRows > 0) {
            diagramObject
        } else {
            val id = session.insertGeneratingId(
                "INSERT INTO t_diagramobjects (Diagram_ID, Object_ID, RectLeft, RectTop, RectRight, RectBottom, Sequence, ObjectStyle) VALUES (?,?,?,?,?,?,?,?)",
            ) { ps ->
                ps.setInt(1, diagramObject.diagramId)
                ps.setInt(2, diagramObject.objectId)
                ps.setInt(3, diagramObject.rectLeft)
                ps.setInt(4, diagramObject.rectTop)
                ps.setInt(5, diagramObject.rectRight)
                ps.setInt(6, diagramObject.rectBottom)
                ps.setInt(7, diagramObject.sequence)
                ps.setString(8, diagramObject.objectStyle)
            }
            diagramObject.copy(instanceId = id)
        }
    }

    fun deleteDiagramObject(instanceId: Int): Boolean =
        session.execUpdate("DELETE FROM t_diagramobjects WHERE Instance_ID = ?") { it.setInt(1, instanceId) } > 0

    fun getDiagramLinks(diagramId: Int): List<EaDiagramLink> =
        session.queryList("SELECT * FROM t_diagramlinks WHERE DiagramID = ? ORDER BY Instance_ID", { it.setInt(1, diagramId) }, SqliteRowMappers::mapDiagramLink)

    fun saveDiagramLink(diagramLink: EaDiagramLink): EaDiagramLink {
        val updatedRows = if (diagramLink.instanceId > 0) {
            session.execUpdate(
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
        } else {
            0
        }
        return if (updatedRows > 0) {
            diagramLink
        } else {
            val id = session.insertGeneratingId(
                "INSERT INTO t_diagramlinks (DiagramID, ConnectorID, Geometry, Path, Style, Hidden) VALUES (?,?,?,?,?,?)",
            ) { ps ->
                ps.setInt(1, diagramLink.diagramId)
                ps.setInt(2, diagramLink.connectorId)
                ps.setString(3, diagramLink.geometry)
                ps.setString(4, diagramLink.path)
                ps.setString(5, diagramLink.style)
                ps.setInt(6, if (diagramLink.hidden) 1 else 0)
            }
            diagramLink.copy(instanceId = id)
        }
    }

    fun deleteDiagramLink(instanceId: Int): Boolean =
        session.execUpdate("DELETE FROM t_diagramlinks WHERE Instance_ID = ?") { it.setInt(1, instanceId) } > 0
}
