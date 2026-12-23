package com.example.komposearkiv.workspace

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.AddConnectorCommand
import com.example.komposearkiv.diagram.canvas.AddElementToDiagramCommand
import com.example.komposearkiv.diagram.canvas.DeleteDiagramObjectCommand
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.PlaceExistingElementCommand
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.QuicklinkSuggestion
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.defaultDimensionsForElementType
import kotlin.math.roundToInt

private data class PrimaryElementSpec(
    val objectType: String,
    val stereotype: String,
    val width: Int,
    val height: Int,
)

/**
 * Coordinates element placement, Toolbox node/connector creation, Quicklink workflows,
 * and Chen ER antenna attribute pin authoring on the active diagram.
 */
internal class DiagramElementAndConnectorAuthoring(
    private val state: WorkspaceStateHolder,
) {
    fun addPrimaryElementToActiveDiagram(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot) {
        val diagram = activeDiagram ?: return
        if (state.workspaceMode != WorkspaceViewMode.DiagramEditor) {
            state.pushHistory(WorkspaceViewMode.DiagramEditor, diagram.diagramId)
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
        state.commandManager.execute(cmd, state.repo)
        cmd.createdElementId?.let { createdId ->
            state.selectedObjectIds = setOf(createdId)
            state.browserSelectedElementId = createdId
        }
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_added_element", el.name)
    }

    fun placeExistingElementOnDiagram(
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        el: EaElement,
        worldPos: Offset?,
    ) {
        val diagram = activeDiagram ?: return
        if (state.workspaceMode != WorkspaceViewMode.DiagramEditor) return

        val existingOnDiagram = activeSnapshot.diagramObjects.firstOrNull { it.objectId == el.objectId }
        if (existingOnDiagram != null) {
            state.selectedObjectIds = setOf(el.objectId)
            state.browserSelectedElementId = el.objectId
            state.selectedConnectorId = null
            if (state.canvasBoundsInWindowPx.width > 1f && state.canvasBoundsInWindowPx.height > 1f) {
                val cx = (existingOnDiagram.rectLeft + existingOnDiagram.rectRight) * 0.5f
                val cy = (existingOnDiagram.rectTop + existingOnDiagram.rectBottom) * 0.5f
                state.updateViewport(
                    state.viewport.copy(
                        panX = state.canvasBoundsInWindowPx.width * 0.5f - cx * state.viewport.zoom,
                        panY = state.canvasBoundsInWindowPx.height * 0.5f - cy * state.viewport.zoom,
                    ),
                )
            }
            state.statusMessage = state.appLanguage.str("ws_status_focused_element", el.name, diagram.name)
            return
        }

        if (!UmlToolboxCatalog.isObjectTypeAllowedInDiagram(diagram.diagramType, el.objectType)) {
            state.statusMessage = state.appLanguage.str(
                "ws_status_not_part_of_notation",
                el.name,
                UmlTerminology.objectTypeLabel(el.objectType, state.appLanguage),
                UmlTerminology.diagramTypeTitle(diagram.diagramType, state.appLanguage),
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
        state.commandManager.execute(PlaceExistingElementCommand(placement), state.repo)
        state.selectedObjectIds = setOf(el.objectId)
        state.browserSelectedElementId = el.objectId
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_placed_existing", el.name, diagram.name)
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
                val base = state.appLanguage.str("ws_node_default_boundary")
                if (sameTypeCount == 1) base else "$base $sameTypeCount"
            }
            "UseCase" -> state.appLanguage.str("ws_node_default_usecase", sameTypeCount)
            "Actor" -> state.appLanguage.str("ws_node_default_actor", sameTypeCount)
            "Swimlane" -> state.appLanguage.str("ws_node_default_swimlane", sameTypeCount)
            "ChenEntity" -> state.appLanguage.str("ws_node_default_chen_entity", sameTypeCount)
            "ChenRelationship" -> if (sameTypeCount == 1) {
                state.appLanguage.str("ws_node_default_chen_rel_1")
            } else {
                state.appLanguage.str("ws_node_default_chen_rel_n", sameTypeCount)
            }
            "ChenAttribute" -> if (ChenErGeometry.isFilledFkOrKeyAttribute(nodeTool.stereotype)) {
                state.appLanguage.str("ws_node_default_chen_key", sameTypeCount)
            } else {
                state.appLanguage.str("ws_node_default_chen_attr", sameTypeCount)
            }
            ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> state.appLanguage.str("ws_node_default_chen_spec_discrim")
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
        state.commandManager.execute(cmd, state.repo)
        cmd.createdElementId?.let { createdId ->
            state.selectedObjectIds = setOf(createdId)
            state.browserSelectedElementId = createdId
        }
        state.activeTool = null
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_placed_node", el.name)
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
        state.commandManager.execute(AddConnectorCommand(conn), state.repo)
        state.activeTool = null
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_connected", connTool.label)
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
        state.commandManager.execute(AddConnectorCommand(conn), state.repo)
        state.modelRevision++
        state.statusMessage = state.appLanguage.str(
            "ws_status_quicklink",
            UmlTerminology.connectorTypeLabel(effectiveConnType, suggestion.stereotype, state.appLanguage),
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
        val createdElement = state.repo.runInTransaction {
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
            val el = state.repo.saveElement(
                EaElement(
                    packageId = diagram.packageId,
                    objectType = suggestion.targetObjectType,
                    name = elementName,
                    stereotype = elementStereotype,
                ),
            )
            state.repo.saveDiagramObject(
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
            state.commandManager.execute(AddConnectorCommand(conn), state.repo)
            el
        }
        state.selectedObjectIds = setOf(createdElement.objectId)
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_quicklink_created", createdElement.name)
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
        val parentElement = activeSnapshot.elementsById[parentObjectId] ?: state.repo.getElement(parentObjectId) ?: return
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

        val createdPin = state.repo.runInTransaction {
            val pin = state.repo.saveElement(
                EaElement(
                    packageId = diagram.packageId,
                    objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE,
                    name = attrName.trim(),
                    stereotype = if (isFkFilled) "FK" else "",
                ),
            )
            state.repo.saveDiagramObject(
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
            val savedConn = state.repo.saveConnector(
                EaConnector(
                    connectorType = ChenErGeometry.CONN_CHEN_ATTR_LINK,
                    startObjectId = parentObjectId,
                    endObjectId = pin.objectId,
                    diagramId = diagram.diagramId,
                    seqNo = activeSnapshot.connectors.size + 1,
                ),
            )
            state.repo.saveDiagramLink(EaDiagramLink(diagramId = diagram.diagramId, connectorId = savedConn.connectorId))
            pin
        }
        state.modelRevision++
        val kindTag = if (isFkFilled) state.appLanguage.str("ws_chen_tag_fk") else state.appLanguage.str("ws_chen_tag_common")
        state.statusMessage = state.appLanguage.str("ws_status_added_antenna", createdPin.name, kindTag)
    }

    fun deleteChenAntennaAttribute(
        activeSnapshot: DiagramRenderSnapshot,
        attrObjectId: Int,
    ) {
        if (!state.hasActiveProject) return
        val placement = activeSnapshot.diagramObjects.firstOrNull { it.objectId == attrObjectId }
        state.repo.runInTransaction {
            if (placement != null) {
                state.commandManager.execute(DeleteDiagramObjectCommand(placement), state.repo)
            }
            state.repo.deleteElement(attrObjectId)
        }
        state.selectedObjectIds = state.selectedObjectIds - attrObjectId
        if (state.browserSelectedElementId == attrObjectId) {
            state.browserSelectedElementId = null
        }
        state.modelRevision++
        state.statusMessage = state.appLanguage.str("ws_status_removed_antenna")
    }
}
