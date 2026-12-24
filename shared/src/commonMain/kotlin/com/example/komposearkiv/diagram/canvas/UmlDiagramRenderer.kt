package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.diagram.canvas.CanvasSelectionOverlayDrawer.drawCompositeChainGlyph
import com.example.komposearkiv.diagram.canvas.CanvasSelectionOverlayDrawer.drawConnectorWaypointHandles
import com.example.komposearkiv.diagram.canvas.CanvasSelectionOverlayDrawer.drawQuicklinkHandle
import com.example.komposearkiv.diagram.canvas.CanvasSelectionOverlayDrawer.drawSelectionHandles
import com.example.komposearkiv.diagram.canvas.CanvasSelectionOverlayDrawer.drawSmartAlignmentGuides
import com.example.komposearkiv.diagram.canvas.UmlClassifierAndBehaviorDrawers.drawActorShape
import com.example.komposearkiv.diagram.canvas.UmlClassifierAndBehaviorDrawers.drawClassBoxShape
import com.example.komposearkiv.diagram.canvas.UmlClassifierAndBehaviorDrawers.drawUseCaseShape
import com.example.komposearkiv.diagram.canvas.UmlConnectorRenderer.drawUmlConnector
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawArtifactShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawBoundaryOrSwimlaneShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawCombinedFragmentShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawDatabaseCylinderShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawErTableShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawForkJoinBar
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawInterfaceLollipopOrSocket
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawLifelineShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawRequirementShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawRoundedStateWithCompartments
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawSignalShape
import com.example.komposearkiv.diagram.canvas.UmlShapeDrawers.drawStatePseudoNode
import com.example.komposearkiv.diagram.canvas.UmlStructuralNodeDrawers.drawComponentShape
import com.example.komposearkiv.diagram.canvas.UmlStructuralNodeDrawers.drawDeploymentNodeShape
import com.example.komposearkiv.diagram.canvas.UmlStructuralNodeDrawers.drawDiamondShape
import com.example.komposearkiv.diagram.canvas.UmlStructuralNodeDrawers.drawNoteShape
import com.example.komposearkiv.diagram.canvas.UmlStructuralNodeDrawers.drawPackageShape
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenAttribute
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenConnector
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenEntity
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenRelationship
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenSpecialization
import com.example.komposearkiv.diagram.theme.DiagramThemePalette
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Primary diagram rendering coordinator in world space:
 * draws the background grid, manages camera/world transforms, orders diagram layers
 * (containers, nodes, Chen ER antenna stems/pins, UML/Chen connectors), and dispatches
 * shape drawing and selection gizmos to specialized DrawScope drawers.
 */
object UmlDiagramRenderer {
    private val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)

    fun drawGrid(
        drawScope: DrawScope,
        viewport: ViewportState,
        theme: DiagramVisualTheme = DiagramVisualTheme.DEFAULT,
    ) = with(drawScope) {
        val visible = viewport.visibleWorldRect(size.width, size.height)
        val step = if (viewport.zoom < 0.45f) 100f else 24f
        val startX = floor(visible.left / step) * step
        val endX = ceil(visible.right / step) * step
        val startY = floor(visible.top / step) * step
        val endY = ceil(visible.bottom / step) * step

        val palette = theme.palette
        val minorColor = palette.gridMinor
        val majorColor = palette.gridMajor

        withTransform({
            translate(viewport.panX, viewport.panY)
            scale(viewport.zoom, viewport.zoom, Offset.Zero)
        }) {
            var x = startX
            while (x <= endX) {
                val isMajor = ((x / step).toInt() % 4) == 0
                drawLine(
                    color = if (isMajor) majorColor else minorColor,
                    start = Offset(x, visible.top),
                    end = Offset(x, visible.bottom),
                    strokeWidth = (if (isMajor) 1.05f else 0.65f) / viewport.zoom,
                )
                x += step
            }
            var y = startY
            while (y <= endY) {
                val isMajor = ((y / step).toInt() % 4) == 0
                drawLine(
                    color = if (isMajor) majorColor else minorColor,
                    start = Offset(visible.left, y),
                    end = Offset(visible.right, y),
                    strokeWidth = (if (isMajor) 1.05f else 0.65f) / viewport.zoom,
                )
                y += step
            }
        }
    }

    /**
     * Renders visible diagram objects and connectors in world space (mirrors `RenderDiagram` in `docs/10-pseudocode.md`).
     */
    fun renderDiagram(
        drawScope: DrawScope,
        snapshot: DiagramRenderSnapshot,
        visibleObjects: List<EaDiagramObject>,
        viewport: ViewportState,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        selectedObjectIds: Set<Int> = emptySet(),
        selectedConnectorId: Int? = null,
        dragDeltaWorld: Offset = Offset.Zero,
        resizingObjectId: Int? = null,
        activeResizeHandle: ResizeHandle? = null,
        resizeDeltaWorld: Offset = Offset.Zero,
        routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
        pendingConnectionStart: Offset? = null,
        pendingConnectionEnd: Offset? = null,
        marqueeWorldRect: Rect? = null,
        fontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT,
        compositeObjectIds: Set<Int> = emptySet(),
        alignmentGuides: List<AlignmentGuideLine> = emptyList(),
        draggingWaypointsConnectorId: Int? = null,
        draggingWaypointsOverride: List<Offset>? = null,
        activeWaypointIndex: Int? = null,
        theme: DiagramVisualTheme = DiagramVisualTheme.DEFAULT,
    ) = with(drawScope) {
        val palette = theme.palette
        textCache.activeFontSpec = fontSpec

        val movingObjectIds = if (resizingObjectId == null && dragDeltaWorld != Offset.Zero) {
            selectedObjectIds + ChenErGeometry.collectAttachedAttributeIds(
                parentObjectIds = selectedObjectIds,
                connectors = snapshot.connectors,
                elementsById = snapshot.elementsById,
            )
        } else {
            selectedObjectIds
        }

        val effectiveRectByObjectId = HashMap<Int, Rect>(snapshot.diagramObjects.size)
        val lifelineIds = HashSet<Int>()
        for (obj in snapshot.diagramObjects) {
            val base = obj.toRect()
            effectiveRectByObjectId[obj.objectId] = when {
                obj.objectId == resizingObjectId && activeResizeHandle != null ->
                    applyResizeDelta(base, activeResizeHandle, resizeDeltaWorld)
                obj.objectId in movingObjectIds ->
                    base.translate(dragDeltaWorld)
                else -> base
            }
            if (snapshot.elementsById[obj.objectId]?.objectType == "Lifeline") {
                lifelineIds.add(obj.objectId)
            }
        }

        val orderedObjects = visibleObjects.sortedWith(
            compareBy<EaDiagramObject> {
                when (snapshot.elementsById[it.objectId]?.objectType) {
                    "Swimlane", "Boundary", "Package" -> 0
                    "Lifeline" -> 1
                    "Fragment" -> 2
                    else -> 3
                }
            }.thenBy { it.sequence }.thenBy { it.instanceId },
        )

        withTransform({
            translate(viewport.panX, viewport.panY)
            scale(viewport.zoom, viewport.zoom, Offset.Zero)
        }) {
            val showQuicklink = selectedObjectIds.size == 1 && resizingObjectId == null
            val deferredChenAttributes = ArrayList<EaDiagramObject>()

            // 1. Render regular nodes (including ChenEntity and ChenRelationship)
            for (placement in orderedObjects) {
                val element = snapshot.elementsById[placement.objectId] ?: continue
                if (element.objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE) {
                    deferredChenAttributes.add(placement)
                    continue
                }
                val rect = effectiveRectByObjectId[placement.objectId] ?: placement.toRect()
                val attrs = snapshot.attributesByObjectId[placement.objectId].orEmpty()
                val ops = snapshot.operationsByObjectId[placement.objectId].orEmpty()
                val isSelected = placement.objectId in selectedObjectIds

                val subtypeCenters = if (element.objectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION) {
                    ChenErGeometry.collectConnectedSubtypeCenters(
                        specializationId = placement.objectId,
                        triangleRect = rect,
                        connectors = snapshot.connectors,
                        rectByObjectId = effectiveRectByObjectId,
                        elementsById = snapshot.elementsById,
                    )
                } else {
                    emptyList()
                }

                drawUmlNode(
                    element = element,
                    rect = rect,
                    attributes = attrs,
                    operations = ops,
                    isSelected = isSelected,
                    isComposite = placement.objectId in compositeObjectIds,
                    showQuicklinkHandle = isSelected && showQuicklink,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                    subtypeCenters = subtypeCenters,
                    palette = palette,
                )
            }

            // 2. Render Chen antenna stems BEFORE ChenAttribute circles & text halos
            // so bottom/angled stems pause cleanly behind attribute labels
            snapshot.connectors.forEach { connector ->
                val srcType = snapshot.elementsById[connector.startObjectId]?.objectType
                val dstType = snapshot.elementsById[connector.endObjectId]?.objectType
                val isAntennaStem = connector.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
                    srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                    dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
                if (!isAntennaStem) return@forEach
                val srcRect = effectiveRectByObjectId[connector.startObjectId] ?: return@forEach
                val dstRect = effectiveRectByObjectId[connector.endObjectId] ?: return@forEach
                drawChenConnector(
                    connector = connector,
                    sourceRect = srcRect,
                    targetRect = dstRect,
                    sourceType = srcType,
                    targetType = dstType,
                    isSelected = connector.connectorId == selectedConnectorId,
                    routingMode = routingMode,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                    palette = palette,
                )
            }

            // 3. Render ChenAttribute antenna pins (○ hollow / ● filled + label halo)
            for (placement in deferredChenAttributes) {
                val element = snapshot.elementsById[placement.objectId] ?: continue
                val rect = effectiveRectByObjectId[placement.objectId] ?: placement.toRect()
                val isSelected = placement.objectId in selectedObjectIds
                drawUmlNode(
                    element = element,
                    rect = rect,
                    attributes = emptyList(),
                    operations = emptyList(),
                    isSelected = isSelected,
                    showQuicklinkHandle = false,
                    textMeasurer = textMeasurer,
                    textCache = textCache,
                    palette = palette,
                )
            }

            // 4. Render remaining connectors (ChenLink, ChenSpecLink & UML connectors) with parallel separation & manual waypoints
            val parallelSpecs = ConnectorWaypointCodec.computeParallelSpecs(snapshot.connectors, lifelineIds)
            var selectedConnForHandles: EaConnector? = null

            snapshot.connectors.forEachIndexed { idx, connector ->
                val srcEl = snapshot.elementsById[connector.startObjectId]
                val dstEl = snapshot.elementsById[connector.endObjectId]
                val srcType = srcEl?.objectType
                val dstType = dstEl?.objectType
                val isAntennaStem = connector.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
                    srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                    dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
                if (isAntennaStem) return@forEachIndexed

                val srcRect = effectiveRectByObjectId[connector.startObjectId] ?: return@forEachIndexed
                val dstRect = effectiveRectByObjectId[connector.endObjectId] ?: return@forEachIndexed
                val isChenLink = connector.connectorType in ChenErGeometry.CHEN_CONNECTOR_TYPES ||
                    srcType in ChenErGeometry.CHEN_OBJECT_TYPES ||
                    dstType in ChenErGeometry.CHEN_OBJECT_TYPES
                val isSelectedConn = connector.connectorId == selectedConnectorId
                val pSpec = parallelSpecs[connector.connectorId] ?: ParallelConnectorSpec.SINGLE
                val wpOverride = if (connector.connectorId == draggingWaypointsConnectorId) {
                    draggingWaypointsOverride
                } else {
                    null
                }
                val isLifelinePair = connector.startObjectId in lifelineIds && connector.endObjectId in lifelineIds

                if (isSelectedConn && !isLifelinePair && connector.connectorType !in ConnectorRouter.SEQUENCE_CONNECTOR_TYPES) {
                    selectedConnForHandles = connector
                }

                if (isChenLink && connector.connectorType != "NoteLink") {
                    drawChenConnector(
                        connector = connector,
                        sourceRect = srcRect,
                        targetRect = dstRect,
                        sourceType = srcType,
                        targetType = dstType,
                        isSelected = isSelectedConn,
                        routingMode = routingMode,
                        textMeasurer = textMeasurer,
                        textCache = textCache,
                        sourceElement = srcEl,
                        targetElement = dstEl,
                        parallelSpec = pSpec,
                        manualWaypointsOverride = wpOverride,
                        palette = palette,
                    )
                } else {
                    drawUmlConnector(
                        connector = connector,
                        sourceRect = srcRect,
                        targetRect = dstRect,
                        isSelected = isSelectedConn,
                        routingMode = routingMode,
                        isLifelinePair = isLifelinePair,
                        messageIndex = idx,
                        textMeasurer = textMeasurer,
                        textCache = textCache,
                        sourceType = srcType,
                        targetType = dstType,
                        parallelSpec = pSpec,
                        manualWaypointsOverride = wpOverride,
                        palette = palette,
                    )
                }
            }

            // 5. Interactive bend-point & segment-midpoint handles on the selected connector
            val handleConn = selectedConnForHandles
            if (handleConn != null) {
                val srcRect = effectiveRectByObjectId[handleConn.startObjectId]
                val dstRect = effectiveRectByObjectId[handleConn.endObjectId]
                if (srcRect != null && dstRect != null) {
                    val wpOverride = if (handleConn.connectorId == draggingWaypointsConnectorId) {
                        draggingWaypointsOverride
                    } else {
                        null
                    }
                    val manualPts = wpOverride ?: ConnectorWaypointCodec.decodeWaypoints(handleConn.styleEx)
                    val fullPts = ConnectorRouter.computeWaypoints(
                        source = srcRect,
                        target = dstRect,
                        mode = routingMode,
                        connector = handleConn,
                        isLifelinePair = false,
                        sourceType = snapshot.elementsById[handleConn.startObjectId]?.objectType,
                        targetType = snapshot.elementsById[handleConn.endObjectId]?.objectType,
                        parallelSpec = parallelSpecs[handleConn.connectorId] ?: ParallelConnectorSpec.SINGLE,
                        manualWaypointsOverride = wpOverride,
                    )
                    drawConnectorWaypointHandles(
                        fullPolyline = fullPts,
                        manualWaypoints = manualPts,
                        activeIndex = if (handleConn.connectorId == draggingWaypointsConnectorId) activeWaypointIndex else null,
                        zoom = viewport.zoom,
                    )
                }
            }

            // 6. Smart magnetic alignment guide lines while dragging nodes
            if (alignmentGuides.isNotEmpty()) {
                drawSmartAlignmentGuides(alignmentGuides, viewport.zoom)
            }

            if (pendingConnectionStart != null && pendingConnectionEnd != null) {
                drawLine(
                    color = ArkivColors.AccentBlue,
                    start = pendingConnectionStart,
                    end = pendingConnectionEnd,
                    strokeWidth = 1.8f,
                    pathEffect = dashedEffect,
                )
            }

            if (marqueeWorldRect != null) {
                val norm = Rect(
                    left = min(marqueeWorldRect.left, marqueeWorldRect.right),
                    top = min(marqueeWorldRect.top, marqueeWorldRect.bottom),
                    right = max(marqueeWorldRect.left, marqueeWorldRect.right),
                    bottom = max(marqueeWorldRect.top, marqueeWorldRect.bottom),
                )
                drawRect(Color(0x1F0078D4), norm.topLeft, norm.size)
                drawRect(
                    color = ArkivColors.AccentBlue,
                    topLeft = norm.topLeft,
                    size = norm.size,
                    style = Stroke(width = 1.3f / viewport.zoom, pathEffect = dashedEffect),
                )
            }
        }
    }

    private fun DrawScope.drawUmlNode(
        element: EaElement,
        rect: Rect,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
        isSelected: Boolean,
        showQuicklinkHandle: Boolean,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
        subtypeCenters: List<Offset> = emptyList(),
        isComposite: Boolean = false,
        palette: DiagramThemePalette = DiagramVisualTheme.DEFAULT.palette,
    ) {
        val fill = palette.resolveNodeFill(element.objectType, element.backcolor)
        val baseBorder = palette.resolveBorderColor(element.bordercolor)
        val textColor = palette.resolveTextColor(element.fontcolor)
        val strokeColor = if (isSelected) ArkivColors.AccentBlue else baseBorder
        val baseWidth = element.borderWidth.coerceIn(1, 5).toFloat()
        val strokeWidth = if (isSelected) max(2.2f, baseWidth + 0.6f) else baseWidth * 1.25f

        when (element.objectType) {
            ChenErGeometry.OBJ_CHEN_ENTITY -> drawChenEntity(rect, element, isSelected, textMeasurer, textCache, palette)
            ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> drawChenRelationship(rect, element, isSelected, textMeasurer, textCache, palette)
            ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> drawChenSpecialization(rect, element, subtypeCenters, isSelected, textMeasurer, textCache, palette)
            ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> {
                drawChenAttribute(rect, element, isSelected, textMeasurer, textCache, palette)
                return
            }
            "Actor" -> drawActorShape(rect, element.name, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "UseCase" -> drawUseCaseShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Note", "Comment", "Constraint" -> drawNoteShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Component" -> drawComponentShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Node", "Device" -> drawDeploymentNodeShape(rect, element, fill, palette.headerFill, palette.secondarySurfaceFill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Package" -> drawPackageShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Decision" -> drawDiamondShape(rect, fill, strokeColor, strokeWidth)
            "InitialState", "StateNode", "FinalState", "FlowFinal" -> drawStatePseudoNode(rect, element.objectType, strokeColor)
            "ForkJoin" -> drawForkJoinBar(rect, strokeColor)
            "SignalSend" -> drawSignalShape(rect, element, isSend = true, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "SignalReceive" -> drawSignalShape(rect, element, isSend = false, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "State", "Action", "Activity" -> drawRoundedStateWithCompartments(rect, element, operations, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Lifeline" -> drawLifelineShape(rect, element, fill, palette.secondarySurfaceFill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Fragment" -> drawCombinedFragmentShape(rect, element, palette.containerFill, palette.headerFill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Table" -> drawErTableShape(rect, element, attributes, fill, palette.headerFill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Database" -> drawDatabaseCylinderShape(rect, element, fill, palette.headerFill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Requirement" -> drawRequirementShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Artifact" -> drawArtifactShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Boundary", "Swimlane" -> drawBoundaryOrSwimlaneShape(rect, element, fill, palette.headerFill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "ProvidedInterface" -> drawInterfaceLollipopOrSocket(rect, element, isSocket = false, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "RequiredInterface" -> drawInterfaceLollipopOrSocket(rect, element, isSocket = true, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Port" -> {
                drawRect(fill, rect.topLeft, rect.size)
                drawRect(strokeColor, rect.topLeft, rect.size, style = Stroke(strokeWidth))
            }
            else -> drawClassBoxShape(rect, element, attributes, operations, fill, palette.headerFill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
        }

        if (isComposite) {
            drawCompositeChainGlyph(rect)
        }
        if (isSelected) {
            drawSelectionHandles(rect)
        }
        if (showQuicklinkHandle) {
            drawQuicklinkHandle(rect)
        }
    }
}
