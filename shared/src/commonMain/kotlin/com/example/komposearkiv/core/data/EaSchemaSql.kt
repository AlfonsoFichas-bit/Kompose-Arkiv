package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.EaReferenceCatalog

/**
 * Reduced, SQLite-first DDL for `.ark` UML diagramming project files.
 * Keeps `t_*` table names for SQL search compatibility while omitting non-diagramming legacy columns.
 */
object EaSchemaSql {
    val createTableStatements: List<String> = listOf(
        """
        CREATE TABLE IF NOT EXISTS t_package (
            Package_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            Parent_ID INTEGER NOT NULL DEFAULT 0,
            Name TEXT NOT NULL,
            Notes TEXT DEFAULT '',
            TPos INTEGER NOT NULL DEFAULT 0,
            UMLVersion TEXT DEFAULT '2.5',
            Version TEXT DEFAULT '1.0',
            ea_guid TEXT NOT NULL UNIQUE
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_object (
            Object_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            Package_ID INTEGER NOT NULL DEFAULT 0,
            ParentID INTEGER NOT NULL DEFAULT 0,
            Object_Type TEXT NOT NULL,
            Name TEXT NOT NULL,
            Alias TEXT DEFAULT '',
            Stereotype TEXT DEFAULT '',
            Note TEXT DEFAULT '',
            Scope TEXT DEFAULT 'Public',
            Visibility TEXT DEFAULT 'Public',
            Abstract TEXT DEFAULT '0',
            Status TEXT DEFAULT 'Proposed',
            Backcolor INTEGER NOT NULL DEFAULT -1,
            Bordercolor INTEGER NOT NULL DEFAULT -1,
            Fontcolor INTEGER NOT NULL DEFAULT -1,
            BorderWidth INTEGER NOT NULL DEFAULT 1,
            TPos INTEGER NOT NULL DEFAULT 0,
            ea_guid TEXT NOT NULL UNIQUE
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_attribute (
            ID INTEGER PRIMARY KEY AUTOINCREMENT,
            Object_ID INTEGER NOT NULL,
            Name TEXT NOT NULL,
            Type TEXT DEFAULT 'String',
            Scope TEXT DEFAULT 'Private',
            Stereotype TEXT DEFAULT '',
            "Default" TEXT DEFAULT '',
            Pos INTEGER NOT NULL DEFAULT 0,
            Notes TEXT DEFAULT '',
            ea_guid TEXT NOT NULL UNIQUE
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_operation (
            OperationID INTEGER PRIMARY KEY AUTOINCREMENT,
            Object_ID INTEGER NOT NULL,
            Name TEXT NOT NULL,
            Type TEXT DEFAULT 'void',
            Scope TEXT DEFAULT 'Public',
            Stereotype TEXT DEFAULT '',
            Abstract TEXT DEFAULT '0',
            Pos INTEGER NOT NULL DEFAULT 0,
            Notes TEXT DEFAULT '',
            ea_guid TEXT NOT NULL UNIQUE
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_operationparams (
            OperationID INTEGER NOT NULL,
            Name TEXT NOT NULL,
            Type TEXT DEFAULT 'String',
            Kind TEXT DEFAULT 'in',
            "Default" TEXT DEFAULT '',
            Pos INTEGER NOT NULL DEFAULT 0,
            ea_guid TEXT NOT NULL UNIQUE,
            PRIMARY KEY (OperationID, Name)
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_connector (
            Connector_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            Connector_Type TEXT NOT NULL,
            Name TEXT DEFAULT '',
            Notes TEXT DEFAULT '',
            Start_Object_ID INTEGER NOT NULL,
            End_Object_ID INTEGER NOT NULL,
            DiagramID INTEGER NOT NULL DEFAULT 0,
            Direction TEXT DEFAULT 'Source -> Destination',
            Stereotype TEXT DEFAULT '',
            SourceCard TEXT DEFAULT '',
            DestCard TEXT DEFAULT '',
            SourceRole TEXT DEFAULT '',
            DestRole TEXT DEFAULT '',
            SourceIsNavigable INTEGER NOT NULL DEFAULT 0,
            DestIsNavigable INTEGER NOT NULL DEFAULT 1,
            SourceIsAggregate INTEGER NOT NULL DEFAULT 0,
            DestIsAggregate INTEGER NOT NULL DEFAULT 0,
            LineStyle INTEGER NOT NULL DEFAULT 0,
            RouteStyle INTEGER NOT NULL DEFAULT 3,
            LineColor INTEGER NOT NULL DEFAULT -1,
            SeqNo INTEGER NOT NULL DEFAULT 0,
            PtStartX INTEGER NOT NULL DEFAULT 0,
            PtStartY INTEGER NOT NULL DEFAULT 0,
            PtEndX INTEGER NOT NULL DEFAULT 0,
            PtEndY INTEGER NOT NULL DEFAULT 0,
            StyleEx TEXT DEFAULT '',
            ea_guid TEXT NOT NULL UNIQUE
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_diagram (
            Diagram_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            Package_ID INTEGER NOT NULL DEFAULT 1,
            ParentID INTEGER NOT NULL DEFAULT 0,
            Name TEXT NOT NULL,
            Diagram_Type TEXT NOT NULL DEFAULT 'Logical',
            cx INTEGER NOT NULL DEFAULT 1200,
            cy INTEGER NOT NULL DEFAULT 900,
            Scale INTEGER NOT NULL DEFAULT 100,
            Notes TEXT DEFAULT '',
            StyleEx TEXT DEFAULT '',
            TPos INTEGER NOT NULL DEFAULT 0,
            ea_guid TEXT NOT NULL UNIQUE
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_diagramobjects (
            Instance_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            Diagram_ID INTEGER NOT NULL,
            Object_ID INTEGER NOT NULL,
            RectLeft INTEGER NOT NULL,
            RectTop INTEGER NOT NULL,
            RectRight INTEGER NOT NULL,
            RectBottom INTEGER NOT NULL,
            Sequence INTEGER NOT NULL DEFAULT 0,
            ObjectStyle TEXT DEFAULT ''
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_diagramlinks (
            Instance_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            DiagramID INTEGER NOT NULL,
            ConnectorID INTEGER NOT NULL,
            Geometry TEXT DEFAULT '',
            Path TEXT DEFAULT '',
            Style TEXT DEFAULT '',
            Hidden INTEGER NOT NULL DEFAULT 0
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_objectproperties (
            PropertyID INTEGER PRIMARY KEY AUTOINCREMENT,
            Object_ID INTEGER NOT NULL,
            Property TEXT NOT NULL,
            Value TEXT DEFAULT '',
            Notes TEXT DEFAULT '',
            ea_guid TEXT NOT NULL UNIQUE
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_xref (
            XrefID TEXT PRIMARY KEY,
            Name TEXT DEFAULT '',
            Type TEXT DEFAULT '',
            Client TEXT DEFAULT '',
            Supplier TEXT DEFAULT '',
            Description TEXT DEFAULT ''
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_objecttypes (
            Object_Type TEXT PRIMARY KEY,
            Description TEXT,
            DesignObject INTEGER NOT NULL DEFAULT 1,
            ImageID INTEGER NOT NULL DEFAULT 0
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_diagramtypes (
            Diagram_Type TEXT PRIMARY KEY,
            Name TEXT NOT NULL,
            Package_ID INTEGER NOT NULL DEFAULT 1
        );
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS t_connectortypes (
            Connector_Type TEXT PRIMARY KEY,
            Description TEXT
        );
        """.trimIndent(),
    )

    val createIndexStatements: List<String> = listOf(
        "CREATE INDEX IF NOT EXISTS idx_package_parent ON t_package(Parent_ID);",
        "CREATE INDEX IF NOT EXISTS idx_object_package ON t_object(Package_ID);",
        "CREATE INDEX IF NOT EXISTS idx_attribute_object ON t_attribute(Object_ID);",
        "CREATE INDEX IF NOT EXISTS idx_operation_object ON t_operation(Object_ID);",
        "CREATE INDEX IF NOT EXISTS idx_connector_start ON t_connector(Start_Object_ID);",
        "CREATE INDEX IF NOT EXISTS idx_connector_end ON t_connector(End_Object_ID);",
        "CREATE INDEX IF NOT EXISTS idx_diagram_package ON t_diagram(Package_ID);",
        "CREATE INDEX IF NOT EXISTS idx_diagramobjects_diagram ON t_diagramobjects(Diagram_ID);",
        "CREATE INDEX IF NOT EXISTS idx_diagramobjects_object ON t_diagramobjects(Object_ID);",
        "CREATE INDEX IF NOT EXISTS idx_operationparams_op ON t_operationparams(OperationID);",
        "CREATE INDEX IF NOT EXISTS idx_diagramlinks_diagram ON t_diagramlinks(DiagramID);",
        "CREATE INDEX IF NOT EXISTS idx_objectproperties_object ON t_objectproperties(Object_ID);",
        "CREATE INDEX IF NOT EXISTS idx_xref_client ON t_xref(Client);",
    )

    fun seedReferenceTablesSql(): List<String> {
        val statements = mutableListOf<String>()
        EaReferenceCatalog.objectTypes.forEach { t ->
            val designFlag = if (t.designObject) 1 else 0
            statements += "INSERT OR IGNORE INTO t_objecttypes (Object_Type, Description, DesignObject, ImageID) " +
                "VALUES ('${escape(t.objectType)}', '${escape(t.description)}', $designFlag, ${t.imageId});"
        }
        EaReferenceCatalog.diagramTypes.forEach { d ->
            statements += "INSERT OR IGNORE INTO t_diagramtypes (Diagram_Type, Name, Package_ID) " +
                "VALUES ('${escape(d.diagramType)}', '${escape(d.name)}', ${d.packageId});"
        }
        EaReferenceCatalog.connectorTypes.forEach { c ->
            statements += "INSERT OR IGNORE INTO t_connectortypes (Connector_Type, Description) " +
                "VALUES ('${escape(c.connectorType)}', '${escape(c.description)}');"
        }
        return statements
    }

    private fun escape(value: String): String = value.replace("'", "''")
}
