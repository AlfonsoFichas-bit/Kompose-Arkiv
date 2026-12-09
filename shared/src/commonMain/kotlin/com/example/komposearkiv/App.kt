package com.example.komposearkiv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import com.example.komposearkiv.codegen.MdaModelTransformer
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.data.TraceabilityMatrixBuilder
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.UpdateConnectorCommand
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme
import com.example.komposearkiv.ui.components.ArkivCommandHeader
import com.example.komposearkiv.ui.components.ArkivTitleBar
import com.example.komposearkiv.ui.components.CanvasDragGhostOverlay
import com.example.komposearkiv.ui.components.CanvasDragPayload
import com.example.komposearkiv.ui.components.DockStripTab
import com.example.komposearkiv.ui.components.ElementUsageDialog
import androidx.compose.foundation.focusable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.example.komposearkiv.ui.components.FluentDiagramLauncherDialog
import com.example.komposearkiv.ui.components.FluentDocumentTabBar
import com.example.komposearkiv.ui.components.FluentGlobalStatusBar
import com.example.komposearkiv.ui.components.FluentNewProjectDialog
import com.example.komposearkiv.ui.components.FluentSettingsDialog
import com.example.komposearkiv.ui.components.FluentStartPagePane
import com.example.komposearkiv.ui.components.FluentVerticalDockStrip
import com.example.komposearkiv.ui.components.PropertiesInspectorPane
import com.example.komposearkiv.ui.components.ScriptingAndToolsPane
import com.example.komposearkiv.ui.components.SettingsCategoryTab
import com.example.komposearkiv.ui.components.SpecificationManagerPane
import com.example.komposearkiv.ui.components.SqlModelSearchPane
import com.example.komposearkiv.ui.components.TraceabilityMatrixPane
import com.example.komposearkiv.ui.components.UmlCanvasPane
import com.example.komposearkiv.ui.components.UmlPackageBrowserPane
import com.example.komposearkiv.ui.components.UmlToolboxPane
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.workspace.StressTestGenerator
import com.example.komposearkiv.workspace.WorkspaceStateHolder

@Composable
@Preview
fun App(
    onMinimize: () -> Unit = {},
    onMaximize: () -> Unit = {},
    onClose: () -> Unit = {},
    titleBarWrapper: @Composable (@Composable () -> Unit) -> Unit = { content -> content() },
) {
    val state = remember { WorkspaceStateHolder.createWithPersistedSettings() }
    val uiScope = rememberCoroutineScope()
    SideEffect {
        state.uiCoroutineScope = uiScope
    }
    DisposableEffect(state) {
        onDispose {
            state.uiCoroutineScope = null
            state.dispose()
        }
    }
    ArkivTheme(
        uiFontFamilyName = state.appSettings.uiFontFamilyName,
        uiFontScalePercent = state.appSettings.uiFontScalePercent,
    ) {
        val exportTextMeasurer = rememberTextMeasurer()
        val lang = state.appLanguage

        val packageTree = remember(state.modelRevision, state.openedProject) {
            state.repo.loadPackageTree()
        }
        val allPackages = remember(state.modelRevision, state.openedProject) {
            state.repo.getAllPackages()
        }
        val allDiagrams = remember(state.modelRevision, state.openedProject) {
            state.repo.getAllDiagrams()
        }
        // Only rescans projects/ directory when projects are created/opened/saved, never on element edits
        val availableProjects = remember(state.projectListRevision, state.openedProject) {
            ArkivProjectStorage.listAvailableProjects()
        }
        val diagramsById = remember(allDiagrams) {
            allDiagrams.associateBy { it.diagramId }
        }
        val activeDiagram = remember(state.selectedDiagramId, diagramsById) {
            if (state.selectedDiagramId > 0) diagramsById[state.selectedDiagramId] else null
        }
        val openDiagrams = remember(state.openDiagramIds, diagramsById) {
            state.openDiagramIds.mapNotNull { diagramsById[it] }
        }
        val toolboxCategories = remember(activeDiagram?.diagramType, lang) {
            UmlToolboxCatalog.categoriesForDiagramType(activeDiagram?.diagramType ?: "Logical", lang)
        }
        val activeFontSpec = remember(activeDiagram?.styleEx, state.defaultDiagramFontSpec) {
            state.activeDiagramFontSpec(activeDiagram)
        }

        val stressSnapshot = remember(state.stressTestActive) {
            if (!state.stressTestActive) null else StressTestGenerator.buildSnapshot(1000)
        }
        val activeSnapshot = remember(state.selectedDiagramId, state.modelRevision, stressSnapshot, state.openedProject) {
            stressSnapshot ?: state.loadActiveDiagramSnapshot()
        }

        val rootFocusRequester = remember { FocusRequester() }
        val searchFocusRequester = remember { FocusRequester() }
        val packageFilterFocusRequester = remember { FocusRequester() }
        var rootOriginInWindowPx by remember { mutableStateOf(Offset.Zero) }

        LaunchedEffect(Unit) {
            runCatching { rootFocusRequester.requestFocus() }
        }

        val searchHits = remember(state.searchQuery, state.modelRevision, allDiagrams, activeDiagram, lang) {
            state.buildQuickSearchHits(allDiagrams, activeDiagram, activeSnapshot, exportTextMeasurer)
        }
        val packageFilterHits = remember(state.packageFilterQuery, state.modelRevision, allPackages, allDiagrams, state.openedProject, lang) {
            state.buildPackageFinderHits(allPackages, allDiagrams)
        }
        val placedIdsOnActiveDiagram = remember(activeSnapshot) {
            activeSnapshot.diagramObjects.map { it.objectId }.toSet()
        }
        val compositeObjectIds = remember(allDiagrams) {
            ModelNavigationService.computeCompositeElementIds(allDiagrams)
        }
        val ribbonAvailability = remember(
            state.openedProject,
            state.workspaceMode,
            activeDiagram,
            activeSnapshot,
            state.selectedObjectIds,
            state.selectedConnectorId,
            state.browserSelectedElementId,
            state.clipboardPayload,
            state.modelRevision,
            state.stressTestActive,
        ) {
            state.resolveRibbonAvailability(activeDiagram, activeSnapshot)
        }
        val canTransformMda = ribbonAvailability.canTransformToPhysicalErd

        CompositionLocalProvider(LocalAppLanguage provides lang) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(rootFocusRequester)
                .focusable()
                .onGloballyPositioned { coords ->
                    rootOriginInWindowPx = coords.positionInWindow()
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        val ctrlOrMeta = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
                        when {
                            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.S -> {
                                if (ribbonAvailability.canSaveProject) {
                                    state.saveProject()
                                }
                                true
                            }
                            ctrlOrMeta && keyEvent.key == Key.Comma -> {
                                state.openSettingsDialog(SettingsCategoryTab.Language)
                                true
                            }
                            ctrlOrMeta && keyEvent.key == Key.Q -> {
                                runCatching { searchFocusRequester.requestFocus() }
                                true
                            }
                            ctrlOrMeta && keyEvent.key == Key.F -> {
                                if (ribbonAvailability.canSearchModel) {
                                    state.setBrowserPaneVisible(true)
                                    runCatching { packageFilterFocusRequester.requestFocus() }
                                }
                                true
                            }
                            ctrlOrMeta && keyEvent.key == Key.N -> {
                                if (ribbonAvailability.canCreateDiagram) {
                                    state.openDiagramLauncherForType()
                                } else {
                                    state.showNewProjectDialog = true
                                }
                                true
                            }
                            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.U -> {
                                if (ribbonAvailability.canFindInDiagrams) {
                                    state.openFindInDiagramsDialog()
                                }
                                true
                            }
                            ctrlOrMeta && keyEvent.isShiftPressed && keyEvent.key == Key.P -> {
                                if (ribbonAvailability.canExportDiagram) {
                                    state.runExportPng(activeDiagram, activeSnapshot, exportTextMeasurer)
                                }
                                true
                            }
                            ctrlOrMeta && keyEvent.isShiftPressed && keyEvent.key == Key.S -> {
                                if (ribbonAvailability.canExportDiagram) {
                                    state.runExportSvg(activeDiagram, activeSnapshot)
                                }
                                true
                            }
                            keyEvent.key == Key.Escape && state.activeDragPayload != null -> {
                                state.cancelCanvasDrag()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ArkivColors.ShellBackground)
                .onKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        val ctrlOrMeta = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
                        val canRunCanvasShortcuts = state.workspaceMode == WorkspaceViewMode.DiagramEditor &&
                            state.canvasHasFocus &&
                            !state.isCanvasInlineEditing
                        when {
                            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.Z && canRunCanvasShortcuts -> {
                                state.runUndo()
                                true
                            }
                            ctrlOrMeta && keyEvent.key == Key.Y && canRunCanvasShortcuts -> {
                                state.runRedo()
                                true
                            }
                            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.C && canRunCanvasShortcuts -> {
                                state.copySelectionToClipboard(activeDiagram, activeSnapshot)
                                true
                            }
                            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.V && canRunCanvasShortcuts -> {
                                state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsNew)
                                true
                            }
                            ctrlOrMeta && keyEvent.isShiftPressed && keyEvent.key == Key.V && canRunCanvasShortcuts -> {
                                state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsLink)
                                true
                            }
                            ctrlOrMeta && !keyEvent.isShiftPressed && keyEvent.key == Key.D && canRunCanvasShortcuts -> {
                                state.duplicateSelection(activeDiagram, activeSnapshot)
                                true
                            }
                            keyEvent.key == Key.Delete && canRunCanvasShortcuts -> {
                                state.runDelete(activeSnapshot)
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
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
                activePerspective = state.activePerspective,
                onOpenStartPage = { state.pushHistory(WorkspaceViewMode.StartPage, state.selectedDiagramId) },
                onOpenArkClick = state::promptOpenProject,
                onNewProjectClick = { state.showNewProjectDialog = true },
                onSaveDirectArkClick = { state.saveProject() },
                onSaveArkClick = { state.saveProjectCopy() },
                onOpenSettingsClick = { state.openSettingsDialog(SettingsCategoryTab.Language) },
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

            // 4. Main Center Workspace with Left & Right Fluent Vertical Docks
            Row(modifier = Modifier.weight(1f).fillMaxHeight()) {
                FluentVerticalDockStrip(
                    isLeftSide = true,
                    tabs = listOf(
                        DockStripTab(
                            id = "browser",
                            label = lang.str("dock_browser"),
                            active = state.showBrowserPane,
                            icon = FluentRibbonIconKind.BrowserTree,
                            enabled = ribbonAvailability.canToggleBrowserPane,
                            onClick = state::toggleBrowserPane,
                        ),
                        DockStripTab(
                            id = "toolbox",
                            label = lang.str("dock_toolbox"),
                            active = state.hasActiveProject && state.showToolboxPane && state.workspaceMode == WorkspaceViewMode.DiagramEditor,
                            icon = FluentRibbonIconKind.ToolboxShapes,
                            enabled = state.hasActiveProject,
                            onClick = {
                                if (state.workspaceMode != WorkspaceViewMode.DiagramEditor) {
                                    if (state.openDiagramIds.isNotEmpty()) {
                                        state.pushHistory(WorkspaceViewMode.DiagramEditor, state.openDiagramIds.last())
                                        state.setToolboxPaneVisible(true)
                                    } else {
                                        state.openDiagramLauncherForType()
                                    }
                                } else {
                                    state.toggleToolboxPane()
                                }
                            },
                        ),
                    ),
                )

                if (state.showBrowserPane) {
                    UmlPackageBrowserPane(
                        roots = if (state.hasActiveProject) packageTree else emptyList(),
                        expandedPackageIds = state.expandedPackageIds,
                        selectedPackageId = state.selectedPackageId,
                        selectedDiagramId = if (state.workspaceMode == WorkspaceViewMode.DiagramEditor) state.selectedDiagramId else -1,
                        hasActiveProject = state.hasActiveProject,
                        activeProjectLabel = state.activeProjectLabel,
                        activeDiagramType = if (state.workspaceMode == WorkspaceViewMode.DiagramEditor) activeDiagram?.diagramType else null,
                        selectedElementId = state.selectedObjectIds.singleOrNull() ?: state.browserSelectedElementId,
                        placedObjectIdsOnDiagram = placedIdsOnActiveDiagram,
                        filterQuery = state.packageFilterQuery,
                        onFilterChange = state::updatePackageFilter,
                        onTogglePackage = { pkgId ->
                            state.expandedPackageIds = if (pkgId in state.expandedPackageIds) {
                                state.expandedPackageIds - pkgId
                            } else {
                                state.expandedPackageIds + pkgId
                            }
                        },
                        onSelectPackage = { state.selectedPackageId = it },
                        onExpandAllPackages = state::expandAllPackages,
                        onCollapseSubpackages = state::collapseSubpackages,
                        onSelectDiagram = state::openDiagramInEditor,
                        onSelectElement = { el ->
                            state.browserSelectedElementId = el.objectId
                            if (el.objectId in placedIdsOnActiveDiagram) {
                                state.selectedObjectIds = setOf(el.objectId)
                            }
                            state.selectedConnectorId = null
                        },
                        onPlaceElementOnDiagram = { el ->
                            state.placeExistingElementOnDiagram(activeDiagram, activeSnapshot, el)
                        },
                        onStartDragPayload = state::startCanvasDrag,
                        onUpdateDrag = state::updateCanvasDrag,
                        onEndDrag = { winPos -> state.completeCanvasDrag(winPos, activeDiagram, activeSnapshot) },
                        onCancelDrag = state::cancelCanvasDrag,
                        onAddSubPackage = { state.addSubPackage(revealBrowserPane = false) },
                        onCreateSubPackageIn = { parentPkgId, customName ->
                            state.addSubPackage(
                                revealBrowserPane = false,
                                parentPackageId = parentPkgId,
                                customName = customName,
                            )
                        },
                        onCreateSubPackageUnderRoot = { customName ->
                            state.addSubPackageUnderPrincipalRoot(customName = customName, revealBrowserPane = false)
                        },
                        onRenamePackage = state::renamePackage,
                        onRenameDiagram = state::renameDiagram,
                        onOpenDiagramLauncher = { state.openDiagramLauncherForType() },
                        onOpenDiagramLauncherForPackage = { pkgId ->
                            state.openDiagramLauncherForPackage(pkgId)
                        },
                        onCreateDiagram = { dType ->
                            state.createDiagramDirectly(dType, null, state.selectedPackageId, false, null)
                        },
                        onDeleteDiagram = state::deleteDiagram,
                        onDeletePackage = state::deletePackage,
                        onOpenNewProjectModal = { state.showNewProjectDialog = true },
                        onOpenExistingProject = state::promptOpenProject,
                    )
                }

                if (state.hasActiveProject && state.showToolboxPane && state.workspaceMode == WorkspaceViewMode.DiagramEditor) {
                    UmlToolboxPane(
                        diagramType = activeDiagram?.diagramType ?: "Logical",
                        categories = toolboxCategories,
                        activeTool = state.activeTool,
                        marqueeSelectMode = state.marqueeSelectMode,
                        onSelectTool = { state.activeTool = it },
                        onToggleMarqueeMode = { state.marqueeSelectMode = it },
                        onStartNodeDrag = { nodeTool, winPos ->
                            state.startCanvasDrag(CanvasDragPayload.ToolboxNode(nodeTool), winPos)
                        },
                        onUpdateDrag = state::updateCanvasDrag,
                        onEndDrag = { winPos -> state.completeCanvasDrag(winPos, activeDiagram, activeSnapshot) },
                        onCancelDrag = state::cancelCanvasDrag,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onGloballyPositioned { coords ->
                            state.centerBoundsInWindowPx = coords.boundsInWindow()
                        },
                ) {
                    when (state.workspaceMode) {
                        WorkspaceViewMode.StartPage -> {
                            FluentStartPagePane(
                                hasActiveProject = state.hasActiveProject,
                                activeProjectPath = state.activeProjectPath,
                                activeProjectLabel = state.activeProjectLabel,
                                availableProjects = availableProjects,
                                pinnedPaths = state.pinnedProjectPaths,
                                existingDiagrams = allDiagrams,
                                onOpenFilePicker = state::promptOpenProject,
                                onOpenSampleReference = {
                                    if (state.openedProject?.projectLabel == "kompose-arkiv.ark") {
                                        state.switchProject(state.openedProject!!)
                                    } else {
                                        val sampleProj = ArkivProjectStorage.openDefaultProject()
                                        state.switchProject(sampleProj)
                                    }
                                },
                                onSaveProjectCopy = state::saveProjectCopy,
                                onOpenProjectPath = { path ->
                                    if (state.openedProject?.projectPath == path) {
                                        state.switchProject(state.openedProject!!)
                                    } else {
                                        ArkivProjectStorage.openProjectAtPath(path)?.let(state::switchProject)
                                    }
                                },
                                onTogglePinProject = state::togglePinProject,
                                onOpenNewProjectModal = { state.showNewProjectDialog = true },
                                onOpenDiagramLauncher = state::openDiagramLauncherForType,
                                onToggleBrowserPane = state::toggleBrowserPane,
                                onOpenExistingDiagram = state::openDiagramInEditor,
                                onOpenSpecification = {
                                    state.pushHistory(WorkspaceViewMode.SpecificationManager, state.selectedDiagramId)
                                },
                                onOpenMatrix = {
                                    state.pushHistory(WorkspaceViewMode.RelationshipMatrix, state.selectedDiagramId)
                                },
                                onOpenSqlSearch = {
                                    state.pushHistory(WorkspaceViewMode.SqlModelSearch, state.selectedDiagramId)
                                },
                                onOpenCodeWorkbench = {
                                    state.activeEngineeringSubTab = EngineeringSubTab.CodeEngineering
                                    state.pushHistory(WorkspaceViewMode.EngineeringTools, state.selectedDiagramId)
                                },
                            )
                        }

                        WorkspaceViewMode.SpecificationManager -> {
                            SpecificationManagerPane(
                                repo = state.repo,
                                selectedPackageId = state.selectedPackageId,
                                modelRevision = state.modelRevision,
                                selectedElementId = state.selectedObjectIds.singleOrNull() ?: state.browserSelectedElementId,
                                onSelectElement = { el ->
                                    state.browserSelectedElementId = el.objectId
                                    state.selectedObjectIds = emptySet()
                                    state.selectedConnectorId = null
                                },
                                onModelMutated = { state.modelRevision++ },
                            )
                        }

                        WorkspaceViewMode.RelationshipMatrix -> {
                            val matrixData = remember(state.modelRevision, state.matrixSourceFilter, state.matrixTargetFilter, state.openedProject) {
                                TraceabilityMatrixBuilder.build(
                                    repo = state.repo,
                                    sourceTypeFilter = state.matrixSourceFilter,
                                    targetTypeFilter = state.matrixTargetFilter,
                                )
                            }
                            TraceabilityMatrixPane(
                                matrix = matrixData,
                                sourceTypeFilter = state.matrixSourceFilter,
                                targetTypeFilter = state.matrixTargetFilter,
                                onSourceFilterChange = { state.matrixSourceFilter = it },
                                onTargetFilterChange = { state.matrixTargetFilter = it },
                                onToggleRelationship = { srcId, dstId, connType ->
                                    val existing = state.repo.getConnectorsForObject(srcId)
                                        .firstOrNull { it.startObjectId == srcId && it.endObjectId == dstId && it.connectorType == connType }
                                    if (existing != null) {
                                        state.repo.deleteConnector(existing.connectorId)
                                        state.statusMessage = lang.str("app_status_removed_rel", UmlTerminology.connectorTypeLabel(connType, "", lang))
                                    } else {
                                        state.repo.saveConnector(
                                            EaConnector(
                                                connectorType = connType,
                                                startObjectId = srcId,
                                                endObjectId = dstId,
                                                diagramId = state.selectedDiagramId,
                                            ),
                                        )
                                        state.statusMessage = lang.str("app_status_created_rel", UmlTerminology.connectorTypeLabel(connType, "", lang))
                                    }
                                    state.modelRevision++
                                },
                            )
                        }

                        WorkspaceViewMode.SqlModelSearch -> {
                            SqlModelSearchPane(
                                repo = state.repo,
                                modelRevision = state.modelRevision,
                            )
                        }

                        WorkspaceViewMode.EngineeringTools -> {
                            ScriptingAndToolsPane(
                                repo = state.repo,
                                selectedPackageId = state.selectedPackageId,
                                selectedElementId = state.selectedObjectIds.singleOrNull() ?: state.browserSelectedElementId,
                                activeSubTab = state.activeEngineeringSubTab,
                                onSelectSubTab = { state.activeEngineeringSubTab = it },
                                securityManager = state.securityManager,
                                defaultSaveDirectoryPath = state.preferredSaveDirectoryPath,
                                generatedCodeOverride = state.pendingGeneratedCodePreview,
                                activeDiagram = activeDiagram,
                                defaultDiagramStyleEx = activeFontSpec.mergeIntoStyleEx(""),
                                onOpenImportedDiagram = state::openDiagramInEditor,
                                onModelMutated = { state.modelRevision++ },
                            )
                        }

                        WorkspaceViewMode.DiagramEditor -> {
                            UmlCanvasPane(
                                diagram = activeDiagram,
                                snapshot = activeSnapshot,
                                selectedObjectIds = state.selectedObjectIds,
                                selectedConnectorId = state.selectedConnectorId,
                                activeTool = state.activeTool,
                                marqueeSelectMode = state.marqueeSelectMode,
                                onToggleMarqueeMode = { state.marqueeSelectMode = it },
                                showGrid = state.showGrid,
                                routingMode = state.routingMode,
                                diagramFontSpec = activeFontSpec,
                                viewport = state.viewport,
                                onViewportChange = state::updateViewport,
                                onSelectObjects = { ids ->
                                    state.selectedObjectIds = ids
                                    if (ids.isNotEmpty()) state.browserSelectedElementId = ids.first()
                                },
                                onSelectConnector = { connId ->
                                    state.selectedConnectorId = connId
                                    if (connId != null) state.browserSelectedElementId = null
                                },
                                onPlaceNodeAt = { nodeTool, worldPos ->
                                    state.placeToolboxNodeAt(activeDiagram, activeSnapshot, nodeTool, worldPos)
                                },
                                onCreateConnector = { connTool, srcId, dstId ->
                                    state.createToolboxConnector(activeDiagram, activeSnapshot, connTool, srcId, dstId)
                                },
                                onQuicklinkConnect = { srcId, dstId, suggestion ->
                                    state.quicklinkConnect(activeDiagram, activeSnapshot, srcId, dstId, suggestion)
                                },
                                onQuicklinkCreateAndConnect = { srcId, worldPos, suggestion ->
                                    state.quicklinkCreateAndConnect(activeDiagram, activeSnapshot, srcId, worldPos, suggestion)
                                },
                                onCommitMove = state::commitMove,
                                onCommitResize = state::commitResize,
                                onRenameElement = state::renameElement,
                                onRenameConnector = state::renameConnector,
                                onCycleRoutingMode = state::cycleRoutingMode,
                                onAutoLayoutClick = { state.runAutoLayout(activeDiagram, activeSnapshot, false) },
                                onAutoLayoutLrClick = { state.runAutoLayout(activeDiagram, activeSnapshot, true) },
                                onExportPngClick = { state.runExportPng(activeDiagram, activeSnapshot, exportTextMeasurer) },
                                onExportSvgClick = { state.runExportSvg(activeDiagram, activeSnapshot) },
                                onInlineEditingChange = { state.isCanvasInlineEditing = it },
                                onCanvasFocusChange = { state.canvasHasFocus = it },
                                onDeleteSelection = { state.runDelete(activeSnapshot) },
                                showMinimap = state.showMinimap,
                                onToggleGrid = state::toggleGrid,
                                onToggleMinimap = state::toggleMinimap,
                                onResetZoomClick = state::resetZoom,
                                canTransformMda = canTransformMda,
                                onTransformMdaClick = { state.runMdaTransformToPhysicalErd(activeDiagram) },
                                compositeObjectIds = compositeObjectIds,
                                allDiagrams = allDiagrams,
                                onOpenOrCreateComposite = { objId ->
                                    state.openOrCreateCompositeDiagram(objId, activeDiagram?.diagramType, createIfMissing = true)
                                },
                                onUnlinkComposite = state::unlinkCompositeDiagram,
                                onFindInDiagrams = { objId -> state.openFindInDiagramsDialog(objId) },
                                onBringToFront = { state.bringSelectionToFront(activeSnapshot) },
                                onSendToBack = { state.sendSelectionToBack(activeSnapshot) },
                                onUpdateConnectorWaypoints = state::updateConnectorWaypoints,
                                onResetConnectorWaypoints = state::resetConnectorWaypoints,
                                onReverseConnector = state::reverseConnector,
                                hasClipboard = ribbonAvailability.canPasteClipboard,
                                onCopySelection = { state.copySelectionToClipboard(activeDiagram, activeSnapshot) },
                                onDuplicateSelection = { state.duplicateSelection(activeDiagram, activeSnapshot) },
                                onPasteNewAt = { worldPos ->
                                    state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsNew, worldPos)
                                },
                                onPasteLinkAt = { worldPos ->
                                    state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsLink, worldPos)
                                },
                                activeDragPayload = state.activeDragPayload,
                                dragWindowPosPx = state.dragWindowPosPx,
                                onCanvasBoundsInWindowChange = { state.canvasBoundsInWindowPx = it },
                            )
                        }
                    }
                }

                if (state.hasActiveProject && state.showPropertiesPane) {
                    val inspectedElementId = if (state.selectedConnectorId != null && state.selectedObjectIds.isEmpty()) {
                        null
                    } else {
                        state.selectedObjectIds.singleOrNull() ?: state.browserSelectedElementId
                    }
                    val inspectedElement = remember(inspectedElementId, state.modelRevision, state.openedProject, activeSnapshot) {
                        inspectedElementId?.let { id ->
                            activeSnapshot.elementsById[id] ?: state.repo.getElement(id)
                        }
                    }
                    val inspectedConnector = remember(state.selectedConnectorId, state.modelRevision, state.openedProject) {
                        state.selectedConnectorId?.let { state.repo.getConnector(it) }
                    }
                    val inspectedConnectorSourceType = remember(inspectedConnector, state.modelRevision, activeSnapshot) {
                        inspectedConnector?.let { conn ->
                            (activeSnapshot.elementsById[conn.startObjectId] ?: state.repo.getElement(conn.startObjectId))?.objectType
                        }
                    }
                    val inspectedConnectorTargetType = remember(inspectedConnector, state.modelRevision, activeSnapshot) {
                        inspectedConnector?.let { conn ->
                            (activeSnapshot.elementsById[conn.endObjectId] ?: state.repo.getElement(conn.endObjectId))?.objectType
                        }
                    }
                    val attrs = remember(inspectedElementId, state.modelRevision, state.openedProject, activeSnapshot) {
                        inspectedElementId?.let { id ->
                            activeSnapshot.attributesByObjectId[id] ?: state.repo.getAttributes(id)
                        }.orEmpty()
                    }
                    val ops = remember(inspectedElementId, state.modelRevision, state.openedProject, activeSnapshot) {
                        inspectedElementId?.let { id ->
                            activeSnapshot.operationsByObjectId[id] ?: state.repo.getOperations(id)
                        }.orEmpty()
                    }
                    val tags = remember(inspectedElementId, state.modelRevision, state.openedProject) {
                        inspectedElementId?.let { state.repo.getTaggedValues(it) }.orEmpty()
                    }
                    val attachedChenAntennas = remember(inspectedElementId, state.modelRevision, activeSnapshot) {
                        if (inspectedElementId == null) {
                            emptyList()
                        } else {
                            val pinIds = ChenErGeometry.collectAttachedAttributeIds(
                                parentObjectIds = setOf(inspectedElementId),
                                connectors = activeSnapshot.connectors,
                                elementsById = activeSnapshot.elementsById,
                            )
                            pinIds.mapNotNull { activeSnapshot.elementsById[it] }
                        }
                    }

                    PropertiesInspectorPane(
                        selectedElement = inspectedElement,
                        selectedConnector = inspectedConnector,
                        attributes = attrs,
                        operations = ops,
                        taggedValues = tags,
                        activeRightTab = state.activeRightTab,
                        onSelectRightTab = state::selectRightInspectorTab,
                        onUpdateElement = { updated ->
                            state.repo.saveElement(updated)
                            state.modelRevision++
                        },
                        onUpdateConnector = { updated ->
                            val previous = state.repo.getConnector(updated.connectorId) ?: inspectedConnector
                            if (previous != null && previous != updated) {
                                state.commandManager.execute(UpdateConnectorCommand(previous, updated), state.repo)
                                state.modelRevision++
                            } else if (previous == null) {
                                state.repo.saveConnector(updated)
                                state.modelRevision++
                            }
                        },
                        onAddAttribute = { objId, attrName, attrType, stereo ->
                            state.repo.saveAttribute(
                                EaAttribute(
                                    objectId = objId,
                                    name = attrName,
                                    type = attrType,
                                    stereotype = stereo,
                                    pos = attrs.size + 1,
                                ),
                            )
                            state.modelRevision++
                        },
                        onUpdateAttribute = { attr ->
                            state.repo.saveAttribute(attr)
                            state.modelRevision++
                        },
                        onDeleteAttribute = { attrId ->
                            state.repo.deleteAttribute(attrId)
                            state.modelRevision++
                        },
                        onAddOperationWithParams = { op ->
                            state.repo.saveOperation(op.copy(pos = ops.size + 1))
                            state.modelRevision++
                        },
                        onUpdateOperation = { op ->
                            state.repo.saveOperation(op)
                            state.modelRevision++
                        },
                        onDeleteOperation = { opId ->
                            state.repo.deleteOperation(opId)
                            state.modelRevision++
                        },
                        onSaveTaggedValue = { tv ->
                            state.repo.saveTaggedValue(tv)
                            state.modelRevision++
                        },
                        onDeleteTaggedValue = { propId ->
                            state.repo.deleteTaggedValue(propId)
                            state.modelRevision++
                        },
                        attachedChenAntennas = attachedChenAntennas,
                        onAddChenAntennaAttribute = { parentId, attrName, isFkFilled ->
                            state.addChenAntennaAttribute(activeDiagram, activeSnapshot, parentId, attrName, isFkFilled)
                        },
                        onDeleteChenAntennaAttribute = { attrId ->
                            state.deleteChenAntennaAttribute(activeSnapshot, attrId)
                        },
                        activeDiagramType = activeDiagram?.diagramType,
                        selectedConnectorSourceType = inspectedConnectorSourceType,
                        selectedConnectorTargetType = inspectedConnectorTargetType,
                        compositeChildDiagram = remember(inspectedElementId, allDiagrams) {
                            inspectedElementId?.let { id -> allDiagrams.firstOrNull { it.parentId == id } }
                        },
                        onOpenOrCreateCompositeDiagram = { objId ->
                            state.openOrCreateCompositeDiagram(objId, activeDiagram?.diagramType, createIfMissing = true)
                        },
                        onUnlinkCompositeDiagram = state::unlinkCompositeDiagram,
                        onFindInDiagramsClick = { objId -> state.openFindInDiagramsDialog(objId) },
                        onResetConnectorWaypoints = state::resetConnectorWaypoints,
                        onReverseConnector = state::reverseConnector,
                    )
                }

                FluentVerticalDockStrip(
                    isLeftSide = false,
                    tabs = listOf(
                        DockStripTab(
                            id = "properties",
                            label = lang.str("dock_properties"),
                            active = state.hasActiveProject && state.showPropertiesPane && state.activeRightTab == "Properties",
                            icon = FluentRibbonIconKind.PropertiesSliders,
                            enabled = ribbonAvailability.canTogglePropertiesPane,
                            onClick = { state.toggleRightDockTab("Properties") },
                        ),
                        DockStripTab(
                            id = "notes",
                            label = lang.str("dock_notes"),
                            active = state.hasActiveProject && state.showPropertiesPane && state.activeRightTab == "Notes",
                            icon = FluentRibbonIconKind.NoteSticky,
                            enabled = ribbonAvailability.canTogglePropertiesPane,
                            onClick = { state.toggleRightDockTab("Notes") },
                        ),
                    ),
                )
            }

            // 5. Global Fluent Status Bar
            FluentGlobalStatusBar(
                perspective = state.activePerspective,
                projectLabel = state.activeProjectLabel,
                nodeCount = activeSnapshot.diagramObjects.size,
                connectorCount = activeSnapshot.connectors.size,
                selectedCount = state.selectedObjectIds.size + (if (state.selectedConnectorId != null) 1 else 0),
                statusMessage = state.statusMessage,
                viewport = state.viewport,
                onViewportChange = state::updateViewport,
                zoomEnabled = ribbonAvailability.canResetZoom,
            )
        }

        // Cross-Pane Fluent Drag-and-Drop Ghost Overlay
        val dragPayload = state.activeDragPayload
        if (dragPayload != null) {
            CanvasDragGhostOverlay(
                payload = dragPayload,
                windowPosPx = state.dragWindowPosPx,
                rootOriginInWindowPx = rootOriginInWindowPx,
                canvasBoundsInWindowPx = state.canvasBoundsInWindowPx,
                centerBoundsInWindowPx = state.centerBoundsInWindowPx,
                viewport = state.viewport,
                activeDiagram = if (state.workspaceMode == WorkspaceViewMode.DiagramEditor) activeDiagram else null,
                placedObjectIds = placedIdsOnActiveDiagram,
            )
        }
        }

        if (state.showNewProjectDialog) {
            val activeDefaultDir = state.effectiveProjectDirectory
            val suggestedProjName = remember(state.projectListRevision, state.openedProject, activeDefaultDir) {
                ArkivProjectStorage.suggestUniqueProjectName("proyecto-uml", activeDefaultDir)
            }
            FluentNewProjectDialog(
                suggestedProjectName = suggestedProjName,
                initialDirectoryPath = activeDefaultDir,
                uiFontFamilyName = state.appSettings.uiFontFamilyName,
                uiFontScalePercent = state.appSettings.uiFontScalePercent,
                onDismiss = { state.showNewProjectDialog = false },
                onCreateProject = { projName, targetDirPath, seedReference, openLauncherAfter ->
                    state.createNewProjectInDirectory(
                        projectName = projName,
                        targetDirectoryPath = targetDirPath,
                        seedReference = seedReference,
                        openLauncherAfter = openLauncherAfter,
                    )
                },
            )
        }

        if (state.showDiagramLauncher) {
            val activeDefaultDir = state.effectiveProjectDirectory
            val suggestedProjName = remember(state.projectListRevision, state.openedProject, activeDefaultDir) {
                ArkivProjectStorage.suggestUniqueProjectName("proyecto-uml", activeDefaultDir)
            }
            FluentDiagramLauncherDialog(
                initialDiagramType = state.launcherInitialDiagramType,
                initialPerspective = state.activePerspective,
                hasActiveProject = state.hasActiveProject,
                activeProjectLabel = state.activeProjectLabel,
                packages = allPackages,
                defaultPackageId = state.selectedPackageId,
                suggestedProjectName = suggestedProjName,
                initialProjectDirectoryPath = activeDefaultDir,
                uiFontFamilyName = state.appSettings.uiFontFamilyName,
                uiFontScalePercent = state.appSettings.uiFontScalePercent,
                onDismiss = { state.showDiagramLauncher = false },
                onConfirmCreate = { diagType, diagName, targetPkgId, seedStarter, newProjName, targetProjDir ->
                    state.showDiagramLauncher = false
                    state.createDiagramDirectly(
                        diagramType = diagType,
                        customName = diagName,
                        requestedPkgId = targetPkgId,
                        seedBlueprint = seedStarter,
                        fallbackProjName = newProjName,
                        targetProjectDir = targetProjDir,
                    )
                },
            )
        }

        if (state.showSettingsDialog) {
            FluentSettingsDialog(
                settings = state.appSettings,
                hasActiveProject = state.hasActiveProject,
                activeProjectLabel = state.activeProjectLabel,
                activeProjectPath = state.activeProjectPath,
                onSelectLanguage = state::setLanguage,
                onSelectUiFontFamily = state::setUiFontFamily,
                onSelectUiFontScale = state::setUiFontScalePercent,
                onDefaultDiagramFontChange = state::setDefaultDiagramFontFromSettings,
                onToggleAutoCheckpoint = state::setAutoCheckpointOnEdit,
                onDefaultProjectDirectoryChange = state::setDefaultProjectDirectory,
                onSaveProjectNow = { state.saveProject() },
                onResetDefaults = state::resetSettingsToDefaults,
                onSaveAndClose = {
                    state.saveSettingsExplicitly()
                    state.showSettingsDialog = false
                },
                onDismiss = {
                    state.saveSettingsExplicitly()
                    state.showSettingsDialog = false
                },
                initialCategory = state.settingsInitialCategory,
            )
        }

        val usageTargetId = state.usageDialogElementId
        if (usageTargetId != null) {
            val usageTargetElement = remember(usageTargetId, state.modelRevision, state.openedProject) {
                state.repo.getElement(usageTargetId)
            }
            if (usageTargetElement != null) {
                val usages = remember(usageTargetId, state.modelRevision, state.openedProject) {
                    ModelNavigationService.findDiagramsContainingElement(state.repo, usageTargetId)
                }
                ElementUsageDialog(
                    element = usageTargetElement,
                    usages = usages,
                    activeDiagramId = state.selectedDiagramId,
                    uiFontFamilyName = state.appSettings.uiFontFamilyName,
                    uiFontScalePercent = state.appSettings.uiFontScalePercent,
                    onOpenDiagramAndFocus = { diag ->
                        state.focusElementInDiagram(diag, usageTargetId)
                    },
                    onDismiss = state::dismissFindInDiagramsDialog,
                )
            } else {
                state.dismissFindInDiagramsDialog()
            }
        }
        }
    }
}
