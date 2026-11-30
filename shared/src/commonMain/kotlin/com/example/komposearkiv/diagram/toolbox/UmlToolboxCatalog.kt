package com.example.komposearkiv.diagram.toolbox

/**
 * Tool item in the UML Toolbox grouped by diagram type (`docs/08-ui-and-resources.md`).
 */
sealed interface ToolboxEntry {
    val id: String
    val label: String
    val description: String

    data class NodeTool(
        override val id: String,
        override val label: String,
        override val description: String,
        val objectType: String,
        val defaultWidth: Int = 170,
        val defaultHeight: Int = 110,
        val stereotype: String = "",
    ) : ToolboxEntry

    data class ConnectorTool(
        override val id: String,
        override val label: String,
        override val description: String,
        val connectorType: String,
        val stereotype: String = "",
    ) : ToolboxEntry
}

data class ToolboxCategory(
    val title: String,
    val items: List<ToolboxEntry>,
)

object UmlToolboxCatalog {
    fun categoriesForDiagramType(diagramType: String): List<ToolboxCategory> =
        when (diagramType) {
            "Use Case" -> listOf(
                ToolboxCategory(
                    title = "Use Case Elements",
                    items = listOf(
                        ToolboxEntry.NodeTool("uc_actor", "Actor", "External user or system", "Actor", 84, 108),
                        ToolboxEntry.NodeTool("uc_usecase", "Use Case", "System capability", "UseCase", 164, 86),
                        ToolboxEntry.NodeTool("uc_boundary", "System Boundary", "Scope container", "Boundary", 240, 180),
                        ToolboxEntry.NodeTool("uc_note", "Note", "Diagram annotation", "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = "Use Case Relationships",
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_assoc", "Associate", "Actor to Use Case", "Association"),
                        ToolboxEntry.ConnectorTool("rel_include", "Include", "<<include>> dependency", "Dependency", stereotype = "include"),
                        ToolboxEntry.ConnectorTool("rel_extend", "Extend", "<<extend>> extension", "Extension", stereotype = "extend"),
                        ToolboxEntry.ConnectorTool("rel_gen", "Generalize", "Inheritance", "Generalization"),
                        ToolboxEntry.ConnectorTool("rel_notelink", "Note Link", "Attach note", "NoteLink"),
                    ),
                ),
            )

            "Component" -> listOf(
                ToolboxCategory(
                    title = "Component Elements",
                    items = listOf(
                        ToolboxEntry.NodeTool("cmp_comp", "Component", "Modular component", "Component", 180, 104),
                        ToolboxEntry.NodeTool("cmp_iface", "Interface", "Provided/Required contract", "Interface", 150, 90, "interface"),
                        ToolboxEntry.NodeTool("cmp_port", "Port", "Interaction point", "Port", 44, 44),
                        ToolboxEntry.NodeTool("cmp_artifact", "Artifact", "Deployable artifact", "Artifact", 160, 92),
                        ToolboxEntry.NodeTool("cmp_pkg", "Package", "Namespace container", "Package", 190, 120),
                        ToolboxEntry.NodeTool("cmp_note", "Note", "Diagram annotation", "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = "Component Relationships",
                    items = commonStructuralConnectors(),
                ),
            )

            "Deployment" -> listOf(
                ToolboxCategory(
                    title = "Deployment Elements",
                    items = listOf(
                        ToolboxEntry.NodeTool("dep_node", "Node", "Execution node", "Node", 190, 130),
                        ToolboxEntry.NodeTool("dep_device", "Device", "Hardware device", "Device", 180, 115, "device"),
                        ToolboxEntry.NodeTool("dep_artifact", "Artifact", "Deployed file/binary", "Artifact", 160, 90),
                        ToolboxEntry.NodeTool("dep_comp", "Component", "Deployed component", "Component", 175, 100),
                        ToolboxEntry.NodeTool("dep_note", "Note", "Diagram annotation", "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = "Deployment Links",
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_deploy", "Deployment", "Deploy artifact to node", "Deployment"),
                        ToolboxEntry.ConnectorTool("rel_comm", "Communication Path", "Network link", "CommunicationPath"),
                        ToolboxEntry.ConnectorTool("rel_dep", "Dependency", "Dependency", "Dependency"),
                        ToolboxEntry.ConnectorTool("rel_notelink", "Note Link", "Attach note", "NoteLink"),
                    ),
                ),
            )

            "Activity" -> listOf(
                ToolboxCategory(
                    title = "Activity Elements",
                    items = listOf(
                        ToolboxEntry.NodeTool("act_action", "Action", "Atomic step", "Action", 150, 74),
                        ToolboxEntry.NodeTool("act_activity", "Activity", "Composite behavior", "Activity", 180, 104),
                        ToolboxEntry.NodeTool("act_decision", "Decision", "Conditional branch", "Decision", 64, 64),
                        ToolboxEntry.NodeTool("act_state_node", "Initial / Final", "Control node", "StateNode", 44, 44),
                        ToolboxEntry.NodeTool("act_note", "Note", "Diagram annotation", "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = "Activity Flows",
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_cflow", "Control Flow", "Execution transition", "ControlFlow"),
                        ToolboxEntry.ConnectorTool("rel_oflow", "Object Flow", "Data/object flow", "ObjectFlow"),
                        ToolboxEntry.ConnectorTool("rel_notelink", "Note Link", "Attach note", "NoteLink"),
                    ),
                ),
            )

            "Statechart" -> listOf(
                ToolboxCategory(
                    title = "State Machine Elements",
                    items = listOf(
                        ToolboxEntry.NodeTool("st_state", "State", "Lifecycle state", "State", 160, 88),
                        ToolboxEntry.NodeTool("st_node", "Initial / Final", "Pseudo-state", "StateNode", 44, 44),
                        ToolboxEntry.NodeTool("st_note", "Note", "Diagram annotation", "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = "State Transitions",
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_sflow", "Transition", "State transition", "StateFlow"),
                        ToolboxEntry.ConnectorTool("rel_notelink", "Note Link", "Attach note", "NoteLink"),
                    ),
                ),
            )

            else -> listOf(
                ToolboxCategory(
                    title = "Class Elements",
                    items = listOf(
                        ToolboxEntry.NodeTool("cls_class", "Class", "UML Class", "Class", 180, 124),
                        ToolboxEntry.NodeTool("cls_iface", "Interface", "UML Interface", "Interface", 170, 104, "interface"),
                        ToolboxEntry.NodeTool("cls_enum", "Enumeration", "Enum values", "Enumeration", 165, 104, "enumeration"),
                        ToolboxEntry.NodeTool("cls_pkg", "Package", "Namespace container", "Package", 190, 120),
                        ToolboxEntry.NodeTool("cls_object", "Object", "Runtime instance", "Object", 160, 90),
                        ToolboxEntry.NodeTool("cls_note", "Note", "Diagram annotation", "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = "Class Relationships",
                    items = commonStructuralConnectors(),
                ),
            )
        }

    private fun commonStructuralConnectors(): List<ToolboxEntry.ConnectorTool> = listOf(
        ToolboxEntry.ConnectorTool("rel_assoc", "Associate", "Structural association", "Association"),
        ToolboxEntry.ConnectorTool("rel_gen", "Generalize", "Inheritance / extends", "Generalization"),
        ToolboxEntry.ConnectorTool("rel_real", "Realize", "Implements interface", "Realisation"),
        ToolboxEntry.ConnectorTool("rel_agg", "Aggregate", "Shared aggregation", "Aggregation"),
        ToolboxEntry.ConnectorTool("rel_dep", "Dependency", "Usage dependency", "Dependency"),
        ToolboxEntry.ConnectorTool("rel_notelink", "Note Link", "Attach note", "NoteLink"),
    )
}
