package com.example.komposearkiv.diagram.toolbox

import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str

/**
 * Tool item in the UML Toolbox strictly scoped by diagram type (`docs/08-ui-and-resources.md`).
 * Standardized against UML 2.5, Crow's Foot ERD, Chen ER, C4 Architecture, and SysML specifications
 * loaded from `values/strings.xml` and `values-es/strings.xml`.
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

    fun allowedObjectTypesForDiagram(diagramType: String): Set<String> {
        val base = categoriesForDiagramType(diagramType, AppLanguage.EN)
            .flatMap { it.items }
            .filterIsInstance<ToolboxEntry.NodeTool>()
            .map { it.objectType }
            .toMutableSet()
        if ("InitialState" in base || "StateNode" in base) {
            base += "InitialState"
            base += "StateNode"
        }
        return base
    }

    fun isObjectTypeAllowedInDiagram(diagramType: String, objectType: String): Boolean =
        objectType in allowedObjectTypesForDiagram(diagramType)

    fun categoriesForDiagramType(
        diagramType: String,
        language: AppLanguage = AppLanguage.EN,
    ): List<ToolboxCategory> =
        when (diagramType) {
            "Use Case" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_uc_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("uc_boundary", language.str("obj_boundary"), language.str("tb_uc_boundary_desc"), "Boundary", 360, 270, "system"),
                        ToolboxEntry.NodeTool("uc_actor", language.str("obj_actor"), language.str("tb_uc_actor_desc"), "Actor", 84, 112),
                        ToolboxEntry.NodeTool("uc_usecase", language.str("obj_use_case"), language.str("tb_uc_usecase_desc"), "UseCase", 172, 86),
                        ToolboxEntry.NodeTool("uc_note", language.str("obj_note"), language.str("tb_uc_note_desc"), "Note", 165, 88),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_uc_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_assoc", language.str("conn_association"), language.str("tb_uc_assoc_desc"), "Association"),
                        ToolboxEntry.ConnectorTool("rel_include", language.str("tb_uc_include_label"), language.str("tb_uc_include_desc"), "Include", stereotype = "include"),
                        ToolboxEntry.ConnectorTool("rel_extend", language.str("tb_uc_extend_label"), language.str("tb_uc_extend_desc"), "Extend", stereotype = "extend"),
                        ToolboxEntry.ConnectorTool("rel_gen", language.str("conn_generalization"), language.str("tb_uc_gen_desc"), "Generalization"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_elem_desc"), "NoteLink"),
                    ),
                ),
            )

            "Sequence" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_seq_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("seq_lifeline", language.str("obj_lifeline"), language.str("tb_seq_lifeline_desc"), "Lifeline", 136, 320),
                        ToolboxEntry.NodeTool("seq_actor", language.str("tb_seq_actor_label"), language.str("tb_seq_actor_desc"), "Lifeline", 124, 320, "actor"),
                        ToolboxEntry.NodeTool("seq_boundary", language.str("tb_seq_boundary_label"), language.str("tb_seq_boundary_desc"), "Lifeline", 136, 320, "boundary"),
                        ToolboxEntry.NodeTool("seq_control", language.str("tb_seq_control_label"), language.str("tb_seq_control_desc"), "Lifeline", 136, 320, "control"),
                        ToolboxEntry.NodeTool("seq_entity", language.str("tb_seq_entity_label"), language.str("tb_seq_entity_desc"), "Lifeline", 136, 320, "entity"),
                        ToolboxEntry.NodeTool("seq_fragment", language.str("tb_seq_alt_label"), language.str("tb_seq_alt_desc"), "Fragment", 360, 170, "alt"),
                        ToolboxEntry.NodeTool("seq_loop", language.str("tb_seq_loop_label"), language.str("tb_seq_loop_desc"), "Fragment", 340, 150, "loop"),
                        ToolboxEntry.NodeTool("seq_opt", language.str("tb_seq_opt_label"), language.str("tb_seq_opt_desc"), "Fragment", 340, 140, "opt"),
                        ToolboxEntry.NodeTool("seq_note", language.str("obj_note"), language.str("tb_seq_note_desc"), "Note", 165, 86),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_seq_msgs"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("msg_sync", language.str("conn_sequence"), language.str("tb_seq_sync_desc"), "Sequence"),
                        ToolboxEntry.ConnectorTool("msg_async", language.str("conn_async_message"), language.str("tb_seq_async_desc"), "AsyncMessage"),
                        ToolboxEntry.ConnectorTool("msg_return", language.str("conn_return_message"), language.str("tb_seq_reply_desc"), "ReturnMessage"),
                        ToolboxEntry.ConnectorTool("msg_create", language.str("tb_seq_create_label"), language.str("tb_seq_create_desc"), "Sequence", stereotype = "create"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_comment_desc"), "NoteLink"),
                    ),
                ),
            )

            "Data Modeling" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_er_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("er_table", language.str("tb_er_table_label"), language.str("tb_er_table_desc"), "Table", 205, 148, "table"),
                        ToolboxEntry.NodeTool("er_junction", language.str("tb_er_junction_label"), language.str("tb_er_junction_desc"), "Table", 205, 136, "junction"),
                        ToolboxEntry.NodeTool("er_view", language.str("tb_er_view_label"), language.str("tb_er_view_desc"), "Table", 195, 120, "view"),
                        ToolboxEntry.NodeTool("er_enum", language.str("tb_er_enum_label"), language.str("tb_er_enum_desc"), "Enumeration", 170, 110, "lookup"),
                        ToolboxEntry.NodeTool("er_note", language.str("tb_er_note_label"), language.str("tb_er_note_desc"), "Note", 170, 90),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_er_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("er_1n", language.str("tb_er_1n_label"), language.str("tb_er_1n_desc"), "EROneToMany"),
                        ToolboxEntry.ConnectorTool("er_11", language.str("tb_er_11_label"), language.str("tb_er_11_desc"), "EROneToOne"),
                        ToolboxEntry.ConnectorTool("er_nm", language.str("tb_er_nm_label"), language.str("tb_er_nm_desc"), "ERManyToMany"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            "Chen ER" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_chen_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("chen_entity", language.str("tb_chen_entity_label"), language.str("tb_chen_entity_desc"), "ChenEntity", 144, 60),
                        ToolboxEntry.NodeTool("chen_rel", language.str("obj_chen_relationship"), language.str("tb_chen_rel_desc"), "ChenRelationship", 148, 82, "N:M"),
                        ToolboxEntry.NodeTool("chen_spec", language.str("tb_chen_spec_label"), language.str("tb_chen_spec_desc"), "ChenSpecialization", 76, 46, ""),
                        ToolboxEntry.NodeTool("chen_attr_common", language.str("tb_chen_attr_common_label"), language.str("tb_chen_attr_common_desc"), "ChenAttribute", 28, 28, ""),
                        ToolboxEntry.NodeTool("chen_attr_fk", language.str("tb_chen_attr_fk_label"), language.str("tb_chen_attr_fk_desc"), "ChenAttribute", 28, 28, "FK"),
                        ToolboxEntry.NodeTool("chen_note", language.str("obj_note"), language.str("tb_chen_note_desc"), "Note", 165, 88),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_chen_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("chen_link_1n", language.str("tb_chen_link_1n_label"), language.str("tb_chen_link_1n_desc"), "ChenLink"),
                        ToolboxEntry.ConnectorTool("chen_link_0n", language.str("tb_chen_link_0n_label"), language.str("tb_chen_link_0n_desc"), "ChenLink", stereotype = "(0,n)"),
                        ToolboxEntry.ConnectorTool("chen_link_11", language.str("tb_chen_link_11_label"), language.str("tb_chen_link_11_desc"), "ChenLink", stereotype = "(1,1)"),
                        ToolboxEntry.ConnectorTool("chen_spec_link", language.str("tb_chen_spec_link_label"), language.str("tb_chen_spec_link_desc"), "ChenSpecLink"),
                        ToolboxEntry.ConnectorTool("chen_attr_link", language.str("tb_chen_attr_link_label"), language.str("tb_chen_attr_link_desc"), "ChenAttrLink"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            "Component" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_cmp_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("cmp_comp", language.str("obj_component"), language.str("tb_cmp_comp_desc"), "Component", 185, 106),
                        ToolboxEntry.NodeTool("cmp_iface", language.str("obj_interface"), language.str("tb_cmp_iface_desc"), "Interface", 164, 96, "interface"),
                        ToolboxEntry.NodeTool("cmp_prov", language.str("tb_cmp_prov_label"), language.str("tb_cmp_prov_desc"), "ProvidedInterface", 64, 64),
                        ToolboxEntry.NodeTool("cmp_req", language.str("tb_cmp_req_label"), language.str("tb_cmp_req_desc"), "RequiredInterface", 64, 64),
                        ToolboxEntry.NodeTool("cmp_port", language.str("obj_port"), language.str("tb_cmp_port_desc"), "Port", 36, 36),
                        ToolboxEntry.NodeTool("cmp_artifact", language.str("obj_artifact"), language.str("tb_cmp_art_desc"), "Artifact", 165, 92),
                        ToolboxEntry.NodeTool("cmp_note", language.str("obj_note"), language.str("tb_cmp_note_desc"), "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_cmp_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_real", language.str("tb_cmp_real_label"), language.str("tb_cmp_real_desc"), "Realisation"),
                        ToolboxEntry.ConnectorTool("rel_dep", language.str("tb_cmp_dep_label"), language.str("tb_cmp_dep_desc"), "Dependency"),
                        ToolboxEntry.ConnectorTool("rel_asm", language.str("conn_assembly"), language.str("tb_cmp_asm_desc"), "Assembly"),
                        ToolboxEntry.ConnectorTool("rel_del", language.str("tb_cmp_del_label"), language.str("tb_cmp_del_desc"), "Delegate"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            "Deployment" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_dep_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("dep_node", language.str("obj_node"), language.str("tb_dep_node_desc"), "Node", 198, 132),
                        ToolboxEntry.NodeTool("dep_env", language.str("tb_dep_env_label"), language.str("tb_dep_env_desc"), "Node", 192, 122, "executionEnvironment"),
                        ToolboxEntry.NodeTool("dep_device", language.str("tb_dep_dev_label"), language.str("tb_dep_dev_desc"), "Device", 188, 118, "device"),
                        ToolboxEntry.NodeTool("dep_artifact", language.str("tb_dep_art_label"), language.str("tb_dep_art_desc"), "Artifact", 168, 92, "artifact"),
                        ToolboxEntry.NodeTool("dep_zone", language.str("tb_dep_zone_label"), language.str("tb_dep_zone_desc"), "Boundary", 350, 250, "vpc"),
                        ToolboxEntry.NodeTool("dep_note", language.str("obj_note"), language.str("tb_dep_note_desc"), "Note", 170, 90),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_dep_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_comm", language.str("tb_dep_comm_label"), language.str("tb_dep_comm_desc"), "CommunicationPath", stereotype = "HTTPS"),
                        ToolboxEntry.ConnectorTool("rel_deploy", language.str("tb_dep_deploy_label"), language.str("tb_dep_deploy_desc"), "Deployment", stereotype = "deploy"),
                        ToolboxEntry.ConnectorTool("rel_manifest", language.str("tb_dep_manifest_label"), language.str("tb_dep_manifest_desc"), "Dependency", stereotype = "manifest"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            "Architecture" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_arch_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("arch_boundary", language.str("obj_boundary"), language.str("tb_arch_boundary_desc"), "Boundary", 360, 260, "system"),
                        ToolboxEntry.NodeTool("arch_person", language.str("tb_arch_person_label"), language.str("tb_arch_person_desc"), "Actor", 88, 112, "person"),
                        ToolboxEntry.NodeTool("arch_system", language.str("tb_arch_sys_label"), language.str("tb_arch_sys_desc"), "Component", 195, 108, "Software System"),
                        ToolboxEntry.NodeTool("arch_container", language.str("tb_arch_cont_label"), language.str("tb_arch_cont_desc"), "Component", 190, 106, "Container"),
                        ToolboxEntry.NodeTool("arch_db", language.str("tb_arch_db_label"), language.str("tb_arch_db_desc"), "Database", 164, 114, "Database"),
                        ToolboxEntry.NodeTool("arch_note", language.str("tb_arch_note_label"), language.str("tb_arch_note_desc"), "Note", 170, 92),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_arch_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_dep", language.str("tb_arch_sync_label"), language.str("tb_arch_sync_desc"), "Dependency", stereotype = "HTTPS/JSON"),
                        ToolboxEntry.ConnectorTool("rel_async", language.str("tb_arch_async_label"), language.str("tb_arch_async_desc"), "AsyncMessage", stereotype = "events"),
                        ToolboxEntry.ConnectorTool("rel_sql", language.str("tb_arch_sql_label"), language.str("tb_arch_sql_desc"), "Dependency", stereotype = "SQL"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            "Activity" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_act_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("act_swimlane", language.str("obj_activity_partition"), language.str("tb_act_swim_desc"), "Swimlane", 260, 360),
                        ToolboxEntry.NodeTool("act_init", language.str("tb_act_init_label"), language.str("tb_act_init_desc"), "InitialState", 38, 38),
                        ToolboxEntry.NodeTool("act_action", language.str("obj_action"), language.str("tb_act_action_desc"), "Action", 156, 74),
                        ToolboxEntry.NodeTool("act_activity", language.str("tb_act_call_label"), language.str("tb_act_call_desc"), "Activity", 180, 100),
                        ToolboxEntry.NodeTool("act_decision", language.str("obj_decision"), language.str("tb_act_dec_desc"), "Decision", 64, 64),
                        ToolboxEntry.NodeTool("act_fork", language.str("tb_act_fork_label"), language.str("tb_act_fork_desc"), "ForkJoin", 140, 16),
                        ToolboxEntry.NodeTool("act_send", language.str("tb_act_send_label"), language.str("tb_act_send_desc"), "SignalSend", 150, 66),
                        ToolboxEntry.NodeTool("act_recv", language.str("tb_act_recv_label"), language.str("tb_act_recv_desc"), "SignalReceive", 150, 66),
                        ToolboxEntry.NodeTool("act_final", language.str("tb_act_final_label"), language.str("tb_act_final_desc"), "FinalState", 42, 42),
                        ToolboxEntry.NodeTool("act_flowfinal", language.str("tb_act_flowfinal_label"), language.str("tb_act_flowfinal_desc"), "FlowFinal", 40, 40),
                        ToolboxEntry.NodeTool("act_note", language.str("obj_note"), language.str("tb_act_note_desc"), "Note", 160, 88),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_act_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_cflow", language.str("conn_control_flow"), language.str("tb_act_cflow_desc"), "ControlFlow"),
                        ToolboxEntry.ConnectorTool("rel_oflow", language.str("conn_object_flow"), language.str("tb_act_oflow_desc"), "ObjectFlow"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            "Statechart" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_st_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("st_init", language.str("tb_st_init_label"), language.str("tb_st_init_desc"), "InitialState", 38, 38),
                        ToolboxEntry.NodeTool("st_state", language.str("obj_state"), language.str("tb_st_state_desc"), "State", 174, 96),
                        ToolboxEntry.NodeTool("st_choice", language.str("tb_st_choice_label"), language.str("tb_st_choice_desc"), "Decision", 58, 58),
                        ToolboxEntry.NodeTool("st_fork", language.str("tb_st_fork_label"), language.str("tb_st_fork_desc"), "ForkJoin", 130, 16),
                        ToolboxEntry.NodeTool("st_final", language.str("tb_st_final_label"), language.str("tb_st_final_desc"), "FinalState", 42, 42),
                        ToolboxEntry.NodeTool("st_note", language.str("obj_note"), language.str("tb_st_note_desc"), "Note", 160, 88),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_st_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_sflow", language.str("tb_st_trans_label"), language.str("tb_st_trans_desc"), "StateFlow"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            "Requirements" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_req_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("req_func", language.str("tb_req_func_label"), language.str("tb_req_func_desc"), "Requirement", 210, 108, "functional"),
                        ToolboxEntry.NodeTool("req_nfr", language.str("tb_req_nfr_label"), language.str("tb_req_nfr_desc"), "Requirement", 210, 108, "non-functional"),
                        ToolboxEntry.NodeTool("req_rule", language.str("tb_req_rule_label"), language.str("tb_req_rule_desc"), "Requirement", 210, 104, "businessRule"),
                        ToolboxEntry.NodeTool("req_story", language.str("tb_req_story_label"), language.str("tb_req_story_desc"), "Requirement", 210, 106, "userStory"),
                        ToolboxEntry.NodeTool("req_test", language.str("tb_req_test_label"), language.str("tb_req_test_desc"), "Requirement", 200, 100, "testCase"),
                        ToolboxEntry.NodeTool("req_note", language.str("tb_req_rat_label"), language.str("tb_req_rat_desc"), "Note", 170, 92),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_req_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_derive", language.str("tb_req_derive_label"), language.str("tb_req_derive_desc"), "Dependency", stereotype = "deriveReqt"),
                        ToolboxEntry.ConnectorTool("rel_verify", language.str("tb_req_verify_label"), language.str("tb_req_verify_desc"), "Dependency", stereotype = "verify"),
                        ToolboxEntry.ConnectorTool("rel_satisfy", language.str("tb_req_satisfy_label"), language.str("tb_req_satisfy_desc"), "Realisation", stereotype = "satisfy"),
                        ToolboxEntry.ConnectorTool("rel_trace", language.str("tb_req_trace_label"), language.str("tb_req_trace_desc"), "Abstraction", stereotype = "trace"),
                        ToolboxEntry.ConnectorTool("rel_comp", language.str("tb_req_contain_label"), language.str("tb_req_contain_desc"), "Composition"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_rat_desc"), "NoteLink"),
                    ),
                ),
            )

            "Package" -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_pkg_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("pkg_pkg", language.str("obj_package"), language.str("tb_pkg_pkg_desc"), "Package", 200, 130),
                        ToolboxEntry.NodeTool("pkg_model", language.str("tb_pkg_model_label"), language.str("tb_pkg_model_desc"), "Package", 210, 136, "model"),
                        ToolboxEntry.NodeTool("pkg_layer", language.str("tb_pkg_layer_label"), language.str("tb_pkg_layer_desc"), "Package", 220, 140, "layer"),
                        ToolboxEntry.NodeTool("pkg_subsys", language.str("tb_pkg_subsys_label"), language.str("tb_pkg_subsys_desc"), "Package", 210, 136, "subsystem"),
                        ToolboxEntry.NodeTool("pkg_note", language.str("obj_note"), language.str("tb_pkg_note_desc"), "Note", 170, 90),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_pkg_rels"),
                    items = listOf(
                        ToolboxEntry.ConnectorTool("rel_import", language.str("tb_pkg_import_label"), language.str("tb_pkg_import_desc"), "Dependency", stereotype = "import"),
                        ToolboxEntry.ConnectorTool("rel_access", language.str("tb_pkg_access_label"), language.str("tb_pkg_access_desc"), "Dependency", stereotype = "access"),
                        ToolboxEntry.ConnectorTool("rel_merge", language.str("tb_pkg_merge_label"), language.str("tb_pkg_merge_desc"), "Dependency", stereotype = "merge"),
                        ToolboxEntry.ConnectorTool("rel_nest", language.str("tb_pkg_contain_label"), language.str("tb_pkg_contain_desc"), "Nesting"),
                        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_desc"), "NoteLink"),
                    ),
                ),
            )

            else -> listOf(
                ToolboxCategory(
                    title = language.str("tb_cat_cls_elements"),
                    items = listOf(
                        ToolboxEntry.NodeTool("cls_class", language.str("obj_class"), language.str("tb_cls_class_desc"), "Class", 186, 128),
                        ToolboxEntry.NodeTool("cls_abstract", language.str("tb_cls_abstract_label"), language.str("tb_cls_abstract_desc"), "Class", 186, 124, "abstract"),
                        ToolboxEntry.NodeTool("cls_iface", language.str("tb_cls_iface_label"), language.str("tb_cls_iface_desc"), "Interface", 176, 108, "interface"),
                        ToolboxEntry.NodeTool("cls_enum", language.str("tb_cls_enum_label"), language.str("tb_cls_enum_desc"), "Enumeration", 168, 108, "enumeration"),
                        ToolboxEntry.NodeTool("cls_dtype", language.str("tb_cls_dtype_label"), language.str("tb_cls_dtype_desc"), "DataType", 172, 104, "dataType"),
                        ToolboxEntry.NodeTool("cls_object", language.str("tb_cls_obj_label"), language.str("tb_cls_obj_desc"), "Object", 164, 92),
                        ToolboxEntry.NodeTool("cls_note", language.str("tb_cls_note_label"), language.str("tb_cls_note_desc"), "Note", 160, 90),
                    ),
                ),
                ToolboxCategory(
                    title = language.str("tb_cat_cls_rels"),
                    items = commonStructuralConnectors(language),
                ),
            )
        }

    private fun commonStructuralConnectors(language: AppLanguage): List<ToolboxEntry.ConnectorTool> = listOf(
        ToolboxEntry.ConnectorTool("rel_assoc", language.str("conn_association"), language.str("tb_cls_assoc_desc"), "Association"),
        ToolboxEntry.ConnectorTool("rel_gen", language.str("conn_generalization"), language.str("tb_cls_gen_desc"), "Generalization"),
        ToolboxEntry.ConnectorTool("rel_real", language.str("conn_realisation"), language.str("tb_cls_real_desc"), "Realisation"),
        ToolboxEntry.ConnectorTool("rel_agg", language.str("tb_cls_agg_label"), language.str("tb_cls_agg_desc"), "Aggregation"),
        ToolboxEntry.ConnectorTool("rel_comp", language.str("tb_cls_comp_label"), language.str("tb_cls_comp_desc"), "Composition"),
        ToolboxEntry.ConnectorTool("rel_dep", language.str("conn_dependency"), language.str("tb_cls_dep_desc"), "Dependency"),
        ToolboxEntry.ConnectorTool("rel_nest", language.str("tb_cls_nest_label"), language.str("tb_cls_nest_desc"), "Nesting"),
        ToolboxEntry.ConnectorTool("rel_notelink", language.str("tb_rel_notelink_label"), language.str("tb_rel_notelink_comment_desc"), "NoteLink"),
    )
}
