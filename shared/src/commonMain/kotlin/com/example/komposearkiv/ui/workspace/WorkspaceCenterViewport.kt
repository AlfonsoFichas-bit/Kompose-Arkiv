package com.example.komposearkiv.ui.workspace

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.core.data.ArkProjectSummary
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.TraceabilityMatrixBuilder
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.FluentStartPagePane
import com.example.komposearkiv.ui.components.ScriptingAndToolsPane
import com.example.komposearkiv.ui.components.SpecificationManagerPane
import com.example.komposearkiv.ui.components.SqlModelSearchPane
import com.example.komposearkiv.ui.components.TraceabilityMatrixPane
import com.example.komposearkiv.ui.components.UmlCanvasPane
import com.example.komposearkiv.workspace.RibbonActionAvailability
import com.example.komposearkiv.workspace.WorkspaceStateHolder

@Composable
internal fun WorkspaceCenterViewport(
    state: WorkspaceStateHolder,
    lang: AppLanguage,
    availableProjects: List<ArkProjectSummary>,
    allDiagrams: List<EaDiagram>,
    activeDiagram: EaDiagram?,
    activeSnapshot: DiagramRenderSnapshot,
    activeFontSpec: DiagramFontSpec,
    compositeObjectIds: Set<Int>,
    ribbonAvailability: RibbonActionAvailability,
    canTransformMda: Boolean,
    exportTextMeasurer: TextMeasurer,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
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
                    diagramTheme = state.diagramTheme,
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
}
