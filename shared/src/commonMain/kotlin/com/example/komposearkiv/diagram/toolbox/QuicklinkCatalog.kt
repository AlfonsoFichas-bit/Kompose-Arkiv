package com.example.komposearkiv.diagram.toolbox

import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str

/**
 * Quicklink suggestions (`QUICKLINK` resource semantics from `docs/08-ui-and-resources.md`).
 * Strictly aligned with canonical UML 2.5, Crow's Foot ERD, Chen ER, C4, and SysML terminology
 * loaded from `values/strings.xml` and `values-es/strings.xml`.
 *
 * Distinguishes two Sparx Enterprise Architect Quick Linker modes:
 * 1. **Create & Connect** (`targetObjectType == null`, dropped onto empty canvas):
 *    Shows `"<Relationship> → <New Target Element>"` and provisions both the new element and connector.
 * 2. **Connect Existing** (`targetObjectType != null`, dropped onto an existing diagram element):
 *    Shows ONLY clean, canonical relationship names without `"→ <Target>"` suffixes, strictly
 *    filtered to valid metamodel relationships between `sourceObjectType` and `targetObjectType`.
 */
data class QuicklinkSuggestion(
    val id: String,
    val label: String,
    val connectorType: String,
    val stereotype: String = "",
    val targetObjectType: String,
    val targetLabel: String,
    val defaultWidth: Int = 170,
    val defaultHeight: Int = 110,
    val defaultDestCard: String? = null,
)

object QuicklinkCatalog {
    fun suggestionsFor(
        diagramType: String,
        sourceObjectType: String,
        targetObjectType: String? = null,
        language: AppLanguage = AppLanguage.EN,
    ): List<QuicklinkSuggestion> {
        if (targetObjectType != null) {
            return connectSuggestionsFor(
                diagramType = diagramType,
                sourceObjectType = sourceObjectType,
                targetObjectType = targetObjectType,
                language = language,
            )
        }
        return createAndConnectSuggestionsFor(
            diagramType = diagramType,
            sourceObjectType = sourceObjectType,
            language = language,
        )
    }

    private fun createAndConnectSuggestionsFor(
        diagramType: String,
        sourceObjectType: String,
        language: AppLanguage,
    ): List<QuicklinkSuggestion> = when (diagramType) {
        "Use Case" -> when (sourceObjectType) {
            "Actor" -> listOf(
                QuicklinkSuggestion("ql_uc_assoc", language.str("ql_uc_assoc_uc"), "Association", "", "UseCase", language.str("obj_use_case"), 172, 86),
                QuicklinkSuggestion("ql_actor_gen", language.str("ql_uc_gen_actor"), "Generalization", "", "Actor", language.str("obj_actor"), 84, 112),
                QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
            )
            "UseCase" -> listOf(
                QuicklinkSuggestion("ql_include", language.str("ql_uc_include"), "Include", "include", "UseCase", language.str("ql_uc_target_included"), 172, 86),
                QuicklinkSuggestion("ql_extend", language.str("ql_uc_extend"), "Extend", "extend", "UseCase", language.str("ql_uc_target_extending"), 172, 86),
                QuicklinkSuggestion("ql_uc_gen", language.str("ql_uc_gen_uc"), "Generalization", "", "UseCase", language.str("ql_uc_target_specialized"), 172, 86),
                QuicklinkSuggestion("ql_uc_assoc", language.str("ql_uc_assoc_actor"), "Association", "", "Actor", language.str("obj_actor"), 84, 112),
                QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
            )
            else -> listOf(
                QuicklinkSuggestion("ql_assoc", language.str("ql_uc_assoc_uc"), "Association", "", "UseCase", language.str("obj_use_case"), 172, 86),
                QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
            )
        }

        "Sequence" -> listOf(
            QuicklinkSuggestion("ql_seq_sync", language.str("ql_seq_sync"), "Sequence", "", "Lifeline", language.str("ql_seq_target_service"), 136, 320),
            QuicklinkSuggestion("ql_seq_async", language.str("ql_seq_async"), "AsyncMessage", "", "Lifeline", language.str("ql_seq_target_worker"), 136, 320),
            QuicklinkSuggestion("ql_seq_ret", language.str("ql_seq_reply"), "ReturnMessage", "", "Lifeline", language.str("ql_seq_target_caller"), 136, 320),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 160, 88),
        )

        "Data Modeling" -> listOf(
            QuicklinkSuggestion("ql_er_1n", language.str("ql_er_1n"), "EROneToMany", "FK", "Table", language.str("ql_er_target_child"), 205, 148),
            QuicklinkSuggestion("ql_er_11", language.str("ql_er_11"), "EROneToOne", "", "Table", language.str("ql_er_target_related"), 205, 148),
            QuicklinkSuggestion("ql_er_nm", language.str("ql_er_nm"), "ERManyToMany", "", "Table", language.str("ql_er_target_assoc"), 205, 136),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
        )

        "Chen ER" -> when (sourceObjectType) {
            "ChenEntity" -> listOf(
                QuicklinkSuggestion("ql_chen_rel", language.str("ql_chen_part_rel"), "ChenLink", "N:M", "ChenRelationship", language.str("ql_chen_target_relates"), 148, 82),
                QuicklinkSuggestion("ql_chen_spec", language.str("ql_chen_spec_isa"), "ChenSpecLink", "", "ChenSpecialization", language.str("ws_node_default_chen_spec_discrim"), 76, 46),
                QuicklinkSuggestion("ql_chen_attr_common", language.str("ql_chen_attr_common"), "ChenAttrLink", "", "ChenAttribute", language.str("ql_chen_target_name"), 28, 28),
                QuicklinkSuggestion("ql_chen_attr_fk", language.str("ql_chen_attr_fk"), "ChenAttrLink", "FK", "ChenAttribute", language.str("ql_chen_target_keyid"), 28, 28),
                QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
            )
            "ChenRelationship" -> listOf(
                QuicklinkSuggestion("ql_chen_ent", language.str("ql_chen_part_ent"), "ChenLink", "", "ChenEntity", language.str("ql_chen_target_entity"), 144, 60),
                QuicklinkSuggestion("ql_chen_attr_common", language.str("ql_chen_attr_common"), "ChenAttrLink", "", "ChenAttribute", language.str("ql_chen_target_qty"), 28, 28),
                QuicklinkSuggestion("ql_chen_attr_fk", language.str("ql_chen_attr_fk"), "ChenAttrLink", "FK", "ChenAttribute", language.str("ql_chen_target_keyid"), 28, 28),
                QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
            )
            "ChenSpecialization" -> listOf(
                QuicklinkSuggestion("ql_chen_sub_ent", language.str("ql_chen_spec_subtype"), "ChenSpecLink", "", "ChenEntity", language.str("ql_chen_target_subtype"), 144, 60),
                QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
            )
            else -> listOf(
                QuicklinkSuggestion("ql_chen_ent_stem", language.str("ql_chen_stem_ent"), "ChenAttrLink", "", "ChenEntity", language.str("ql_chen_target_entity"), 144, 60),
                QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 165, 88),
            )
        }

        "Activity" -> listOf(
            QuicklinkSuggestion("ql_cflow", language.str("ql_act_cflow_action"), "ControlFlow", "", "Action", language.str("obj_action"), 156, 74),
            QuicklinkSuggestion("ql_dec", language.str("ql_act_cflow_decision"), "ControlFlow", "", "Decision", language.str("ql_act_target_decision"), 64, 64),
            QuicklinkSuggestion("ql_fork", language.str("ql_act_cflow_fork"), "ControlFlow", "", "ForkJoin", language.str("ql_act_target_fork"), 140, 16),
            QuicklinkSuggestion("ql_final", language.str("ql_act_cflow_final"), "ControlFlow", "", "FinalState", language.str("ql_act_target_end"), 42, 42),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 160, 88),
        )

        "Statechart" -> listOf(
            QuicklinkSuggestion("ql_sflow", language.str("ql_st_trans_state"), "StateFlow", "", "State", language.str("obj_state"), 174, 96),
            QuicklinkSuggestion("ql_schoice", language.str("ql_st_trans_choice"), "StateFlow", "", "Decision", language.str("ql_st_target_choice"), 58, 58),
            QuicklinkSuggestion("ql_sfinal", language.str("ql_st_trans_final"), "StateFlow", "", "FinalState", language.str("ql_st_target_final"), 42, 42),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 160, 88),
        )

        "Requirements" -> listOf(
            QuicklinkSuggestion("ql_req_derive", language.str("ql_req_derive"), "Dependency", "deriveReqt", "Requirement", language.str("ql_req_target_derived"), 210, 108),
            QuicklinkSuggestion("ql_req_ver", language.str("ql_req_verify"), "Dependency", "verify", "Requirement", language.str("ql_req_target_testcase"), 200, 100),
            QuicklinkSuggestion("ql_req_contain", language.str("ql_req_contain"), "Composition", "", "Requirement", language.str("ql_req_target_subreq"), 210, 108),
            QuicklinkSuggestion("ql_req_trace", language.str("ql_req_trace"), "Abstraction", "trace", "Requirement", language.str("obj_requirement"), 210, 108),
            QuicklinkSuggestion("ql_note", language.str("ql_req_note_rationale"), "NoteLink", "", "Note", language.str("ql_req_target_rationale"), 165, 90),
        )

        "Component" -> listOf(
            QuicklinkSuggestion("ql_cmp_real", language.str("ql_cmp_real"), "Realisation", "", "Interface", language.str("obj_interface"), 164, 96),
            QuicklinkSuggestion("ql_cmp_dep", language.str("ql_cmp_dep"), "Dependency", "use", "Component", language.str("obj_component"), 185, 106),
            QuicklinkSuggestion("ql_cmp_asm", language.str("ql_cmp_asm"), "Assembly", "", "ProvidedInterface", language.str("ql_cmp_target_contract"), 64, 64),
            QuicklinkSuggestion("ql_cmp_art", language.str("ql_cmp_manifest"), "Dependency", "manifest", "Artifact", language.str("obj_artifact"), 165, 92),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 160, 90),
        )

        "Deployment" -> listOf(
            QuicklinkSuggestion("ql_dep_comm", language.str("ql_dep_comm_node"), "CommunicationPath", "HTTPS", "Node", language.str("ql_dep_target_execnode"), 198, 132),
            QuicklinkSuggestion("ql_dep_dev", language.str("ql_dep_comm_device"), "CommunicationPath", "TCP", "Device", language.str("obj_device"), 188, 118),
            QuicklinkSuggestion("ql_dep_deploy", language.str("ql_dep_deploy"), "Deployment", "deploy", "Artifact", language.str("obj_artifact"), 168, 92),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 170, 90),
        )

        "Architecture" -> listOf(
            QuicklinkSuggestion("ql_arch_calls", language.str("ql_arch_https"), "Dependency", "HTTPS/JSON", "Component", language.str("ql_seq_target_service"), 190, 106),
            QuicklinkSuggestion("ql_arch_db", language.str("ql_arch_db"), "Dependency", "SQL", "Database", language.str("ql_arch_target_db"), 164, 114),
            QuicklinkSuggestion("ql_arch_evt", language.str("ql_arch_async"), "AsyncMessage", "events", "Component", language.str("ql_arch_target_consumer"), 190, 106),
            QuicklinkSuggestion("ql_note", language.str("ql_arch_note_adr"), "NoteLink", "", "Note", language.str("ql_arch_target_adr"), 170, 92),
        )

        "Package" -> listOf(
            QuicklinkSuggestion("ql_pkg_imp", language.str("ql_pkg_import"), "Dependency", "import", "Package", language.str("obj_package"), 200, 130),
            QuicklinkSuggestion("ql_pkg_acc", language.str("ql_pkg_access"), "Dependency", "access", "Package", language.str("obj_package"), 200, 130),
            QuicklinkSuggestion("ql_pkg_nest", language.str("ql_pkg_contain"), "Nesting", "", "Package", language.str("ql_pkg_target_subpkg"), 200, 130),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 170, 90),
        )

        else -> listOf(
            QuicklinkSuggestion("ql_assoc", language.str("ql_cls_assoc"), "Association", "", "Class", language.str("obj_class"), 186, 128),
            QuicklinkSuggestion("ql_comp", language.str("ql_cls_comp"), "Composition", "", "Class", language.str("ql_cls_target_part"), 186, 128),
            QuicklinkSuggestion("ql_agg", language.str("ql_cls_agg"), "Aggregation", "", "Class", language.str("ql_cls_target_shared"), 186, 128),
            QuicklinkSuggestion("ql_gen", language.str("ql_cls_gen"), "Generalization", "", "Class", language.str("ql_cls_target_base"), 186, 128),
            QuicklinkSuggestion("ql_real", language.str("ql_cls_real"), "Realisation", "", "Interface", language.str("obj_interface"), 176, 108),
            QuicklinkSuggestion("ql_dep", language.str("ql_cls_dep"), "Dependency", "", "Class", language.str("ql_cls_target_collab"), 186, 128),
            QuicklinkSuggestion("ql_note", language.str("ql_note_link_comment"), "NoteLink", "", "Note", language.str("ql_target_note"), 160, 90),
        )
    }

    /**
     * Clean relationship-only Quick Linker options when dropping onto an **existing** element.
     * Never appends `"→ <TargetType>"` creation suffixes and aligns 1:1 with [ConnectorRelationshipPresets].
     */
    private fun connectSuggestionsFor(
        diagramType: String,
        sourceObjectType: String,
        targetObjectType: String,
        language: AppLanguage,
    ): List<QuicklinkSuggestion> {
        fun opt(
            id: String,
            label: String,
            connectorType: String,
            stereotype: String = "",
            defaultDestCard: String? = null,
        ) = QuicklinkSuggestion(
            id = id,
            label = label,
            connectorType = connectorType,
            stereotype = stereotype,
            targetObjectType = targetObjectType,
            targetLabel = "",
            defaultDestCard = defaultDestCard,
        )

        // Universal UML rule: connecting from or to a Note/Comment uses NoteLink exclusively.
        if (sourceObjectType == "Note" || targetObjectType == "Note") {
            return listOf(opt("ql_conn_note", language.str("conn_note_link"), "NoteLink"))
        }

        return when (diagramType) {
            "Sequence" -> listOf(
                opt("ql_conn_seq_sync", language.str("conn_sequence"), "Sequence"),
                opt("ql_conn_seq_async", language.str("conn_async_message"), "AsyncMessage"),
                opt("ql_conn_seq_ret", language.str("conn_return_message"), "ReturnMessage"),
                opt("ql_conn_seq_create", language.str("tb_seq_create_label"), "Sequence", "create"),
            )

            "Use Case" -> when {
                sourceObjectType == "Actor" && targetObjectType == "Actor" -> listOf(
                    opt("ql_conn_uc_gen", language.str("conn_generalization"), "Generalization"),
                    opt("ql_conn_uc_assoc", language.str("conn_association"), "Association"),
                )
                sourceObjectType == "UseCase" && targetObjectType == "UseCase" -> listOf(
                    opt("ql_conn_uc_inc", language.str("tb_uc_include_label"), "Include", "include"),
                    opt("ql_conn_uc_ext", language.str("tb_uc_extend_label"), "Extend", "extend"),
                    opt("ql_conn_uc_gen", language.str("conn_generalization"), "Generalization"),
                    opt("ql_conn_uc_assoc", language.str("conn_association"), "Association"),
                )
                else -> listOf(
                    opt("ql_conn_uc_assoc", language.str("conn_association"), "Association"),
                    opt("ql_conn_uc_dep", language.str("conn_dependency"), "Dependency"),
                )
            }

            "Data Modeling" -> listOf(
                opt("ql_conn_er_1n", language.str("tb_er_1n_label"), "EROneToMany"),
                opt("ql_conn_er_0n", language.str("conn_er_zero_to_many"), "ERZeroToMany"),
                opt("ql_conn_er_11", language.str("tb_er_11_label"), "EROneToOne"),
                opt("ql_conn_er_nm", language.str("tb_er_nm_label"), "ERManyToMany"),
            )

            "Chen ER" -> when {
                sourceObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                    targetObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> listOf(
                    opt("ql_conn_chen_attr", language.str("tb_chen_attr_link_label"), ChenErGeometry.CONN_CHEN_ATTR_LINK),
                )
                sourceObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
                    targetObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> listOf(
                    opt("ql_conn_chen_spec", language.str("tb_chen_spec_link_label"), ChenErGeometry.CONN_CHEN_SPEC_LINK),
                )
                else -> {
                    val base = listOf(
                        opt("ql_conn_chen_1n", language.str("tb_chen_link_1n_label"), ChenErGeometry.CONN_CHEN_LINK, defaultDestCard = "(1,n)"),
                        opt("ql_conn_chen_0n", language.str("tb_chen_link_0n_label"), ChenErGeometry.CONN_CHEN_LINK, defaultDestCard = "(0,n)"),
                        opt("ql_conn_chen_11", language.str("tb_chen_link_11_label"), ChenErGeometry.CONN_CHEN_LINK, defaultDestCard = "(1,1)"),
                        opt("ql_conn_chen_01", language.str("tb_chen_link_01_label"), ChenErGeometry.CONN_CHEN_LINK, defaultDestCard = "(0,1)"),
                        opt("ql_conn_chen_plain", language.str("tb_chen_link_plain_label"), ChenErGeometry.CONN_CHEN_LINK, defaultDestCard = ""),
                    )
                    if (sourceObjectType == ChenErGeometry.OBJ_CHEN_ENTITY &&
                        targetObjectType == ChenErGeometry.OBJ_CHEN_ENTITY
                    ) {
                        base + opt("ql_conn_chen_spec", language.str("tb_chen_spec_link_label"), ChenErGeometry.CONN_CHEN_SPEC_LINK)
                    } else {
                        base
                    }
                }
            }

            "Activity" -> listOf(
                opt("ql_conn_act_cflow", language.str("conn_control_flow"), "ControlFlow"),
                opt("ql_conn_act_oflow", language.str("conn_object_flow"), "ObjectFlow"),
            )

            "Statechart" -> listOf(
                opt("ql_conn_st_flow", language.str("conn_state_flow"), "StateFlow"),
            )

            "Requirements" -> listOf(
                opt("ql_conn_req_derive", language.str("tb_req_derive_label"), "Dependency", "deriveReqt"),
                opt("ql_conn_req_verify", language.str("tb_req_verify_label"), "Dependency", "verify"),
                opt("ql_conn_req_satisfy", language.str("tb_req_satisfy_label"), "Realisation", "satisfy"),
                opt("ql_conn_req_trace", language.str("tb_req_trace_label"), "Abstraction", "trace"),
                opt("ql_conn_req_contain", language.str("tb_req_contain_label"), "Composition"),
            )

            "Component" -> when {
                targetObjectType == "Interface" -> listOf(
                    opt("ql_conn_cmp_real", language.str("tb_cmp_real_label"), "Realisation"),
                    opt("ql_conn_cmp_use", language.str("tb_cmp_dep_label"), "Dependency", "use"),
                )
                sourceObjectType == "Artifact" || targetObjectType == "Artifact" -> listOf(
                    opt("ql_conn_cmp_man", language.str("tb_dep_manifest_label"), "Dependency", "manifest"),
                    opt("ql_conn_cmp_use", language.str("tb_cmp_dep_label"), "Dependency", "use"),
                )
                sourceObjectType in setOf("ProvidedInterface", "RequiredInterface", "Port") ||
                    targetObjectType in setOf("ProvidedInterface", "RequiredInterface", "Port") -> listOf(
                    opt("ql_conn_cmp_asm", language.str("conn_assembly"), "Assembly"),
                    opt("ql_conn_cmp_del", language.str("tb_cmp_del_label"), "Delegate", "delegate"),
                    opt("ql_conn_cmp_use", language.str("tb_cmp_dep_label"), "Dependency", "use"),
                )
                else -> listOf(
                    opt("ql_conn_cmp_use", language.str("tb_cmp_dep_label"), "Dependency", "use"),
                    opt("ql_conn_cmp_asm", language.str("conn_assembly"), "Assembly"),
                    opt("ql_conn_cmp_del", language.str("tb_cmp_del_label"), "Delegate", "delegate"),
                    opt("ql_conn_cmp_real", language.str("tb_cmp_real_label"), "Realisation"),
                )
            }

            "Deployment" -> when {
                sourceObjectType == "Artifact" || targetObjectType == "Artifact" -> listOf(
                    opt("ql_conn_dep_deploy", language.str("tb_dep_deploy_label"), "Deployment", "deploy"),
                    opt("ql_conn_dep_manifest", language.str("tb_dep_manifest_label"), "Dependency", "manifest"),
                )
                else -> listOf(
                    opt("ql_conn_dep_comm", language.str("tb_dep_comm_label"), "CommunicationPath", "HTTPS"),
                    opt("ql_conn_dep_deploy", language.str("tb_dep_deploy_label"), "Deployment", "deploy"),
                )
            }

            "Architecture" -> when {
                sourceObjectType == "Database" || targetObjectType == "Database" -> listOf(
                    opt("ql_conn_c4_sql", language.str("tb_arch_sql_label"), "Dependency", "SQL"),
                    opt("ql_conn_c4_sync", language.str("tb_arch_sync_label"), "Dependency", "HTTPS/JSON"),
                    opt("ql_conn_c4_async", language.str("tb_arch_async_label"), "AsyncMessage", "events"),
                )
                else -> listOf(
                    opt("ql_conn_c4_sync", language.str("tb_arch_sync_label"), "Dependency", "HTTPS/JSON"),
                    opt("ql_conn_c4_async", language.str("tb_arch_async_label"), "AsyncMessage", "events"),
                )
            }

            "Package" -> listOf(
                opt("ql_conn_pkg_imp", language.str("tb_pkg_import_label"), "Dependency", "import"),
                opt("ql_conn_pkg_acc", language.str("tb_pkg_access_label"), "Dependency", "access"),
                opt("ql_conn_pkg_mrg", language.str("tb_pkg_merge_label"), "Dependency", "merge"),
                opt("ql_conn_pkg_nst", language.str("tb_pkg_contain_label"), "Nesting"),
            )

            else -> when {
                targetObjectType == "Interface" && sourceObjectType != "Interface" -> listOf(
                    opt("ql_conn_cls_real", language.str("conn_realisation"), "Realisation"),
                    opt("ql_conn_cls_dep", language.str("conn_dependency"), "Dependency"),
                    opt("ql_conn_cls_assoc", language.str("conn_association"), "Association"),
                )
                sourceObjectType == "Interface" && targetObjectType == "Interface" -> listOf(
                    opt("ql_conn_cls_gen", language.str("conn_generalization"), "Generalization"),
                    opt("ql_conn_cls_dep", language.str("conn_dependency"), "Dependency"),
                    opt("ql_conn_cls_assoc", language.str("conn_association"), "Association"),
                )
                else -> listOf(
                    opt("ql_conn_cls_assoc", language.str("conn_association"), "Association"),
                    opt("ql_conn_cls_agg", language.str("conn_aggregation"), "Aggregation"),
                    opt("ql_conn_cls_comp", language.str("conn_composition"), "Composition"),
                    opt("ql_conn_cls_gen", language.str("conn_generalization"), "Generalization"),
                    opt("ql_conn_cls_dep", language.str("conn_dependency"), "Dependency"),
                    opt("ql_conn_cls_nest", language.str("conn_nesting"), "Nesting"),
                )
            }
        }
    }
}
