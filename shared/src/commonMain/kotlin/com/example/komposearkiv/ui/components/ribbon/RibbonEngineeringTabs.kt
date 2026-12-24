package com.example.komposearkiv.ui.components

import androidx.compose.runtime.Composable
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.workspace.RibbonActionAvailability

@Composable
internal fun DevelopRibbonTabContent(
    availability: RibbonActionAvailability,
    canTransformToPhysicalErd: Boolean,
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit,
    onQuickGenerateCode: (String) -> Unit,
    onTransformMdaClick: () -> Unit,
) {
    val codeEnabled = availability.canOpenCodeEngineering
    RibbonPrimaryButton(
        label = str("ribbon_code_engineering"),
        icon = FluentRibbonIconKind.CodeBraces,
        enabled = codeEnabled,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.CodeEngineering) },
    )
    ToolbarVerticalDivider()
    RibbonPillButton("Kotlin", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("KOTLIN") })
    RibbonPillButton("Java", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("JAVA") })
    RibbonPillButton("TypeScript", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("TYPESCRIPT") })
    RibbonPillButton("Python", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("PYTHON") })
    RibbonPillButton("SQL DDL", icon = FluentRibbonIconKind.SqlDatabase, enabled = codeEnabled, onClick = { onQuickGenerateCode("SQL_DDL") })
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_reverse_engineer"),
        icon = FluentRibbonIconKind.ReverseImport,
        enabled = codeEnabled,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.CodeEngineering) },
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_transform_mda"),
        icon = FluentRibbonIconKind.SqlDatabase,
        highlighted = canTransformToPhysicalErd,
        enabled = availability.canTransformToPhysicalErd,
        onClick = onTransformMdaClick,
    )
}

@Composable
internal fun PublishRibbonTabContent(
    availability: RibbonActionAvailability,
    onExportPngClick: () -> Unit,
    onExportSvgClick: () -> Unit,
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit,
) {
    RibbonPrimaryButton(
        label = str("ribbon_export_diagram_png"),
        icon = FluentRibbonIconKind.ExportPng,
        enabled = availability.canExportDiagram,
        onClick = onExportPngClick,
    )
    RibbonPrimaryButton(
        label = str("ribbon_export_diagram_svg"),
        icon = FluentRibbonIconKind.ExportSvg,
        enabled = availability.canExportDiagram,
        onClick = onExportSvgClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_interchange_xmi"),
        icon = FluentRibbonIconKind.CodeBraces,
        enabled = availability.canOpenInterchange,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Interchange) },
    )
    RibbonPillButton(
        label = str("ribbon_generate_report"),
        icon = FluentRibbonIconKind.DocReport,
        enabled = availability.canGenerateReport,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Documentation) },
    )
}

@Composable
internal fun SimulateRibbonTabContent(
    availability: RibbonActionAvailability,
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit,
    onCreateDiagramOfType: (String) -> Unit,
) {
    RibbonPrimaryButton(
        label = str("ribbon_bpsim_simulator"),
        icon = FluentRibbonIconKind.SimulatePlay,
        enabled = availability.canOpenSimulation,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Simulation) },
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_new_activity_diag"),
        icon = FluentRibbonIconKind.AddDiagram,
        enabled = availability.canCreateDiagram,
        onClick = { onCreateDiagramOfType("Activity") },
    )
    RibbonPillButton(
        label = str("ribbon_new_state_machine"),
        icon = FluentRibbonIconKind.AddDiagram,
        enabled = availability.canCreateDiagram,
        onClick = { onCreateDiagramOfType("Statechart") },
    )
}

@Composable
internal fun SpecializeRibbonTabContent(
    availability: RibbonActionAvailability,
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit,
) {
    RibbonPrimaryButton(
        label = str("ribbon_mdg_technologies"),
        icon = FluentRibbonIconKind.MdgCube,
        enabled = availability.canOpenMdgTechnologies,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.MdgProfiles) },
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_interchange_xmi"),
        icon = FluentRibbonIconKind.CodeBraces,
        enabled = availability.canOpenInterchange,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Interchange) },
    )
    RibbonPillButton(
        label = str("ribbon_ea_scripts"),
        icon = FluentRibbonIconKind.ScriptTerminal,
        enabled = availability.canOpenScripting,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Scripting) },
    )
}

@Composable
internal fun ConstructRibbonTabContent(
    availability: RibbonActionAvailability,
    onOpenSpecificationManager: () -> Unit,
    onCreateDiagramOfType: (String) -> Unit,
    onNavigateMatrixClick: () -> Unit,
) {
    RibbonPrimaryButton(
        label = str("ribbon_spec_manager"),
        icon = FluentRibbonIconKind.SpecDoc,
        enabled = availability.canOpenSpecificationManager,
        onClick = onOpenSpecificationManager,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_req_diagram"),
        icon = FluentRibbonIconKind.AddDiagram,
        enabled = availability.canCreateDiagram,
        onClick = { onCreateDiagramOfType("Requirements") },
    )
    RibbonPillButton(
        label = str("ribbon_use_case_diagram"),
        icon = FluentRibbonIconKind.AddDiagram,
        enabled = availability.canCreateDiagram,
        onClick = { onCreateDiagramOfType("Use Case") },
    )
    RibbonPillButton(
        label = str("ribbon_rel_matrix"),
        icon = FluentRibbonIconKind.MatrixGrid,
        enabled = availability.canOpenRelationshipMatrix,
        onClick = onNavigateMatrixClick,
    )
}

@Composable
internal fun ExecuteRibbonTabContent(
    availability: RibbonActionAvailability,
    stressTestActive: Boolean,
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit,
    onNavigateSqlClick: () -> Unit,
    onToggleStressClick: () -> Unit,
) {
    RibbonPrimaryButton(
        label = str("ribbon_script_console"),
        icon = FluentRibbonIconKind.ScriptTerminal,
        enabled = availability.canOpenScripting,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Scripting) },
    )
    RibbonPillButton(
        label = str("ribbon_sql_query"),
        icon = FluentRibbonIconKind.SqlDatabase,
        enabled = availability.canSearchModel,
        onClick = onNavigateSqlClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = if (stressTestActive) {
            str("ribbon_benchmark_on")
        } else {
            str("ribbon_benchmark_off")
        },
        icon = FluentRibbonIconKind.BenchmarkGauge,
        highlighted = availability.canRunBenchmark && stressTestActive,
        enabled = availability.canRunBenchmark,
        onClick = onToggleStressClick,
    )
}

@Composable
internal fun ConfigureRibbonTabContent(
    lang: AppLanguage,
    availability: RibbonActionAvailability,
    diagramTheme: DiagramVisualTheme,
    onSelectDiagramTheme: (DiagramVisualTheme) -> Unit,
    onOpenSettingsClick: () -> Unit,
    onSaveDirectArkClick: () -> Unit,
    onSaveArkClick: () -> Unit,
    onCloseProjectClick: () -> Unit,
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit,
    onResetZoomClick: () -> Unit,
    onToggleLanguage: () -> Unit,
) {
    RibbonPrimaryButton(
        label = str("ribbon_settings_full"),
        icon = FluentRibbonIconKind.SettingsGear,
        enabled = availability.canOpenSettings,
        onClick = onOpenSettingsClick,
    )
    ToolbarVerticalDivider()
    RibbonDiagramThemeComboBox(
        selectedTheme = diagramTheme,
        onSelectTheme = onSelectDiagramTheme,
        lang = lang,
        enabled = availability.canChangeDiagramTheme,
        compact = false,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_save_ark"),
        icon = FluentRibbonIconKind.FloppySave,
        enabled = availability.canSaveProject,
        onClick = onSaveDirectArkClick,
    )
    RibbonPillButton(
        label = str("menu_save_copy_ark"),
        icon = FluentRibbonIconKind.SaveCopy,
        enabled = availability.canSaveProject,
        onClick = onSaveArkClick,
    )
    RibbonPillButton(
        label = str("ribbon_close_project"),
        icon = FluentRibbonIconKind.CloseProject,
        enabled = availability.canCloseProject,
        onClick = onCloseProjectClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_baselines_locks"),
        icon = FluentRibbonIconKind.ShieldBaseline,
        enabled = availability.canOpenBaselines,
        onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Baselines) },
    )
    RibbonPillButton(
        label = str("ribbon_reset_zoom"),
        icon = FluentRibbonIconKind.ZoomReset,
        enabled = availability.canResetZoom,
        onClick = onResetZoomClick,
    )
    RibbonPillButton(
        label = str("ribbon_toggle_language"),
        icon = FluentRibbonIconKind.GlobeLanguage,
        enabled = availability.canToggleLanguage,
        onClick = onToggleLanguage,
    )
}
