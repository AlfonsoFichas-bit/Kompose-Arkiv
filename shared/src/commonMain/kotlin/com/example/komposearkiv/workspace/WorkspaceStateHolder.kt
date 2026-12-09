package com.example.komposearkiv.workspace

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.codegen.CodeEngineering
import com.example.komposearkiv.codegen.CodeLanguage
import com.example.komposearkiv.codegen.MdaModelTransformer
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.data.OpenedArkProject
import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.canvas.AddConnectorCommand
import com.example.komposearkiv.diagram.canvas.AddElementToDiagramCommand
import com.example.komposearkiv.diagram.canvas.ChangeZOrderCommand
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DeleteConnectorCommand
import com.example.komposearkiv.diagram.canvas.DeleteDiagramObjectCommand
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentHelper
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.MoveDiagramObjectsCommand
import com.example.komposearkiv.diagram.canvas.PlaceExistingElementCommand
import com.example.komposearkiv.diagram.canvas.RenameConnectorCommand
import com.example.komposearkiv.diagram.canvas.RenameElementCommand
import com.example.komposearkiv.diagram.canvas.ReverseConnectorCommand
import com.example.komposearkiv.diagram.canvas.UpdateConnectorCommand
import com.example.komposearkiv.diagram.canvas.UpdateElementsStyleCommand
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.clipboard.DiagramClipboardPayload
import com.example.komposearkiv.diagram.clipboard.DiagramClipboardService
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.clipboard.PastePreparationResult
import com.example.komposearkiv.diagram.export.DiagramPngExporter
import com.example.komposearkiv.diagram.export.DiagramSvgExporter
import com.example.komposearkiv.diagram.export.PngFileWriter
import com.example.komposearkiv.diagram.layout.CLayoutManager
import com.example.komposearkiv.diagram.layout.LayoutRect
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.activeRuntimeLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.model.ElementStylePreset
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.security.SecurityAndVersioningManager
import com.example.komposearkiv.settings.AppSettings
import com.example.komposearkiv.settings.AppSettingsStorage
import com.example.komposearkiv.ui.components.CanvasDragPayload
import com.example.komposearkiv.ui.components.QuickSearchHit
import com.example.komposearkiv.ui.components.SettingsCategoryTab
import com.example.komposearkiv.ui.components.computeDropWorldPosition
import com.example.komposearkiv.ui.components.defaultDimensionsForElementType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class NavHistoryEntry(
    val mode: WorkspaceViewMode,
    val diagramId: Int,
)

private data class PrimaryElementSpec(
    val objectType: String,
    val stereotype: String,
    val width: Int,
    val height: Int,
)

/**
 * Single-responsibility state & domain coordinator for the Kompose-Arkiv desktop workspace.
 * Isolates repository mutations, bounded multi-tab state, per-tab camera caching, undo/redo commands,
 * layout, and native PNG/SVG/code export away from the Fluent UI layout tree.
 */
class WorkspaceStateHolder(
    private val maxOpenTabs: Int = MAX_OPEN_DIAGRAM_TABS,
    initialLanguage: AppLanguage = AppLanguage.EN,
    initialSettings: AppSettings? = null,
    private val persistSettings: Boolean = false,
) {
    companion object {
        const val MAX_OPEN_DIAGRAM_TABS = 16
        const val MAX_NAV_HISTORY = 30

        fun createWithPersistedSettings(
            maxOpenTabs: Int = MAX_OPEN_DIAGRAM_TABS,
        ): WorkspaceStateHolder {
            val loaded = AppSettingsStorage.load()
            return WorkspaceStateHolder(
                maxOpenTabs = maxOpenTabs,
                initialLanguage = loaded.language,
                initialSettings = loaded,
                persistSettings = true,
            )
        }
    }

    var appSettings by mutableStateOf(
        initialSettings ?: AppSettings(language = initialLanguage),
    )
        private set

    var appLanguage by mutableStateOf(appSettings.language)
        private set

    init {
        activeRuntimeLanguage = appSettings.language
    }

    private fun updateAndSaveSettings(next: AppSettings) {
        appSettings = next
        appLanguage = next.language
        activeRuntimeLanguage = next.language
        defaultDiagramFontSpec = next.defaultDiagramFontSpec
        activePerspective = next.activePerspective
        activeStylePreset = next.activeStylePreset
        showBrowserPane = next.showBrowserPane
        showToolboxPane = next.showToolboxPane
        showPropertiesPane = next.showPropertiesPane
        activeRightTab = next.activeRightTab
        showGrid = next.showGrid
        routingMode = next.routingMode
        pinnedProjectPaths = next.pinnedProjectPaths
        if (persistSettings) {
            AppSettingsStorage.save(next)
        }
    }

    fun setLanguage(language: AppLanguage) {
        if (appLanguage == language) return
        updateAndSaveSettings(appSettings.copy(language = language))
        statusMessage = language.str("status_language_switched")
    }

    fun setUiFontFamily(familyName: String) {
        val cleaned = familyName.trim()
        updateAndSaveSettings(appSettings.copy(uiFontFamilyName = cleaned))
        val label = appSettings.uiFontDisplayLabel(appLanguage)
        statusMessage = appLanguage.str("ws_status_ui_font", label)
    }

    fun setUiFontScalePercent(scalePercent: Int) {
        val clamped = scalePercent.coerceIn(
            AppSettings.MIN_UI_FONT_SCALE_PERCENT,
            AppSettings.MAX_UI_FONT_SCALE_PERCENT,
        )
        updateAndSaveSettings(appSettings.copy(uiFontScalePercent = clamped))
        statusMessage = appLanguage.str("ws_status_ui_font_scale", clamped)
    }

    fun setDefaultDiagramFontFromSettings(spec: DiagramFontSpec) {
        val normalized = spec.copy(fontSizePt = spec.normalizedSizePt)
        updateAndSaveSettings(appSettings.copy(defaultDiagramFontSpec = normalized))
        statusMessage = appLanguage.str("ws_status_default_diag_font", normalized.displayLabel, normalized.normalizedSizePt)
    }

    fun setAutoCheckpointOnEdit(enabled: Boolean) {
        updateAndSaveSettings(appSettings.copy(autoCheckpointOnEdit = enabled))
        statusMessage = if (enabled) {
            appLanguage.str("ws_status_wal_enabled")
        } else {
            appLanguage.str("ws_status_manual_save_enabled")
        }
    }

    val effectiveProjectDirectory: String
        get() = appSettings.effectiveProjectDirectory(ArkivProjectStorage.defaultProjectsDirectoryPath())

    /**
     * Preferred initial folder for FileKit Save / Open / Export dialogs:
     * uses the active `.ark` project's parent folder when open, otherwise [effectiveProjectDirectory] (`user.home`).
     */
    val preferredSaveDirectoryPath: String
        get() {
            val projPath = openedProject?.projectPath?.trim().orEmpty()
            if (projPath.isNotEmpty()) {
                val sepIdx = maxOf(projPath.lastIndexOf('/'), projPath.lastIndexOf('\\'))
                if (sepIdx > 0) {
                    val parent = projPath.substring(0, sepIdx)
                    if (parent.isNotBlank()) return parent
                }
            }
            return effectiveProjectDirectory
        }

    var uiCoroutineScope: CoroutineScope? = null
    var pendingGeneratedCodePreview by mutableStateOf<Pair<CodeLanguage, String>?>(null)
        private set

    fun setDefaultProjectDirectory(directoryPath: String) {
        val cleaned = directoryPath.trim()
        val canonicalDefault = ArkivProjectStorage.defaultProjectsDirectoryPath()
        val stored = if (cleaned == canonicalDefault) "" else cleaned
        updateAndSaveSettings(appSettings.copy(defaultProjectDirectory = stored))
        projectListRevision++
        statusMessage = appLanguage.str("ws_status_default_proj_dir", effectiveProjectDirectory)
    }

    fun createNewProjectInDirectory(
        projectName: String,
        targetDirectoryPath: String,
        seedReference: Boolean,
        openLauncherAfter: Boolean,
    ): OpenedArkProject {
        val chosenDir = targetDirectoryPath.trim().ifBlank { effectiveProjectDirectory }
        setDefaultProjectDirectory(chosenDir)
        val createdProj = ArkivProjectStorage.createNewProject(
            projectFileName = projectName,
            seedSampleModel = seedReference,
            targetDirectoryPath = chosenDir,
        )
        switchProject(createdProj)
        showNewProjectDialog = false
        if (openLauncherAfter) {
            openDiagramLauncherForType()
        }
        return createdProj
    }

    fun resetSettingsToDefaults() {
        val defaults = AppSettings(
            language = appLanguage,
            pinnedProjectPaths = pinnedProjectPaths,
        )
        updateAndSaveSettings(defaults)
        statusMessage = appLanguage.str("ws_status_settings_restored")
    }

    fun snapshotCurrentSettings(): AppSettings = appSettings.copy(
        language = appLanguage,
        defaultDiagramFontSpec = defaultDiagramFontSpec,
        activePerspective = activePerspective,
        showGrid = showGrid,
        routingMode = routingMode,
        activeStylePreset = activeStylePreset,
        showBrowserPane = showBrowserPane,
        showToolboxPane = showToolboxPane,
        showPropertiesPane = showPropertiesPane,
        activeRightTab = activeRightTab,
        pinnedProjectPaths = pinnedProjectPaths,
    )

    fun saveSettingsExplicitly() {
        val current = snapshotCurrentSettings()
        updateAndSaveSettings(current)
        statusMessage = appLanguage.str("ws_status_settings_saved")
    }

    var openedProject by mutableStateOf<OpenedArkProject?>(null)
        private set

    private var emptyFallbackRepo = InMemoryModelRepository()
    var commandManager by mutableStateOf(DiagramCommandManager())
        private set
    var securityManager by mutableStateOf(SecurityAndVersioningManager())
        private set

    val repo: ModelRepository
        get() = openedProject?.repository ?: emptyFallbackRepo

    val hasActiveProject: Boolean
        get() = openedProject != null

    val activeProjectLabel: String
        get() = openedProject?.projectLabel ?: appLanguage.str("no_current_project")

    val activeProjectPath: String
        get() = openedProject?.projectPath.orEmpty()

    // Separate modelRevision (in-memory/SQLite model edits) from projectListRevision (filesystem .ark changes)
    var modelRevision by mutableStateOf(0)
    var projectListRevision by mutableStateOf(0)
        private set

    var searchQuery by mutableStateOf("")
    var packageFilterQuery by mutableStateOf("")
    var activePerspective by mutableStateOf(appSettings.activePerspective)
    var selectedRibbonTab by mutableStateOf(RibbonTab.Start)
    var workspaceMode by mutableStateOf(WorkspaceViewMode.StartPage)
    var activeEngineeringSubTab by mutableStateOf(EngineeringSubTab.CodeEngineering)
    var activeStylePreset by mutableStateOf(appSettings.activeStylePreset)
    var defaultDiagramFontSpec by mutableStateOf(appSettings.defaultDiagramFontSpec)

    fun activeDiagramFontSpec(activeDiagram: EaDiagram?): DiagramFontSpec =
        if (activeDiagram != null) {
            DiagramFontSpec.fromStyleEx(activeDiagram.styleEx, defaultDiagramFontSpec)
        } else {
            defaultDiagramFontSpec
        }

    fun updateDiagramFontSpec(activeDiagram: EaDiagram?, spec: DiagramFontSpec) {
        val normalized = spec.copy(fontSizePt = spec.normalizedSizePt)
        updateAndSaveSettings(snapshotCurrentSettings().copy(defaultDiagramFontSpec = normalized))
        if (activeDiagram != null && hasActiveProject) {
            repo.saveDiagram(
                activeDiagram.copy(
                    styleEx = normalized.mergeIntoStyleEx(activeDiagram.styleEx),
                ),
            )
            modelRevision++
        }
        statusMessage = appLanguage.str("ws_status_diag_font", normalized.displayLabel, normalized.normalizedSizePt)
    }

    var showBrowserPane by mutableStateOf(appSettings.showBrowserPane)
    var showToolboxPane by mutableStateOf(appSettings.showToolboxPane)
    var showPropertiesPane by mutableStateOf(appSettings.showPropertiesPane)
    var activeRightTab by mutableStateOf(appSettings.activeRightTab)
    var showGrid by mutableStateOf(appSettings.showGrid)
    var showMinimap by mutableStateOf(true)
    var marqueeSelectMode by mutableStateOf(false)

    var showNewProjectDialog by mutableStateOf(false)
    var showDiagramLauncher by mutableStateOf(false)
    var showSettingsDialog by mutableStateOf(false)
    var usageDialogElementId by mutableStateOf<Int?>(null)
    var settingsInitialCategory by mutableStateOf(SettingsCategoryTab.Language)
    var launcherInitialDiagramType by mutableStateOf("Logical")

    fun toggleMinimap() {
        showMinimap = !showMinimap
    }

    fun openSettingsDialog(category: SettingsCategoryTab = SettingsCategoryTab.Language) {
        settingsInitialCategory = category
        showSettingsDialog = true
    }

    var expandedPackageIds by mutableStateOf(emptySet<Int>())
    var openDiagramIds by mutableStateOf(emptyList<Int>())
        private set
    var selectedDiagramId by mutableStateOf(0)
        private set
    var selectedPackageId by mutableStateOf(1)
    var selectedObjectIds by mutableStateOf(emptySet<Int>())
    var browserSelectedElementId by mutableStateOf<Int?>(null)
    var selectedConnectorId by mutableStateOf<Int?>(null)
    var clipboardPayload by mutableStateOf<DiagramClipboardPayload?>(null)
        private set
    private var clipboardPasteStep: Int = 0
    var activeTool by mutableStateOf<ToolboxEntry?>(null)
    var routingMode by mutableStateOf(appSettings.routingMode)
    var viewport by mutableStateOf(ViewportState())
        private set
    var isCanvasInlineEditing by mutableStateOf(false)
    var canvasHasFocus by mutableStateOf(false)
    var stressTestActive by mutableStateOf(false)
    var matrixSourceFilter by mutableStateOf<String?>(null)
    var matrixTargetFilter by mutableStateOf<String?>(null)
    var statusMessage by mutableStateOf<String?>(appLanguage.str("ws_status_ready"))
    var pinnedProjectPaths by mutableStateOf(appSettings.pinnedProjectPaths)

    fun selectPerspective(perspective: EaPerspective) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(activePerspective = perspective))
        statusMessage = appLanguage.str("app_status_perspective", UmlTerminology.perspectiveLabel(perspective, appLanguage))
    }

    fun selectStylePreset(preset: ElementStylePreset) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(activeStylePreset = preset))
    }

    fun selectRoutingMode(mode: ConnectorRoutingMode) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(routingMode = mode))
        statusMessage = appLanguage.str("app_status_routing", UmlTerminology.routingModeLabel(mode, appLanguage))
    }

    fun cycleRoutingMode() {
        val next = when (routingMode) {
            ConnectorRoutingMode.Orthogonal -> ConnectorRoutingMode.Tree
            ConnectorRoutingMode.Tree -> ConnectorRoutingMode.Direct
            ConnectorRoutingMode.Direct -> ConnectorRoutingMode.Orthogonal
        }
        selectRoutingMode(next)
    }

    fun toggleGrid() {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showGrid = !showGrid))
    }

    fun setBrowserPaneVisible(visible: Boolean) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showBrowserPane = visible))
    }

    fun toggleBrowserPane() {
        setBrowserPaneVisible(!showBrowserPane)
    }

    fun setToolboxPaneVisible(visible: Boolean) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showToolboxPane = visible))
    }

    fun toggleToolboxPane() {
        setToolboxPaneVisible(!showToolboxPane)
    }

    fun togglePropertiesPane() {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showPropertiesPane = !showPropertiesPane))
    }

    fun selectRightInspectorTab(tab: String) {
        val normalizedTab = if (tab == "Notes") "Notes" else "Properties"
        updateAndSaveSettings(snapshotCurrentSettings().copy(activeRightTab = normalizedTab))
    }

    fun toggleRightDockTab(tab: String) {
        val normalizedTab = if (tab == "Notes") "Notes" else "Properties"
        if (showPropertiesPane && activeRightTab == normalizedTab) {
            updateAndSaveSettings(snapshotCurrentSettings().copy(showPropertiesPane = false))
        } else {
            updateAndSaveSettings(
                snapshotCurrentSettings().copy(
                    showPropertiesPane = true,
                    activeRightTab = normalizedTab,
                ),
            )
        }
    }

    fun togglePinProject(path: String) {
        val cleaned = path.trim()
        if (cleaned.isEmpty()) return
        val nextPinned = if (cleaned in pinnedProjectPaths) {
            pinnedProjectPaths - cleaned
        } else {
            pinnedProjectPaths + cleaned
        }
        updateAndSaveSettings(snapshotCurrentSettings().copy(pinnedProjectPaths = nextPinned))
    }

    // Cross-pane drag-and-drop state (Toolbox -> Canvas, Project Browser -> Canvas/Workspace)
    var activeDragPayload by mutableStateOf<CanvasDragPayload?>(null)
        private set
    var dragWindowPosPx by mutableStateOf(Offset.Zero)
        private set
    var canvasBoundsInWindowPx by mutableStateOf(Rect.Zero)
    var centerBoundsInWindowPx by mutableStateOf(Rect.Zero)

    var navHistory by mutableStateOf(listOf(NavHistoryEntry(WorkspaceViewMode.StartPage, 0)))
        private set
    var navIndex by mutableStateOf(0)
        private set

    fun updatePackageFilter(query: String) {
        packageFilterQuery = query
        if (query.isNotBlank() && hasActiveProject && !showBrowserPane) {
            showBrowserPane = true
        }
    }

    fun startCanvasDrag(payload: CanvasDragPayload, windowPosPx: Offset) {
        activeDragPayload = payload
        dragWindowPosPx = windowPosPx
    }

    fun updateCanvasDrag(windowPosPx: Offset) {
        if (activeDragPayload != null) {
            dragWindowPosPx = windowPosPx
        }
    }

    fun cancelCanvasDrag() {
        activeDragPayload = null
    }

    fun completeCanvasDrag(
        windowPosPx: Offset,
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
    ) {
        val payload = activeDragPayload ?: return
        activeDragPayload = null
        when (payload) {
            is CanvasDragPayload.RepositoryDiagram -> {
                if (centerBoundsInWindowPx.width > 1f && centerBoundsInWindowPx.contains(windowPosPx)) {
                    openDiagramInEditor(payload.diagram)
                }
            }

            is CanvasDragPayload.ToolboxNode -> {
                val dropWorld = computeDropWorldPosition(windowPosPx, canvasBoundsInWindowPx, viewport)
                if (dropWorld != null && workspaceMode == WorkspaceViewMode.DiagramEditor && activeDiagram != null) {
                    placeToolboxNodeAt(activeDiagram, activeSnapshot, payload.tool, dropWorld)
                }
            }

            is CanvasDragPayload.RepositoryElement -> {
                val dropWorld = computeDropWorldPosition(windowPosPx, canvasBoundsInWindowPx, viewport)
                if (dropWorld != null && workspaceMode == WorkspaceViewMode.DiagramEditor && activeDiagram != null) {
                    placeExistingElementOnDiagram(activeDiagram, activeSnapshot, payload.element, worldPos = dropWorld)
                }
            }
        }
    }

    // Per-tab camera zoom & pan memory bounded alongside openDiagramIds
    private val viewportByDiagramId = LinkedHashMap<Int, ViewportState>()

    fun cachedViewportFor(diagramId: Int): ViewportState? = viewportByDiagramId[diagramId]

    fun updateViewport(next: ViewportState) {
        viewport = next
        if (selectedDiagramId > 0 && !stressTestActive) {
            viewportByDiagramId[selectedDiagramId] = next
        }
    }

    fun resetZoom() {
        updateViewport(ViewportState())
    }

    private fun saveCurrentTabViewport() {
        if (selectedDiagramId > 0 && !stressTestActive) {
            viewportByDiagramId[selectedDiagramId] = viewport
        }
    }

    private fun switchActiveDiagramAndRestoreViewport(targetDiagramId: Int) {
        if (targetDiagramId != selectedDiagramId) {
            saveCurrentTabViewport()
        }
        selectedDiagramId = targetDiagramId
        if (targetDiagramId > 0) {
            viewport = viewportByDiagramId[targetDiagramId] ?: ViewportState()
        }
    }

    fun pushHistory(mode: WorkspaceViewMode, diagId: Int) {
        val current = navHistory.getOrNull(navIndex)
        if (current == null || current.mode != mode || current.diagramId != diagId) {
            val trimmed = navHistory.take(navIndex + 1) + NavHistoryEntry(mode, diagId)
            navHistory = trimmed.takeLast(MAX_NAV_HISTORY)
            navIndex = navHistory.lastIndex
        }
        workspaceMode = mode
        if (diagId > 0) {
            switchActiveDiagramAndRestoreViewport(diagId)
        }
    }

    fun navigateBack() {
        if (navIndex > 0) {
            navIndex--
            val target = navHistory[navIndex]
            workspaceMode = target.mode
            if (target.diagramId > 0) {
                switchActiveDiagramAndRestoreViewport(target.diagramId)
            }
        }
    }

    fun navigateForward() {
        if (navIndex < navHistory.lastIndex) {
            navIndex++
            val target = navHistory[navIndex]
            workspaceMode = target.mode
            if (target.diagramId > 0) {
                switchActiveDiagramAndRestoreViewport(target.diagramId)
            }
        }
    }

    fun loadActiveDiagramSnapshot(): DiagramRenderSnapshot {
        if (selectedDiagramId <= 0) return DiagramRenderSnapshot.EMPTY
        return DiagramRenderSnapshot.fromBundle(repo.loadDiagramBundle(selectedDiagramId))
    }

    fun openDiagramInEditor(diagram: EaDiagram) {
        saveCurrentTabViewport()
        val updatedTabs = if (diagram.diagramId in openDiagramIds) {
            openDiagramIds
        } else {
            val candidate = openDiagramIds + diagram.diagramId
            if (candidate.size > maxOpenTabs) {
                val evicted = candidate.first()
                viewportByDiagramId.remove(evicted)
                candidate.drop(1)
            } else {
                candidate
            }
        }
        openDiagramIds = updatedTabs
        selectedPackageId = diagram.packageId
        selectedObjectIds = emptySet()
        browserSelectedElementId = null
        selectedConnectorId = null
        activeTool = null
        marqueeSelectMode = false
        stressTestActive = false
        showBrowserPane = true
        showToolboxPane = true
        showPropertiesPane = true
        if (selectedRibbonTab == RibbonTab.Start) {
            selectedRibbonTab = RibbonTab.Design
        }
        pushHistory(WorkspaceViewMode.DiagramEditor, diagram.diagramId)
        statusMessage = appLanguage.str(
            "ws_status_opened_diagram",
            diagram.name,
            UmlTerminology.diagramTypeShortBadge(diagram.diagramType, appLanguage),
        )
    }

    fun selectDiagramTab(diagId: Int) {
        selectedObjectIds = emptySet()
        selectedConnectorId = null
        activeTool = null
        stressTestActive = false
        pushHistory(WorkspaceViewMode.DiagramEditor, diagId)
    }

    fun closeDiagramTab(diagId: Int) {
        val remaining = openDiagramIds.filterNot { it == diagId }
        openDiagramIds = remaining
        viewportByDiagramId.remove(diagId)
        if (selectedDiagramId == diagId) {
            if (remaining.isNotEmpty()) {
                val nextId = remaining.last()
                selectedDiagramId = nextId
                viewport = viewportByDiagramId[nextId] ?: ViewportState()
            } else {
                selectedDiagramId = 0
                viewport = ViewportState()
                workspaceMode = WorkspaceViewMode.StartPage
            }
        }
    }

    fun closeToolView() {
        workspaceMode = if (openDiagramIds.isNotEmpty()) {
            WorkspaceViewMode.DiagramEditor
        } else {
            WorkspaceViewMode.StartPage
        }
    }

    fun switchProject(next: OpenedArkProject) {
        val prev = openedProject
        if (prev != null && prev !== next) {
            ArkivProjectStorage.closeProject(prev)
        }
        val pkgs = next.repository.getAllPackages()
        openedProject = next
        emptyFallbackRepo = InMemoryModelRepository()
        commandManager = DiagramCommandManager()
        securityManager = SecurityAndVersioningManager()
        viewportByDiagramId.clear()
        openDiagramIds = emptyList()
        selectedDiagramId = 0
        selectedPackageId = pkgs.firstOrNull()?.packageId ?: 1
        expandedPackageIds = pkgs.map { it.packageId }.toSet()
        selectedObjectIds = emptySet()
        browserSelectedElementId = null
        selectedConnectorId = null
        clipboardPayload = null
        clipboardPasteStep = 0
        activeTool = null
        marqueeSelectMode = false
        stressTestActive = false
        packageFilterQuery = ""
        searchQuery = ""
        usageDialogElementId = null
        viewport = ViewportState()
        showBrowserPane = true
        showToolboxPane = false
        workspaceMode = WorkspaceViewMode.StartPage
        navHistory = listOf(NavHistoryEntry(WorkspaceViewMode.StartPage, 0))
        navIndex = 0
        modelRevision++
        projectListRevision++
        statusMessage = appLanguage.str("ws_status_loaded_repo", next.projectLabel)
    }

    fun promptOpenProject() {
        val scope = uiCoroutineScope
        if (scope != null) {
            scope.launch {
                ArkivProjectStorage.pickAndOpenProjectAsync(preferredSaveDirectoryPath)?.let(::switchProject)
            }
        } else {
            ArkivProjectStorage.pickAndOpenProject()?.let(::switchProject)
        }
    }

    /**
     * Direct `.ark` project save (`Ctrl+S` and Simplified Ribbon "Save .ark" / "Guardar .ark").
     * Flushes SQLite WAL frames directly into the active `.ark` file on disk without forcing
     * a Save-As dialog every time. If no `.ark` project is open yet, opens New Project modal.
     */
    fun saveProject(): Boolean {
        val active = openedProject
        if (active == null) {
            showNewProjectDialog = true
            statusMessage = appLanguage.str("ws_status_create_or_open_to_save")
            return false
        }
        val flushedPath = ArkivProjectStorage.saveActiveProject(active)
        if (flushedPath != null) {
            projectListRevision++
            statusMessage = appLanguage.str("ws_status_project_saved", active.projectLabel)
            return true
        }
        // Fallback if repository is purely in-memory with no disk path yet
        val scope = uiCoroutineScope
        if (scope != null) {
            scope.launch {
                val savedCopyPath = ArkivProjectStorage.pickAndSaveProjectCopyAsync(repo, preferredSaveDirectoryPath)
                if (savedCopyPath != null) {
                    ArkivProjectStorage.openProjectAtPath(savedCopyPath)?.let { reopened ->
                        openedProject = reopened
                    }
                    projectListRevision++
                    statusMessage = appLanguage.str("ws_status_saved_project_path", savedCopyPath)
                }
            }
            return true
        }
        val savedCopyPath = ArkivProjectStorage.pickAndSaveProjectCopy(repo)
        if (savedCopyPath != null) {
            ArkivProjectStorage.openProjectAtPath(savedCopyPath)?.let { reopened ->
                openedProject = reopened
            }
            projectListRevision++
            statusMessage = appLanguage.str("ws_status_saved_project_path", savedCopyPath)
            return true
        }
        return false
    }

    fun saveProjectCopy() {
        if (!hasActiveProject) {
            statusMessage = appLanguage.str("ws_status_create_or_open_to_copy")
            return
        }
        val scope = uiCoroutineScope
        if (scope != null) {
            scope.launch {
                val savedPath = ArkivProjectStorage.pickAndSaveProjectCopyAsync(repo, preferredSaveDirectoryPath)
                if (savedPath != null) {
                    projectListRevision++
                    statusMessage = appLanguage.str("ws_status_saved_ark_copy", savedPath)
                }
            }
        } else {
            val savedPath = ArkivProjectStorage.pickAndSaveProjectCopy(repo)
            if (savedPath != null) {
                projectListRevision++
                statusMessage = appLanguage.str("ws_status_saved_ark_copy", savedPath)
            }
        }
    }

    fun openDiagramLauncherForType(initialType: String? = null) {
        launcherInitialDiagramType = initialType
            ?: activePerspective.diagramTypes.firstOrNull()
            ?: "Logical"
        showDiagramLauncher = true
    }

    fun openDiagramLauncherForPackage(packageId: Int, initialType: String? = null) {
        val allPkgs = repo.getAllPackages()
        if (allPkgs.any { it.packageId == packageId }) {
            selectedPackageId = packageId
            expandedPackageIds = expandedPackageIds + packageId
        }
        openDiagramLauncherForType(initialType)
    }

    fun createDiagramDirectly(
        diagramType: String,
        customName: String?,
        requestedPkgId: Int?,
        seedBlueprint: Boolean,
        fallbackProjName: String?,
        targetProjectDir: String? = null,
    ) {
        val targetProject = openedProject ?: run {
            val chosenDir = targetProjectDir?.trim()?.ifBlank { null } ?: effectiveProjectDirectory
            if (!targetProjectDir.isNullOrBlank()) {
                setDefaultProjectDirectory(chosenDir)
            }
            val autoProj = ArkivProjectStorage.createNewProject(
                projectFileName = fallbackProjName?.takeIf { it.isNotBlank() }
                    ?: ArkivProjectStorage.suggestUniqueProjectName("proyecto-uml", chosenDir),
                seedSampleModel = false,
                targetDirectoryPath = chosenDir,
            )
            val initPkgs = autoProj.repository.getAllPackages()
            openedProject = autoProj
            commandManager = DiagramCommandManager()
            securityManager = SecurityAndVersioningManager()
            viewportByDiagramId.clear()
            openDiagramIds = emptyList()
            selectedDiagramId = 0
            selectedPackageId = initPkgs.firstOrNull()?.packageId ?: 1
            expandedPackageIds = initPkgs.map { it.packageId }.toSet()
            projectListRevision++
            autoProj
        }
        val targetRepo = targetProject.repository
        val pkgs = targetRepo.getAllPackages()
        val resolvedPkgId = requestedPkgId?.takeIf { id -> pkgs.any { it.packageId == id } }
            ?: selectedPackageId.takeIf { id -> pkgs.any { it.packageId == id } }
            ?: pkgs.firstOrNull()?.packageId
            ?: 1

        val num = targetRepo.getAllDiagrams().count { it.diagramType == diagramType } + 1
        val defaultTitle = UmlTerminology.diagramDefaultNewName(diagramType, num, appLanguage)
        val finalTitle = customName?.trim()?.takeIf { it.isNotEmpty() } ?: defaultTitle
        val initialStyleEx = defaultDiagramFontSpec.mergeIntoStyleEx("")
        val created = targetRepo.runInTransaction {
            val diag = targetRepo.saveDiagram(
                EaDiagram(
                    packageId = resolvedPkgId,
                    name = finalTitle,
                    diagramType = diagramType,
                    styleEx = initialStyleEx,
                ),
            )
            if (seedBlueprint) {
                SampleUmlModelFactory.populateStarterDiagram(targetRepo, diag)
            }
            diag
        }
        selectedPackageId = resolvedPkgId
        expandedPackageIds = expandedPackageIds + resolvedPkgId
        modelRevision++
        openDiagramInEditor(created)
        statusMessage = appLanguage.str(
            "ws_status_created_diagram",
            created.name,
            UmlTerminology.diagramTypeShortBadge(created.diagramType, appLanguage),
        )
    }

    /**
     * Resolves the principal root package (`parentId == 0`) of the active `.ark` project.
     */
    fun resolvePrincipalRootPackage(): EaPackage? {
        val allPkgs = repo.getAllPackages()
        return allPkgs.firstOrNull { it.parentId == 0 } ?: allPkgs.firstOrNull()
    }

    /**
     * Creates a subpackage/folder guaranteed to be nested under [parentPackageId] (when valid)
     * or under the currently selected folder, or under the principal root package (`parentId == 0`)
     * when triggered outside any specific folder — never creating orphan top-level root siblings.
     */
    fun addSubPackage(
        revealBrowserPane: Boolean = false,
        parentPackageId: Int? = null,
        customName: String? = null,
    ): EaPackage? {
        if (!hasActiveProject) {
            showNewProjectDialog = true
            return null
        }
        val allPkgs = repo.getAllPackages()
        val principalRoot = allPkgs.firstOrNull { it.parentId == 0 } ?: allPkgs.firstOrNull()
        val resolvedParentId = when {
            parentPackageId != null && allPkgs.any { it.packageId == parentPackageId } -> parentPackageId
            allPkgs.any { it.packageId == selectedPackageId } -> selectedPackageId
            principalRoot != null -> principalRoot.packageId
            else -> {
                val createdRoot = repo.savePackage(
                    EaPackage(
                        name = openedProject?.projectLabel?.removeSuffix(".ark") ?: appLanguage.str("ws_default_root_model"),
                        parentId = 0,
                        tpos = 1,
                    ),
                )
                createdRoot.packageId
            }
        }
        val count = allPkgs.size + 1
        val pkgName = customName?.trim()?.takeIf { it.isNotEmpty() }
            ?: appLanguage.str("ws_default_pkg_name", count)
        val pkg = repo.savePackage(
            EaPackage(
                name = pkgName,
                parentId = resolvedParentId,
                tpos = count,
            ),
        )
        expandedPackageIds = expandedPackageIds + resolvedParentId + pkg.packageId
        selectedPackageId = pkg.packageId
        if (revealBrowserPane) showBrowserPane = true
        modelRevision++
        val parentLabel = allPkgs.firstOrNull { it.packageId == resolvedParentId }?.name ?: ""
        statusMessage = appLanguage.str("ws_status_created_folder_in", pkg.name, parentLabel)
        return pkg
    }

    /**
     * Creates a package/subfolder explicitly nested directly under the principal root package
     * (used when clicking/right-clicking outside any folder in the Project Browser).
     */
    fun addSubPackageUnderPrincipalRoot(
        customName: String? = null,
        revealBrowserPane: Boolean = false,
    ): EaPackage? {
        val rootId = resolvePrincipalRootPackage()?.packageId
        return addSubPackage(
            revealBrowserPane = revealBrowserPane,
            parentPackageId = rootId,
            customName = customName,
        )
    }

    fun renamePackage(pkgId: Int, newName: String) {
        if (!hasActiveProject) return
        val cleaned = newName.trim()
        if (cleaned.isEmpty()) return
        val existing = repo.getPackage(pkgId) ?: return
        repo.savePackage(existing.copy(name = cleaned))
        modelRevision++
        statusMessage = appLanguage.str("ws_status_renamed_folder", cleaned)
    }

    fun renameDiagram(diagId: Int, newName: String) {
        if (!hasActiveProject) return
        val cleaned = newName.trim()
        if (cleaned.isEmpty()) return
        val existing = repo.getDiagram(diagId) ?: return
        repo.saveDiagram(existing.copy(name = cleaned))
        modelRevision++
        statusMessage = appLanguage.str("ws_status_renamed_diagram", cleaned)
    }

    fun expandAllPackages() {
        val allIds = repo.getAllPackages().map { it.packageId }.toSet()
        expandedPackageIds = allIds
    }

    fun collapseSubpackages() {
        val rootIds = repo.getAllPackages().filter { it.parentId == 0 }.map { it.packageId }.toSet()
        expandedPackageIds = rootIds
    }

    fun deleteDiagram(diag: EaDiagram) {
        if (!hasActiveProject) return
        repo.deleteDiagram(diag.diagramId)
        viewportByDiagramId.remove(diag.diagramId)
        openDiagramIds = openDiagramIds - diag.diagramId
        if (selectedDiagramId == diag.diagramId) {
            val nextId = openDiagramIds.lastOrNull() ?: 0
            selectedDiagramId = nextId
            viewport = if (nextId > 0) viewportByDiagramId[nextId] ?: ViewportState() else ViewportState()
            if (selectedDiagramId == 0) {
                workspaceMode = WorkspaceViewMode.StartPage
            }
        }
        modelRevision++
        statusMessage = appLanguage.str("ws_status_deleted_diagram", diag.name)
    }

    fun deletePackage(pkgId: Int) {
        if (!hasActiveProject) return
        val pkg = repo.getPackage(pkgId) ?: return
        if (pkg.parentId == 0) return
        repo.runInTransaction {
            repo.deletePackage(pkgId)
        }
        val remainingDiagIds = repo.getAllDiagrams().map { it.diagramId }.toSet()
        val remainingObjIds = repo.getAllElements().map { it.objectId }.toSet()
        val removedDiagIds = openDiagramIds.filterNot { it in remainingDiagIds }
        removedDiagIds.forEach { viewportByDiagramId.remove(it) }
        openDiagramIds = openDiagramIds.filter { it in remainingDiagIds }
        if (selectedDiagramId !in remainingDiagIds) {
            val nextId = openDiagramIds.lastOrNull() ?: 0
            selectedDiagramId = nextId
            viewport = if (nextId > 0) viewportByDiagramId[nextId] ?: ViewportState() else ViewportState()
            if (selectedDiagramId == 0) {
                workspaceMode = WorkspaceViewMode.StartPage
            }
        }
        selectedObjectIds = selectedObjectIds.intersect(remainingObjIds)
        if (browserSelectedElementId != null && browserSelectedElementId !in remainingObjIds) {
            browserSelectedElementId = null
        }
        expandedPackageIds = expandedPackageIds - pkgId
        selectedPackageId = repo.getAllPackages().firstOrNull()?.packageId ?: 1
        modelRevision++
        statusMessage = appLanguage.str("ws_status_deleted_package", pkg.name)
    }

    fun addPrimaryElementToActiveDiagram(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot) {
        val diagram = activeDiagram ?: return
        if (workspaceMode != WorkspaceViewMode.DiagramEditor) {
            pushHistory(WorkspaceViewMode.DiagramEditor, diagram.diagramId)
        }
        val count = activeSnapshot.diagramObjects.size + 1
        val offset = 70 + (count % 7) * 34
        val spec = when (diagram.diagramType) {
            "Data Modeling" -> PrimaryElementSpec("Table", "table", 215, 145)
            "Chen ER" -> PrimaryElementSpec("ChenEntity", "", 144, 60)
            "Sequence" -> PrimaryElementSpec("Lifeline", "", 135, 310)
            "Use Case" -> PrimaryElementSpec("UseCase", "", 155, 76)
            "Activity" -> PrimaryElementSpec("Action", "", 150, 64)
            "Statechart" -> PrimaryElementSpec("State", "", 155, 84)
            "Component" -> PrimaryElementSpec("Component", "", 175, 95)
            "Deployment" -> PrimaryElementSpec("Node", "device", 185, 105)
            "Architecture" -> PrimaryElementSpec("Component", "Container", 190, 105)
            "Requirements" -> PrimaryElementSpec("Requirement", "Functional", 220, 105)
            "Package" -> PrimaryElementSpec("Package", "", 180, 115)
            else -> PrimaryElementSpec("Class", "", 185, 120)
        }
        val el = EaElement(
            packageId = diagram.packageId,
            objectType = spec.objectType,
            name = "${spec.objectType}$count",
            stereotype = spec.stereotype,
        )
        val placement = EaDiagramObject(
            diagramId = diagram.diagramId,
            objectId = 0,
            rectLeft = offset,
            rectTop = offset,
            rectRight = offset + spec.width,
            rectBottom = offset + spec.height,
            sequence = count,
        )
        val cmd = AddElementToDiagramCommand(diagram.diagramId, el, placement)
        commandManager.execute(cmd, repo)
        cmd.createdElementId?.let { createdId ->
            selectedObjectIds = setOf(createdId)
            browserSelectedElementId = createdId
        }
        modelRevision++
        statusMessage = appLanguage.str("ws_status_added_element", el.name)
    }

    fun placeExistingElementOnDiagram(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        el: EaElement,
        worldPos: Offset? = null,
    ) {
        val diagram = activeDiagram ?: return
        if (workspaceMode != WorkspaceViewMode.DiagramEditor) return

        val existingOnDiagram = activeSnapshot.diagramObjects.firstOrNull { it.objectId == el.objectId }
        if (existingOnDiagram != null) {
            selectedObjectIds = setOf(el.objectId)
            browserSelectedElementId = el.objectId
            selectedConnectorId = null
            if (canvasBoundsInWindowPx.width > 1f && canvasBoundsInWindowPx.height > 1f) {
                val cx = (existingOnDiagram.rectLeft + existingOnDiagram.rectRight) * 0.5f
                val cy = (existingOnDiagram.rectTop + existingOnDiagram.rectBottom) * 0.5f
                updateViewport(
                    viewport.copy(
                        panX = canvasBoundsInWindowPx.width * 0.5f - cx * viewport.zoom,
                        panY = canvasBoundsInWindowPx.height * 0.5f - cy * viewport.zoom,
                    ),
                )
            }
            statusMessage = appLanguage.str("ws_status_focused_element", el.name, diagram.name)
            return
        }

        if (!UmlToolboxCatalog.isObjectTypeAllowedInDiagram(diagram.diagramType, el.objectType)) {
            statusMessage = appLanguage.str(
                "ws_status_not_part_of_notation",
                el.name,
                UmlTerminology.objectTypeLabel(el.objectType, appLanguage),
                UmlTerminology.diagramTypeTitle(diagram.diagramType, appLanguage),
            )
            return
        }

        val count = activeSnapshot.diagramObjects.size + 1
        val (w, h) = defaultDimensionsForElementType(el.objectType)
        val x = worldPos?.let { (it.x - w * 0.5f).roundToInt() } ?: (90 + (count % 6) * 38)
        val y = worldPos?.let { (it.y - h * 0.5f).roundToInt() } ?: (90 + (count % 6) * 32)
        val seq = if (el.objectType == "Boundary" || el.objectType == "Swimlane") 0 else count
        val placement = EaDiagramObject(
            diagramId = diagram.diagramId,
            objectId = el.objectId,
            rectLeft = x,
            rectTop = y,
            rectRight = x + w,
            rectBottom = y + h,
            sequence = seq,
        )
        commandManager.execute(PlaceExistingElementCommand(placement), repo)
        selectedObjectIds = setOf(el.objectId)
        browserSelectedElementId = el.objectId
        modelRevision++
        statusMessage = appLanguage.str("ws_status_placed_existing", el.name, diagram.name)
    }

    fun placeToolboxNodeAt(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        nodeTool: ToolboxEntry.NodeTool,
        worldPos: Offset,
    ) {
        val diagram = activeDiagram ?: return
        val sameTypeCount = activeSnapshot.diagramObjects.count {
            activeSnapshot.elementsById[it.objectId]?.objectType == nodeTool.objectType
        } + 1
        val count = activeSnapshot.diagramObjects.size + 1
        val left = (worldPos.x - nodeTool.defaultWidth * 0.5f).roundToInt()
        val top = (worldPos.y - nodeTool.defaultHeight * 0.5f).roundToInt()
        val isContainer = nodeTool.objectType in setOf("Boundary", "Swimlane", "Fragment")
        val defaultName = when (nodeTool.objectType) {
            "Boundary" -> {
                val base = appLanguage.str("ws_node_default_boundary")
                if (sameTypeCount == 1) base else "$base $sameTypeCount"
            }
            "UseCase" -> appLanguage.str("ws_node_default_usecase", sameTypeCount)
            "Actor" -> appLanguage.str("ws_node_default_actor", sameTypeCount)
            "Swimlane" -> appLanguage.str("ws_node_default_swimlane", sameTypeCount)
            "ChenEntity" -> appLanguage.str("ws_node_default_chen_entity", sameTypeCount)
            "ChenRelationship" -> if (sameTypeCount == 1) {
                appLanguage.str("ws_node_default_chen_rel_1")
            } else {
                appLanguage.str("ws_node_default_chen_rel_n", sameTypeCount)
            }
            "ChenAttribute" -> if (ChenErGeometry.isFilledFkOrKeyAttribute(nodeTool.stereotype)) {
                appLanguage.str("ws_node_default_chen_key", sameTypeCount)
            } else {
                appLanguage.str("ws_node_default_chen_attr", sameTypeCount)
            }
            ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> appLanguage.str("ws_node_default_chen_spec_discrim")
            else -> "${nodeTool.label.substringBefore(" (").substringBefore(" /").replace(" ", "")}$sameTypeCount"
        }
        val isAbstractClass = nodeTool.id == "cls_abstract"
        val el = EaElement(
            packageId = diagram.packageId,
            objectType = nodeTool.objectType,
            name = defaultName,
            stereotype = if (isAbstractClass) "" else nodeTool.stereotype,
            isAbstract = isAbstractClass,
        )
        val placement = EaDiagramObject(
            diagramId = diagram.diagramId,
            objectId = 0,
            rectLeft = left,
            rectTop = top,
            rectRight = left + nodeTool.defaultWidth,
            rectBottom = top + nodeTool.defaultHeight,
            sequence = if (isContainer) 0 else count,
        )
        val cmd = AddElementToDiagramCommand(diagram.diagramId, el, placement)
        commandManager.execute(cmd, repo)
        cmd.createdElementId?.let { createdId ->
            selectedObjectIds = setOf(createdId)
            browserSelectedElementId = createdId
        }
        activeTool = null
        modelRevision++
        statusMessage = appLanguage.str("ws_status_placed_node", el.name)
    }

    fun createToolboxConnector(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        connTool: ToolboxEntry.ConnectorTool,
        srcId: Int,
        dstId: Int,
    ) {
        val diagram = activeDiagram ?: return
        val seqCount = activeSnapshot.connectors.size + 1
        val isSeq = diagram.diagramType == "Sequence"
        val srcType = activeSnapshot.elementsById[srcId]?.objectType
        val dstType = activeSnapshot.elementsById[dstId]?.objectType
        val isNoteEndpoint = srcType == "Note" || dstType == "Note"
        val isChenAttr = !isNoteEndpoint && (
            connTool.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
                srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
            )
        val isChenSpec = !isNoteEndpoint && !isChenAttr && (
            connTool.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK ||
                srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
                dstType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
            )
        val isChenLink = !isNoteEndpoint && !isChenAttr && !isChenSpec &&
            connTool.connectorType == ChenErGeometry.CONN_CHEN_LINK
        val effectiveConnType = when {
            isNoteEndpoint -> "NoteLink"
            isChenAttr -> ChenErGeometry.CONN_CHEN_ATTR_LINK
            isChenSpec -> ChenErGeometry.CONN_CHEN_SPEC_LINK
            else -> connTool.connectorType
        }
        val nonDirectional = isNoteEndpoint || isChenLink || isChenAttr || isChenSpec ||
            effectiveConnType in setOf("NoteLink", "Assembly", "CommunicationPath", "Nesting") ||
            (effectiveConnType == "Association" && diagram.diagramType == "Use Case")
        val conn = EaConnector(
            name = if (isSeq && !isNoteEndpoint) "message$seqCount()" else "",
            connectorType = effectiveConnType,
            stereotype = if (isNoteEndpoint || isChenLink || isChenAttr || isChenSpec) "" else connTool.stereotype,
            startObjectId = srcId,
            endObjectId = dstId,
            diagramId = diagram.diagramId,
            seqNo = seqCount,
            ptStartY = if (isSeq) 64 + (seqCount - 1) * 44 else 0,
            ptEndY = if (isSeq) 64 + (seqCount - 1) * 44 else 0,
            sourceCard = when (effectiveConnType) {
                "ERManyToMany" -> "0..*"
                "EROneToMany", "ERZeroToMany", "EROneToOne" -> "1"
                else -> ""
            },
            destCard = when {
                isChenAttr || isChenSpec || isNoteEndpoint -> ""
                isChenLink -> connTool.stereotype.takeIf { it.startsWith("(") } ?: "(1,n)"
                effectiveConnType == "EROneToMany" -> "1..*"
                effectiveConnType == "ERZeroToMany" -> "0..*"
                effectiveConnType == "EROneToOne" -> "0..1"
                effectiveConnType == "ERManyToMany" -> "0..*"
                else -> ""
            },
            destIsNavigable = !nonDirectional,
            direction = if (nonDirectional) "Unspecified" else "Source -> Destination",
        )
        commandManager.execute(AddConnectorCommand(conn), repo)
        activeTool = null
        modelRevision++
        statusMessage = appLanguage.str("ws_status_connected", connTool.label)
    }

    fun quicklinkConnect(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        srcId: Int,
        dstId: Int,
        suggestion: QuicklinkSuggestion,
    ) {
        val diagram = activeDiagram ?: return
        val seqCount = activeSnapshot.connectors.size + 1
        val isSeq = diagram.diagramType == "Sequence"
        val srcType = activeSnapshot.elementsById[srcId]?.objectType
        val dstType = activeSnapshot.elementsById[dstId]?.objectType
        val isNoteEndpoint = srcType == "Note" || dstType == "Note"
        val isChenAttr = !isNoteEndpoint && (
            suggestion.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
                srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
            )
        val isChenSpec = !isNoteEndpoint && !isChenAttr && (
            suggestion.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK ||
                srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
                dstType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
            )
        val isChenLink = !isNoteEndpoint && !isChenAttr && !isChenSpec &&
            suggestion.connectorType == ChenErGeometry.CONN_CHEN_LINK
        val effectiveConnType = when {
            isNoteEndpoint -> "NoteLink"
            isChenAttr -> ChenErGeometry.CONN_CHEN_ATTR_LINK
            isChenSpec -> ChenErGeometry.CONN_CHEN_SPEC_LINK
            else -> suggestion.connectorType
        }
        val nonDirectional = isNoteEndpoint || isChenLink || isChenAttr || isChenSpec ||
            effectiveConnType in setOf("NoteLink", "Assembly", "CommunicationPath", "Nesting") ||
            (effectiveConnType == "Association" && diagram.diagramType == "Use Case")
        val conn = EaConnector(
            name = if (isSeq && !isNoteEndpoint) "call$seqCount()" else "",
            connectorType = effectiveConnType,
            stereotype = if (isNoteEndpoint || isChenLink || isChenAttr || isChenSpec) "" else suggestion.stereotype,
            sourceCard = when (effectiveConnType) {
                "ERManyToMany" -> "0..*"
                "EROneToMany", "ERZeroToMany", "EROneToOne" -> "1"
                else -> ""
            },
            destCard = when {
                isChenLink -> suggestion.defaultDestCard ?: "(1,n)"
                effectiveConnType == "EROneToMany" -> "1..*"
                effectiveConnType == "ERZeroToMany" -> "0..*"
                effectiveConnType == "EROneToOne" -> "0..1"
                effectiveConnType == "ERManyToMany" -> "0..*"
                else -> ""
            },
            sourceIsAggregate = when (effectiveConnType) {
                "Aggregation" -> 1
                "Composition" -> 2
                else -> 0
            },
            destIsNavigable = !nonDirectional,
            direction = if (nonDirectional) "Unspecified" else "Source -> Destination",
            startObjectId = srcId,
            endObjectId = dstId,
            diagramId = diagram.diagramId,
            seqNo = seqCount,
            ptStartY = if (isSeq) 64 + (seqCount - 1) * 44 else 0,
            ptEndY = if (isSeq) 64 + (seqCount - 1) * 44 else 0,
        )
        commandManager.execute(AddConnectorCommand(conn), repo)
        modelRevision++
        statusMessage = appLanguage.str(
            "ws_status_quicklink",
            UmlTerminology.connectorTypeLabel(effectiveConnType, suggestion.stereotype, appLanguage),
        )
    }

    fun quicklinkCreateAndConnect(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        srcId: Int,
        worldPos: Offset,
        suggestion: QuicklinkSuggestion,
    ) {
        val diagram = activeDiagram ?: return
        val count = activeSnapshot.diagramObjects.size + 1
        val left = (worldPos.x - suggestion.defaultWidth * 0.5f).roundToInt()
        val top = (worldPos.y - suggestion.defaultHeight * 0.5f).roundToInt()
        val srcType = activeSnapshot.elementsById[srcId]?.objectType
        val createdElement = repo.runInTransaction {
            val elementStereotype = when (suggestion.targetObjectType) {
                "Table" -> "table"
                ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> suggestion.stereotype
                ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> suggestion.stereotype.ifBlank { "N:M" }
                ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> suggestion.stereotype
                else -> ""
            }
            val elementName = when (suggestion.targetObjectType) {
                ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> suggestion.targetLabel
                ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> suggestion.targetLabel
                ChenErGeometry.OBJ_CHEN_ENTITY -> "${suggestion.targetLabel}_$count"
                ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> "${suggestion.targetLabel}$count"
                else -> "${suggestion.targetLabel.replace(" ", "")}$count"
            }
            val el = repo.saveElement(
                EaElement(
                    packageId = diagram.packageId,
                    objectType = suggestion.targetObjectType,
                    name = elementName,
                    stereotype = elementStereotype,
                ),
            )
            repo.saveDiagramObject(
                EaDiagramObject(
                    diagramId = diagram.diagramId,
                    objectId = el.objectId,
                    rectLeft = left,
                    rectTop = top,
                    rectRight = left + suggestion.defaultWidth,
                    rectBottom = top + suggestion.defaultHeight,
                    sequence = count,
                ),
            )
            val seqCount = activeSnapshot.connectors.size + 1
            val isSeq = diagram.diagramType == "Sequence"
            val isNoteEndpoint = srcType == "Note" || suggestion.targetObjectType == "Note"
            val isChenAttr = !isNoteEndpoint && (
                suggestion.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
                    srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                    suggestion.targetObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
                )
            val isChenSpec = !isNoteEndpoint && !isChenAttr && (
                suggestion.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK ||
                    srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
                    suggestion.targetObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
                )
            val isChenLink = !isNoteEndpoint && !isChenAttr && !isChenSpec &&
                suggestion.connectorType == ChenErGeometry.CONN_CHEN_LINK
            val effectiveConnType = when {
                isNoteEndpoint -> "NoteLink"
                isChenAttr -> ChenErGeometry.CONN_CHEN_ATTR_LINK
                isChenSpec -> ChenErGeometry.CONN_CHEN_SPEC_LINK
                else -> suggestion.connectorType
            }
            val nonDirectional = isNoteEndpoint || isChenLink || isChenAttr || isChenSpec ||
                effectiveConnType in setOf("NoteLink", "Assembly", "CommunicationPath", "Nesting")
            val conn = EaConnector(
                name = if (isSeq && !isNoteEndpoint) "call$seqCount()" else "",
                connectorType = effectiveConnType,
                stereotype = if (isNoteEndpoint || isChenLink || isChenAttr || isChenSpec) "" else suggestion.stereotype,
                sourceCard = when (effectiveConnType) {
                    "ERManyToMany" -> "0..*"
                    "EROneToMany", "ERZeroToMany", "EROneToOne" -> "1"
                    else -> ""
                },
                destCard = when {
                    isChenLink -> "(1,n)"
                    effectiveConnType == "EROneToMany" -> "1..*"
                    effectiveConnType == "ERZeroToMany" -> "0..*"
                    effectiveConnType == "EROneToOne" -> "0..1"
                    effectiveConnType == "ERManyToMany" -> "0..*"
                    else -> ""
                },
                destIsNavigable = !nonDirectional,
                direction = if (nonDirectional) "Unspecified" else "Source -> Destination",
                startObjectId = srcId,
                endObjectId = el.objectId,
                diagramId = diagram.diagramId,
                seqNo = seqCount,
                ptStartY = if (isSeq) 64 + (seqCount - 1) * 44 else 0,
                ptEndY = if (isSeq) 64 + (seqCount - 1) * 44 else 0,
            )
            commandManager.execute(AddConnectorCommand(conn), repo)
            el
        }
        selectedObjectIds = setOf(createdElement.objectId)
        modelRevision++
        statusMessage = appLanguage.str("ws_status_quicklink_created", createdElement.name)
    }

    fun addChenAntennaAttribute(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        parentObjectId: Int,
        attrName: String,
        isFkFilled: Boolean,
    ) {
        val diagram = activeDiagram ?: return
        val parentPlacement = activeSnapshot.diagramObjects.firstOrNull { it.objectId == parentObjectId } ?: return
        val parentElement = activeSnapshot.elementsById[parentObjectId] ?: repo.getElement(parentObjectId) ?: return
        val attachedIds = ChenErGeometry.collectAttachedAttributeIds(
            parentObjectIds = setOf(parentObjectId),
            connectors = activeSnapshot.connectors,
            elementsById = activeSnapshot.elementsById,
        )
        val existingCenters = activeSnapshot.diagramObjects
            .filter { it.objectId in attachedIds }
            .map { it.toRect().center }

        val pinCenter = ChenErGeometry.suggestNextAntennaCenter(
            parentRect = parentPlacement.toRect(),
            parentObjectType = parentElement.objectType,
            existingPinCenters = existingCenters,
        )
        val half = ChenErGeometry.CHEN_ATTR_BOX_SIZE / 2
        val cx = pinCenter.x.roundToInt()
        val cy = pinCenter.y.roundToInt()
        val seq = activeSnapshot.diagramObjects.size + 1

        val createdPin = repo.runInTransaction {
            val pin = repo.saveElement(
                EaElement(
                    packageId = diagram.packageId,
                    objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE,
                    name = attrName.trim(),
                    stereotype = if (isFkFilled) "FK" else "",
                ),
            )
            repo.saveDiagramObject(
                EaDiagramObject(
                    diagramId = diagram.diagramId,
                    objectId = pin.objectId,
                    rectLeft = cx - half,
                    rectTop = cy - half,
                    rectRight = cx + half,
                    rectBottom = cy + half,
                    sequence = seq,
                ),
            )
            val savedConn = repo.saveConnector(
                EaConnector(
                    connectorType = ChenErGeometry.CONN_CHEN_ATTR_LINK,
                    startObjectId = parentObjectId,
                    endObjectId = pin.objectId,
                    diagramId = diagram.diagramId,
                    seqNo = activeSnapshot.connectors.size + 1,
                ),
            )
            repo.saveDiagramLink(EaDiagramLink(diagramId = diagram.diagramId, connectorId = savedConn.connectorId))
            pin
        }
        modelRevision++
        val kindTag = if (isFkFilled) appLanguage.str("ws_chen_tag_fk") else appLanguage.str("ws_chen_tag_common")
        statusMessage = appLanguage.str("ws_status_added_antenna", createdPin.name, kindTag)
    }

    fun deleteChenAntennaAttribute(
        activeSnapshot: DiagramRenderSnapshot,
        attrObjectId: Int,
    ) {
        if (!hasActiveProject) return
        val placement = activeSnapshot.diagramObjects.firstOrNull { it.objectId == attrObjectId }
        repo.runInTransaction {
            if (placement != null) {
                commandManager.execute(DeleteDiagramObjectCommand(placement), repo)
            }
            repo.deleteElement(attrObjectId)
        }
        selectedObjectIds = selectedObjectIds - attrObjectId
        if (browserSelectedElementId == attrObjectId) {
            browserSelectedElementId = null
        }
        modelRevision++
        statusMessage = appLanguage.str("ws_status_removed_antenna")
    }

    fun commitMove(movedObjs: List<EaDiagramObject>, deltaWorld: Offset) {
        if (stressTestActive) return
        val dx = deltaWorld.x.roundToInt()
        val dy = deltaWorld.y.roundToInt()
        val after = movedObjs.map {
            it.copy(
                rectLeft = it.rectLeft + dx,
                rectTop = it.rectTop + dy,
                rectRight = it.rectRight + dx,
                rectBottom = it.rectBottom + dy,
            )
        }
        commandManager.execute(MoveDiagramObjectsCommand(movedObjs, after), repo)
        modelRevision++
    }

    fun commitResize(beforeObj: EaDiagramObject, afterObj: EaDiagramObject) {
        if (stressTestActive) return
        commandManager.execute(MoveDiagramObjectsCommand(listOf(beforeObj), listOf(afterObj)), repo)
        modelRevision++
    }

    fun renameElement(objectId: Int, oldName: String, newName: String) {
        if (stressTestActive) return
        commandManager.execute(RenameElementCommand(objectId, oldName, newName), repo)
        modelRevision++
        statusMessage = appLanguage.str("ws_status_renamed_element", newName)
    }

    fun renameConnector(connectorId: Int, oldName: String, newName: String) {
        if (stressTestActive) return
        commandManager.execute(RenameConnectorCommand(connectorId, oldName, newName), repo)
        modelRevision++
        statusMessage = if (newName.isBlank()) {
            appLanguage.str("ws_status_cleared_connector_label")
        } else {
            appLanguage.str("ws_status_renamed_connector", newName)
        }
    }

    fun runUndo() {
        if (commandManager.undo(repo)) {
            modelRevision++
            statusMessage = appLanguage.str("ws_status_undo")
        }
    }

    fun runRedo() {
        if (commandManager.redo(repo)) {
            modelRevision++
            statusMessage = appLanguage.str("ws_status_redo")
        }
    }

    fun runDelete(activeSnapshot: DiagramRenderSnapshot) {
        if (stressTestActive) return
        val toDelete = activeSnapshot.diagramObjects.filter { it.objectId in selectedObjectIds }
        if (toDelete.isNotEmpty()) {
            repo.runInTransaction {
                toDelete.forEach { commandManager.execute(DeleteDiagramObjectCommand(it), repo) }
            }
            selectedObjectIds = emptySet()
            modelRevision++
            statusMessage = appLanguage.str("ws_status_removed_elements", toDelete.size)
        } else if (selectedConnectorId != null) {
            val connId = selectedConnectorId!!
            val existing = activeSnapshot.connectors.firstOrNull { it.connectorId == connId }
                ?: repo.getConnector(connId)
            if (existing != null) {
                commandManager.execute(DeleteConnectorCommand(existing), repo)
            } else {
                repo.deleteConnector(connId)
            }
            selectedConnectorId = null
            modelRevision++
            statusMessage = appLanguage.str("ws_status_deleted_connector")
        }
    }

    fun copySelectionToClipboard(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot): Boolean {
        if (!hasActiveProject || stressTestActive || activeDiagram == null) return false
        val captured = DiagramClipboardService.captureSelection(
            repo = repo,
            sourceDiagram = activeDiagram,
            snapshot = activeSnapshot,
            selectedObjectIds = selectedObjectIds,
        ) ?: return false
        clipboardPayload = captured
        clipboardPasteStep = 0
        statusMessage = appLanguage.str("ws_status_copied_elements", captured.entries.size)
        return true
    }

    fun pasteFromClipboard(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        mode: PasteMode,
        targetWorldOrigin: Offset? = null,
    ): Boolean {
        if (!hasActiveProject || stressTestActive || activeDiagram == null) return false
        val nextStep = clipboardPasteStep + 1
        val outcome = DiagramClipboardService.preparePaste(
            payload = clipboardPayload,
            targetDiagram = activeDiagram,
            targetSnapshot = activeSnapshot,
            mode = mode,
            pasteStep = nextStep,
            targetWorldOrigin = targetWorldOrigin,
        )
        return when (outcome) {
            PastePreparationResult.EmptyClipboard -> {
                statusMessage = appLanguage.str("ws_status_clipboard_empty")
                false
            }
            PastePreparationResult.NoCompatibleElements -> {
                statusMessage = appLanguage.str("ws_status_paste_incompatible")
                false
            }
            PastePreparationResult.AllElementsAlreadyOnDiagram -> {
                statusMessage = appLanguage.str("ws_status_paste_link_already_present")
                false
            }
            is PastePreparationResult.Ready -> {
                commandManager.execute(outcome.command, repo)
                clipboardPasteStep = nextStep
                selectedObjectIds = outcome.command.pastedObjectIds
                browserSelectedElementId = outcome.command.pastedObjectIds.firstOrNull()
                selectedConnectorId = null
                expandedPackageIds = expandedPackageIds + activeDiagram.packageId
                modelRevision++
                statusMessage = if (mode == PasteMode.AsLink) {
                    appLanguage.str("ws_status_pasted_link", outcome.command.pastedCount)
                } else {
                    appLanguage.str("ws_status_pasted_new", outcome.command.pastedCount)
                }
                true
            }
        }
    }

    fun duplicateSelection(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot): Boolean {
        if (!hasActiveProject || stressTestActive || activeDiagram == null) return false
        val outcome = DiagramClipboardService.prepareDuplicate(
            repo = repo,
            diagram = activeDiagram,
            snapshot = activeSnapshot,
            selectedObjectIds = selectedObjectIds,
        )
        return when (outcome) {
            is PastePreparationResult.Ready -> {
                commandManager.execute(outcome.command, repo)
                selectedObjectIds = outcome.command.pastedObjectIds
                browserSelectedElementId = outcome.command.pastedObjectIds.firstOrNull()
                selectedConnectorId = null
                expandedPackageIds = expandedPackageIds + activeDiagram.packageId
                modelRevision++
                statusMessage = appLanguage.str("ws_status_duplicated", outcome.command.pastedCount)
                true
            }
            else -> false
        }
    }

    fun openFindInDiagramsDialog(explicitObjectId: Int? = null) {
        val targetId = explicitObjectId
            ?: selectedObjectIds.singleOrNull()
            ?: browserSelectedElementId
            ?: selectedObjectIds.firstOrNull()
        if (!hasActiveProject || targetId == null || repo.getElement(targetId) == null) {
            statusMessage = appLanguage.str("ws_status_select_element_for_usage")
            return
        }
        usageDialogElementId = targetId
    }

    fun dismissFindInDiagramsDialog() {
        usageDialogElementId = null
    }

    fun focusElementInDiagram(diagram: EaDiagram, objectId: Int) {
        usageDialogElementId = null
        openDiagramInEditor(diagram)
        selectedObjectIds = setOf(objectId)
        browserSelectedElementId = objectId
        selectedConnectorId = null
        val placement = repo.getDiagramObjects(diagram.diagramId).firstOrNull { it.objectId == objectId }
        if (placement != null && canvasBoundsInWindowPx.width > 1f && canvasBoundsInWindowPx.height > 1f) {
            val cx = (placement.rectLeft + placement.rectRight) * 0.5f
            val cy = (placement.rectTop + placement.rectBottom) * 0.5f
            updateViewport(
                viewport.copy(
                    panX = canvasBoundsInWindowPx.width * 0.5f - cx * viewport.zoom,
                    panY = canvasBoundsInWindowPx.height * 0.5f - cy * viewport.zoom,
                ),
            )
        }
        repo.getElement(objectId)?.let { el ->
            statusMessage = appLanguage.str("ws_status_focused_element", el.name, diagram.name)
        }
    }

    fun openOrCreateCompositeDiagram(
        objectId: Int,
        activeDiagramType: String? = null,
        createIfMissing: Boolean = true,
    ): Boolean {
        if (!hasActiveProject || stressTestActive) return false
        val element = repo.getElement(objectId) ?: return false
        val existing = ModelNavigationService.findCompositeChildDiagram(repo, objectId)
        if (existing != null) {
            openDiagramInEditor(existing)
            statusMessage = appLanguage.str("ws_status_opened_composite", existing.name)
            return true
        }
        if (!createIfMissing || !ModelNavigationService.isCompositeCapable(element.objectType)) {
            return false
        }
        val initialStyleEx = defaultDiagramFontSpec.mergeIntoStyleEx("")
        val created = ModelNavigationService.createCompositeChildDiagram(
            repo = repo,
            element = element,
            hostDiagramType = activeDiagramType,
            defaultStyleEx = initialStyleEx,
        )
        expandedPackageIds = expandedPackageIds + element.packageId
        modelRevision++
        openDiagramInEditor(created)
        statusMessage = appLanguage.str("ws_status_created_composite", created.name, element.name)
        return true
    }

    fun unlinkCompositeDiagram(objectId: Int) {
        if (!hasActiveProject || stressTestActive) return
        val element = repo.getElement(objectId) ?: return
        if (ModelNavigationService.unlinkCompositeChildDiagram(repo, objectId)) {
            modelRevision++
            statusMessage = appLanguage.str("ws_status_unlinked_composite", element.name)
        }
    }

    fun runMdaTransformToPhysicalErd(activeDiagram: EaDiagram?) {
        if (stressTestActive) return
        if (!hasActiveProject || activeDiagram == null || !MdaModelTransformer.isTransformableToPhysicalErd(activeDiagram.diagramType)) {
            statusMessage = appLanguage.str("ws_status_mda_not_applicable")
            return
        }
        val targetTitle = appLanguage.str("mda_diag_suffix", activeDiagram.name)
        val result = MdaModelTransformer.transformToPhysicalErd(
            repo = repo,
            sourceDiagram = activeDiagram,
            targetDiagramName = targetTitle,
        )
        if (result == null) {
            statusMessage = appLanguage.str("ws_status_mda_empty")
            return
        }
        expandedPackageIds = expandedPackageIds + result.diagram.packageId
        modelRevision++
        openDiagramInEditor(result.diagram)
        statusMessage = appLanguage.str(
            "ws_status_mda_completed",
            result.diagram.name,
            result.tableCount,
            result.relationshipCount,
        )
    }

    fun bringSelectionToFront(activeSnapshot: DiagramRenderSnapshot) {
        if (stressTestActive || selectedObjectIds.isEmpty()) return
        val selected = activeSnapshot.diagramObjects.filter { it.objectId in selectedObjectIds }
        if (selected.isEmpty()) return
        val maxSeq = (activeSnapshot.diagramObjects.maxOfOrNull { it.sequence } ?: 0).coerceAtLeast(1)
        val after = selected.sortedBy { it.sequence }.mapIndexed { idx, obj ->
            obj.copy(sequence = maxSeq + idx + 1)
        }
        commandManager.execute(ChangeZOrderCommand(selected, after, "Bring to Front"), repo)
        modelRevision++
        statusMessage = appLanguage.str("ws_status_z_front")
    }

    fun sendSelectionToBack(activeSnapshot: DiagramRenderSnapshot) {
        if (stressTestActive || selectedObjectIds.isEmpty()) return
        val all = activeSnapshot.diagramObjects
        val selected = all.filter { it.objectId in selectedObjectIds }
        if (selected.isEmpty()) return
        val ordered = selected.sortedBy { it.sequence } +
            all.filterNot { it.objectId in selectedObjectIds }.sortedBy { it.sequence }
        val after = ordered.mapIndexed { idx, obj -> obj.copy(sequence = idx + 1) }
        commandManager.execute(ChangeZOrderCommand(all, after, "Send to Back"), repo)
        modelRevision++
        statusMessage = appLanguage.str("ws_status_z_back")
    }

    fun updateConnectorWaypoints(
        connectorId: Int,
        waypoints: List<Offset>,
        statusKey: String = "ws_status_waypoint_moved",
    ) {
        if (stressTestActive) return
        val prev = repo.getConnector(connectorId) ?: return
        val nextStyleEx = ConnectorWaypointCodec.encodeWaypoints(prev.styleEx, waypoints)
        if (nextStyleEx == prev.styleEx) return
        val updated = prev.copy(styleEx = nextStyleEx)
        commandManager.execute(UpdateConnectorCommand(prev, updated, "Update Bend Points"), repo)
        modelRevision++
        statusMessage = appLanguage.str(statusKey)
    }

    fun resetConnectorWaypoints(connectorId: Int) {
        updateConnectorWaypoints(connectorId, emptyList(), "ws_status_waypoints_reset")
    }

    fun reverseConnector(connectorId: Int) {
        if (stressTestActive) return
        val prev = repo.getConnector(connectorId) ?: return
        commandManager.execute(ReverseConnectorCommand(prev), repo)
        modelRevision++
        statusMessage = appLanguage.str("ws_status_connector_reversed")
    }

    fun runAutoLayout(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot, directionLr: Boolean) {
        if (stressTestActive || activeDiagram == null || activeSnapshot.diagramObjects.isEmpty()) return
        val lm = CLayoutManager()
        lm.initialize()
        lm.setDocumentSize(activeDiagram.cx, activeDiagram.cy)
        if (directionLr) {
            lm.setOptions("direction=LR")
        }
        val placements = activeSnapshot.diagramObjects
        placements.forEachIndexed { idx, obj ->
            val el = activeSnapshot.elementsById[obj.objectId]
            lm.addObject(
                id = obj.objectId.toLong(),
                idx = idx,
                flag = obj.objectId in selectedObjectIds,
                name = el?.name.orEmpty(),
                rect = LayoutRect(obj.rectLeft, obj.rectTop, obj.rectRight, obj.rectBottom),
                objectType = el?.objectType ?: "Class",
            )
        }
        activeSnapshot.connectors.forEachIndexed { idx, conn ->
            lm.addLink(
                id = conn.connectorId.toLong(),
                srcIdx = idx,
                dstIdx = idx,
                label = conn.name,
                srcObj = conn.startObjectId.toLong(),
                dstObj = conn.endObjectId.toLong(),
            )
        }
        if (lm.doLayout("Hierarchical")) {
            val origById = placements.associateBy { it.objectId }
            val rawUpdated = placements.mapIndexedNotNull { idx, orig ->
                val res = lm.getObject(idx) ?: return@mapIndexedNotNull null
                orig.copy(
                    rectLeft = res.rect.left,
                    rectTop = res.rect.top,
                    rectRight = res.rect.right,
                    rectBottom = res.rect.bottom,
                )
            }
            val updatedById = rawUpdated.associateBy { it.objectId }
            // Keep Chen antenna pins orbiting their parent ChenEntity / ChenRelationship after Auto-Layout
            val parentDeltaByPinId = HashMap<Int, Pair<Int, Int>>()
            for (conn in activeSnapshot.connectors) {
                val srcType = activeSnapshot.elementsById[conn.startObjectId]?.objectType
                val dstType = activeSnapshot.elementsById[conn.endObjectId]?.objectType
                val isChenParentSrc = srcType == ChenErGeometry.OBJ_CHEN_ENTITY ||
                    srcType == ChenErGeometry.OBJ_CHEN_RELATIONSHIP ||
                    srcType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
                val isChenParentDst = dstType == ChenErGeometry.OBJ_CHEN_ENTITY ||
                    dstType == ChenErGeometry.OBJ_CHEN_RELATIONSHIP ||
                    dstType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION
                if (dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE && isChenParentSrc) {
                    val beforeP = origById[conn.startObjectId]
                    val afterP = updatedById[conn.startObjectId]
                    if (beforeP != null && afterP != null) {
                        parentDeltaByPinId[conn.endObjectId] =
                            (afterP.rectLeft - beforeP.rectLeft) to (afterP.rectTop - beforeP.rectTop)
                    }
                } else if (srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE && isChenParentDst) {
                    val beforeP = origById[conn.endObjectId]
                    val afterP = updatedById[conn.endObjectId]
                    if (beforeP != null && afterP != null) {
                        parentDeltaByPinId[conn.startObjectId] =
                            (afterP.rectLeft - beforeP.rectLeft) to (afterP.rectTop - beforeP.rectTop)
                    }
                }
            }
            val updated = rawUpdated.map { pl ->
                val delta = parentDeltaByPinId[pl.objectId]
                if (delta == null) {
                    pl
                } else {
                    pl.copy(
                        rectLeft = pl.rectLeft + delta.first,
                        rectTop = pl.rectTop + delta.second,
                        rectRight = pl.rectRight + delta.first,
                        rectBottom = pl.rectBottom + delta.second,
                    )
                }
            }
            commandManager.execute(MoveDiagramObjectsCommand(placements, updated), repo)
            modelRevision++
            statusMessage = if (directionLr) {
                appLanguage.str("ws_status_autolayout_lr")
            } else {
                appLanguage.str("ws_status_autolayout_tb")
            }
        }
    }

    fun applyStyleMutation(
        activeSnapshot: DiagramRenderSnapshot,
        transform: (EaElement) -> EaElement,
        description: String,
    ) {
        if (stressTestActive) return
        val before = selectedObjectIds.mapNotNull { activeSnapshot.elementsById[it] }
        if (before.isEmpty()) {
            statusMessage = appLanguage.str("ws_status_select_to_style")
        } else {
            val after = before.map(transform)
            commandManager.execute(UpdateElementsStyleCommand(before, after, description), repo)
            modelRevision++
            statusMessage = appLanguage.str("ws_status_style_applied_count", description, after.size)
        }
    }

    fun runAlignment(activeSnapshot: DiagramRenderSnapshot, action: DiagramAlignmentAction) {
        if (stressTestActive) return
        val selectedPlacements = activeSnapshot.diagramObjects.filter { it.objectId in selectedObjectIds }
        if (selectedPlacements.size < 2) {
            statusMessage = appLanguage.str("ws_status_select_2_to_align")
        } else {
            val aligned = DiagramAlignmentHelper.apply(selectedPlacements, action)
            commandManager.execute(MoveDiagramObjectsCommand(selectedPlacements, aligned), repo)
            modelRevision++
            val actionLabel = when (action) {
                DiagramAlignmentAction.AlignLeft -> appLanguage.str("align_left")
                DiagramAlignmentAction.AlignCenterHorizontal -> appLanguage.str("align_center_h")
                DiagramAlignmentAction.AlignRight -> appLanguage.str("align_right")
                DiagramAlignmentAction.AlignTop -> appLanguage.str("align_top")
                DiagramAlignmentAction.AlignBottom -> appLanguage.str("ws_align_bottom")
                DiagramAlignmentAction.AlignMiddleVertical -> appLanguage.str("align_middle_v")
                DiagramAlignmentAction.DistributeHorizontally -> appLanguage.str("align_distribute_h")
                DiagramAlignmentAction.DistributeVertically -> appLanguage.str("align_distribute_v")
                DiagramAlignmentAction.MatchWidth -> appLanguage.str("ws_align_match_w")
                DiagramAlignmentAction.MatchHeight -> appLanguage.str("ws_align_match_h")
                DiagramAlignmentAction.MatchBothSizes -> appLanguage.str("ws_align_match_both")
            }
            statusMessage = appLanguage.str("ws_status_applied_alignment", actionLabel)
        }
    }

    fun runExportPng(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot, textMeasurer: TextMeasurer) {
        if (activeDiagram == null && !stressTestActive) {
            statusMessage = appLanguage.str("ws_status_open_diag_for_png")
        } else {
            val diagramName = activeDiagram?.name ?: "stress_diagram"
            val compositeIds = if (hasActiveProject && !stressTestActive) {
                ModelNavigationService.computeCompositeElementIds(repo.getAllDiagrams())
            } else {
                emptySet()
            }
            val bytes = DiagramPngExporter.exportToPngBytes(
                snapshot = activeSnapshot,
                textMeasurer = textMeasurer,
                routingMode = routingMode,
                fontSpec = activeDiagramFontSpec(activeDiagram),
                compositeObjectIds = compositeIds,
            )
            val startDir = preferredSaveDirectoryPath
            val scope = uiCoroutineScope
            if (scope != null) {
                scope.launch {
                    val savedPath = PngFileWriter.savePngWithDialogAsync(diagramName, bytes, startDir)
                    statusMessage = if (savedPath != null) {
                        appLanguage.str("ws_status_saved_png", savedPath)
                    } else {
                        appLanguage.str("ws_status_png_cancelled")
                    }
                }
            } else {
                val savedPath = PngFileWriter.writePng(diagramName, bytes)
                statusMessage = appLanguage.str("ws_status_saved_png", savedPath)
            }
        }
    }

    fun runExportSvg(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot) {
        if (activeDiagram == null && !stressTestActive) {
            statusMessage = appLanguage.str("ws_status_open_diag_for_svg")
        } else {
            val diagramName = activeDiagram?.name ?: "stress_diagram"
            val compositeIds = if (hasActiveProject && !stressTestActive) {
                ModelNavigationService.computeCompositeElementIds(repo.getAllDiagrams())
            } else {
                emptySet()
            }
            val svg = DiagramSvgExporter.exportToSvg(
                snapshot = activeSnapshot,
                diagramName = diagramName,
                routingMode = routingMode,
                fontSpec = activeDiagramFontSpec(activeDiagram),
                compositeObjectIds = compositeIds,
            )
            val startDir = preferredSaveDirectoryPath
            val scope = uiCoroutineScope
            if (scope != null) {
                scope.launch {
                    val savedPath = PngFileWriter.saveSvgWithDialogAsync(diagramName, svg, startDir)
                    statusMessage = if (savedPath != null) {
                        appLanguage.str("ws_status_saved_svg", savedPath)
                    } else {
                        appLanguage.str("ws_status_svg_cancelled")
                    }
                }
            } else {
                val savedPath = PngFileWriter.writeTextExport(diagramName, "svg", svg)
                statusMessage = appLanguage.str("ws_status_saved_svg", savedPath)
            }
        }
    }

    fun quickGenerateCode(activeDiagram: EaDiagram?, langKey: String) {
        val lang = when (langKey) {
            "JAVA" -> CodeLanguage.JAVA
            "TYPESCRIPT" -> CodeLanguage.TYPESCRIPT
            "PYTHON" -> CodeLanguage.PYTHON
            "SQL_DDL" -> CodeLanguage.SQL_DDL
            else -> CodeLanguage.KOTLIN
        }
        val pkgId = activeDiagram?.packageId ?: selectedPackageId
        val code = CodeEngineering.generatePackageSource(repo, pkgId, lang)
        val pkgName = repo.getPackage(pkgId)?.name ?: "model"
        pendingGeneratedCodePreview = lang to code
        activeEngineeringSubTab = EngineeringSubTab.CodeEngineering
        pushHistory(WorkspaceViewMode.EngineeringTools, selectedDiagramId)

        val startDir = preferredSaveDirectoryPath
        val scope = uiCoroutineScope
        if (scope != null) {
            scope.launch {
                val outPath = PngFileWriter.saveTextWithDialogAsync(
                    defaultFileName = pkgName,
                    extension = lang.extension,
                    content = code,
                    dialogTitle = appLanguage.str("filedlg_save_code", lang.label),
                    initialDirectoryPath = startDir,
                )
                statusMessage = if (outPath != null) {
                    appLanguage.str("ws_status_generated_code", lang.label, outPath)
                } else {
                    appLanguage.str("wb_status_generated_pkg", lang.label, pkgId)
                }
            }
        } else {
            val outPath = PngFileWriter.writeTextExport(pkgName, lang.extension, code)
            statusMessage = appLanguage.str("ws_status_generated_code", lang.label, outPath)
        }
    }

    fun resolveRibbonAvailability(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
    ): RibbonActionAvailability = RibbonActionAvailability.fromWorkspace(
        state = this,
        activeDiagram = activeDiagram,
        activeSnapshot = activeSnapshot,
    )

    fun buildQuickSearchHits(
        allDiagrams: List<EaDiagram>,
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        exportTextMeasurer: TextMeasurer,
    ): List<QuickSearchHit> {
        val q = searchQuery.trim()
        if (q.isEmpty()) return emptyList()
        val hits = mutableListOf<QuickSearchHit>()
        val lang = appLanguage
        val availability = resolveRibbonAvailability(activeDiagram, activeSnapshot)
        val commands = buildList<Triple<String, String, () -> Unit>> {
            add(Triple(lang.str("ws_cmd_open_ark"), lang.str("ws_cmd_sub_repo"), { promptOpenProject() }))
            add(Triple(lang.str("ws_cmd_new_project"), lang.str("ws_cmd_sub_repo"), { showNewProjectDialog = true }))
            add(Triple(lang.str("ws_cmd_open_settings"), lang.str("ws_cmd_sub_prefs"), { openSettingsDialog(SettingsCategoryTab.Language) }))
            add(Triple(lang.str("ws_cmd_change_ui_font"), lang.str("ws_cmd_sub_typo"), { openSettingsDialog(SettingsCategoryTab.Typography) }))
            if (availability.canSaveProject) {
                add(Triple(lang.str("ws_cmd_save_ark"), lang.str("ws_cmd_sub_repo")) { saveProject() })
                add(Triple(lang.str("ws_cmd_save_copy"), lang.str("ws_cmd_sub_repo")) { saveProjectCopy() })
            }
            if (availability.canCreateDiagram) {
                add(Triple(lang.str("ws_cmd_open_launcher"), lang.str("ws_cmd_sub_new_diag"), { openDiagramLauncherForType("Logical") }))
                add(Triple(lang.str("ws_cmd_new_class_diag"), lang.str("ws_cmd_sub_design"), { openDiagramLauncherForType("Logical") }))
                add(Triple(lang.str("ws_cmd_new_seq_diag"), lang.str("ws_cmd_sub_design"), { openDiagramLauncherForType("Sequence") }))
                add(Triple(lang.str("ws_cmd_new_er_crowsfoot"), lang.str("ws_cmd_sub_data"), { openDiagramLauncherForType("Data Modeling") }))
                add(Triple(lang.str("ws_cmd_new_chen_er"), lang.str("ws_cmd_sub_data"), { openDiagramLauncherForType("Chen ER") }))
                add(Triple(lang.str("ws_cmd_new_usecase_diag"), lang.str("ws_cmd_sub_design"), { openDiagramLauncherForType("Use Case") }))
                add(Triple(lang.str("ws_cmd_new_activity_diag"), lang.str("ws_cmd_sub_design"), { openDiagramLauncherForType("Activity") }))
                add(Triple(lang.str("ws_cmd_new_c4_diag"), lang.str("ws_cmd_sub_arch"), { openDiagramLauncherForType("Architecture") }))
            }
            if (availability.canOpenSpecificationManager) {
                add(Triple(lang.str("ws_cmd_open_spec"), lang.str("ws_cmd_sub_portal_design"), { pushHistory(WorkspaceViewMode.SpecificationManager, selectedDiagramId) }))
            }
            if (availability.canOpenRelationshipMatrix) {
                add(Triple(lang.str("ws_cmd_open_matrix"), lang.str("ws_cmd_sub_portal_trace"), { pushHistory(WorkspaceViewMode.RelationshipMatrix, selectedDiagramId) }))
            }
            if (availability.canSearchModel) {
                add(Triple(lang.str("ws_cmd_open_sql"), lang.str("ws_cmd_sub_portal_query"), { pushHistory(WorkspaceViewMode.SqlModelSearch, selectedDiagramId) }))
            }
            if (availability.canOpenCodeEngineering) {
                add(Triple(lang.str("ws_cmd_open_codegen"), lang.str("ws_cmd_sub_wb_dev"), {
                    activeEngineeringSubTab = EngineeringSubTab.CodeEngineering
                    pushHistory(WorkspaceViewMode.EngineeringTools, selectedDiagramId)
                }))
            }
            if (availability.canOpenInterchange) {
                add(Triple(lang.str("ws_cmd_interchange"), lang.str("ws_cmd_sub_publish"), {
                    activeEngineeringSubTab = EngineeringSubTab.Interchange
                    pushHistory(WorkspaceViewMode.EngineeringTools, selectedDiagramId)
                }))
            }
            if (availability.canCopySelection) {
                add(Triple(lang.str("ws_cmd_copy_selection"), lang.str("ws_cmd_sub_design")) { copySelectionToClipboard(activeDiagram, activeSnapshot) })
                add(Triple(lang.str("ws_cmd_duplicate_selection"), lang.str("ws_cmd_sub_design")) { duplicateSelection(activeDiagram, activeSnapshot) })
            }
            if (availability.canPasteClipboard) {
                add(Triple(lang.str("ws_cmd_paste_new"), lang.str("ws_cmd_sub_design")) { pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsNew) })
                add(Triple(lang.str("ws_cmd_paste_link"), lang.str("ws_cmd_sub_design")) { pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsLink) })
            }
            if (availability.canAutoLayout) {
                add(Triple(lang.str("ws_cmd_autolayout"), lang.str("ws_cmd_sub_layout"), { runAutoLayout(activeDiagram, activeSnapshot, false) }))
            }
            if (availability.canTransformToPhysicalErd) {
                add(Triple(lang.str("ws_cmd_transform_mda"), lang.str("ws_cmd_sub_data"), { runMdaTransformToPhysicalErd(activeDiagram) }))
            }
            if (availability.canFindInDiagrams) {
                add(Triple(lang.str("ws_cmd_find_in_diagrams"), lang.str("ws_cmd_sub_portal_trace"), { openFindInDiagramsDialog() }))
            }
            if (availability.canExportDiagram) {
                add(Triple(lang.str("ws_cmd_export_svg"), lang.str("ws_cmd_sub_publish"), { runExportSvg(activeDiagram, activeSnapshot) }))
                add(Triple(lang.str("ws_cmd_export_png"), lang.str("ws_cmd_sub_publish"), { runExportPng(activeDiagram, activeSnapshot, exportTextMeasurer) }))
            }
        }
        commands.filter { it.first.contains(q, ignoreCase = true) || it.second.contains(q, ignoreCase = true) }
            .take(6)
            .forEachIndexed { i, (title, sub, action) ->
                hits += QuickSearchHit("cmd_$i", lang.str("ws_hit_cat_cmd"), title, sub, action)
            }

        if (!availability.hasActiveProject) {
            return hits
        }

        allDiagrams.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.diagramType.contains(q, ignoreCase = true) ||
                UmlTerminology.diagramTypeTitle(it.diagramType, lang).contains(q, ignoreCase = true)
        }
            .take(5)
            .forEach { d ->
                hits += QuickSearchHit(
                    id = "diag_${d.diagramId}",
                    category = lang.str("ws_hit_cat_diag"),
                    title = d.name,
                    subtitle = UmlTerminology.diagramTypeTitle(d.diagramType, lang),
                    onInvoke = { openDiagramInEditor(d) },
                )
            }

        repo.searchElements(q).take(6).forEach { el ->
            val typeLabel = UmlTerminology.objectTypeLabel(el.objectType, lang)
            val qualBadge = UmlTerminology.elementQualifierBadge(el.objectType, el.stereotype, el.multiplicity, lang)
            hits += QuickSearchHit(
                id = "el_${el.objectId}",
                category = el.objectType.take(4).uppercase(),
                title = el.name,
                subtitle = "$typeLabel $qualBadge".trim(),
                onInvoke = {
                    browserSelectedElementId = el.objectId
                    selectedObjectIds = setOf(el.objectId)
                    val hostDiag = allDiagrams.firstOrNull { d ->
                        repo.getDiagramObjects(d.diagramId).any { it.objectId == el.objectId }
                    }
                    if (hostDiag != null) {
                        openDiagramInEditor(hostDiag)
                        selectedObjectIds = setOf(el.objectId)
                    }
                },
            )
        }
        return hits
    }

    /**
     * Builds structural repository matches exclusively for the Document Bar `Find Package...` input
     * (Packages, Package Diagrams, and Repository Elements — keeping it distinct from the Ctrl+Q Command Omnibox).
     */
    fun buildPackageFinderHits(
        allPackages: List<EaPackage>,
        allDiagrams: List<EaDiagram>,
    ): List<QuickSearchHit> {
        if (!hasActiveProject) return emptyList()
        val q = packageFilterQuery.trim()
        if (q.isEmpty()) return emptyList()

        val lang = appLanguage
        val pkgById = allPackages.associateBy { it.packageId }
        val hits = mutableListOf<QuickSearchHit>()

        allPackages
            .filter { it.name.contains(q, ignoreCase = true) }
            .take(5)
            .forEach { pkg ->
                val parentName = pkgById[pkg.parentId]?.name
                hits += QuickSearchHit(
                    id = "pkg_${pkg.packageId}",
                    category = lang.str("ws_hit_cat_pkg"),
                    title = pkg.name,
                    subtitle = if (parentName != null) {
                        lang.str("ws_pkg_in_parent", parentName)
                    } else {
                        lang.str("ws_pkg_root")
                    },
                    onInvoke = {
                        val chain = mutableSetOf(pkg.packageId)
                        var cursor = pkg.parentId
                        while (cursor > 0) {
                            chain += cursor
                            cursor = pkgById[cursor]?.parentId ?: 0
                        }
                        expandedPackageIds = expandedPackageIds + chain
                        selectedPackageId = pkg.packageId
                        showBrowserPane = true
                        statusMessage = lang.str("ws_status_selected_pkg", pkg.name)
                    },
                )
            }

        allDiagrams
            .filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.diagramType.contains(q, ignoreCase = true) ||
                    UmlTerminology.diagramTypeTitle(it.diagramType, lang).contains(q, ignoreCase = true)
            }
            .take(4)
            .forEach { diag ->
                val hostPkg = pkgById[diag.packageId]?.name ?: lang.str("ws_default_root_model")
                val diagTitle = UmlTerminology.diagramTypeTitle(diag.diagramType, lang)
                hits += QuickSearchHit(
                    id = "pdiag_${diag.diagramId}",
                    category = lang.str("ws_hit_cat_diag"),
                    title = diag.name,
                    subtitle = "$diagTitle • $hostPkg",
                    onInvoke = { openDiagramInEditor(diag) },
                )
            }

        repo.searchElements(q).take(4).forEach { el ->
            val hostPkg = pkgById[el.packageId]?.name ?: lang.str("ws_default_root_model")
            val typeLabel = UmlTerminology.objectTypeLabel(el.objectType, lang)
            val qualBadge = UmlTerminology.elementQualifierBadge(el.objectType, el.stereotype, el.multiplicity, lang)
            val fullType = "$typeLabel $qualBadge".trim()
            hits += QuickSearchHit(
                id = "pel_${el.objectId}",
                category = el.objectType.take(4).uppercase(),
                title = el.name,
                subtitle = lang.str("ws_el_in_pkg", fullType, hostPkg),
                onInvoke = {
                    showBrowserPane = true
                    expandedPackageIds = expandedPackageIds + el.packageId
                    selectedPackageId = el.packageId
                    browserSelectedElementId = el.objectId
                    showPropertiesPane = true
                    val hostDiag = allDiagrams.firstOrNull { d ->
                        repo.getDiagramObjects(d.diagramId).any { it.objectId == el.objectId }
                    }
                    if (hostDiag != null) {
                        openDiagramInEditor(hostDiag)
                        selectedObjectIds = setOf(el.objectId)
                    }
                },
            )
        }

        return hits
    }

    fun dispose() {
        if (persistSettings) {
            AppSettingsStorage.save(snapshotCurrentSettings())
        }
        if (appSettings.autoCheckpointOnEdit && openedProject != null) {
            runCatching { ArkivProjectStorage.saveActiveProject(openedProject) }
        }
        ArkivProjectStorage.closeProject(openedProject)
    }
}
