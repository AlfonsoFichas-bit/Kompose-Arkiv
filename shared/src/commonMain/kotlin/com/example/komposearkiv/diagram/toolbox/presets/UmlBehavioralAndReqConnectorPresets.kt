package com.example.komposearkiv.diagram.toolbox

import com.example.komposearkiv.diagram.toolbox.ConnectorRelationshipPresets.clearAutoStereotype
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str

/**
 * Relationship preset options for Behavioral UML and Requirements notations:
 * Use Case, Sequence, Activity, Statechart, and SysML/EA Requirements.
 */
internal object UmlBehavioralAndReqConnectorPresets {

    fun useCaseOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "uc_assoc",
            label = UmlTerminology.connectorTypeLabel("Association", "", lang),
            matcher = { it.connectorType == "Association" },
            transformer = { base ->
                base.copy(
                    connectorType = "Association",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = false,
                    direction = "Unspecified",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "uc_include",
            label = lang.str("tb_uc_include_label"),
            matcher = {
                it.connectorType == "Include" ||
                    (it.connectorType == "Dependency" && it.stereotype.equals("include", ignoreCase = true))
            },
            transformer = { base ->
                base.copy(
                    connectorType = "Include",
                    stereotype = "include",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "uc_extend",
            label = lang.str("tb_uc_extend_label"),
            matcher = {
                it.connectorType == "Extend" ||
                    (it.connectorType == "Dependency" && it.stereotype.equals("extend", ignoreCase = true))
            },
            transformer = { base ->
                base.copy(
                    connectorType = "Extend",
                    stereotype = "extend",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "uc_gen",
            label = UmlTerminology.connectorTypeLabel("Generalization", "", lang),
            matcher = { it.connectorType == "Generalization" },
            transformer = { base ->
                base.copy(
                    connectorType = "Generalization",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
    )

    fun sequenceOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "seq_sync",
            label = UmlTerminology.connectorTypeLabel("Sequence", "", lang),
            matcher = { it.connectorType == "Sequence" && !it.stereotype.equals("create", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Sequence",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "seq_async",
            label = UmlTerminology.connectorTypeLabel("AsyncMessage", "", lang),
            matcher = { it.connectorType == "AsyncMessage" },
            transformer = { base ->
                base.copy(
                    connectorType = "AsyncMessage",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "seq_return",
            label = UmlTerminology.connectorTypeLabel("ReturnMessage", "", lang),
            matcher = { it.connectorType == "ReturnMessage" },
            transformer = { base ->
                base.copy(
                    connectorType = "ReturnMessage",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "seq_create",
            label = lang.str("tb_seq_create_label"),
            matcher = { it.connectorType == "Sequence" && it.stereotype.equals("create", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Sequence",
                    stereotype = "create",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
    )

    fun activityOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "act_control",
            label = UmlTerminology.connectorTypeLabel("ControlFlow", "", lang),
            matcher = { it.connectorType == "ControlFlow" },
            transformer = { base ->
                base.copy(
                    connectorType = "ControlFlow",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "act_object",
            label = UmlTerminology.connectorTypeLabel("ObjectFlow", "", lang),
            matcher = { it.connectorType == "ObjectFlow" },
            transformer = { base ->
                base.copy(
                    connectorType = "ObjectFlow",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
    )

    fun statechartOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "st_flow",
            label = UmlTerminology.connectorTypeLabel("StateFlow", "", lang),
            matcher = { it.connectorType == "StateFlow" },
            transformer = { base ->
                base.copy(
                    connectorType = "StateFlow",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
    )

    fun requirementsOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "req_derive",
            label = lang.str("tb_req_derive_label"),
            matcher = { it.connectorType == "Dependency" && it.stereotype.equals("deriveReqt", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "deriveReqt",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "req_verify",
            label = lang.str("tb_req_verify_label"),
            matcher = { it.connectorType == "Dependency" && it.stereotype.equals("verify", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "verify",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "req_satisfy",
            label = lang.str("tb_req_satisfy_label"),
            matcher = { it.connectorType == "Realisation" || it.stereotype.equals("satisfy", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Realisation",
                    stereotype = "satisfy",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "req_trace",
            label = lang.str("tb_req_trace_label"),
            matcher = { it.connectorType == "Abstraction" || it.stereotype.equals("trace", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Abstraction",
                    stereotype = "trace",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "req_contain",
            label = lang.str("tb_req_contain_label"),
            matcher = { it.connectorType == "Composition" },
            transformer = { base ->
                base.copy(
                    connectorType = "Composition",
                    stereotype = "",
                    sourceIsAggregate = 2,
                    destIsAggregate = 0,
                )
            },
        ),
    )
}
