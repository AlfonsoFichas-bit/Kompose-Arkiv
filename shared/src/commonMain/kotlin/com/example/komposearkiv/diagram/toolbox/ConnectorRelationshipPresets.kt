package com.example.komposearkiv.diagram.toolbox

import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology

/**
 * Represents a valid relationship-type switch option in the Properties Inspector ("Tipo de Relación"),
 * strictly scoped by both the active diagram's modeling notation and the connected endpoint types.
 *
 * Each option atomically updates `connectorType` along with notation-dependent fields (`stereotype`,
 * `sourceCard`, `destCard`, `destIsNavigable`, `direction`, `sourceIsAggregate`, `destIsAggregate`)
 * so the canvas and SVG/PNG exporters immediately reflect the visual change without stale state
 * or cross-notation leaks (such as trapping a Chen ER or ERD connector in UML Class types).
 */
data class ConnectorRelationshipOption(
    val id: String,
    val label: String,
    private val matcher: (EaConnector) -> Boolean,
    private val transformer: (EaConnector) -> EaConnector,
) {
    fun isActive(connector: EaConnector): Boolean = matcher(connector)
    fun apply(connector: EaConnector): EaConnector = transformer(connector)
}

/**
 * Resolves the effective notation family for a connector and dispatches to the cohesive preset catalogs:
 * - [ChenAndErConnectorPresets]: Conceptual Chen ER and Physical Crow's Foot ERD
 * - [UmlBehavioralAndReqConnectorPresets]: Use Case, Sequence, Activity, Statechart, and Requirements
 * - [UmlStructuralConnectorPresets]: Class/Logical, Component, Deployment, Architecture (C4), and Package
 */
object ConnectorRelationshipPresets {

    private val AUTO_MANAGED_STEREOTYPES = setOf(
        "include",
        "extend",
        "create",
        "use",
        "delegate",
        "deploy",
        "manifest",
        "https",
        "https/json",
        "events",
        "sql",
        "derivereqt",
        "verify",
        "satisfy",
        "trace",
        "import",
        "access",
        "merge",
        "fk",
    )

    internal fun clearAutoStereotype(current: String): String =
        if (current.trim().lowercase() in AUTO_MANAGED_STEREOTYPES) "" else current

    fun resolveEffectiveFamily(
        diagramType: String?,
        connector: EaConnector,
        sourceObjectType: String?,
        targetObjectType: String?,
    ): String {
        if (sourceObjectType == "Note" || targetObjectType == "Note") {
            return "Note"
        }
        val dType = diagramType?.trim().orEmpty()
        if (dType == "Chen ER" ||
            sourceObjectType in ChenErGeometry.CHEN_OBJECT_TYPES ||
            targetObjectType in ChenErGeometry.CHEN_OBJECT_TYPES ||
            connector.connectorType in ChenErGeometry.CHEN_CONNECTOR_TYPES
        ) {
            return "Chen ER"
        }
        if (dType == "Data Modeling" ||
            connector.connectorType.startsWith("ER") ||
            sourceObjectType == "Table" ||
            targetObjectType == "Table"
        ) {
            return "Data Modeling"
        }
        if (dType.isNotEmpty()) {
            return dType
        }
        return when {
            connector.connectorType in setOf("Sequence", "AsyncMessage", "ReturnMessage") ||
                (sourceObjectType == "Lifeline" && targetObjectType == "Lifeline") -> "Sequence"
            connector.connectorType in setOf("Include", "Extend") ||
                sourceObjectType == "UseCase" || targetObjectType == "UseCase" -> "Use Case"
            connector.connectorType in setOf("ControlFlow", "ObjectFlow") -> "Activity"
            connector.connectorType == "StateFlow" ||
                sourceObjectType == "State" || targetObjectType == "State" -> "Statechart"
            connector.connectorType in setOf("CommunicationPath", "Deployment") -> "Deployment"
            connector.connectorType in setOf("Assembly", "Delegate") -> "Component"
            else -> "Logical"
        }
    }

    fun optionsFor(
        diagramType: String?,
        connector: EaConnector,
        sourceObjectType: String?,
        targetObjectType: String?,
        lang: AppLanguage = AppLanguage.EN,
    ): List<ConnectorRelationshipOption> {
        val family = resolveEffectiveFamily(diagramType, connector, sourceObjectType, targetObjectType)
        return when (family) {
            "Note" -> listOf(
                ConnectorRelationshipOption(
                    id = "note_link",
                    label = UmlTerminology.connectorTypeLabel("NoteLink", "", lang),
                    matcher = { it.connectorType == "NoteLink" },
                    transformer = { base ->
                        base.copy(
                            connectorType = "NoteLink",
                            stereotype = "",
                            sourceCard = "",
                            destCard = "",
                            destIsNavigable = false,
                            direction = "Unspecified",
                        )
                    },
                ),
            )
            "Chen ER" -> ChenAndErConnectorPresets.chenOptions(sourceObjectType, targetObjectType, lang)
            "Data Modeling" -> ChenAndErConnectorPresets.physicalErOptions(lang)
            "Use Case" -> UmlBehavioralAndReqConnectorPresets.useCaseOptions(lang)
            "Sequence" -> UmlBehavioralAndReqConnectorPresets.sequenceOptions(lang)
            "Activity" -> UmlBehavioralAndReqConnectorPresets.activityOptions(lang)
            "Statechart" -> UmlBehavioralAndReqConnectorPresets.statechartOptions(lang)
            "Requirements" -> UmlBehavioralAndReqConnectorPresets.requirementsOptions(lang)
            "Component" -> UmlStructuralConnectorPresets.componentOptions(lang)
            "Deployment" -> UmlStructuralConnectorPresets.deploymentOptions(lang)
            "Architecture" -> UmlStructuralConnectorPresets.architectureC4Options(lang)
            "Package" -> UmlStructuralConnectorPresets.packageOptions(lang)
            else -> UmlStructuralConnectorPresets.classLogicalOptions(lang)
        }
    }
}
