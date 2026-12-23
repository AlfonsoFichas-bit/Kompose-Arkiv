package com.example.komposearkiv.diagram.toolbox

import com.example.komposearkiv.diagram.toolbox.ConnectorRelationshipPresets.clearAutoStereotype
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str

/**
 * Relationship preset options for Structural & Architectural UML notations:
 * Class/Logical, Component, Deployment, C4 Architecture, and Package diagrams.
 */
internal object UmlStructuralConnectorPresets {

    fun componentOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "cmp_real",
            label = lang.str("tb_cmp_real_label"),
            matcher = { it.connectorType == "Realisation" || it.connectorType == "Realization" },
            transformer = { base ->
                base.copy(
                    connectorType = "Realisation",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "cmp_use",
            label = lang.str("tb_cmp_dep_label"),
            matcher = { it.connectorType == "Dependency" },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "use",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "cmp_asm",
            label = UmlTerminology.connectorTypeLabel("Assembly", "", lang),
            matcher = { it.connectorType == "Assembly" },
            transformer = { base ->
                base.copy(
                    connectorType = "Assembly",
                    stereotype = clearAutoStereotype(base.stereotype),
                    destIsNavigable = false,
                    direction = "Unspecified",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "cmp_del",
            label = lang.str("tb_cmp_del_label"),
            matcher = { it.connectorType == "Delegate" },
            transformer = { base ->
                base.copy(
                    connectorType = "Delegate",
                    stereotype = "delegate",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
    )

    fun deploymentOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "dep_comm",
            label = lang.str("tb_dep_comm_label"),
            matcher = { it.connectorType == "CommunicationPath" || it.connectorType == "Association" },
            transformer = { base ->
                base.copy(
                    connectorType = "CommunicationPath",
                    stereotype = if (base.stereotype.lowercase() in setOf("deploy", "manifest")) "HTTPS" else base.stereotype,
                    destIsNavigable = false,
                    direction = "Unspecified",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "dep_deploy",
            label = lang.str("tb_dep_deploy_label"),
            matcher = { it.connectorType == "Deployment" || (it.connectorType == "Dependency" && it.stereotype.equals("deploy", ignoreCase = true)) },
            transformer = { base ->
                base.copy(
                    connectorType = "Deployment",
                    stereotype = "deploy",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "dep_manifest",
            label = lang.str("tb_dep_manifest_label"),
            matcher = { it.connectorType == "Dependency" && !it.stereotype.equals("deploy", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "manifest",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
    )

    fun architectureC4Options(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "c4_sync",
            label = lang.str("tb_arch_sync_label"),
            matcher = { it.connectorType == "Dependency" && !it.stereotype.equals("SQL", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "HTTPS/JSON",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "c4_async",
            label = lang.str("tb_arch_async_label"),
            matcher = { it.connectorType == "AsyncMessage" },
            transformer = { base ->
                base.copy(
                    connectorType = "AsyncMessage",
                    stereotype = "events",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "c4_sql",
            label = lang.str("tb_arch_sql_label"),
            matcher = { it.connectorType == "Dependency" && it.stereotype.equals("SQL", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "SQL",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
    )

    fun packageOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "pkg_import",
            label = lang.str("tb_pkg_import_label"),
            matcher = { it.connectorType == "Dependency" && (it.stereotype.isBlank() || it.stereotype.equals("import", ignoreCase = true)) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "import",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "pkg_access",
            label = lang.str("tb_pkg_access_label"),
            matcher = { it.connectorType == "Dependency" && it.stereotype.equals("access", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "access",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "pkg_merge",
            label = lang.str("tb_pkg_merge_label"),
            matcher = { it.connectorType == "Dependency" && it.stereotype.equals("merge", ignoreCase = true) },
            transformer = { base ->
                base.copy(
                    connectorType = "Dependency",
                    stereotype = "merge",
                    destIsNavigable = true,
                    direction = "Source -> Destination",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "pkg_nest",
            label = lang.str("tb_pkg_contain_label"),
            matcher = { it.connectorType == "Nesting" },
            transformer = { base ->
                base.copy(
                    connectorType = "Nesting",
                    stereotype = "",
                    destIsNavigable = false,
                    direction = "Unspecified",
                )
            },
        ),
    )

    fun classLogicalOptions(lang: AppLanguage): List<ConnectorRelationshipOption> {
        val assocFamily = setOf("Association", "Aggregation", "Composition")
        return listOf(
            ConnectorRelationshipOption(
                id = "cls_assoc",
                label = UmlTerminology.connectorTypeLabel("Association", "", lang),
                matcher = { it.connectorType == "Association" },
                transformer = { base ->
                    val preserveArrow = base.connectorType in assocFamily
                    base.copy(
                        connectorType = "Association",
                        stereotype = clearAutoStereotype(base.stereotype),
                        sourceIsAggregate = 0,
                        destIsAggregate = 0,
                        sourceIsNavigable = if (preserveArrow) base.sourceIsNavigable else false,
                        destIsNavigable = if (preserveArrow) base.destIsNavigable else false,
                        direction = if (preserveArrow) base.direction else "Unspecified",
                    )
                },
            ),
            ConnectorRelationshipOption(
                id = "cls_agg",
                label = UmlTerminology.connectorTypeLabel("Aggregation", "", lang),
                matcher = { it.connectorType == "Aggregation" },
                transformer = { base ->
                    val preserveArrow = base.connectorType in assocFamily
                    base.copy(
                        connectorType = "Aggregation",
                        stereotype = clearAutoStereotype(base.stereotype),
                        sourceIsAggregate = 1,
                        destIsAggregate = 0,
                        sourceIsNavigable = false,
                        destIsNavigable = if (preserveArrow) base.destIsNavigable else false,
                        direction = if (preserveArrow && base.destIsNavigable) "Source -> Destination" else "Unspecified",
                    )
                },
            ),
            ConnectorRelationshipOption(
                id = "cls_comp",
                label = UmlTerminology.connectorTypeLabel("Composition", "", lang),
                matcher = { it.connectorType == "Composition" },
                transformer = { base ->
                    val preserveArrow = base.connectorType in assocFamily
                    base.copy(
                        connectorType = "Composition",
                        stereotype = clearAutoStereotype(base.stereotype),
                        sourceIsAggregate = 2,
                        destIsAggregate = 0,
                        sourceIsNavigable = false,
                        destIsNavigable = if (preserveArrow) base.destIsNavigable else false,
                        direction = if (preserveArrow && base.destIsNavigable) "Source -> Destination" else "Unspecified",
                    )
                },
            ),
            ConnectorRelationshipOption(
                id = "cls_gen",
                label = UmlTerminology.connectorTypeLabel("Generalization", "", lang),
                matcher = { it.connectorType == "Generalization" },
                transformer = { base ->
                    base.copy(
                        connectorType = "Generalization",
                        stereotype = clearAutoStereotype(base.stereotype),
                        sourceIsAggregate = 0,
                        destIsAggregate = 0,
                        destIsNavigable = true,
                        direction = "Source -> Destination",
                    )
                },
            ),
            ConnectorRelationshipOption(
                id = "cls_real",
                label = UmlTerminology.connectorTypeLabel("Realisation", "", lang),
                matcher = { it.connectorType == "Realisation" || it.connectorType == "Realization" },
                transformer = { base ->
                    base.copy(
                        connectorType = "Realisation",
                        stereotype = clearAutoStereotype(base.stereotype),
                        sourceIsAggregate = 0,
                        destIsAggregate = 0,
                        destIsNavigable = true,
                        direction = "Source -> Destination",
                    )
                },
            ),
            ConnectorRelationshipOption(
                id = "cls_dep",
                label = UmlTerminology.connectorTypeLabel("Dependency", "", lang),
                matcher = { it.connectorType == "Dependency" },
                transformer = { base ->
                    base.copy(
                        connectorType = "Dependency",
                        stereotype = clearAutoStereotype(base.stereotype),
                        sourceIsAggregate = 0,
                        destIsAggregate = 0,
                        destIsNavigable = true,
                        direction = "Source -> Destination",
                    )
                },
            ),
            ConnectorRelationshipOption(
                id = "cls_nest",
                label = UmlTerminology.connectorTypeLabel("Nesting", "", lang),
                matcher = { it.connectorType == "Nesting" },
                transformer = { base ->
                    base.copy(
                        connectorType = "Nesting",
                        stereotype = clearAutoStereotype(base.stereotype),
                        sourceIsAggregate = 0,
                        destIsAggregate = 0,
                        sourceIsNavigable = false,
                        destIsNavigable = false,
                        direction = "Unspecified",
                    )
                },
            ),
        )
    }
}
