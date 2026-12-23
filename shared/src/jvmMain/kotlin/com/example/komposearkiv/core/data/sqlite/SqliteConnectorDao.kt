package com.example.komposearkiv.core.data.sqlite

import com.example.komposearkiv.core.data.SqliteRowMappers
import com.example.komposearkiv.core.model.EaConnector
import java.sql.PreparedStatement

/**
 * Data Access Object for `t_connector` queries and mutations.
 */
internal class SqliteConnectorDao(private val session: JdbcSessionHelper) {

    fun getConnector(connectorId: Int): EaConnector? =
        session.queryOne("SELECT * FROM t_connector WHERE Connector_ID = ?", { it.setInt(1, connectorId) }, SqliteRowMappers::mapConnector)

    fun getConnectorsForObject(objectId: Int): List<EaConnector> =
        session.queryList(
            "SELECT * FROM t_connector WHERE Start_Object_ID = ? OR End_Object_ID = ?",
            {
                it.setInt(1, objectId)
                it.setInt(2, objectId)
            },
            SqliteRowMappers::mapConnector,
        )

    fun getAllConnectors(): List<EaConnector> =
        session.queryList("SELECT * FROM t_connector ORDER BY Connector_ID", {}, SqliteRowMappers::mapConnector)

    fun saveConnector(connector: EaConnector): EaConnector {
        val guid = connector.eaGuid.ifBlank { session.newGuid() }
        return if (connector.connectorId > 0 && getConnector(connector.connectorId) != null) {
            session.execUpdate(
                """
                UPDATE t_connector SET Connector_Type=?, Name=?, Notes=?, Start_Object_ID=?, End_Object_ID=?,
                DiagramID=?, Direction=?, Stereotype=?, SourceCard=?, DestCard=?, SourceRole=?, DestRole=?,
                SourceIsNavigable=?, DestIsNavigable=?, SourceIsAggregate=?, DestIsAggregate=?,
                LineStyle=?, RouteStyle=?, LineColor=?, SeqNo=?, PtStartX=?, PtStartY=?, PtEndX=?, PtEndY=?,
                StyleEx=?, ea_guid=? WHERE Connector_ID=?
                """.trimIndent(),
            ) { ps ->
                bindConnectorFields(ps, connector, guid)
                ps.setInt(27, connector.connectorId)
            }
            connector.copy(eaGuid = guid)
        } else {
            val id = session.insertGeneratingId(
                """
                INSERT INTO t_connector (Connector_Type, Name, Notes, Start_Object_ID, End_Object_ID,
                DiagramID, Direction, Stereotype, SourceCard, DestCard, SourceRole, DestRole,
                SourceIsNavigable, DestIsNavigable, SourceIsAggregate, DestIsAggregate,
                LineStyle, RouteStyle, LineColor, SeqNo, PtStartX, PtStartY, PtEndX, PtEndY, StyleEx, ea_guid)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """.trimIndent(),
            ) { ps ->
                bindConnectorFields(ps, connector, guid)
            }
            connector.copy(connectorId = id, eaGuid = guid)
        }
    }

    fun deleteConnector(connectorId: Int): Boolean = session.runInTransaction {
        session.execUpdate("DELETE FROM t_diagramlinks WHERE ConnectorID = ?") { it.setInt(1, connectorId) }
        session.execUpdate("DELETE FROM t_connector WHERE Connector_ID = ?") { it.setInt(1, connectorId) } > 0
    }

    private fun bindConnectorFields(ps: PreparedStatement, connector: EaConnector, guid: String) {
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
        ps.setString(11, connector.sourceRole)
        ps.setString(12, connector.destRole)
        ps.setInt(13, if (connector.sourceIsNavigable) 1 else 0)
        ps.setInt(14, if (connector.destIsNavigable) 1 else 0)
        ps.setInt(15, connector.sourceIsAggregate)
        ps.setInt(16, connector.destIsAggregate)
        ps.setInt(17, connector.lineStyle)
        ps.setInt(18, connector.routeStyle)
        ps.setInt(19, connector.lineColor)
        ps.setInt(20, connector.seqNo)
        ps.setInt(21, connector.ptStartX)
        ps.setInt(22, connector.ptStartY)
        ps.setInt(23, connector.ptEndX)
        ps.setInt(24, connector.ptEndY)
        ps.setString(25, connector.styleEx)
        ps.setString(26, guid)
    }
}
