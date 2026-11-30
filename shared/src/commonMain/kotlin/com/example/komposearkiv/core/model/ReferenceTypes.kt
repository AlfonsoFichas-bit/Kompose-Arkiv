package com.example.komposearkiv.core.model

/**
 * Reference metadata for element types matching `t_objecttypes` in EA schema.
 */
data class ObjectTypeInfo(
    val objectType: String,
    val description: String,
    val designObject: Boolean,
    val imageId: Int,
)

/**
 * Reference metadata for diagram types matching `t_diagramtypes` in EA schema.
 */
data class DiagramTypeInfo(
    val diagramType: String,
    val name: String,
    val packageId: Int = 1,
)

/**
 * Reference metadata for connector types matching `t_connectortypes` in EA schema.
 */
data class ConnectorTypeInfo(
    val connectorType: String,
    val description: String,
)

object EaReferenceCatalog {
    val objectTypes: List<ObjectTypeInfo> = listOf(
        ObjectTypeInfo("Action", "Action", true, 8),
        ObjectTypeInfo("Activity", "Activity", false, 21),
        ObjectTypeInfo("Actor", "Actor", false, 6),
        ObjectTypeInfo("Artifact", "UML Artifact", true, 8),
        ObjectTypeInfo("Boundary", "Boundary", false, 0),
        ObjectTypeInfo("Class", "Class", true, 5),
        ObjectTypeInfo("Collaboration", "Collaboration", false, 7),
        ObjectTypeInfo("Comment", "Comment", true, 8),
        ObjectTypeInfo("Component", "Component", true, 10),
        ObjectTypeInfo("Constraint", "Constraint", true, 8),
        ObjectTypeInfo("DataType", "DataType", true, 8),
        ObjectTypeInfo("Decision", "Decision", false, 0),
        ObjectTypeInfo("Device", "Device", true, 8),
        ObjectTypeInfo("Entity", "Entity", false, 5),
        ObjectTypeInfo("Enumeration", "Enumeration", true, 8),
        ObjectTypeInfo("Event", "Event", false, 0),
        ObjectTypeInfo("Interface", "Interface", false, 8),
        ObjectTypeInfo("Node", "Node", true, 9),
        ObjectTypeInfo("Note", "Note", false, 0),
        ObjectTypeInfo("Object", "Object", false, 5),
        ObjectTypeInfo("Package", "Package", true, 4),
        ObjectTypeInfo("Part", "Part", true, 8),
        ObjectTypeInfo("Port", "UML Port", true, 8),
        ObjectTypeInfo("PrimitiveType", "PrimitiveType", true, 8),
        ObjectTypeInfo("ProvidedInterface", "ProvidedInterface", true, 8),
        ObjectTypeInfo("RequiredInterface", "RequiredInterface", true, 8),
        ObjectTypeInfo("Requirement", "Requirement", true, 19),
        ObjectTypeInfo("Sequence", "Sequence", false, 0),
        ObjectTypeInfo("State", "State Chart Object", true, 20),
        ObjectTypeInfo("StateMachine", "StateMachine", true, 8),
        ObjectTypeInfo("StateNode", "Start End State", false, 59),
        ObjectTypeInfo("Text", "Text", false, 0),
        ObjectTypeInfo("UseCase", "UseCase", false, 7),
    )

    val diagramTypes: List<DiagramTypeInfo> = listOf(
        DiagramTypeInfo("Activity", "Activity"),
        DiagramTypeInfo("Analysis", "Analysis"),
        DiagramTypeInfo("Collaboration", "Collaboration"),
        DiagramTypeInfo("Component", "Component"),
        DiagramTypeInfo("CompositeStructure", "CompositeStructure"),
        DiagramTypeInfo("Custom", "Custom"),
        DiagramTypeInfo("Deployment", "Deployment"),
        DiagramTypeInfo("InteractionOverview", "InteractionOverview"),
        DiagramTypeInfo("Logical", "Logical View"),
        DiagramTypeInfo("Object", "Object"),
        DiagramTypeInfo("Package", "Package"),
        DiagramTypeInfo("Sequence", "Sequence"),
        DiagramTypeInfo("Statechart", "Statechart"),
        DiagramTypeInfo("Timing", "Timing"),
        DiagramTypeInfo("Use Case", "Use Case View"),
    )

    val connectorTypes: List<ConnectorTypeInfo> = listOf(
        ConnectorTypeInfo("Abstraction", "Abstraction"),
        ConnectorTypeInfo("Aggregation", "Aggregation"),
        ConnectorTypeInfo("Assembly", "Assembly"),
        ConnectorTypeInfo("Association", "Association"),
        ConnectorTypeInfo("Collaboration", "Collaboration"),
        ConnectorTypeInfo("CommunicationPath", "CommunicationPath"),
        ConnectorTypeInfo("Connector", "Composite Connector"),
        ConnectorTypeInfo("ControlFlow", "ControlFlow"),
        ConnectorTypeInfo("Delegate", "Delegate"),
        ConnectorTypeInfo("Dependency", "Dependency"),
        ConnectorTypeInfo("Deployment", "Deployment"),
        ConnectorTypeInfo("Extension", "Extension"),
        ConnectorTypeInfo("Generalization", "Generalization"),
        ConnectorTypeInfo("InformationFlow", "InformationFlow"),
        ConnectorTypeInfo("Instantiation", "Instantiation"),
        ConnectorTypeInfo("Nesting", "Nesting"),
        ConnectorTypeInfo("NoteLink", "NoteLink"),
        ConnectorTypeInfo("ObjectFlow", "ObjectFlow"),
        ConnectorTypeInfo("Realisation", "Realisation"),
        ConnectorTypeInfo("Sequence", "Sequence"),
        ConnectorTypeInfo("StateFlow", "StateFlow"),
        ConnectorTypeInfo("UseCase", "UseCase"),
    )
}
