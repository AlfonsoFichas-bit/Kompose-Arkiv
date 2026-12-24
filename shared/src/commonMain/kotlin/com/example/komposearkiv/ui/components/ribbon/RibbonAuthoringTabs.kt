package com.example.komposearkiv.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaReferenceCatalog
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.workspace.RibbonActionAvailability

@Composable
internal fun StartRibbonTabContent(
    availability: RibbonActionAvailability,
    showBrowserPane: Boolean,
    showToolboxPane: Boolean,
    showPropertiesPane: Boolean,
    onOpenStartPage: () -> Unit,
    onOpenArkClick: () -> Unit,
    onNewProjectClick: () -> Unit,
    onOpenDiagramLauncher: () -> Unit,
    onSaveDirectArkClick: () -> Unit,
    onSaveArkClick: () -> Unit,
    onCloseProjectClick: () -> Unit,
    onExportPngClick: () -> Unit,
    onExportSvgClick: () -> Unit,
    onNavigateSqlClick: () -> Unit,
    onToggleBrowserPane: () -> Unit,
    onToggleToolboxPane: () -> Unit,
    onTogglePropertiesPane: () -> Unit,
    onOpenSettingsClick: () -> Unit,
) {
    RibbonPrimaryButton(
        label = str("docbar_start_page"),
        icon = FluentRibbonIconKind.HomeStart,
        enabled = availability.canOpenStartPage,
        onClick = onOpenStartPage,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_open_ark"),
        icon = FluentRibbonIconKind.FolderOpen,
        enabled = availability.canOpenProject,
        onClick = onOpenArkClick,
    )
    RibbonPillButton(
        label = str("ribbon_new_project"),
        icon = FluentRibbonIconKind.NewProject,
        enabled = availability.canCreateNewProject,
        onClick = onNewProjectClick,
    )
    RibbonPillButton(
        label = str("ribbon_new_diagram"),
        icon = FluentRibbonIconKind.AddDiagram,
        highlighted = availability.canCreateDiagram,
        enabled = availability.canCreateDiagram,
        onClick = onOpenDiagramLauncher,
    )
    RibbonPillButton(
        label = str("ribbon_save_ark"),
        icon = FluentRibbonIconKind.FloppySave,
        highlighted = availability.canSaveProject,
        enabled = availability.canSaveProject,
        onClick = onSaveDirectArkClick,
    )
    RibbonPillButton(
        label = str("ribbon_save_copy"),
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
        label = str("ribbon_export_png"),
        icon = FluentRibbonIconKind.ExportPng,
        enabled = availability.canExportDiagram,
        onClick = onExportPngClick,
    )
    RibbonPillButton(
        label = str("ribbon_export_svg"),
        icon = FluentRibbonIconKind.ExportSvg,
        enabled = availability.canExportDiagram,
        onClick = onExportSvgClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_model_search"),
        icon = FluentRibbonIconKind.SearchModel,
        enabled = availability.canSearchModel,
        onClick = onNavigateSqlClick,
    )
    RibbonPillButton(
        label = str("dock_browser"),
        icon = FluentRibbonIconKind.BrowserTree,
        highlighted = showBrowserPane,
        enabled = availability.canToggleBrowserPane,
        onClick = onToggleBrowserPane,
    )
    RibbonPillButton(
        label = str("dock_toolbox"),
        icon = FluentRibbonIconKind.ToolboxShapes,
        highlighted = availability.canToggleToolboxPane && showToolboxPane,
        enabled = availability.canToggleToolboxPane,
        onClick = onToggleToolboxPane,
    )
    RibbonPillButton(
        label = str("dock_properties"),
        icon = FluentRibbonIconKind.PropertiesSliders,
        highlighted = availability.canTogglePropertiesPane && showPropertiesPane,
        enabled = availability.canTogglePropertiesPane,
        onClick = onTogglePropertiesPane,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_settings"),
        icon = FluentRibbonIconKind.SettingsGear,
        enabled = availability.canOpenSettings,
        onClick = onOpenSettingsClick,
    )
}

@Composable
internal fun DesignRibbonTabContent(
    lang: AppLanguage,
    availability: RibbonActionAvailability,
    activePerspective: EaPerspective,
    hasSelection: Boolean,
    showToolboxPane: Boolean,
    diagramFontSpec: DiagramFontSpec,
    diagramTheme: DiagramVisualTheme,
    canTransformToPhysicalErd: Boolean,
    onNavigateSqlClick: () -> Unit,
    onFindInDiagramsClick: () -> Unit,
    onAddPackageClick: () -> Unit,
    onOpenDiagramLauncher: () -> Unit,
    onCreateDiagramOfType: (String) -> Unit,
    onAddPrimaryElementClick: () -> Unit,
    onOpenSpecificationManager: () -> Unit,
    onToggleToolboxPane: () -> Unit,
    onDiagramFontSpecChange: (DiagramFontSpec) -> Unit,
    onSelectDiagramTheme: (DiagramVisualTheme) -> Unit,
    onNavigateMatrixClick: () -> Unit,
    onTransformMdaClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onCopyClick: () -> Unit,
    onPasteNewClick: () -> Unit,
    onPasteLinkClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var showDiagramMenu by remember { mutableStateOf(false) }
    LaunchedEffect(availability.canCreateDiagram) {
        if (!availability.canCreateDiagram) showDiagramMenu = false
    }

    RibbonPillButton(
        label = str("ribbon_search"),
        icon = FluentRibbonIconKind.SearchModel,
        enabled = availability.canSearchModel,
        onClick = onNavigateSqlClick,
    )
    RibbonPillButton(
        label = str("ribbon_find_in_diagrams"),
        icon = FluentRibbonIconKind.SearchModel,
        highlighted = availability.canFindInDiagrams && hasSelection,
        enabled = availability.canFindInDiagrams,
        onClick = onFindInDiagramsClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_add_package"),
        icon = FluentRibbonIconKind.AddPackage,
        enabled = availability.canAddPackage,
        onClick = onAddPackageClick,
    )
    RibbonPrimaryButton(
        label = str("ribbon_new_diagram"),
        icon = FluentRibbonIconKind.AddDiagram,
        enabled = availability.canCreateDiagram,
        onClick = onOpenDiagramLauncher,
    )
    Box {
        RibbonPillButton(
            label = str("ribbon_diagram_type_menu"),
            enabled = availability.canCreateDiagram,
            onClick = { showDiagramMenu = true },
        )
        DropdownMenu(
            expanded = availability.canCreateDiagram && showDiagramMenu,
            onDismissRequest = { showDiagramMenu = false },
        ) {
            DropdownMenuItem(
                leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddDiagram, ArkivColors.AccentBlue) },
                text = {
                    Text(
                        str("ribbon_open_visual_launcher"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArkivColors.AccentBlue,
                    )
                },
                onClick = {
                    showDiagramMenu = false
                    onOpenDiagramLauncher()
                },
            )
            val allowed = activePerspective.diagramTypes.toSet()
            EaReferenceCatalog.diagramTypes
                .filter { it.diagramType in allowed }
                .forEach { info ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    UmlTerminology.diagramTypeTitle(info.diagramType, lang),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    UmlTerminology.diagramTypeShortBadge(info.diagramType, lang),
                                    fontSize = 10.sp,
                                    color = ArkivColors.TextMuted,
                                )
                            }
                        },
                        onClick = {
                            showDiagramMenu = false
                            onCreateDiagramOfType(info.diagramType)
                        },
                    )
                }
        }
    }

    RibbonPillButton(
        label = str("ribbon_add_element"),
        icon = FluentRibbonIconKind.AddElement,
        enabled = availability.canAddElementToDiagram,
        onClick = onAddPrimaryElementClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_specification"),
        icon = FluentRibbonIconKind.SpecDoc,
        enabled = availability.canOpenSpecificationManager,
        onClick = onOpenSpecificationManager,
    )
    RibbonPillButton(
        label = str("dock_toolbox"),
        icon = FluentRibbonIconKind.ToolboxShapes,
        highlighted = availability.canToggleToolboxPane && showToolboxPane,
        enabled = availability.canToggleToolboxPane,
        onClick = onToggleToolboxPane,
    )
    ToolbarVerticalDivider()
    FluentWordFontPicker(
        fontSpec = diagramFontSpec,
        onFontSpecChange = onDiagramFontSpecChange,
        compact = true,
        enabled = availability.canEditDiagramFont,
    )
    RibbonDiagramThemeComboBox(
        selectedTheme = diagramTheme,
        onSelectTheme = onSelectDiagramTheme,
        lang = lang,
        enabled = availability.hasActiveProject,
        compact = true,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_matrix"),
        icon = FluentRibbonIconKind.MatrixGrid,
        enabled = availability.canOpenRelationshipMatrix,
        onClick = onNavigateMatrixClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_transform_mda"),
        icon = FluentRibbonIconKind.SqlDatabase,
        highlighted = canTransformToPhysicalErd,
        enabled = availability.canTransformToPhysicalErd,
        onClick = onTransformMdaClick,
    )
    RibbonIconButton(
        FluentRibbonIconKind.UndoArrow,
        enabled = availability.canUndo,
        onClick = onUndoClick,
    )
    RibbonIconButton(
        FluentRibbonIconKind.RedoArrow,
        enabled = availability.canRedo,
        onClick = onRedoClick,
    )
    ToolbarVerticalDivider()
    RibbonPillButton(
        label = str("ribbon_copy"),
        icon = FluentRibbonIconKind.SaveCopy,
        enabled = availability.canCopySelection,
        onClick = onCopyClick,
    )
    RibbonPillButton(
        label = str("ribbon_paste_new"),
        icon = FluentRibbonIconKind.AddElement,
        enabled = availability.canPasteClipboard,
        onClick = onPasteNewClick,
    )
    RibbonPillButton(
        label = str("ribbon_paste_link"),
        icon = FluentRibbonIconKind.RouteOrthogonal,
        enabled = availability.canPasteClipboard,
        onClick = onPasteLinkClick,
    )
    RibbonPillButton(
        label = str("ribbon_duplicate"),
        icon = FluentRibbonIconKind.SaveCopy,
        enabled = availability.canDuplicateSelection,
        onClick = onDuplicateClick,
    )
    RibbonIconButton(
        FluentRibbonIconKind.DeleteTrash,
        tint = Color(0xFFDC2626),
        enabled = availability.canDeleteSelection,
        onClick = onDeleteClick,
    )
}
