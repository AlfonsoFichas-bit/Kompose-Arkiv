package com.example.komposearkiv.ui.workspace

import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.ArkivCommandHeader
import com.example.komposearkiv.ui.components.ArkivTitleBar
import com.example.komposearkiv.ui.components.FluentDocumentTabBar
import com.example.komposearkiv.ui.components.QuickSearchHit
import com.example.komposearkiv.ui.components.SettingsCategoryTab
import com.example.komposearkiv.workspace.RibbonActionAvailability
import com.example.komposearkiv.workspace.WorkspaceStateHolder

@Composable
internal fun WorkspaceHeaderAndRibbonSection(
    state: WorkspaceStateHolder,
    lang: AppLanguage,
    activeDiagram: EaDiagram?,
    openDiagrams: List<EaDiagram>,
    activeSnapshot: DiagramRenderSnapshot,
    activeFontSpec: DiagramFontSpec,
    ribbonAvailability: RibbonActionAvailability,
    canTransformMda: Boolean,
    searchHits: List<QuickSearchHit>,
    packageFilterHits: List<QuickSearchHit>,
    searchFocusRequester: FocusRequester,
    packageFilterFocusRequester: FocusRequester,
    exportTextMeasurer: TextMeasurer,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    titleBarWrapper: @Composable (@Composable () -> Unit) -> Unit,
) {
    // 1. Dark Mica Fluent Window Title Bar
    titleBarWrapper {
        ArkivTitleBar(
            projectName = state.activeProjectLabel,
            searchQuery = state.searchQuery,
            onSearchQueryChange = { state.searchQuery = it },
            searchHits = searchHits,
            searchFocusRequester = searchFocusRequester,
            hasActiveProject = ribbonAvailability.hasActiveProject,
            activePerspective = state.activePerspective,
            onSelectPerspective = state::selectPerspective,
            language = lang,
            onSelectLanguage = state::setLanguage,
            onNewProjectClick = { state.showNewProjectDialog = true },
            onOpenArkClick = state::promptOpenProject,
            onSaveDirectArkClick = { state.saveProject() },
            onSaveArkClick = state::saveProjectCopy,
            onOpenSettingsClick = { state.openSettingsDialog(SettingsCategoryTab.Language) },
            onOpenBaselinesClick = {
                state.activeEngineeringSubTab = EngineeringSubTab.Baselines
                state.pushHistory(WorkspaceViewMode.EngineeringTools, state.selectedDiagramId)
            },
            onOpenStartPageClick = {
                state.pushHistory(WorkspaceViewMode.StartPage, state.selectedDiagramId)
            },
            onMinimize = onMinimize,
            onMaximize = onMaximize,
            onClose = onClose,
        )
    }

    // 2. Dark Ribbon Tab Strip + Single-Line White Action Ribbon
    ArkivCommandHeader(
        selectedTab = state.selectedRibbonTab,
        onSelectTab = { state.selectedRibbonTab = it },
        projectName = state.activeProjectLabel,
        activePerspective = state.activePerspective,
        onOpenStartPage = { state.pushHistory(WorkspaceViewMode.StartPage, state.selectedDiagramId) },
        onOpenArkClick = state::promptOpenProject,
        onNewProjectClick = { state.showNewProjectDialog = true },
        onSaveDirectArkClick = { state.saveProject() },
        onSaveArkClick = { state.saveProjectCopy() },
        onCloseProjectClick = { state.closeActiveProject() },
        onOpenSettingsClick = { state.openSettingsDialog(SettingsCategoryTab.Language) },
        onExitAppClick = onClose,
        onAddPackageClick = { state.addSubPackage(revealBrowserPane = true) },
        onOpenDiagramLauncher = { state.openDiagramLauncherForType() },
        onCreateDiagramOfType = { dType -> state.createDiagramDirectly(dType, null, null, false, null) },
        onAddPrimaryElementClick = { state.addPrimaryElementToActiveDiagram(activeDiagram, activeSnapshot) },
        onOpenSpecificationManager = {
            state.pushHistory(WorkspaceViewMode.SpecificationManager, state.selectedDiagramId)
        },
        onNavigateMatrixClick = {
            state.pushHistory(WorkspaceViewMode.RelationshipMatrix, state.selectedDiagramId)
        },
        onNavigateSqlClick = {
            state.pushHistory(WorkspaceViewMode.SqlModelSearch, state.selectedDiagramId)
        },
        onOpenEngineeringSubTab = { subTab ->
            state.activeEngineeringSubTab = subTab
            state.pushHistory(WorkspaceViewMode.EngineeringTools, state.selectedDiagramId)
        },
        onUndoClick = state::runUndo,
        onRedoClick = state::runRedo,
        onDeleteClick = { state.runDelete(activeSnapshot) },
        onCopyClick = { state.copySelectionToClipboard(activeDiagram, activeSnapshot) },
        onPasteNewClick = { state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsNew) },
        onPasteLinkClick = { state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsLink) },
        onDuplicateClick = { state.duplicateSelection(activeDiagram, activeSnapshot) },
        onSelectPointerClick = {
            state.activeTool = null
            state.marqueeSelectMode = false
            state.statusMessage = lang.str("app_status_pointer_active")
        },
        diagramFontSpec = activeFontSpec,
        onDiagramFontSpecChange = { nextSpec ->
            state.updateDiagramFontSpec(activeDiagram, nextSpec)
        },
        diagramTheme = state.diagramTheme,
        onSelectDiagramTheme = state::selectDiagramTheme,
        activeStylePreset = state.activeStylePreset,
        onApplyStylePreset = { preset ->
            state.selectStylePreset(preset)
            val presetTitle = UmlTerminology.stylePresetLabel(preset, lang)
            state.applyStyleMutation(
                activeSnapshot = activeSnapshot,
                transform = { snap ->
                    snap.copy(
                        backcolor = preset.fillRgb,
                        bordercolor = preset.borderRgb,
                        fontcolor = preset.fontRgb,
                    )
                },
                description = lang.str("app_status_applied_preset", presetTitle),
            )
        },
        onApplyFillColor = { rgb ->
            state.applyStyleMutation(
                activeSnapshot,
                { it.copy(backcolor = rgb) },
                lang.str("app_status_updated_fill"),
            )
        },
        onApplyBorderColor = { rgb ->
            state.applyStyleMutation(
                activeSnapshot,
                { it.copy(bordercolor = rgb) },
                lang.str("app_status_updated_border"),
            )
        },
        onApplyFontColor = { rgb ->
            state.applyStyleMutation(
                activeSnapshot,
                { it.copy(fontcolor = rgb) },
                lang.str("app_status_updated_text_color"),
            )
        },
        onApplyBorderWidth = { width ->
            state.applyStyleMutation(
                activeSnapshot,
                { it.copy(borderWidth = width) },
                lang.str("app_status_border_width", width),
            )
        },
        onAlignAction = { action -> state.runAlignment(activeSnapshot, action) },
        routingMode = state.routingMode,
        onSelectRoutingMode = state::selectRoutingMode,
        onAutoLayoutClick = { directionLr -> state.runAutoLayout(activeDiagram, activeSnapshot, directionLr) },
        onExportPngClick = { state.runExportPng(activeDiagram, activeSnapshot, exportTextMeasurer) },
        onExportSvgClick = { state.runExportSvg(activeDiagram, activeSnapshot) },
        onQuickGenerateCode = { langKey -> state.quickGenerateCode(activeDiagram, langKey) },
        onToggleBrowserPane = state::toggleBrowserPane,
        onToggleToolboxPane = state::toggleToolboxPane,
        onTogglePropertiesPane = state::togglePropertiesPane,
        onToggleStressClick = {
            state.stressTestActive = !state.stressTestActive
            state.selectedObjectIds = emptySet()
            if (state.workspaceMode != WorkspaceViewMode.DiagramEditor) {
                state.pushHistory(WorkspaceViewMode.DiagramEditor, state.selectedDiagramId)
            }
            state.statusMessage = if (state.stressTestActive) {
                lang.str("app_status_stress_on")
            } else {
                lang.str("app_status_stress_off")
            }
        },
        onResetZoomClick = state::resetZoom,
        onToggleLanguage = { state.setLanguage(lang.toggled()) },
        showBrowserPane = state.showBrowserPane,
        showToolboxPane = state.showToolboxPane,
        showPropertiesPane = state.showPropertiesPane,
        showMinimap = state.showMinimap,
        canTransformToPhysicalErd = canTransformMda,
        onToggleMinimap = state::toggleMinimap,
        onTransformMdaClick = { state.runMdaTransformToPhysicalErd(activeDiagram) },
        onFindInDiagramsClick = { state.openFindInDiagramsDialog() },
        stressTestActive = state.stressTestActive,
        hasSelection = state.selectedObjectIds.isNotEmpty() || state.selectedConnectorId != null,
        availability = ribbonAvailability,
    )

    // 3. Document Address & Tab Bar
    FluentDocumentTabBar(
        workspaceMode = state.workspaceMode,
        openDiagrams = openDiagrams,
        selectedDiagramId = state.selectedDiagramId,
        canNavigateBack = state.navIndex > 0,
        canNavigateForward = state.navIndex < state.navHistory.lastIndex,
        onNavigateBack = state::navigateBack,
        onNavigateForward = state::navigateForward,
        onSelectStartPage = { state.pushHistory(WorkspaceViewMode.StartPage, state.selectedDiagramId) },
        onSelectDiagramTab = state::selectDiagramTab,
        onCloseDiagramTab = state::closeDiagramTab,
        onCloseToolView = state::closeToolView,
        packageFilterQuery = state.packageFilterQuery,
        onPackageFilterChange = state::updatePackageFilter,
        packageFilterHits = packageFilterHits,
        packageFilterFocusRequester = packageFilterFocusRequester,
        showGrid = state.showGrid,
        onToggleGrid = state::toggleGrid,
        hasActiveProject = ribbonAvailability.hasActiveProject,
        hasActiveDiagram = ribbonAvailability.hasActiveDiagram,
    )
}
