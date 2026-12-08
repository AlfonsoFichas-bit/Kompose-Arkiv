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
        ObjectTypeInfo("ChenAttribute", "Chen Antenna Attribute (○ / ● PK / FK)", true, 8),
        ObjectTypeInfo("ChenEntity", "Chen ER Entity Box", true, 5),
        ObjectTypeInfo("ChenRelationship", "Chen ER Relationship Diamond", true, 0),
        ObjectTypeInfo("ChenSpecialization", "Chen ER Specialization / Generalization Triangle", true, 0),
        ObjectTypeInfo("Class", "Class", true, 5),
        ObjectTypeInfo("Collaboration", "Collaboration", false, 7),
        ObjectTypeInfo("Comment", "Comment", true, 8),
        ObjectTypeInfo("Component", "Component", true, 10),
        ObjectTypeInfo("Constraint", "Constraint", true, 8),
        ObjectTypeInfo("Database", "Database Cylinder", true, 9),
        ObjectTypeInfo("DataType", "DataType", true, 8),
        ObjectTypeInfo("Decision", "Decision", false, 0),
        ObjectTypeInfo("Device", "Device", true, 8),
        ObjectTypeInfo("Entity", "Entity", false, 5),
        ObjectTypeInfo("Enumeration", "Enumeration", true, 8),
        ObjectTypeInfo("Event", "Event", false, 0),
        ObjectTypeInfo("FinalState", "Final State", false, 59),
        ObjectTypeInfo("FlowFinal", "Flow Final Node", false, 59),
        ObjectTypeInfo("ForkJoin", "Fork / Join Synchronization Bar", false, 60),
        ObjectTypeInfo("Fragment", "Sequence Combined Fragment", false, 61),
        ObjectTypeInfo("Interface", "Interface", false, 8),
        ObjectTypeInfo("Lifeline", "Sequence Lifeline", true, 62),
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
        ObjectTypeInfo("SignalReceive", "Accept Event / Receive Signal", true, 8),
        ObjectTypeInfo("SignalSend", "Send Signal Action", true, 8),
        ObjectTypeInfo("State", "State Chart Object", true, 20),
        ObjectTypeInfo("StateMachine", "StateMachine", true, 8),
        ObjectTypeInfo("StateNode", "Start End State", false, 59),
        ObjectTypeInfo("Swimlane", "Activity Partition / Swimlane", false, 0),
        ObjectTypeInfo("Table", "Database Table (ERD)", true, 5),
        ObjectTypeInfo("Text", "Text", false, 0),
        ObjectTypeInfo("UseCase", "UseCase", false, 7),
    )

    val diagramTypes: List<DiagramTypeInfo> = listOf(
        DiagramTypeInfo("Logical", "Class Diagram (UML)"),
        DiagramTypeInfo("Use Case", "Use Case Diagram"),
        DiagramTypeInfo("Sequence", "Sequence Diagram"),
        DiagramTypeInfo("Activity", "Activity Diagram"),
        DiagramTypeInfo("Statechart", "State Machine Diagram"),
        DiagramTypeInfo("Component", "Component Diagram"),
        DiagramTypeInfo("Deployment", "Deployment Diagram"),
        DiagramTypeInfo("Data Modeling", "Entity-Relationship (ERD)"),
        DiagramTypeInfo("Chen ER", "Chen ER Diagram (Simple)"),
        DiagramTypeInfo("Requirements", "Requirements Diagram"),
        DiagramTypeInfo("Architecture", "Software Architecture (C4)"),
        DiagramTypeInfo("Package", "Package Diagram"),
        DiagramTypeInfo("Object", "Object Diagram"),
        DiagramTypeInfo("CompositeStructure", "Composite Structure"),
        DiagramTypeInfo("Collaboration", "Communication Diagram"),
        DiagramTypeInfo("InteractionOverview", "Interaction Overview"),
        DiagramTypeInfo("Timing", "Timing Diagram"),
        DiagramTypeInfo("Analysis", "Analysis Diagram"),
        DiagramTypeInfo("Custom", "Custom Diagram"),
    )

    val connectorTypes: List<ConnectorTypeInfo> = listOf(
        ConnectorTypeInfo("Abstraction", "Abstraction"),
        ConnectorTypeInfo("Aggregation", "Aggregation"),
        ConnectorTypeInfo("Assembly", "Assembly"),
        ConnectorTypeInfo("Association", "Association"),
        ConnectorTypeInfo("AsyncMessage", "Asynchronous Message"),
        ConnectorTypeInfo("ChenAttrLink", "Chen Attribute Antenna Stem"),
        ConnectorTypeInfo("ChenLink", "Chen Relationship-Entity Link"),
        ConnectorTypeInfo("ChenSpecLink", "Chen Specialization Hierarchy Branch"),
        ConnectorTypeInfo("Collaboration", "Collaboration"),
        ConnectorTypeInfo("CommunicationPath", "CommunicationPath"),
        ConnectorTypeInfo("Composition", "Composition"),
        ConnectorTypeInfo("Connector", "Composite Connector"),
        ConnectorTypeInfo("ControlFlow", "ControlFlow"),
        ConnectorTypeInfo("Delegate", "Delegate"),
        ConnectorTypeInfo("Dependency", "Dependency"),
        ConnectorTypeInfo("Deployment", "Deployment"),
        ConnectorTypeInfo("ERManyToMany", "ER Many-to-Many"),
        ConnectorTypeInfo("EROneToMany", "ER One-to-Many"),
        ConnectorTypeInfo("EROneToOne", "ER One-to-One"),
        ConnectorTypeInfo("Extension", "Extension"),
        ConnectorTypeInfo("Generalization", "Generalization"),
        ConnectorTypeInfo("InformationFlow", "InformationFlow"),
        ConnectorTypeInfo("Instantiation", "Instantiation"),
        ConnectorTypeInfo("Nesting", "Nesting"),
        ConnectorTypeInfo("NoteLink", "NoteLink"),
        ConnectorTypeInfo("ObjectFlow", "ObjectFlow"),
        ConnectorTypeInfo("Realisation", "Realisation"),
        ConnectorTypeInfo("ReturnMessage", "Reply / Return Message"),
        ConnectorTypeInfo("Sequence", "Synchronous Message"),
        ConnectorTypeInfo("StateFlow", "StateFlow"),
        ConnectorTypeInfo("UseCase", "UseCase"),
    )
}
