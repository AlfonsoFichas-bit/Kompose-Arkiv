package com.example.komposearkiv.diagram.toolbox

import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str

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

    private fun clearAutoStereotype(current: String): String =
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

            "Chen ER" -> chenOptions(sourceObjectType, targetObjectType, lang)

            "Data Modeling" -> physicalErOptions(lang)

            "Use Case" -> useCaseOptions(lang)

            "Sequence" -> sequenceOptions(lang)

            "Activity" -> activityOptions(lang)

            "Statechart" -> statechartOptions(lang)

            "Component" -> componentOptions(lang)

            "Deployment" -> deploymentOptions(lang)

            "Architecture" -> architectureC4Options(lang)

            "Requirements" -> requirementsOptions(lang)

            "Package" -> packageOptions(lang)

            else -> classLogicalOptions(lang)
        }
    }

    private fun chenOptions(
        sourceObjectType: String?,
        targetObjectType: String?,
        lang: AppLanguage,
    ): List<ConnectorRelationshipOption> {
        // 1. Antenna stem connected to a ChenAttribute dot (○ / ●)
        if (sourceObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
            targetObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
        ) {
            return listOf(
                ConnectorRelationshipOption(
                    id = "chen_attr_stem",
                    label = lang.str("tb_chen_attr_link_label"),
                    matcher = { true },
                    transformer = { base ->
                        base.copy(
                            connectorType = ChenErGeometry.CONN_CHEN_ATTR_LINK,
                            stereotype = "",
                            name = "",
                            sourceCard = "",
                            destCard = "",
                            destIsNavigable = false,
                            direction = "Unspecified",
                        )
                    },
                ),
            )
        }

        // 2. Branch connected to an inverted Specialization triangle (▽)
        if (sourceObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
            targetObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
        ) {
            return listOf(
                ConnectorRelationshipOption(
                    id = "chen_spec_branch",
                    label = lang.str("tb_chen_spec_link_label"),
                    matcher = { true },
                    transformer = { base ->
                        base.copy(
                            connectorType = ChenErGeometry.CONN_CHEN_SPEC_LINK,
                            stereotype = "",
                            sourceCard = "",
                            destCard = "",
                            destIsNavigable = false,
                            direction = "Unspecified",
                        )
                    },
                ),
            )
        }

        // 3. Entity <-> Diamond (or Entity <-> Entity) participation variants
        val participationCards = listOf(
            Triple("chen_1n", lang.str("tb_chen_link_1n_label"), "(1,n)"),
            Triple("chen_0n", lang.str("tb_chen_link_0n_label"), "(0,n)"),
            Triple("chen_11", lang.str("tb_chen_link_11_label"), "(1,1)"),
            Triple("chen_01", lang.str("tb_chen_link_01_label"), "(0,1)"),
            Triple("chen_plain", lang.str("tb_chen_link_plain_label"), ""),
        ).map { (id, label, card) ->
            ConnectorRelationshipOption(
                id = id,
                label = label,
                matcher = { c ->
                    c.connectorType == ChenErGeometry.CONN_CHEN_LINK &&
                        c.destCard.ifBlank { c.sourceCard }.trim().equals(card, ignoreCase = true)
                },
                transformer = { base ->
                    base.copy(
                        connectorType = ChenErGeometry.CONN_CHEN_LINK,
                        stereotype = "",
                        sourceCard = "",
                        destCard = card,
                        sourceIsNavigable = false,
                        destIsNavigable = false,
                        direction = "Unspecified",
                    )
                },
            )
        }

        val bothEntities = sourceObjectType == ChenErGeometry.OBJ_CHEN_ENTITY &&
            targetObjectType == ChenErGeometry.OBJ_CHEN_ENTITY
        return if (bothEntities) {
            participationCards + ConnectorRelationshipOption(
                id = "chen_direct_spec",
                label = lang.str("tb_chen_spec_link_label"),
                matcher = { it.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK },
                transformer = { base ->
                    base.copy(
                        connectorType = ChenErGeometry.CONN_CHEN_SPEC_LINK,
                        stereotype = "",
                        sourceCard = "",
                        destCard = "",
                        destIsNavigable = false,
                        direction = "Unspecified",
                    )
                },
            )
        } else {
            participationCards
        }
    }

    private fun physicalErOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
        ConnectorRelationshipOption(
            id = "er_1n",
            label = UmlTerminology.connectorTypeLabel("EROneToMany", "", lang),
            matcher = { c ->
                c.connectorType == "EROneToMany" &&
                    !(c.sourceCard.trim() == "1" && c.destCard.trim() == "0..*")
            },
            transformer = { base ->
                base.copy(
                    connectorType = "EROneToMany",
                    stereotype = "",
                    sourceCard = "1",
                    destCard = "1..*",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "er_0n",
            label = UmlTerminology.connectorTypeLabel("ERZeroToMany", "", lang),
            matcher = { c ->
                c.connectorType == "ERZeroToMany" ||
                    (c.connectorType == "EROneToMany" && c.sourceCard.trim() == "1" && c.destCard.trim() == "0..*")
            },
            transformer = { base ->
                base.copy(
                    connectorType = "ERZeroToMany",
                    stereotype = "",
                    sourceCard = "1",
                    destCard = "0..*",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "er_11",
            label = UmlTerminology.connectorTypeLabel("EROneToOne", "", lang),
            matcher = { it.connectorType == "EROneToOne" },
            transformer = { base ->
                base.copy(
                    connectorType = "EROneToOne",
                    stereotype = "",
                    sourceCard = "1",
                    destCard = "0..1",
                )
            },
        ),
        ConnectorRelationshipOption(
            id = "er_mn",
            label = UmlTerminology.connectorTypeLabel("ERManyToMany", "", lang),
            matcher = { it.connectorType == "ERManyToMany" },
            transformer = { base ->
                base.copy(
                    connectorType = "ERManyToMany",
                    stereotype = "",
                    sourceCard = "0..*",
                    destCard = "0..*",
                )
            },
        ),
    )

    private fun useCaseOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun sequenceOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun activityOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun statechartOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun componentOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun deploymentOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun architectureC4Options(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun requirementsOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun packageOptions(lang: AppLanguage): List<ConnectorRelationshipOption> = listOf(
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

    private fun classLogicalOptions(lang: AppLanguage): List<ConnectorRelationshipOption> {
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
