package com.example.komposearkiv.model

import androidx.compose.ui.graphics.Color

enum class NavRailDestination {
    Mail,
    Calendar,
    Contacts,
    ToDo,
    OrgChart,
    Feed,
    Viva,
    OneDrive,
    MoreApps,
}

/**
 * Full Enterprise Architect Fluent Ribbon Tabs matching `docs/stitch_fluent_modern_ui_redesign/`.
 */
enum class RibbonTab(val label: String) {
    Start("Start"),
    Design("Design"),
    Layout("Layout"),
    Develop("Develop"),
    Publish("Publish"),
    Simulate("Simulate"),
    Specialize("Specialize"),
    Construct("Construct"),
    Execute("Execute"),
    Configure("Configure"),
}

/**
 * Active main center workspace mode.
 */
enum class WorkspaceViewMode(val tabTitle: String) {
    StartPage("Start Page"),
    DiagramEditor("Diagram"),
    SpecificationManager("Specification Manager"),
    RelationshipMatrix("Relationship Matrix"),
    SqlModelSearch("SQL Model Search"),
    EngineeringTools("Engineering Workbench"),
}

/**
 * Engineering tools sub-tab when opening Develop / Publish / Simulate / Specialize / Configure.
 */
enum class EngineeringSubTab(val label: String) {
    CodeEngineering("Code Engineering"),
    Interchange("XMI / PlantUML"),
    Documentation("Documentation"),
    Scripting("EA Scripting"),
    Simulation("BPSim Simulator"),
    MdgProfiles("MDG & Profiles"),
    Baselines("Baselines & Locks"),
}

/**
 * Perspectives filter matching Enterprise Architect's top-right Perspective selector.
 */
enum class EaPerspective(
    val label: String,
    val diagramTypes: List<String>,
) {
    AllPerspectives(
        label = "All Perspectives",
        diagramTypes = listOf(
            "Logical", "Use Case", "Sequence", "Activity", "Statechart",
            "Component", "Deployment", "Data Modeling", "Chen ER", "Requirements", "Architecture", "Package",
        ),
    ),
    UmlCore(
        label = "UML 2.5 Core",
        diagramTypes = listOf("Logical", "Use Case", "Sequence", "Activity", "Statechart", "Package", "Object"),
    ),
    SoftwareArch(
        label = "Software Architecture",
        diagramTypes = listOf("Architecture", "Component", "Deployment", "Logical", "Sequence"),
    ),
    DataEngineering(
        label = "Data Modeling & ERD",
        diagramTypes = listOf("Chen ER", "Data Modeling", "Logical", "Deployment"),
    ),
    RequirementsSpecs(
        label = "Requirements & Analysis",
        diagramTypes = listOf("Requirements", "Use Case", "Activity"),
    ),
}

/**
 * Element visual style presets for the Fluent Layout Ribbon.
 */
enum class ElementStylePreset(
    val label: String,
    val fillRgb: Int,
    val borderRgb: Int,
    val fontRgb: Int,
    val swatchColor: Color,
) {
    Default("Default Style", -1, -1, -1, Color(0xFFFFFFFF)),
    FluentBlueprint("Fluent Blueprint", 0xEFF6FF, 0x0078D4, 0x0F172A, Color(0xFFDBEAFE)),
    DomainEmerald("Domain Entity", 0xECFDF5, 0x059669, 0x064E3B, Color(0xFFD1FAE5)),
    AggregateAmber("Aggregate Root", 0xFFFBEB, 0xD97706, 0x78350F, Color(0xFFFEF3C7)),
    ServiceViolet("Service / Contract", 0xF5F3FF, 0x7C3AED, 0x4C1D95, Color(0xFFEDE9FE)),
    AlertRose("Critical / Hotspot", 0xFFF1F2, 0xE11D48, 0x881337, Color(0xFFFFE4E6)),
    DarkSlate("Dark Slate Card", 0x1E293B, 0x0F172A, 0xF8FAFC, Color(0xFF1E293B)),
}

enum class FolderKind {
    Inbox,
    Folder,
    Drafts,
    Sent,
    Deleted,
    Junk,
    Archive,
}

data class AvatarAppearance(
    val backgroundColor: Color,
    val skinColor: Color,
    val hairColor: Color,
    val shirtColor: Color,
    val longHair: Boolean = false,
    val hasGlasses: Boolean = false,
    val hasBeard: Boolean = false,
)
