package com.example.komposearkiv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.data.TraceabilityMatrixBuilder
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.diagram.canvas.AddConnectorCommand
import com.example.komposearkiv.diagram.canvas.AddElementToDiagramCommand
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DeleteDiagramObjectCommand
import com.example.komposearkiv.diagram.canvas.DiagramCommandManager
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.MoveDiagramObjectsCommand
import com.example.komposearkiv.diagram.canvas.RenameElementCommand
import com.example.komposearkiv.diagram.canvas.ViewportState
import com.example.komposearkiv.diagram.export.DiagramPngExporter
import com.example.komposearkiv.diagram.export.PngFileWriter
import com.example.komposearkiv.diagram.layout.CLayoutManager
import com.example.komposearkiv.diagram.layout.LayoutRect
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.model.NavRailDestination
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme
import com.example.komposearkiv.ui.components.ArkivCommandHeader
import com.example.komposearkiv.ui.components.ArkivNavRail
import com.example.komposearkiv.ui.components.ArkivTitleBar
import com.example.komposearkiv.ui.components.PropertiesInspectorPane
import com.example.komposearkiv.ui.components.ScriptingAndToolsPane
import com.example.komposearkiv.ui.components.SqlModelSearchPane
import com.example.komposearkiv.ui.components.TraceabilityMatrixPane
import com.example.komposearkiv.ui.components.UmlCanvasPane
import com.example.komposearkiv.ui.components.UmlPackageBrowserPane
import com.example.komposearkiv.ui.components.UmlToolboxPane
import kotlin.math.roundToInt

@Composable
@Preview
fun App(
    onMinimize: () -> Unit = {},
    onMaximize: () -> Unit = {},
    onClose: () -> Unit = {},
    titleBarWrapper: @Composable (@Composable () -> Unit) -> Unit = { content -> content() },
) {
    ArkivTheme {
        var openedProject by remember { mutableStateOf(ArkivProjectStorage.openDefaultProject()) }
        val repo = openedProject.repository
        val commandManager = remember(openedProject) { DiagramCommandManager() }
        val exportTextMeasurer = rememberTextMeasurer()

        var modelRevision by remember { mutableStateOf(0) }
        var searchQuery by remember { mutableStateOf("") }
        var selectedNav by remember { mutableStateOf(NavRailDestination.Mail) }
        var selectedRibbonTab by remember { mutableStateOf(RibbonTab.Start) }
        var showFolderPane by remember { mutableStateOf(true) }
        var expandedPackageIds by remember { mutableStateOf(setOf(1, 2, 3, 4)) }
        var openDiagramIds by remember { mutableStateOf(listOf(openedProject.initialDiagramId)) }
        var selectedDiagramId by remember { mutableStateOf(openedProject.initialDiagramId) }
        var selectedObjectIds by remember { mutableStateOf(emptySet<Int>()) }
        var selectedConnectorId by remember { mutableStateOf<Int?>(null) }
        var activeTool by remember { mutableStateOf<ToolboxEntry?>(null) }
        var routingMode by remember { mutableStateOf(ConnectorRoutingMode.Orthogonal) }
        var viewport by remember { mutableStateOf(ViewportState()) }
        var stressTestActive by remember { mutableStateOf(false) }
        var showPropertiesPane by remember { mutableStateOf(true) }
        var matrixSourceFilter by remember { mutableStateOf<String?>(null) }
        var matrixTargetFilter by remember { mutableStateOf<String?>(null) }
        var statusMessage by remember { mutableStateOf<String?>(null) }

        val packageTree = remember(modelRevision) {
            repo.loadPackageTree()
        }
        val activeDiagram = remember(selectedDiagramId, modelRevision) {
            repo.getDiagram(selectedDiagramId)
        }
        val openDiagrams = remember(openDiagramIds, modelRevision) {
            openDiagramIds.mapNotNull { repo.getDiagram(it) }
        }
        val toolboxCategories = remember(activeDiagram?.diagramType) {
            UmlToolboxCatalog.categoriesForDiagramType(activeDiagram?.diagramType ?: "Logical")
        }

        val stressSnapshot = remember(stressTestActive) {
            if (!stressTestActive) null else buildStressTestSnapshot(1000)
        }

        val activeSnapshot = remember(selectedDiagramId, modelRevision, stressSnapshot) {
            stressSnapshot ?: buildDiagramSnapshot(repo, selectedDiagramId)
        }

        val runUndo = {
            if (commandManager.undo(repo)) {
                modelRevision++
                statusMessage = "Undo"
            }
        }
        val runRedo = {
            if (commandManager.redo(repo)) {
                modelRevision++
                statusMessage = "Redo"
            }
        }
        val runDelete = {
            val toDelete = activeSnapshot.diagramObjects.filter { it.objectId in selectedObjectIds }
            if (toDelete.isNotEmpty() && !stressTestActive) {
                toDelete.forEach { commandManager.execute(DeleteDiagramObjectCommand(it), repo) }
                selectedObjectIds = emptySet()
                modelRevision++
                statusMessage = "Removed ${toDelete.size} item(s)"
            } else if (selectedConnectorId != null && !stressTestActive) {
                repo.deleteConnector(selectedConnectorId!!)
                selectedConnectorId = null
                modelRevision++
                statusMessage = "Deleted connector"
            }
        }
        val runAutoLayout = {
            if (!stressTestActive && activeDiagram != null && activeSnapshot.diagramObjects.isNotEmpty()) {
                val lm = CLayoutManager()
                lm.initialize()
                lm.setDocumentSize(activeDiagram.cx, activeDiagram.cy)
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
                    val updated = placements.mapIndexedNotNull { idx, orig ->
                        val res = lm.getObject(idx) ?: return@mapIndexedNotNull null
                        orig.copy(
                            rectLeft = res.rect.left,
                            rectTop = res.rect.top,
                            rectRight = res.rect.right,
                            rectBottom = res.rect.bottom,
                        )
                    }
                    commandManager.execute(MoveDiagramObjectsCommand(placements, updated), repo)
                    modelRevision++
                    statusMessage = "Auto-Layout applied (CLayoutManager)"
                }
            }
        }
        val runExportPng = {
            val diagramName = activeDiagram?.name ?: "diagram"
            val bytes = DiagramPngExporter.exportToPngBytes(
                snapshot = activeSnapshot,
                textMeasurer = exportTextMeasurer,
                routingMode = routingMode,
            )
            val savedPath = PngFileWriter.writePng(diagramName, bytes)
            statusMessage = "Exported PNG -> $savedPath"
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ArkivColors.ShellHeaderBackground)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when {
                            keyEvent.isCtrlPressed && keyEvent.key == Key.Z -> {
                                runUndo()
                                true
                            }
                            keyEvent.isCtrlPressed && keyEvent.key == Key.Y -> {
                                runRedo()
                                true
                            }
                            keyEvent.key == Key.Delete -> {
                                runDelete()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
        ) {
            titleBarWrapper {
                ArkivTitleBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { query ->
                        searchQuery = query
                        if (query.isNotBlank()) {
                            val match = repo.searchElements(query).firstOrNull()
                            if (match != null) {
                                selectedObjectIds = setOf(match.objectId)
                            }
                        }
                    },
                    onMinimize = onMinimize,
                    onMaximize = onMaximize,
                    onClose = onClose,
                )
            }

            Row(modifier = Modifier.weight(1f)) {
                ArkivNavRail(
                    selectedDestination = selectedNav,
                    onSelectDestination = { selectedNav = it },
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 10.dp))
                        .background(Color(0xFFF5F7FB)),
                ) {
                    val createNewDiagram: (String) -> Unit = { diagramType ->
                        val targetPkgId = activeDiagram?.packageId
                            ?: repo.getAllPackages().firstOrNull()?.packageId
                            ?: 1
                        val num = repo.getAllDiagrams().size + 1
                        val label = if (diagramType == "Use Case") "Use Case Diagram $num" else "Class Diagram $num"
                        val created = repo.saveDiagram(
                            EaDiagram(
                                packageId = targetPkgId,
                                name = label,
                                diagramType = diagramType,
                            ),
                        )
                        expandedPackageIds = expandedPackageIds + targetPkgId
                        openDiagramIds = (openDiagramIds + created.diagramId).distinct()
                        selectedDiagramId = created.diagramId
                        selectedObjectIds = emptySet()
                        selectedConnectorId = null
                        activeTool = null
                        stressTestActive = false
                        selectedNav = NavRailDestination.Mail
                        viewport = ViewportState()
                        modelRevision++
                        statusMessage = "Created ${created.name}"
                    }

                    ArkivCommandHeader(
                        selectedTab = selectedRibbonTab,
                        onSelectTab = { selectedRibbonTab = it },
                        onToggleFolderPane = { showFolderPane = !showFolderPane },
                        onNewClassClick = {
                            val diagram = activeDiagram ?: return@ArkivCommandHeader
                            val count = activeSnapshot.diagramObjects.size + 1
                            val offset = 70 + (count % 6) * 36
                            val el = EaElement(
                                packageId = diagram.packageId,
                                objectType = "Class",
                                name = "Class$count",
                            )
                            val placement = EaDiagramObject(
                                diagramId = diagram.diagramId,
                                objectId = 0,
                                rectLeft = offset,
                                rectTop = offset,
                                rectRight = offset + 180,
                                rectBottom = offset + 120,
                                sequence = count,
                            )
                            commandManager.execute(AddElementToDiagramCommand(diagram.diagramId, el, placement), repo)
                            modelRevision++
                            statusMessage = "Added Class$count"
                        },
                        onNewClassDiagramClick = { createNewDiagram("Logical") },
                        onNewUseCaseDiagramClick = { createNewDiagram("Use Case") },
                        onUndoClick = runUndo,
                        onRedoClick = runRedo,
                        onDeleteClick = runDelete,
                        onAutoLayoutClick = runAutoLayout,
                        onToggleRoutingClick = {
                            routingMode = if (routingMode == ConnectorRoutingMode.Orthogonal) {
                                ConnectorRoutingMode.Direct
                            } else {
                                ConnectorRoutingMode.Orthogonal
                            }
                        },
                        onExportPngClick = runExportPng,
                        onOpenArkClick = {
                            ArkivProjectStorage.pickAndOpenProject()?.let { next ->
                                openedProject = next
                                openDiagramIds = listOf(next.initialDiagramId)
                                selectedDiagramId = next.initialDiagramId
                                selectedObjectIds = emptySet()
                                selectedConnectorId = null
                                modelRevision++
                                statusMessage = "Opened ${next.projectLabel}"
                            }
                        },
                        onSaveArkClick = {
                            val savedPath = ArkivProjectStorage.pickAndSaveProjectCopy(repo)
                            if (savedPath != null) {
                                statusMessage = "Saved -> $savedPath"
                            }
                        },
                        onTogglePropertiesClick = { showPropertiesPane = !showPropertiesPane },
                        onToggleStressClick = {
                            stressTestActive = !stressTestActive
                            selectedObjectIds = emptySet()
                            statusMessage = if (stressTestActive) "Stress Test: 1000 nodes active" else "Returned to diagram"
                        },
                        onResetZoomClick = { viewport = ViewportState() },
                        onNavigateMatrixClick = { selectedNav = NavRailDestination.OrgChart },
                        onNavigateSqlClick = { selectedNav = NavRailDestination.Feed },
                        onNavigateToolsClick = { selectedNav = NavRailDestination.ToDo },
                        isOrthogonalRouting = routingMode == ConnectorRoutingMode.Orthogonal,
                        showPropertiesPane = showPropertiesPane,
                        stressTestActive = stressTestActive,
                        activeDiagramName = "${openedProject.projectLabel} • ${activeDiagram?.name ?: "No Diagram"}",
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        if (showFolderPane) {
                            UmlPackageBrowserPane(
                                roots = packageTree,
                                expandedPackageIds = expandedPackageIds,
                                selectedDiagramId = selectedDiagramId,
                                onTogglePackage = { pkgId ->
                                    expandedPackageIds = if (pkgId in expandedPackageIds) {
                                        expandedPackageIds - pkgId
                                    } else {
                                        expandedPackageIds + pkgId
                                    }
                                },
                                onSelectDiagram = { diagram ->
                                    openDiagramIds = (openDiagramIds + diagram.diagramId).distinct()
                                    selectedDiagramId = diagram.diagramId
                                    selectedObjectIds = emptySet()
                                    selectedConnectorId = null
                                    activeTool = null
                                    stressTestActive = false
                                    selectedNav = NavRailDestination.Mail
                                    viewport = ViewportState()
                                    statusMessage = "Opened ${diagram.name}"
                                },
                                onCreateDiagram = { diagramType ->
                                    createNewDiagram(diagramType)
                                },
                            )
                            Spacer(Modifier.width(4.dp))
                        }

                        when (selectedNav) {
                            NavRailDestination.OrgChart -> {
                                val matrixData = remember(modelRevision, matrixSourceFilter, matrixTargetFilter) {
                                    TraceabilityMatrixBuilder.build(
                                        repo = repo,
                                        sourceTypeFilter = matrixSourceFilter,
                                        targetTypeFilter = matrixTargetFilter,
                                    )
                                }
                                TraceabilityMatrixPane(
                                    matrix = matrixData,
                                    sourceTypeFilter = matrixSourceFilter,
                                    targetTypeFilter = matrixTargetFilter,
                                    onSourceFilterChange = { matrixSourceFilter = it },
                                    onTargetFilterChange = { matrixTargetFilter = it },
                                    onToggleRelationship = { srcId, dstId, connType ->
                                        val existing = repo.getConnectorsForObject(srcId)
                                            .firstOrNull { it.startObjectId == srcId && it.endObjectId == dstId && it.connectorType == connType }
                                        if (existing != null) {
                                            repo.deleteConnector(existing.connectorId)
                                            statusMessage = "Removed $connType"
                                        } else {
                                            repo.saveConnector(
                                                EaConnector(
                                                    connectorType = connType,
                                                    startObjectId = srcId,
                                                    endObjectId = dstId,
                                                    diagramId = selectedDiagramId,
                                                ),
                                            )
                                            statusMessage = "Linked $connType"
                                        }
                                        modelRevision++
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            NavRailDestination.Feed -> {
                                SqlModelSearchPane(
                                    repo = repo,
                                    modelRevision = modelRevision,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            NavRailDestination.ToDo -> {
                                ScriptingAndToolsPane(
                                    repo = repo,
                                    selectedPackageId = activeDiagram?.packageId ?: 2,
                                    selectedElementId = selectedObjectIds.singleOrNull(),
                                    onModelMutated = { modelRevision++ },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            else -> {
                                UmlToolboxPane(
                                    diagramType = activeDiagram?.diagramType ?: "Logical",
                                    categories = toolboxCategories,
                                    activeTool = activeTool,
                                    onSelectTool = { activeTool = it },
                                )

                                Spacer(Modifier.width(8.dp))

                                UmlCanvasPane(
                                    diagram = activeDiagram,
                                    openDiagrams = openDiagrams,
                                    onSelectDiagramTab = { diagId ->
                                        selectedDiagramId = diagId
                                        selectedObjectIds = emptySet()
                                        selectedConnectorId = null
                                        activeTool = null
                                        stressTestActive = false
                                    },
                                    onCloseDiagramTab = { diagId ->
                                        val remaining = openDiagramIds.filterNot { it == diagId }
                                        openDiagramIds = remaining
                                        if (selectedDiagramId == diagId) {
                                            selectedDiagramId = remaining.lastOrNull() ?: -1
                                            selectedObjectIds = emptySet()
                                            selectedConnectorId = null
                                        }
                                    },
                                    snapshot = activeSnapshot,
                                    selectedObjectIds = selectedObjectIds,
                                    selectedConnectorId = selectedConnectorId,
                                    activeTool = activeTool,
                                    routingMode = routingMode,
                                    viewport = viewport,
                                    onViewportChange = { viewport = it },
                                    onSelectObjects = { selectedObjectIds = it },
                                    onSelectConnector = { selectedConnectorId = it },
                                    onPlaceNodeAt = { nodeTool, worldPos ->
                                        val diagram = activeDiagram ?: return@UmlCanvasPane
                                        val count = activeSnapshot.diagramObjects.size + 1
                                        val left = (worldPos.x - nodeTool.defaultWidth * 0.5f).roundToInt()
                                        val top = (worldPos.y - nodeTool.defaultHeight * 0.5f).roundToInt()
                                        val el = EaElement(
                                            packageId = diagram.packageId,
                                            objectType = nodeTool.objectType,
                                            name = "${nodeTool.label}$count",
                                            stereotype = nodeTool.stereotype,
                                        )
                                        val placement = EaDiagramObject(
                                            diagramId = diagram.diagramId,
                                            objectId = 0,
                                            rectLeft = left,
                                            rectTop = top,
                                            rectRight = left + nodeTool.defaultWidth,
                                            rectBottom = top + nodeTool.defaultHeight,
                                            sequence = count,
                                        )
                                        commandManager.execute(AddElementToDiagramCommand(diagram.diagramId, el, placement), repo)
                                        activeTool = null
                                        modelRevision++
                                        statusMessage = "Placed ${el.name}"
                                    },
                                    onCreateConnector = { connTool, srcId, dstId ->
                                        val diagram = activeDiagram ?: return@UmlCanvasPane
                                        val conn = EaConnector(
                                            connectorType = connTool.connectorType,
                                            stereotype = connTool.stereotype,
                                            startObjectId = srcId,
                                            endObjectId = dstId,
                                            diagramId = diagram.diagramId,
                                        )
                                        commandManager.execute(AddConnectorCommand(conn), repo)
                                        activeTool = null
                                        modelRevision++
                                        statusMessage = "Created ${connTool.label}"
                                    },
                                    onQuicklinkConnect = { srcId, dstId, suggestion ->
                                        val diagram = activeDiagram ?: return@UmlCanvasPane
                                        val conn = EaConnector(
                                            connectorType = suggestion.connectorType,
                                            stereotype = suggestion.stereotype,
                                            startObjectId = srcId,
                                            endObjectId = dstId,
                                            diagramId = diagram.diagramId,
                                        )
                                        commandManager.execute(AddConnectorCommand(conn), repo)
                                        modelRevision++
                                        statusMessage = "Quicklink: ${suggestion.connectorType}"
                                    },
                                    onQuicklinkCreateAndConnect = { srcId, worldPos, suggestion ->
                                        val diagram = activeDiagram ?: return@UmlCanvasPane
                                        val count = activeSnapshot.diagramObjects.size + 1
                                        val left = (worldPos.x - suggestion.defaultWidth * 0.5f).roundToInt()
                                        val top = (worldPos.y - suggestion.defaultHeight * 0.5f).roundToInt()
                                        val el = repo.saveElement(
                                            EaElement(
                                                packageId = diagram.packageId,
                                                objectType = suggestion.targetObjectType,
                                                name = "${suggestion.targetLabel}$count",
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
                                        val conn = EaConnector(
                                            connectorType = suggestion.connectorType,
                                            stereotype = suggestion.stereotype,
                                            startObjectId = srcId,
                                            endObjectId = el.objectId,
                                            diagramId = diagram.diagramId,
                                        )
                                        commandManager.execute(AddConnectorCommand(conn), repo)
                                        selectedObjectIds = setOf(el.objectId)
                                        modelRevision++
                                        statusMessage = "Quicklink: ${el.name}"
                                    },
                                    onCommitMove = { movedObjs, deltaWorld ->
                                        if (stressTestActive) return@UmlCanvasPane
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
                                    },
                                    onCommitResize = { beforeObj, afterObj ->
                                        if (stressTestActive) return@UmlCanvasPane
                                        commandManager.execute(MoveDiagramObjectsCommand(listOf(beforeObj), listOf(afterObj)), repo)
                                        modelRevision++
                                    },
                                    onRenameElement = { objectId, oldName, newName ->
                                        if (stressTestActive) return@UmlCanvasPane
                                        commandManager.execute(RenameElementCommand(objectId, oldName, newName), repo)
                                        modelRevision++
                                        statusMessage = "Renamed to $newName"
                                    },
                                    onToggleRoutingMode = {
                                        routingMode = if (routingMode == ConnectorRoutingMode.Orthogonal) {
                                            ConnectorRoutingMode.Direct
                                        } else {
                                            ConnectorRoutingMode.Orthogonal
                                        }
                                    },
                                    onAutoLayoutClick = runAutoLayout,
                                    onExportPngClick = runExportPng,
                                    stressTestActive = stressTestActive,
                                    onToggleStressTest = {
                                        stressTestActive = !stressTestActive
                                        selectedObjectIds = emptySet()
                                        statusMessage = if (stressTestActive) "Stress Test: 1000 nodes active" else "Returned to diagram"
                                    },
                                    statusMessage = statusMessage,
                                    modifier = Modifier.weight(1f),
                                )

                                if (showPropertiesPane) {
                                    Spacer(Modifier.width(8.dp))
                                    val inspectedElementId = selectedObjectIds.singleOrNull()
                                    val inspectedElement = remember(inspectedElementId, modelRevision) {
                                        inspectedElementId?.let { repo.getElement(it) }
                                    }
                                    val inspectedConnector = remember(selectedConnectorId, modelRevision) {
                                        selectedConnectorId?.let { repo.getConnector(it) }
                                    }
                                    val attrs = remember(inspectedElementId, modelRevision) {
                                        inspectedElementId?.let { repo.getAttributes(it) }.orEmpty()
                                    }
                                    val ops = remember(inspectedElementId, modelRevision) {
                                        inspectedElementId?.let { repo.getOperations(it) }.orEmpty()
                                    }
                                    val tags = remember(inspectedElementId, modelRevision) {
                                        inspectedElementId?.let { repo.getTaggedValues(it) }.orEmpty()
                                    }
                                    PropertiesInspectorPane(
                                        selectedElement = inspectedElement,
                                        selectedConnector = inspectedConnector,
                                        attributes = attrs,
                                        operations = ops,
                                        taggedValues = tags,
                                        onUpdateElement = { updated ->
                                            repo.saveElement(updated)
                                            modelRevision++
                                        },
                                        onUpdateConnector = { updated ->
                                            repo.saveConnector(updated)
                                            modelRevision++
                                        },
                                        onAddAttribute = { objId, attrName, attrType ->
                                            repo.saveAttribute(EaAttribute(objectId = objId, name = attrName, type = attrType))
                                            modelRevision++
                                        },
                                        onUpdateAttribute = { attr ->
                                            repo.saveAttribute(attr)
                                            modelRevision++
                                        },
                                        onDeleteAttribute = { attrId ->
                                            repo.deleteAttribute(attrId)
                                            modelRevision++
                                        },
                                        onAddOperation = { objId, opName, retType ->
                                            repo.saveOperation(EaOperation(objectId = objId, name = opName, returnType = retType))
                                            modelRevision++
                                        },
                                        onUpdateOperation = { op ->
                                            repo.saveOperation(op)
                                            modelRevision++
                                        },
                                        onDeleteOperation = { opId ->
                                            repo.deleteOperation(opId)
                                            modelRevision++
                                        },
                                        onSaveTaggedValue = { tv ->
                                            repo.saveTaggedValue(tv)
                                            modelRevision++
                                        },
                                        onDeleteTaggedValue = { propId ->
                                            repo.deleteTaggedValue(propId)
                                            modelRevision++
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildDiagramSnapshot(repo: ModelRepository, diagramId: Int): DiagramRenderSnapshot {
    val placements = repo.getDiagramObjects(diagramId)
    val elementsById = placements
        .mapNotNull { repo.getElement(it.objectId) }
        .associateBy { it.objectId }
    val attrsByObj = elementsById.keys.associateWith { repo.getAttributes(it) }
    val opsByObj = elementsById.keys.associateWith { repo.getOperations(it) }
    val objectIds = elementsById.keys
    val connectors = objectIds
        .flatMap { repo.getConnectorsForObject(it) }
        .distinctBy { it.connectorId }
        .filter { it.startObjectId in objectIds && it.endObjectId in objectIds }

    return DiagramRenderSnapshot(
        diagramObjects = placements,
        elementsById = elementsById,
        attributesByObjectId = attrsByObj,
        operationsByObjectId = opsByObj,
        connectors = connectors,
    )
}

private fun buildStressTestSnapshot(count: Int): DiagramRenderSnapshot {
    val cols = 40
    val placements = ArrayList<EaDiagramObject>(count)
    val elements = HashMap<Int, EaElement>(count)
    for (i in 0 until count) {
        val id = 10_000 + i
        val col = i % cols
        val row = i / cols
        val x = 40 + col * 210
        val y = 40 + row * 140
        placements += EaDiagramObject(
            instanceId = id,
            diagramId = -1,
            objectId = id,
            rectLeft = x,
            rectTop = y,
            rectRight = x + 170,
            rectBottom = y + 100,
            sequence = i,
        )
        elements[id] = EaElement(
            objectId = id,
            packageId = 0,
            objectType = if (i % 5 == 0) "Component" else "Class",
            name = "Node_$i",
        )
    }
    return DiagramRenderSnapshot(
        diagramObjects = placements,
        elementsById = elements,
        attributesByObjectId = emptyMap(),
        operationsByObjectId = emptyMap(),
        connectors = emptyList(),
    )
}
