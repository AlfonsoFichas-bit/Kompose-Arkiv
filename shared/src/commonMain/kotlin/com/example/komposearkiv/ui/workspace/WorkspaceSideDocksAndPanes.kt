package com.example.komposearkiv.ui.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.PackageTreeNode
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.UpdateConnectorCommand
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.ToolboxCategory
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.CanvasDragPayload
import com.example.komposearkiv.ui.components.DockStripTab
import com.example.komposearkiv.ui.components.FluentVerticalDockStrip
import com.example.komposearkiv.ui.components.PropertiesInspectorPane
import com.example.komposearkiv.ui.components.UmlPackageBrowserPane
import com.example.komposearkiv.ui.components.UmlToolboxPane
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.workspace.RibbonActionAvailability
import com.example.komposearkiv.workspace.WorkspaceStateHolder

@Composable
internal fun WorkspaceLeftDocksAndPanes(
    state: WorkspaceStateHolder,
    lang: AppLanguage,
    packageTree: List<PackageTreeNode>,
    activeDiagram: EaDiagram?,
    activeSnapshot: DiagramRenderSnapshot,
    placedIdsOnActiveDiagram: Set<Int>,
    toolboxCategories: List<ToolboxCategory>,
    ribbonAvailability: RibbonActionAvailability,
) {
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
            onCloseProject = { state.closeActiveProject() },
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
}

@Composable
internal fun WorkspaceRightInspectorAndDock(
    state: WorkspaceStateHolder,
    lang: AppLanguage,
    allDiagrams: List<EaDiagram>,
    activeDiagram: EaDiagram?,
    activeSnapshot: DiagramRenderSnapshot,
    ribbonAvailability: RibbonActionAvailability,
) {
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
