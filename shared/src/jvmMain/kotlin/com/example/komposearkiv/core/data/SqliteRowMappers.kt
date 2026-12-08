package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.core.model.EaXRef
import java.sql.ResultSet

/**
 * Pure JDBC [ResultSet] row mappers for `.ark` SQLite tables, separated from repository query orchestration.
 */
internal object SqliteRowMappers {
    fun mapPackage(rs: ResultSet) = EaPackage(
        packageId = rs.getInt("Package_ID"),
        parentId = rs.getInt("Parent_ID"),
        name = rs.getString("Name"),
        notes = rs.getString("Notes").orEmpty(),
        tpos = rs.getInt("TPos"),
        umlVersion = rs.getString("UMLVersion").orEmpty(),
        version = rs.getString("Version").orEmpty(),
        eaGuid = rs.getString("ea_guid"),
    )

    fun mapElement(rs: ResultSet) = EaElement(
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

    fun mapAttribute(rs: ResultSet) = EaAttribute(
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

    fun mapOperation(rs: ResultSet) = EaOperation(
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

    fun mapOperationParam(rs: ResultSet) = EaOperationParam(
        operationId = rs.getInt("OperationID"),
        name = rs.getString("Name"),
        type = rs.getString("Type").orEmpty(),
        kind = rs.getString("Kind").orEmpty(),
        defaultValue = rs.getString("Default").orEmpty(),
        pos = rs.getInt("Pos"),
        eaGuid = rs.getString("ea_guid"),
    )

    fun mapConnector(rs: ResultSet) = EaConnector(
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
        sourceRole = runCatching { rs.getString("SourceRole").orEmpty() }.getOrDefault(""),
        destRole = runCatching { rs.getString("DestRole").orEmpty() }.getOrDefault(""),
        sourceIsNavigable = runCatching { rs.getInt("SourceIsNavigable") != 0 }.getOrDefault(false),
        destIsNavigable = rs.getInt("DestIsNavigable") != 0,
        sourceIsAggregate = runCatching { rs.getInt("SourceIsAggregate") }.getOrDefault(0),
        destIsAggregate = runCatching { rs.getInt("DestIsAggregate") }.getOrDefault(0),
        lineStyle = rs.getInt("LineStyle"),
        routeStyle = rs.getInt("RouteStyle"),
        lineColor = runCatching { rs.getInt("LineColor") }.getOrDefault(-1),
        seqNo = runCatching { rs.getInt("SeqNo") }.getOrDefault(0),
        ptStartX = runCatching { rs.getInt("PtStartX") }.getOrDefault(0),
        ptStartY = runCatching { rs.getInt("PtStartY") }.getOrDefault(0),
        ptEndX = runCatching { rs.getInt("PtEndX") }.getOrDefault(0),
        ptEndY = runCatching { rs.getInt("PtEndY") }.getOrDefault(0),
        styleEx = runCatching { rs.getString("StyleEx").orEmpty() }.getOrDefault(""),
        eaGuid = rs.getString("ea_guid"),
    )

    fun mapDiagram(rs: ResultSet) = EaDiagram(
        diagramId = rs.getInt("Diagram_ID"),
        packageId = rs.getInt("Package_ID"),
        parentId = rs.getInt("ParentID"),
        name = rs.getString("Name"),
        diagramType = rs.getString("Diagram_Type"),
        cx = rs.getInt("cx"),
        cy = rs.getInt("cy"),
        scale = rs.getInt("Scale"),
        notes = rs.getString("Notes").orEmpty(),
        styleEx = runCatching { rs.getString("StyleEx").orEmpty() }.getOrDefault(""),
        tpos = rs.getInt("TPos"),
        eaGuid = rs.getString("ea_guid"),
    )

    fun mapDiagramObject(rs: ResultSet) = EaDiagramObject(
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

    fun mapDiagramLink(rs: ResultSet) = EaDiagramLink(
        instanceId = rs.getInt("Instance_ID"),
        diagramId = rs.getInt("DiagramID"),
        connectorId = rs.getInt("ConnectorID"),
        geometry = rs.getString("Geometry").orEmpty(),
        path = rs.getString("Path").orEmpty(),
        style = rs.getString("Style").orEmpty(),
        hidden = rs.getInt("Hidden") != 0,
    )

    fun mapTaggedValue(rs: ResultSet) = EaTaggedValue(
        propertyId = rs.getInt("PropertyID"),
        objectId = rs.getInt("Object_ID"),
        property = rs.getString("Property"),
        value = rs.getString("Value").orEmpty(),
        notes = rs.getString("Notes").orEmpty(),
        eaGuid = rs.getString("ea_guid"),
    )

    fun mapXRef(rs: ResultSet) = EaXRef(
        xrefId = rs.getString("XrefID"),
        name = rs.getString("Name").orEmpty(),
        type = rs.getString("Type").orEmpty(),
        client = rs.getString("Client").orEmpty(),
        supplier = rs.getString("Supplier").orEmpty(),
        description = rs.getString("Description").orEmpty(),
    )
}
