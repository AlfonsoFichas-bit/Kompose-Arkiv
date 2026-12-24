package com.example.komposearkiv.workspace

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.codegen.CodeLanguage
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.data.OpenedArkProject
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.clipboard.DiagramClipboardPayload
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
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
import kotlinx.coroutines.CoroutineScope

data class NavHistoryEntry(
    val mode: WorkspaceViewMode,
    val diagramId: Int,
)

/**
 * Observable workspace state facade for the Kompose-Arkiv desktop workspace.
 *
 * Holds Compose UI state properties and delegates domain operations to focused internal collaborators:
 * - [WorkspaceSettingsController]: user preferences, language, UI/diagram typography, pane toggles
 * - [WorkspaceProjectController]: `.ark` project creation, opening, WAL saving, and disposal
 * - [WorkspaceNavigationController]: bounded multi-tab editor, per-tab camera memory, history, drag-drop
 * - [PackageBrowserActions]: Project Browser package/diagram CRUD and Diagram Launcher creation
 * - [DiagramElementAndConnectorAuthoring]: placing elements, Toolbox nodes/connectors, Quicklink, Chen ER pins
 * - [DiagramEditingCoordinator]: Undo/Redo command mutations, move/resize/rename, Z-order, waypoints, alignment
 * - [DiagramClipboardAndLayoutService]: clipboard copy/paste/duplicate, hierarchical auto-layout, MDA transform
 * - [WorkspaceExportAndSearchService]: PNG/SVG/code export, Ctrl+Q omnibox, and Package Finder hits
 */
class WorkspaceStateHolder(
    internal val maxOpenTabs: Int = MAX_OPEN_DIAGRAM_TABS,
    initialLanguage: AppLanguage = AppLanguage.EN,
    initialSettings: AppSettings? = null,
    internal val persistSettings: Boolean = false,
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

    // --- Collaborating domain controllers ---
    private val settingsController = WorkspaceSettingsController(this)
    private val projectController = WorkspaceProjectController(this)
    private val navigationController = WorkspaceNavigationController(this)
    private val packageActions = PackageBrowserActions(this)
    private val authoringCoordinator = DiagramElementAndConnectorAuthoring(this)
    private val editingCoordinator = DiagramEditingCoordinator(this)
    private val clipboardAndLayout = DiagramClipboardAndLayoutService(this)
    private val exportAndSearch = WorkspaceExportAndSearchService(this)

    // --- Settings & Language state ---
    var appSettings by mutableStateOf(
        initialSettings ?: AppSettings(language = initialLanguage),
    )
        internal set

    var appLanguage by mutableStateOf(appSettings.language)
        internal set

    init {
        activeRuntimeLanguage = appSettings.language
    }

    val effectiveProjectDirectory: String
        get() = projectController.effectiveProjectDirectory

    /**
     * Preferred initial folder for FileKit Save / Open / Export dialogs:
     * uses the active `.ark` project's parent folder when open, otherwise [effectiveProjectDirectory].
     */
    val preferredSaveDirectoryPath: String
        get() = projectController.preferredSaveDirectoryPath

    var uiCoroutineScope: CoroutineScope? = null
    var pendingGeneratedCodePreview by mutableStateOf<Pair<CodeLanguage, String>?>(null)
        internal set

    // --- Project & Repository state ---
    var openedProject by mutableStateOf<OpenedArkProject?>(null)
        internal set

    internal var emptyFallbackRepo = InMemoryModelRepository()
    var commandManager by mutableStateOf(DiagramCommandManager())
        internal set
    var securityManager by mutableStateOf(SecurityAndVersioningManager())
        internal set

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
        internal set

    // --- Workspace chrome, modals & visibility state ---
    var searchQuery by mutableStateOf("")
    var packageFilterQuery by mutableStateOf("")
    var activePerspective by mutableStateOf(appSettings.activePerspective)
    var selectedRibbonTab by mutableStateOf(RibbonTab.Start)
    var workspaceMode by mutableStateOf(WorkspaceViewMode.StartPage)
    var activeEngineeringSubTab by mutableStateOf(EngineeringSubTab.CodeEngineering)
    var activeStylePreset by mutableStateOf(appSettings.activeStylePreset)
    var diagramTheme by mutableStateOf(appSettings.diagramTheme)
    var defaultDiagramFontSpec by mutableStateOf(appSettings.defaultDiagramFontSpec)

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

    // --- Active editor, selection, clipboard & camera state ---
    var expandedPackageIds by mutableStateOf(emptySet<Int>())
    var openDiagramIds by mutableStateOf(emptyList<Int>())
        internal set
    var selectedDiagramId by mutableStateOf(0)
        internal set
    var selectedPackageId by mutableStateOf(1)
    var selectedObjectIds by mutableStateOf(emptySet<Int>())
    var browserSelectedElementId by mutableStateOf<Int?>(null)
    var selectedConnectorId by mutableStateOf<Int?>(null)
    var clipboardPayload by mutableStateOf<DiagramClipboardPayload?>(null)
        internal set
    internal var clipboardPasteStep: Int = 0
    var activeTool by mutableStateOf<ToolboxEntry?>(null)
    var routingMode by mutableStateOf(appSettings.routingMode)
    var viewport by mutableStateOf(ViewportState())
        internal set
    var isCanvasInlineEditing by mutableStateOf(false)
    var canvasHasFocus by mutableStateOf(false)
    var stressTestActive by mutableStateOf(false)
    var matrixSourceFilter by mutableStateOf<String?>(null)
    var matrixTargetFilter by mutableStateOf<String?>(null)
    var statusMessage by mutableStateOf<String?>(appLanguage.str("ws_status_ready"))
    var pinnedProjectPaths by mutableStateOf(appSettings.pinnedProjectPaths)

    // Cross-pane drag-and-drop state (Toolbox -> Canvas, Project Browser -> Canvas/Workspace)
    var activeDragPayload by mutableStateOf<CanvasDragPayload?>(null)
        internal set
    var dragWindowPosPx by mutableStateOf(Offset.Zero)
        internal set
    var canvasBoundsInWindowPx by mutableStateOf(Rect.Zero)
    var centerBoundsInWindowPx by mutableStateOf(Rect.Zero)

    var navHistory by mutableStateOf(listOf(NavHistoryEntry(WorkspaceViewMode.StartPage, 0)))
        internal set
    var navIndex by mutableStateOf(0)
        internal set

    // Per-tab camera zoom & pan memory bounded alongside openDiagramIds
    internal val viewportByDiagramId = LinkedHashMap<Int, ViewportState>()

    // --- Settings & Preferences delegation ---
    fun setLanguage(language: AppLanguage) = settingsController.setLanguage(language)
    fun setUiFontFamily(familyName: String) = settingsController.setUiFontFamily(familyName)
    fun setUiFontScalePercent(scalePercent: Int) = settingsController.setUiFontScalePercent(scalePercent)
    fun setDefaultDiagramFontFromSettings(spec: DiagramFontSpec) =
        settingsController.setDefaultDiagramFontFromSettings(spec)
    fun setAutoCheckpointOnEdit(enabled: Boolean) = settingsController.setAutoCheckpointOnEdit(enabled)
    fun setDefaultProjectDirectory(directoryPath: String) =
        settingsController.setDefaultProjectDirectory(directoryPath)
    fun resetSettingsToDefaults() = settingsController.resetSettingsToDefaults()
    fun snapshotCurrentSettings(): AppSettings = settingsController.snapshotCurrentSettings()
    fun saveSettingsExplicitly() = settingsController.saveSettingsExplicitly()
    fun activeDiagramFontSpec(activeDiagram: EaDiagram?): DiagramFontSpec =
        settingsController.activeDiagramFontSpec(activeDiagram)
    fun updateDiagramFontSpec(activeDiagram: EaDiagram?, spec: DiagramFontSpec) =
        settingsController.updateDiagramFontSpec(activeDiagram, spec)
    fun toggleMinimap() = settingsController.toggleMinimap()
    fun openSettingsDialog(category: SettingsCategoryTab = SettingsCategoryTab.Language) =
        settingsController.openSettingsDialog(category)
    fun selectPerspective(perspective: EaPerspective) = settingsController.selectPerspective(perspective)
    fun selectStylePreset(preset: ElementStylePreset) = settingsController.selectStylePreset(preset)
    fun selectDiagramTheme(theme: DiagramVisualTheme) = settingsController.selectDiagramTheme(theme)
    fun selectRoutingMode(mode: ConnectorRoutingMode) = settingsController.selectRoutingMode(mode)
    fun cycleRoutingMode() = settingsController.cycleRoutingMode()
    fun toggleGrid() = settingsController.toggleGrid()
    fun setBrowserPaneVisible(visible: Boolean) = settingsController.setBrowserPaneVisible(visible)
    fun toggleBrowserPane() = settingsController.toggleBrowserPane()
    fun setToolboxPaneVisible(visible: Boolean) = settingsController.setToolboxPaneVisible(visible)
    fun toggleToolboxPane() = settingsController.toggleToolboxPane()
    fun togglePropertiesPane() = settingsController.togglePropertiesPane()
    fun selectRightInspectorTab(tab: String) = settingsController.selectRightInspectorTab(tab)
    fun toggleRightDockTab(tab: String) = settingsController.toggleRightDockTab(tab)
    fun togglePinProject(path: String) = settingsController.togglePinProject(path)

    // --- Project Lifecycle delegation ---
    fun createNewProjectInDirectory(
        projectName: String,
        targetDirectoryPath: String,
        seedReference: Boolean,
        openLauncherAfter: Boolean,
    ): OpenedArkProject = projectController.createNewProjectInDirectory(
        projectName = projectName,
        targetDirectoryPath = targetDirectoryPath,
        seedReference = seedReference,
        openLauncherAfter = openLauncherAfter,
    )
    fun launchCreateNewProjectInDirectory(
        projectName: String,
        targetDirectoryPath: String,
        seedReference: Boolean,
        openLauncherAfter: Boolean,
    ) = projectController.launchCreateNewProjectInDirectory(
        projectName = projectName,
        targetDirectoryPath = targetDirectoryPath,
        seedReference = seedReference,
        openLauncherAfter = openLauncherAfter,
    )
    fun openProjectFromPath(path: String) = projectController.openProjectFromPath(path)
    fun openDefaultSampleProject() = projectController.openDefaultSampleProject()
    fun switchProject(next: OpenedArkProject) = projectController.switchProject(next)
    fun closeActiveProject(): Boolean = projectController.closeActiveProject()
    fun promptOpenProject() = projectController.promptOpenProject()
    fun saveProject(): Boolean = projectController.saveProject()
    fun saveProjectCopy() = projectController.saveProjectCopy()
    fun dispose() = projectController.dispose()

    // --- Navigation, Tabs, Viewport & Drag-and-Drop delegation ---
    fun updatePackageFilter(query: String) = navigationController.updatePackageFilter(query)
    fun startCanvasDrag(payload: CanvasDragPayload, windowPosPx: Offset) =
        navigationController.startCanvasDrag(payload, windowPosPx)
    fun updateCanvasDrag(windowPosPx: Offset) = navigationController.updateCanvasDrag(windowPosPx)
    fun cancelCanvasDrag() = navigationController.cancelCanvasDrag()
    fun completeCanvasDrag(
        windowPosPx: Offset,
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
    ) = navigationController.completeCanvasDrag(windowPosPx, activeDiagram, activeSnapshot)
    fun cachedViewportFor(diagramId: Int): ViewportState? = navigationController.cachedViewportFor(diagramId)
    fun updateViewport(next: ViewportState) = navigationController.updateViewport(next)
    fun resetZoom() = navigationController.resetZoom()
    fun pushHistory(mode: WorkspaceViewMode, diagId: Int) = navigationController.pushHistory(mode, diagId)
    fun navigateBack() = navigationController.navigateBack()
    fun navigateForward() = navigationController.navigateForward()
    fun loadActiveDiagramSnapshot(): DiagramRenderSnapshot = navigationController.loadActiveDiagramSnapshot()
    fun openDiagramInEditor(diagram: EaDiagram) = navigationController.openDiagramInEditor(diagram)
    fun selectDiagramTab(diagId: Int) = navigationController.selectDiagramTab(diagId)
    fun closeDiagramTab(diagId: Int) = navigationController.closeDiagramTab(diagId)
    fun closeToolView() = navigationController.closeToolView()
    fun openFindInDiagramsDialog(explicitObjectId: Int? = null) =
        navigationController.openFindInDiagramsDialog(explicitObjectId)
    fun dismissFindInDiagramsDialog() = navigationController.dismissFindInDiagramsDialog()
    fun focusElementInDiagram(diagram: EaDiagram, objectId: Int) =
        navigationController.focusElementInDiagram(diagram, objectId)

    // --- Package Browser & Diagram Launcher delegation ---
    fun openDiagramLauncherForType(initialType: String? = null) =
        packageActions.openDiagramLauncherForType(initialType)
    fun openDiagramLauncherForPackage(packageId: Int, initialType: String? = null) =
        packageActions.openDiagramLauncherForPackage(packageId, initialType)
    fun createDiagramDirectly(
        diagramType: String,
        customName: String?,
        requestedPkgId: Int?,
        seedBlueprint: Boolean,
        fallbackProjName: String?,
        targetProjectDir: String? = null,
    ) = packageActions.createDiagramDirectly(
        diagramType = diagramType,
        customName = customName,
        requestedPkgId = requestedPkgId,
        seedBlueprint = seedBlueprint,
        fallbackProjName = fallbackProjName,
        targetProjectDir = targetProjectDir,
    )
    fun resolvePrincipalRootPackage(): EaPackage? = packageActions.resolvePrincipalRootPackage()
    fun addSubPackage(
        revealBrowserPane: Boolean = false,
        parentPackageId: Int? = null,
        customName: String? = null,
    ): EaPackage? = packageActions.addSubPackage(revealBrowserPane, parentPackageId, customName)
    fun addSubPackageUnderPrincipalRoot(
        customName: String? = null,
        revealBrowserPane: Boolean = false,
    ): EaPackage? = packageActions.addSubPackageUnderPrincipalRoot(customName, revealBrowserPane)
    fun renamePackage(pkgId: Int, newName: String) = packageActions.renamePackage(pkgId, newName)
    fun renameDiagram(diagId: Int, newName: String) = packageActions.renameDiagram(diagId, newName)
    fun expandAllPackages() = packageActions.expandAllPackages()
    fun collapseSubpackages() = packageActions.collapseSubpackages()
    fun deleteDiagram(diag: EaDiagram) = packageActions.deleteDiagram(diag)
    fun deletePackage(pkgId: Int) = packageActions.deletePackage(pkgId)

    // --- Element & Connector Authoring delegation ---
    fun addPrimaryElementToActiveDiagram(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot) =
        authoringCoordinator.addPrimaryElementToActiveDiagram(activeDiagram, activeSnapshot)
    fun placeExistingElementOnDiagram(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        el: EaElement,
        worldPos: Offset? = null,
    ) = authoringCoordinator.placeExistingElementOnDiagram(activeDiagram, activeSnapshot, el, worldPos)
    fun placeToolboxNodeAt(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        nodeTool: ToolboxEntry.NodeTool,
        worldPos: Offset,
    ) = authoringCoordinator.placeToolboxNodeAt(activeDiagram, activeSnapshot, nodeTool, worldPos)
    fun createToolboxConnector(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        connTool: ToolboxEntry.ConnectorTool,
        srcId: Int,
        dstId: Int,
    ) = authoringCoordinator.createToolboxConnector(activeDiagram, activeSnapshot, connTool, srcId, dstId)
    fun quicklinkConnect(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        srcId: Int,
        dstId: Int,
        suggestion: QuicklinkSuggestion,
    ) = authoringCoordinator.quicklinkConnect(activeDiagram, activeSnapshot, srcId, dstId, suggestion)
    fun quicklinkCreateAndConnect(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        srcId: Int,
        worldPos: Offset,
        suggestion: QuicklinkSuggestion,
    ) = authoringCoordinator.quicklinkCreateAndConnect(activeDiagram, activeSnapshot, srcId, worldPos, suggestion)
    fun addChenAntennaAttribute(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        parentObjectId: Int,
        attrName: String,
        isFkFilled: Boolean,
    ) = authoringCoordinator.addChenAntennaAttribute(
        activeDiagram = activeDiagram,
        activeSnapshot = activeSnapshot,
        parentObjectId = parentObjectId,
        attrName = attrName,
        isFkFilled = isFkFilled,
    )
    fun deleteChenAntennaAttribute(
        activeSnapshot: DiagramRenderSnapshot,
        attrObjectId: Int,
    ) = authoringCoordinator.deleteChenAntennaAttribute(activeSnapshot, attrObjectId)

    // --- Transactional Diagram Editing & Undo/Redo delegation ---
    fun commitMove(movedObjs: List<EaDiagramObject>, deltaWorld: Offset) =
        editingCoordinator.commitMove(movedObjs, deltaWorld)
    fun commitResize(beforeObj: EaDiagramObject, afterObj: EaDiagramObject) =
        editingCoordinator.commitResize(beforeObj, afterObj)
    fun renameElement(objectId: Int, oldName: String, newName: String) =
        editingCoordinator.renameElement(objectId, oldName, newName)
    fun renameConnector(connectorId: Int, oldName: String, newName: String) =
        editingCoordinator.renameConnector(connectorId, oldName, newName)
    fun runUndo() = editingCoordinator.runUndo()
    fun runRedo() = editingCoordinator.runRedo()
    fun runDelete(activeSnapshot: DiagramRenderSnapshot) = editingCoordinator.runDelete(activeSnapshot)
    fun openOrCreateCompositeDiagram(
        objectId: Int,
        activeDiagramType: String? = null,
        createIfMissing: Boolean = true,
    ): Boolean = editingCoordinator.openOrCreateCompositeDiagram(objectId, activeDiagramType, createIfMissing)
    fun unlinkCompositeDiagram(objectId: Int) = editingCoordinator.unlinkCompositeDiagram(objectId)
    fun bringSelectionToFront(activeSnapshot: DiagramRenderSnapshot) =
        editingCoordinator.bringSelectionToFront(activeSnapshot)
    fun sendSelectionToBack(activeSnapshot: DiagramRenderSnapshot) =
        editingCoordinator.sendSelectionToBack(activeSnapshot)
    fun updateConnectorWaypoints(
        connectorId: Int,
        waypoints: List<Offset>,
        statusKey: String = "ws_status_waypoint_moved",
    ) = editingCoordinator.updateConnectorWaypoints(connectorId, waypoints, statusKey)
    fun resetConnectorWaypoints(connectorId: Int) = editingCoordinator.resetConnectorWaypoints(connectorId)
    fun reverseConnector(connectorId: Int) = editingCoordinator.reverseConnector(connectorId)
    fun applyStyleMutation(
        activeSnapshot: DiagramRenderSnapshot,
        transform: (EaElement) -> EaElement,
        description: String,
    ) = editingCoordinator.applyStyleMutation(activeSnapshot, transform, description)
    fun runAlignment(activeSnapshot: DiagramRenderSnapshot, action: DiagramAlignmentAction) =
        editingCoordinator.runAlignment(activeSnapshot, action)

    // --- Clipboard, Auto-Layout & MDA Transform delegation ---
    fun copySelectionToClipboard(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot): Boolean =
        clipboardAndLayout.copySelectionToClipboard(activeDiagram, activeSnapshot)
    fun pasteFromClipboard(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        mode: PasteMode,
        targetWorldOrigin: Offset? = null,
    ): Boolean = clipboardAndLayout.pasteFromClipboard(activeDiagram, activeSnapshot, mode, targetWorldOrigin)
    fun duplicateSelection(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot): Boolean =
        clipboardAndLayout.duplicateSelection(activeDiagram, activeSnapshot)
    fun runMdaTransformToPhysicalErd(activeDiagram: EaDiagram?) =
        clipboardAndLayout.runMdaTransformToPhysicalErd(activeDiagram)
    fun runAutoLayout(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot, directionLr: Boolean) =
        clipboardAndLayout.runAutoLayout(activeDiagram, activeSnapshot, directionLr)

    // --- Export, Code Generation, Availability & Search delegation ---
    fun runExportPng(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot, textMeasurer: TextMeasurer) =
        exportAndSearch.runExportPng(activeDiagram, activeSnapshot, textMeasurer)
    fun runExportSvg(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot) =
        exportAndSearch.runExportSvg(activeDiagram, activeSnapshot)
    fun quickGenerateCode(activeDiagram: EaDiagram?, langKey: String) =
        exportAndSearch.quickGenerateCode(activeDiagram, langKey)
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
    ): List<QuickSearchHit> = exportAndSearch.buildQuickSearchHits(
        allDiagrams = allDiagrams,
        activeDiagram = activeDiagram,
        activeSnapshot = activeSnapshot,
        exportTextMeasurer = exportTextMeasurer,
    )
    fun buildPackageFinderHits(
        allPackages: List<EaPackage>,
        allDiagrams: List<EaDiagram>,
    ): List<QuickSearchHit> = exportAndSearch.buildPackageFinderHits(allPackages, allDiagrams)
}
