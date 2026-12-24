package com.example.komposearkiv.i18n

import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.model.ElementStylePreset
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.model.WorkspaceViewMode

import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme

/**
 * Canonical UML 2.5, Crow's Foot ERD, Chen ER, C4 Architecture, and SysML
 * terminology resolver backed 100% by `values/strings.xml` and `values-es/strings.xml`.
 *
 * Internal database/model identifiers (`Logical`, `Use Case`, `UseCase`,
 * `Realisation`, `StateFlow`, `EROneToMany`, `ChenEntity`, etc.) remain
 * untouched for 100% `.ark` archive and repository compatibility, while
 * every user-facing label resolves from XML string catalogs.
 */
object UmlTerminology {

    private val NON_STEREOTYPE_CONNECTOR_TYPES = setOf(
        "EROneToMany",
        "EROneToOne",
        "ERZeroToMany",
        "ERManyToMany",
        "ChenLink",
        "ChenAttrLink",
        "ChenSpecLink",
        "NoteLink",
    )

    fun diagramTypeTitle(diagramType: String, lang: AppLanguage = AppLanguage.EN): String = when (diagramType) {
        "Logical" -> lang.str("diag_title_logical")
        "Use Case" -> lang.str("diag_title_use_case")
        "Sequence" -> lang.str("diag_title_sequence")
        "Data Modeling" -> lang.str("diag_title_data_modeling")
        "Chen ER" -> lang.str("diag_title_chen_er")
        "Activity" -> lang.str("diag_title_activity")
        "Statechart" -> lang.str("diag_title_statechart")
        "Component" -> lang.str("diag_title_component")
        "Deployment" -> lang.str("diag_title_deployment")
        "Architecture" -> lang.str("diag_title_architecture")
        "Requirements" -> lang.str("diag_title_requirements")
        "Package" -> lang.str("diag_title_package")
        "Custom" -> lang.str("diag_title_custom")
        else -> diagramType
    }

    fun diagramTypeShortBadge(diagramType: String, lang: AppLanguage = AppLanguage.EN): String = when (diagramType) {
        "Logical" -> lang.str("diag_badge_logical")
        "Use Case" -> lang.str("diag_badge_use_case")
        "Sequence" -> lang.str("diag_badge_sequence")
        "Data Modeling" -> lang.str("diag_badge_data_modeling")
        "Chen ER" -> lang.str("diag_badge_chen_er")
        "Activity" -> lang.str("diag_badge_activity")
        "Statechart" -> lang.str("diag_badge_statechart")
        "Component" -> lang.str("diag_badge_component")
        "Deployment" -> lang.str("diag_badge_deployment")
        "Architecture" -> lang.str("diag_badge_architecture")
        "Requirements" -> lang.str("diag_badge_requirements")
        "Package" -> lang.str("diag_badge_package")
        else -> diagramType
    }

    fun diagramDefaultNewName(diagramType: String, index: Int, lang: AppLanguage = AppLanguage.EN): String = when (diagramType) {
        "Logical" -> lang.str("diag_new_logical", index)
        "Use Case" -> lang.str("diag_new_use_case", index)
        "Sequence" -> lang.str("diag_new_sequence", index)
        "Data Modeling" -> lang.str("diag_new_data_modeling", index)
        "Chen ER" -> lang.str("diag_new_chen_er", index)
        "Activity" -> lang.str("diag_new_activity", index)
        "Statechart" -> lang.str("diag_new_statechart", index)
        "Component" -> lang.str("diag_new_component", index)
        "Deployment" -> lang.str("diag_new_deployment", index)
        "Architecture" -> lang.str("diag_new_architecture", index)
        "Requirements" -> lang.str("diag_new_requirements", index)
        "Package" -> lang.str("diag_new_package", index)
        else -> "$diagramType $index"
    }

    fun objectTypeLabel(objectType: String, lang: AppLanguage = AppLanguage.EN): String = when (objectType) {
        "Class" -> lang.str("obj_class")
        "Interface" -> lang.str("obj_interface")
        "Enumeration" -> lang.str("obj_enumeration")
        "DataType" -> lang.str("obj_datatype")
        "Actor" -> lang.str("obj_actor")
        "UseCase" -> lang.str("obj_use_case")
        "Boundary" -> lang.str("obj_boundary")
        "Lifeline" -> lang.str("obj_lifeline")
        "Fragment" -> lang.str("obj_fragment")
        "Table" -> lang.str("obj_table")
        "ChenEntity" -> lang.str("obj_chen_entity")
        "ChenRelationship" -> lang.str("obj_chen_relationship")
        "ChenSpecialization" -> lang.str("obj_chen_specialization")
        "ChenAttribute" -> lang.str("obj_chen_attribute")
        "Action" -> lang.str("obj_action")
        "Activity" -> lang.str("obj_activity")
        "Decision" -> lang.str("obj_decision")
        "ForkJoin" -> lang.str("obj_fork_join")
        "StateNode" -> lang.str("obj_state_node")
        "ActivityPartition" -> lang.str("obj_activity_partition")
        "State" -> lang.str("obj_state")
        "Component" -> lang.str("obj_component")
        "Port" -> lang.str("obj_port")
        "Node" -> lang.str("obj_node")
        "Device" -> lang.str("obj_device")
        "Artifact" -> lang.str("obj_artifact")
        "Database" -> lang.str("obj_database")
        "Requirement" -> lang.str("obj_requirement")
        "Package" -> lang.str("obj_package")
        "Note" -> lang.str("obj_note")
        else -> objectType
    }

    /**
     * Formats internal `EaElement.stereotype` / `multiplicity` metadata according to its
     * modeling notation so ER/SQL metadata (`N:M`, `weak`, `disjoint,total`, `table`, `view`, `PK`)
     * is never displayed as a UML `«stereotype»`.
     */
    fun elementQualifierBadge(
        objectType: String,
        stereotype: String,
        multiplicity: String = "",
        lang: AppLanguage = AppLanguage.EN,
    ): String {
        val clean = stereotype.trim()
        return when (objectType) {
            ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> {
                val ratio = clean.ifEmpty { multiplicity.trim() }
                if (ratio.isNotEmpty()) "[$ratio]" else ""
            }
            ChenErGeometry.OBJ_CHEN_ENTITY -> {
                if (ChenErGeometry.isWeakEntity(clean)) "(${lang.str("qual_chen_weak")})" else ""
            }
            ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> {
                val excl = if (ChenErGeometry.isSpecializationDisjointArc(clean)) {
                    lang.str("qual_chen_disjoint")
                } else {
                    lang.str("qual_chen_overlapping")
                }
                val comp = if (ChenErGeometry.isSpecializationTotal(clean)) {
                    ", ${lang.str("qual_chen_total")}"
                } else {
                    ""
                }
                "[$excl$comp]"
            }
            ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> when {
                ChenErGeometry.isPrimaryKeyAttribute(clean) -> "[PK]"
                ChenErGeometry.isFilledFkOrKeyAttribute(clean) -> "[FK]"
                else -> ""
            }
            "Table" -> when (clean.lowercase()) {
                "", "table", "entity", "tabla" -> ""
                "view", "vista" -> "[${lang.str("qual_er_view")}]"
                "junction", "associative", "join" -> "[${lang.str("qual_er_junction")}]"
                else -> "[${clean.uppercase()}]"
            }
            "Fragment" -> if (clean.isNotEmpty()) "[${clean.lowercase()}]" else ""
            "Note", "Decision", "ForkJoin", "StateNode" -> ""
            else -> if (clean.isNotEmpty()) "«$clean»" else ""
        }
    }

    /**
     * Produces the clean user-facing tree/list title for an element in Project Browser:
     * - ER/SQL/Fragment qualifiers follow the name (`compra [N:M]`, `DEPENDIENTE (Débil)`, `v_sales [VISTA]`, `accounts`).
     * - UML stereotypes precede the classifier name (`«interface» PaymentGateway`).
     */
    fun elementBrowserDisplayLabel(
        name: String,
        objectType: String,
        stereotype: String,
        multiplicity: String = "",
        lang: AppLanguage = AppLanguage.EN,
    ): String {
        if (objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE) return name
        val badge = elementQualifierBadge(objectType, stereotype, multiplicity, lang)
        if (badge.isEmpty()) return name
        val suffixTypes = setOf(
            ChenErGeometry.OBJ_CHEN_ENTITY,
            ChenErGeometry.OBJ_CHEN_RELATIONSHIP,
            ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
            "Table",
            "Fragment",
        )
        return if (objectType in suffixTypes) {
            if (name.isBlank()) badge else "$name $badge"
        } else {
            "$badge $name"
        }
    }

    fun stereotypeColumnLabelForType(
        objectType: String?,
        lang: AppLanguage = AppLanguage.EN,
    ): String = when (objectType) {
        null -> lang.str("spec_col_classification")
        ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> lang.str("insp_cardinality")
        ChenErGeometry.OBJ_CHEN_ENTITY -> lang.str("chen_entity_kind_header")
        ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> lang.str("chen_spec_disjoint_header")
        "Table" -> lang.str("insp_er_table_kind")
        "Requirement" -> lang.str("insp_req_category")
        "Fragment" -> lang.str("insp_seq_fragment_op")
        else -> lang.str("insp_stereotype")
    }

    fun connectorTypeLabel(
        connectorType: String,
        stereotype: String = "",
        lang: AppLanguage = AppLanguage.EN,
    ): String {
        val base = when (connectorType) {
            "Association" -> lang.str("conn_association")
            "Generalization" -> lang.str("conn_generalization")
            "Realisation", "Realization" -> lang.str("conn_realisation")
            "Aggregation" -> lang.str("conn_aggregation")
            "Composition" -> lang.str("conn_composition")
            "Dependency" -> lang.str("conn_dependency")
            "Nesting" -> lang.str("conn_nesting")
            "NoteLink" -> lang.str("conn_note_link")
            "Sequence" -> lang.str("conn_sequence")
            "AsyncMessage" -> lang.str("conn_async_message")
            "ReturnMessage" -> lang.str("conn_return_message")
            "ControlFlow" -> lang.str("conn_control_flow")
            "ObjectFlow" -> lang.str("conn_object_flow")
            "StateFlow" -> lang.str("conn_state_flow")
            "Assembly" -> lang.str("conn_assembly")
            "Delegate" -> lang.str("tb_cmp_del_label")
            "CommunicationPath" -> lang.str("tb_dep_comm_label")
            "Deployment" -> lang.str("tb_dep_deploy_label")
            "Include" -> lang.str("tb_uc_include_label")
            "Extend" -> lang.str("tb_uc_extend_label")
            "Abstraction" -> if (stereotype.equals("trace", ignoreCase = true)) {
                lang.str("tb_req_trace_label")
            } else {
                lang.str("conn_dependency")
            }
            "InformationFlow" -> lang.str("conn_information_flow")
            "EROneToMany" -> lang.str("conn_er_one_to_many")
            "EROneToOne" -> lang.str("conn_er_one_to_one")
            "ERZeroToMany" -> lang.str("conn_er_zero_to_many")
            "ERManyToMany" -> lang.str("conn_er_many_to_many")
            "ChenLink" -> lang.str("conn_chen_link")
            "ChenAttrLink" -> lang.str("conn_chen_attr_link")
            "ChenSpecLink" -> lang.str("conn_chen_spec_link")
            else -> connectorType
        }
        val cleanStereo = stereotype.trim()
        val alreadyIncludesStereo =
            (connectorType == "Include" && cleanStereo.equals("include", ignoreCase = true)) ||
                (connectorType == "Extend" && cleanStereo.equals("extend", ignoreCase = true)) ||
                (connectorType == "Deployment" && cleanStereo.equals("deploy", ignoreCase = true)) ||
                (connectorType == "Delegate" && cleanStereo.equals("delegate", ignoreCase = true)) ||
                (connectorType == "Abstraction" && cleanStereo.equals("trace", ignoreCase = true))
        return when {
            cleanStereo.isEmpty() || alreadyIncludesStereo -> base
            connectorType == "ChenLink" && cleanStereo.startsWith("(") -> "$base $cleanStereo"
            connectorType in NON_STEREOTYPE_CONNECTOR_TYPES -> base
            else -> "$base «$cleanStereo»"
        }
    }

    fun lifecycleStatusLabel(status: String, lang: AppLanguage = AppLanguage.EN): String = when (status) {
        "Proposed" -> lang.str("lifecycle_proposed")
        "Approved" -> lang.str("lifecycle_approved")
        "Implemented" -> lang.str("lifecycle_implemented")
        "Mandatory" -> lang.str("lifecycle_mandatory")
        "Validated" -> lang.str("lifecycle_validated")
        "Deprecated" -> lang.str("lifecycle_deprecated")
        else -> status
    }

    fun visibilityLabel(scope: String, lang: AppLanguage = AppLanguage.EN): String = when (scope) {
        "Public" -> lang.str("vis_public")
        "Private" -> lang.str("vis_private")
        "Protected" -> lang.str("vis_protected")
        "Package" -> lang.str("vis_package")
        else -> scope
    }

    fun routingModeLabel(mode: ConnectorRoutingMode, lang: AppLanguage = AppLanguage.EN): String = when (mode) {
        ConnectorRoutingMode.Orthogonal -> lang.str("routing_orthogonal")
        ConnectorRoutingMode.Tree -> lang.str("routing_tree")
        ConnectorRoutingMode.Direct -> lang.str("routing_direct")
    }

    fun ribbonTabLabel(tab: RibbonTab, lang: AppLanguage = AppLanguage.EN): String = when (tab) {
        RibbonTab.Start -> lang.str("ribbon_tab_start")
        RibbonTab.Design -> lang.str("ribbon_tab_design")
        RibbonTab.Layout -> lang.str("ribbon_tab_layout")
        RibbonTab.Develop -> lang.str("ribbon_tab_develop")
        RibbonTab.Publish -> lang.str("ribbon_tab_publish")
        RibbonTab.Simulate -> lang.str("ribbon_tab_simulate")
        RibbonTab.Specialize -> lang.str("ribbon_tab_specialize")
        RibbonTab.Construct -> lang.str("ribbon_tab_construct")
        RibbonTab.Execute -> lang.str("ribbon_tab_execute")
        RibbonTab.Configure -> lang.str("ribbon_tab_configure")
    }

    fun workspaceModeTitle(mode: WorkspaceViewMode, lang: AppLanguage = AppLanguage.EN): String = when (mode) {
        WorkspaceViewMode.StartPage -> lang.str("mode_start_page")
        WorkspaceViewMode.DiagramEditor -> lang.str("mode_diagram_editor")
        WorkspaceViewMode.SpecificationManager -> lang.str("mode_spec_manager")
        WorkspaceViewMode.RelationshipMatrix -> lang.str("mode_rel_matrix")
        WorkspaceViewMode.SqlModelSearch -> lang.str("mode_sql_search")
        WorkspaceViewMode.EngineeringTools -> lang.str("mode_eng_workbench")
    }

    fun engineeringSubTabLabel(subTab: EngineeringSubTab, lang: AppLanguage = AppLanguage.EN): String = when (subTab) {
        EngineeringSubTab.CodeEngineering -> lang.str("eng_code")
        EngineeringSubTab.Interchange -> lang.str("eng_interchange")
        EngineeringSubTab.Documentation -> lang.str("eng_docs")
        EngineeringSubTab.Scripting -> lang.str("eng_scripting")
        EngineeringSubTab.Simulation -> lang.str("eng_simulation")
        EngineeringSubTab.MdgProfiles -> lang.str("eng_mdg")
        EngineeringSubTab.Baselines -> lang.str("eng_baselines")
    }

    fun perspectiveLabel(perspective: EaPerspective, lang: AppLanguage = AppLanguage.EN): String = when (perspective) {
        EaPerspective.AllPerspectives -> lang.str("persp_all")
        EaPerspective.UmlCore -> lang.str("persp_uml_core")
        EaPerspective.SoftwareArch -> lang.str("persp_software_arch")
        EaPerspective.DataEngineering -> lang.str("persp_data_eng")
        EaPerspective.RequirementsSpecs -> lang.str("persp_requirements")
    }

    fun stylePresetLabel(preset: ElementStylePreset, lang: AppLanguage = AppLanguage.EN): String = when (preset) {
        ElementStylePreset.Default -> lang.str("preset_default")
        ElementStylePreset.FluentBlueprint -> lang.str("preset_fluent_blueprint")
        ElementStylePreset.DomainEmerald -> lang.str("preset_domain_emerald")
        ElementStylePreset.AggregateAmber -> lang.str("preset_aggregate_amber")
        ElementStylePreset.ServiceViolet -> lang.str("preset_service_violet")
        ElementStylePreset.AlertRose -> lang.str("preset_alert_rose")
        ElementStylePreset.DarkSlate -> lang.str("preset_dark_slate")
    }

    fun diagramThemeLabel(theme: DiagramVisualTheme, lang: AppLanguage = AppLanguage.EN): String = when (theme) {
        DiagramVisualTheme.HighContrastInk -> lang.str("diag_theme_high_contrast_ink")
        DiagramVisualTheme.FluentSlateBlue -> lang.str("diag_theme_fluent_slate_blue")
    }

    fun diagramThemeDescription(theme: DiagramVisualTheme, lang: AppLanguage = AppLanguage.EN): String = when (theme) {
        DiagramVisualTheme.HighContrastInk -> lang.str("diag_theme_high_contrast_ink_desc")
        DiagramVisualTheme.FluentSlateBlue -> lang.str("diag_theme_fluent_slate_blue_desc")
    }
}
