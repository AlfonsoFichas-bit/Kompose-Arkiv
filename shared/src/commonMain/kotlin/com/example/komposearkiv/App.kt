package com.example.komposearkiv

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import com.example.komposearkiv.core.data.ArkProjectSummary
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme
import com.example.komposearkiv.ui.components.FluentGlobalStatusBar
import com.example.komposearkiv.ui.workspace.WorkspaceCenterViewport
import com.example.komposearkiv.ui.workspace.WorkspaceDragOverlayAndDialogsHost
import com.example.komposearkiv.ui.workspace.WorkspaceHeaderAndRibbonSection
import com.example.komposearkiv.ui.workspace.WorkspaceLeftDocksAndPanes
import com.example.komposearkiv.ui.workspace.WorkspaceRightInspectorAndDock
import com.example.komposearkiv.ui.workspace.workspaceCanvasEditShortcuts
import com.example.komposearkiv.ui.workspace.workspaceGlobalPreviewShortcuts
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
        // Scans .ark directories asynchronously off the UI thread only when projects are created/opened/saved
        var availableProjects by remember { mutableStateOf<List<ArkProjectSummary>>(emptyList()) }
        val activeProjDir = state.effectiveProjectDirectory
        LaunchedEffect(state.projectListRevision, state.openedProject, activeProjDir) {
            availableProjects = ArkivProjectStorage.listAvailableProjectsAsync(activeProjDir)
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
                    .workspaceGlobalPreviewShortcuts(
                        state = state,
                        ribbonAvailability = ribbonAvailability,
                        activeDiagram = activeDiagram,
                        activeSnapshot = activeSnapshot,
                        exportTextMeasurer = exportTextMeasurer,
                        searchFocusRequester = searchFocusRequester,
                        packageFilterFocusRequester = packageFilterFocusRequester,
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ArkivColors.ShellBackground)
                        .workspaceCanvasEditShortcuts(
                            state = state,
                            activeDiagram = activeDiagram,
                            activeSnapshot = activeSnapshot,
                        ),
                ) {
                    WorkspaceHeaderAndRibbonSection(
                        state = state,
                        lang = lang,
                        activeDiagram = activeDiagram,
                        openDiagrams = openDiagrams,
                        activeSnapshot = activeSnapshot,
                        activeFontSpec = activeFontSpec,
                        ribbonAvailability = ribbonAvailability,
                        canTransformMda = canTransformMda,
                        searchHits = searchHits,
                        packageFilterHits = packageFilterHits,
                        searchFocusRequester = searchFocusRequester,
                        packageFilterFocusRequester = packageFilterFocusRequester,
                        exportTextMeasurer = exportTextMeasurer,
                        onMinimize = onMinimize,
                        onMaximize = onMaximize,
                        onClose = onClose,
                        titleBarWrapper = titleBarWrapper,
                    )

                    Row(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        WorkspaceLeftDocksAndPanes(
                            state = state,
                            lang = lang,
                            packageTree = packageTree,
                            activeDiagram = activeDiagram,
                            activeSnapshot = activeSnapshot,
                            placedIdsOnActiveDiagram = placedIdsOnActiveDiagram,
                            toolboxCategories = toolboxCategories,
                            ribbonAvailability = ribbonAvailability,
                        )

                        WorkspaceCenterViewport(
                            state = state,
                            lang = lang,
                            availableProjects = availableProjects,
                            allDiagrams = allDiagrams,
                            activeDiagram = activeDiagram,
                            activeSnapshot = activeSnapshot,
                            activeFontSpec = activeFontSpec,
                            compositeObjectIds = compositeObjectIds,
                            ribbonAvailability = ribbonAvailability,
                            canTransformMda = canTransformMda,
                            exportTextMeasurer = exportTextMeasurer,
                            modifier = Modifier.weight(1f),
                        )

                        WorkspaceRightInspectorAndDock(
                            state = state,
                            lang = lang,
                            allDiagrams = allDiagrams,
                            activeDiagram = activeDiagram,
                            activeSnapshot = activeSnapshot,
                            ribbonAvailability = ribbonAvailability,
                        )
                    }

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

                WorkspaceDragOverlayAndDialogsHost(
                    state = state,
                    rootOriginInWindowPx = rootOriginInWindowPx,
                    activeDiagram = activeDiagram,
                    placedIdsOnActiveDiagram = placedIdsOnActiveDiagram,
                    allPackages = allPackages,
                )
            }
        }
    }
}
