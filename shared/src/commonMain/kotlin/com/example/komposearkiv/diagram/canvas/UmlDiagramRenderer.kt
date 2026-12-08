package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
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
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenAttribute
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenConnector
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenEntity
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenRelationship
import com.example.komposearkiv.diagram.chen.ChenErRenderer.drawChenSpecialization
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.theme.ArkivColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

object UmlDiagramRenderer {
    private val titleStyle = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = ArkivColors.TextPrimary,
    )
    private val stereotypeStyle = TextStyle(
        fontSize = 10.5.sp,
        fontStyle = FontStyle.Italic,
        color = ArkivColors.TextMuted,
    )
    private val memberStyle = TextStyle(
        fontSize = 11.sp,
        color = ArkivColors.TextSecondary,
    )

    private val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)

    fun drawGrid(drawScope: DrawScope, viewport: ViewportState) = with(drawScope) {
        val visible = viewport.visibleWorldRect(size.width, size.height)
        val step = if (viewport.zoom < 0.45f) 100f else 24f
        val startX = floor(visible.left / step) * step
        val endX = ceil(visible.right / step) * step
        val startY = floor(visible.top / step) * step
        val endY = ceil(visible.bottom / step) * step

        val minorColor = Color(0xFFEAEFF6)
        val majorColor = Color(0xFFD6E0EE)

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
    ) = with(drawScope) {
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
    ) {
        val defaultFill = when (element.objectType) {
            "Note", "Comment" -> Color(0xFFFFF9DB)
            "Package" -> Color(0xFFF6F9FE)
            "Boundary" -> Color(0xFFFAFBFD)
            "State", "Action", "Activity" -> Color(0xFFF3F8FF)
            "Requirement" -> Color(0xFFFAFCFF)
            "Lifeline" -> Color(0xFFF8FAFC)
            else -> Color(0xFFFFFFFF)
        }
        val fill = decodeElementColor(element.backcolor, defaultFill)
        val baseBorder = decodeElementColor(element.bordercolor, Color(0xFF4B6280))
        val textColor = decodeElementColor(element.fontcolor, ArkivColors.TextPrimary)
        val strokeColor = if (isSelected) ArkivColors.AccentBlue else baseBorder
        val baseWidth = element.borderWidth.coerceIn(1, 5).toFloat()
        val strokeWidth = if (isSelected) max(2.2f, baseWidth + 0.6f) else baseWidth * 1.25f

        when (element.objectType) {
            ChenErGeometry.OBJ_CHEN_ENTITY -> drawChenEntity(rect, element, isSelected, textMeasurer, textCache)
            ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> drawChenRelationship(rect, element, isSelected, textMeasurer, textCache)
            ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> drawChenSpecialization(rect, element, subtypeCenters, isSelected, textMeasurer, textCache)
            ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> {
                drawChenAttribute(rect, element, isSelected, textMeasurer, textCache)
                return
            }
            "Actor" -> drawActorShape(rect, element.name, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "UseCase" -> drawUseCaseShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Note", "Comment", "Constraint" -> drawNoteShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Component" -> drawComponentShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Node", "Device" -> drawDeploymentNodeShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Package" -> drawPackageShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Decision" -> drawDiamondShape(rect, fill, strokeColor, strokeWidth)
            "InitialState", "StateNode", "FinalState", "FlowFinal" -> drawStatePseudoNode(rect, element.objectType, strokeColor)
            "ForkJoin" -> drawForkJoinBar(rect, strokeColor)
            "SignalSend" -> drawSignalShape(rect, element, isSend = true, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "SignalReceive" -> drawSignalShape(rect, element, isSend = false, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "State", "Action", "Activity" -> drawRoundedStateWithCompartments(rect, element, operations, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Lifeline" -> drawLifelineShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Fragment" -> drawCombinedFragmentShape(rect, element, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Table" -> drawErTableShape(rect, element, attributes, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Database" -> drawDatabaseCylinderShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Requirement" -> drawRequirementShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Artifact" -> drawArtifactShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Boundary", "Swimlane" -> drawBoundaryOrSwimlaneShape(rect, element, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "ProvidedInterface" -> drawInterfaceLollipopOrSocket(rect, element, isSocket = false, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "RequiredInterface" -> drawInterfaceLollipopOrSocket(rect, element, isSocket = true, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
            "Port" -> {
                drawRect(fill, rect.topLeft, rect.size)
                drawRect(strokeColor, rect.topLeft, rect.size, style = Stroke(strokeWidth))
            }
            else -> drawClassBoxShape(rect, element, attributes, operations, fill, strokeColor, textColor, strokeWidth, textMeasurer, textCache)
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

    private fun DrawScope.drawClassBoxShape(
        rect: Rect,
        element: EaElement,
        attributes: List<EaAttribute>,
        operations: List<EaOperation>,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRoundRect(
            color = Color(0x14000000),
            topLeft = Offset(rect.left + 2f, rect.top + 3f),
            size = rect.size,
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = fill,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(4f, 4f),
        )

        val maxW = (rect.width - 16f).toInt().coerceAtLeast(24)
        var y = rect.top + 8f

        val stereo = element.stereotype.ifBlank {
            when (element.objectType) {
                "Interface" -> "interface"
                "Enumeration" -> "enumeration"
                "DataType" -> "dataType"
                "PrimitiveType" -> "primitive"
                else -> ""
            }
        }
        val stereoLayout = if (stereo.isNotBlank()) {
            val stStyle = stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f))
            textCache.measure(textMeasurer, "<<$stereo>>", stStyle, maxW)
        } else {
            null
        }
        val displayTitle = if (element.objectType == "Object" && ":" !in element.name) ":${element.name}" else element.name
        val nameStyle = titleStyle.copy(
            color = textColor,
            fontStyle = if (element.isAbstract || element.objectType == "Interface") FontStyle.Italic else FontStyle.Normal,
        )
        val titleLayout = textCache.measure(textMeasurer, displayTitle, nameStyle, maxW)

        val headerBottomY = rect.top + 8f +
            (if (stereoLayout != null) stereoLayout.size.height + 2f else 0f) +
            titleLayout.size.height + 8f
        val hasCompartmentBelow = headerBottomY < rect.bottom - 8f

        if (element.backcolor < 0 && hasCompartmentBelow) {
            val headerTint = when (element.objectType) {
                "Interface" -> Color(0xFFEEF2FF)
                "Enumeration" -> Color(0xFFFEF9E7)
                "DataType", "PrimitiveType" -> Color(0xFFECFDF5)
                else -> Color(0xFFF3F7FD)
            }
            val bandH = (headerBottomY - rect.top).coerceAtMost(rect.height)
            drawRoundRect(
                color = headerTint,
                topLeft = rect.topLeft,
                size = Size(rect.width, bandH),
                cornerRadius = CornerRadius(4f, 4f),
            )
            if (bandH > 5f) {
                drawRect(
                    color = headerTint,
                    topLeft = Offset(rect.left, rect.top + bandH - 5f),
                    size = Size(rect.width, 5f),
                )
            }
        }

        drawRoundRect(
            color = strokeColor,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = strokeWidth),
        )

        if (stereoLayout != null) {
            drawText(
                textLayoutResult = stereoLayout,
                topLeft = Offset(rect.left + (rect.width - stereoLayout.size.width) * 0.5f, y),
            )
            y += stereoLayout.size.height + 2f
        }

        val titleX = rect.left + (rect.width - titleLayout.size.width) * 0.5f
        drawText(textLayoutResult = titleLayout, topLeft = Offset(titleX, y))
        if (element.objectType == "Object") {
            drawLine(
                color = textColor.copy(alpha = 0.7f),
                start = Offset(titleX, y + titleLayout.size.height),
                end = Offset(titleX + titleLayout.size.width, y + titleLayout.size.height),
                strokeWidth = 1f,
            )
        }
        y += titleLayout.size.height + 8f

        if (hasCompartmentBelow) {
            drawLine(strokeColor.copy(alpha = 0.4f), Offset(rect.left, y), Offset(rect.right, y), strokeWidth = 1f)
            y += 5f
        }

        val attrStyle = memberStyle.copy(color = textColor.copy(alpha = 0.88f))
        val isEnum = element.objectType == "Enumeration"
        for (attr in attributes) {
            if (y + 15f > rect.bottom) break
            val lineText = if (isEnum) {
                if (attr.defaultValue.isNotBlank()) "${attr.name} = ${attr.defaultValue}" else attr.name
            } else {
                val vis = visibilitySymbol(attr.scope)
                val mult = if (attr.upperBound.isNotBlank() && attr.upperBound != "1") "[${attr.lowerBound}..${attr.upperBound}]" else ""
                "$vis ${attr.name}: ${attr.type}$mult"
            }
            val attrLayout = textCache.measure(textMeasurer, lineText, attrStyle, maxW)
            drawText(attrLayout, topLeft = Offset(rect.left + 8f, y))
            y += attrLayout.size.height + 3f
        }

        if (operations.isNotEmpty() && y + 18f < rect.bottom) {
            y += 2f
            drawLine(strokeColor.copy(alpha = 0.35f), Offset(rect.left, y), Offset(rect.right, y), strokeWidth = 1f)
            y += 5f
            for (op in operations) {
                if (y + 15f > rect.bottom) break
                val vis = visibilitySymbol(op.scope)
                val paramStr = op.params.joinToString(", ") { "${it.name}: ${it.type}" }
                val opStyle = if (op.isAbstract) attrStyle.copy(fontStyle = FontStyle.Italic) else attrStyle
                val opLayout = textCache.measure(textMeasurer, "$vis ${op.name}($paramStr): ${op.returnType}", opStyle, maxW)
                drawText(opLayout, topLeft = Offset(rect.left + 8f, y))
                y += opLayout.size.height + 3f
            }
        }
    }

    private fun DrawScope.drawActorShape(
        rect: Rect,
        name: String,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val cx = rect.center.x
        val headRadius = min(rect.width, rect.height) * 0.14f
        val headCenterY = rect.top + headRadius + 6f
        drawCircle(Color.White, radius = headRadius, center = Offset(cx, headCenterY))
        drawCircle(strokeColor, radius = headRadius, center = Offset(cx, headCenterY), style = Stroke(strokeWidth))

        val bodyTop = headCenterY + headRadius
        val bodyBottom = rect.bottom - 34f
        val armY = bodyTop + (bodyBottom - bodyTop) * 0.28f
        val armSpan = min(rect.width * 0.34f, 24f)
        val legSpan = min(rect.width * 0.28f, 20f)

        drawLine(strokeColor, Offset(cx, bodyTop), Offset(cx, bodyBottom), strokeWidth)
        drawLine(strokeColor, Offset(cx - armSpan, armY), Offset(cx + armSpan, armY), strokeWidth)
        drawLine(strokeColor, Offset(cx, bodyBottom), Offset(cx - legSpan, rect.bottom - 20f), strokeWidth)
        drawLine(strokeColor, Offset(cx, bodyBottom), Offset(cx + legSpan, rect.bottom - 20f), strokeWidth)

        val labelLayout = textCache.measure(textMeasurer, name, titleStyle.copy(color = textColor), rect.width.toInt().coerceAtLeast(40))
        drawText(
            labelLayout,
            topLeft = Offset(cx - labelLayout.size.width * 0.5f, rect.bottom - labelLayout.size.height),
        )
    }

    private fun DrawScope.drawUseCaseShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawOval(Color(0x12000000), topLeft = Offset(rect.left + 2f, rect.top + 2f), size = rect.size)
        drawOval(fill, topLeft = rect.topLeft, size = rect.size)
        drawOval(strokeColor, topLeft = rect.topLeft, size = rect.size, style = Stroke(strokeWidth))
        val layout = textCache.measure(
            textMeasurer,
            element.name,
            titleStyle.copy(color = textColor),
            (rect.width - 24f).toInt().coerceAtLeast(24),
        )
        drawText(
            layout,
            topLeft = Offset(rect.center.x - layout.size.width * 0.5f, rect.center.y - layout.size.height * 0.5f),
        )
    }

    private fun DrawScope.drawNoteShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val fold = 14f
        val notePath = Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(rect.right - fold, rect.top)
            lineTo(rect.right, rect.top + fold)
            lineTo(rect.right, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
        drawPath(notePath, color = fill)
        drawPath(notePath, color = strokeColor, style = Stroke(strokeWidth))
        drawLine(strokeColor, Offset(rect.right - fold, rect.top), Offset(rect.right - fold, rect.top + fold), 1f)
        drawLine(strokeColor, Offset(rect.right - fold, rect.top + fold), Offset(rect.right, rect.top + fold), 1f)

        val text = element.note.ifBlank { element.name }
        val availLines = ((rect.height - 18f) / 15f).toInt().coerceIn(1, 10)
        val layout = textCache.measure(
            textMeasurer,
            text,
            memberStyle.copy(color = textColor),
            (rect.width - 18f).toInt().coerceAtLeast(24),
            maxLines = availLines,
        )
        drawText(layout, topLeft = Offset(rect.left + 8f, rect.top + 9f))
    }

    private fun DrawScope.drawComponentShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        drawRoundRect(Color(0x14000000), Offset(rect.left + 2f, rect.top + 3f), rect.size, CornerRadius(4f, 4f))
        drawRoundRect(fill, topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(4f, 4f))
        drawRoundRect(strokeColor, topLeft = rect.topLeft, size = rect.size, cornerRadius = CornerRadius(4f, 4f), style = Stroke(strokeWidth))

        val badgeW = 16f
        val badgeH = 20f
        val bx = rect.right - badgeW - 8f
        val by = rect.top + 8f
        drawRect(fill, Offset(bx, by), Size(badgeW, badgeH))
        drawRect(strokeColor, Offset(bx, by), Size(badgeW, badgeH), style = Stroke(1f))
        drawRect(fill, Offset(bx - 5f, by + 3f), Size(9f, 5f))
        drawRect(strokeColor, Offset(bx - 5f, by + 3f), Size(9f, 5f), style = Stroke(1f))
        drawRect(fill, Offset(bx - 5f, by + 12f), Size(9f, 5f))
        drawRect(strokeColor, Offset(bx - 5f, by + 12f), Size(9f, 5f), style = Stroke(1f))

        val maxW = (rect.width - 36f).toInt().coerceAtLeast(24)
        var y = rect.center.y - 8f
        if (element.stereotype.isNotBlank()) {
            val stLayout = textCache.measure(
                textMeasurer,
                "<<${element.stereotype}>>",
                stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f)),
                maxW,
            )
            drawText(stLayout, topLeft = Offset(rect.left + 12f, rect.center.y - 16f))
            y = rect.center.y
        }
        val layout = textCache.measure(textMeasurer, element.name, titleStyle.copy(color = textColor), maxW)
        drawText(layout, topLeft = Offset(rect.left + 12f, y))
    }

    private fun DrawScope.drawDeploymentNodeShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val depth = 10f
        val front = Rect(rect.left, rect.top + depth, rect.right - depth, rect.bottom)
        val topFace = Path().apply {
            moveTo(front.left, front.top)
            lineTo(front.left + depth, rect.top)
            lineTo(rect.right, rect.top)
            lineTo(front.right, front.top)
            close()
        }
        val rightFace = Path().apply {
            moveTo(front.right, front.top)
            lineTo(rect.right, rect.top)
            lineTo(rect.right, rect.bottom - depth)
            lineTo(front.right, front.bottom)
            close()
        }
        drawPath(topFace, color = Color(0xFFEFF4FB))
        drawPath(topFace, color = strokeColor, style = Stroke(strokeWidth))
        drawPath(rightFace, color = Color(0xFFE3EAF5))
        drawPath(rightFace, color = strokeColor, style = Stroke(strokeWidth))
        drawRect(fill, topLeft = front.topLeft, size = front.size)
        drawRect(strokeColor, topLeft = front.topLeft, size = front.size, style = Stroke(strokeWidth))

        val maxW = (front.width - 16f).toInt().coerceAtLeast(24)
        var y = front.top + 8f
        if (element.stereotype.isNotBlank()) {
            val stLayout = textCache.measure(
                textMeasurer,
                "<<${element.stereotype}>>",
                stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f)),
                maxW,
            )
            drawText(stLayout, topLeft = Offset(front.left + 10f, y))
            y += stLayout.size.height + 2f
        }
        val layout = textCache.measure(textMeasurer, element.name, titleStyle.copy(color = textColor), maxW)
        drawText(layout, topLeft = Offset(front.left + 10f, y))
    }

    private fun DrawScope.drawPackageShape(
        rect: Rect,
        element: EaElement,
        fill: Color,
        strokeColor: Color,
        textColor: Color,
        strokeWidth: Float,
        textMeasurer: TextMeasurer,
        textCache: TextMeasureCache,
    ) {
        val tabH = 20f
        val tabW = min(rect.width * 0.48f, 96f)
        drawRect(fill, Offset(rect.left, rect.top), Size(tabW, tabH))
        drawRect(strokeColor, Offset(rect.left, rect.top), Size(tabW, tabH), style = Stroke(strokeWidth))
        drawRect(fill, Offset(rect.left, rect.top + tabH), Size(rect.width, rect.height - tabH))
        drawRect(strokeColor, Offset(rect.left, rect.top + tabH), Size(rect.width, rect.height - tabH), style = Stroke(strokeWidth))

        val maxW = (rect.width - 16f).toInt().coerceAtLeast(24)
        var y = rect.top + tabH + 8f
        if (element.stereotype.isNotBlank()) {
            val stLayout = textCache.measure(
                textMeasurer,
                "<<${element.stereotype}>>",
                stereotypeStyle.copy(color = textColor.copy(alpha = 0.7f)),
                maxW,
            )
            drawText(stLayout, topLeft = Offset(rect.left + 10f, y))
            y += stLayout.size.height + 2f
        }
        val layout = textCache.measure(textMeasurer, element.name, titleStyle.copy(color = textColor), maxW)
        drawText(layout, topLeft = Offset(rect.left + 10f, y))
    }

    private fun DrawScope.drawDiamondShape(
        rect: Rect,
        fill: Color,
        strokeColor: Color,
        strokeWidth: Float,
    ) {
        val p = Path().apply {
            moveTo(rect.center.x, rect.top)
            lineTo(rect.right, rect.center.y)
            lineTo(rect.center.x, rect.bottom)
            lineTo(rect.left, rect.center.y)
            close()
        }
        drawPath(p, fill)
        drawPath(p, strokeColor, style = Stroke(strokeWidth))
    }

    private fun DrawScope.drawSelectionHandles(rect: Rect) {
        val handleSize = 7f
        val half = handleSize * 0.5f
        val points = listOf(
            Offset(rect.left, rect.top),
            Offset(rect.right, rect.top),
            Offset(rect.left, rect.bottom),
            Offset(rect.right, rect.bottom),
        )
        for (pt in points) {
            drawRect(
                color = Color.White,
                topLeft = Offset(pt.x - half, pt.y - half),
                size = Size(handleSize, handleSize),
            )
            drawRect(
                color = ArkivColors.AccentBlue,
                topLeft = Offset(pt.x - half, pt.y - half),
                size = Size(handleSize, handleSize),
                style = Stroke(1.5f),
            )
        }
    }

    private fun DrawScope.drawQuicklinkHandle(rect: Rect) {
        val c = quicklinkHandleCenter(rect)
        drawCircle(color = ArkivColors.AccentBlue, radius = 9.5f, center = c)
        drawCircle(color = Color.White, radius = 9.5f, center = c, style = Stroke(1.2f))
        drawLine(Color.White, Offset(c.x - 3.5f, c.y + 3.5f), Offset(c.x + 3.5f, c.y - 3.5f), strokeWidth = 1.6f)
        drawLine(Color.White, Offset(c.x + 3.5f, c.y - 3.5f), Offset(c.x - 1f, c.y - 3.5f), strokeWidth = 1.6f)
        drawLine(Color.White, Offset(c.x + 3.5f, c.y - 3.5f), Offset(c.x + 3.5f, c.y + 1f), strokeWidth = 1.6f)
    }

    /**
     * Enterprise Architect composite sub-diagram chain-link (`∞`) corner glyph.
     */
    private fun DrawScope.drawCompositeChainGlyph(rect: Rect) {
        if (rect.width < 36f || rect.height < 28f) return
        val badgeW = 20f
        val badgeH = 12f
        val bx = rect.right - badgeW - 6f
        val by = rect.bottom - badgeH - 5f
        drawRoundRect(
            color = Color(0xF2EFF6FF),
            topLeft = Offset(bx, by),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = ArkivColors.AccentBlue.copy(alpha = 0.65f),
            topLeft = Offset(bx, by),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(1.05f),
        )
        val cy = by + badgeH * 0.5f
        val r = 2.8f
        val leftCenter = Offset(bx + 6.8f, cy)
        val rightCenter = Offset(bx + 13.2f, cy)
        drawCircle(ArkivColors.AccentBlue, radius = r, center = leftCenter, style = Stroke(1.35f))
        drawCircle(ArkivColors.AccentBlue, radius = r, center = rightCenter, style = Stroke(1.35f))
        drawLine(
            color = ArkivColors.AccentBlue,
            start = Offset(leftCenter.x + 1.1f, cy),
            end = Offset(rightCenter.x - 1.1f, cy),
            strokeWidth = 1.35f,
        )
    }

    private fun DrawScope.drawConnectorWaypointHandles(
        fullPolyline: List<Offset>,
        manualWaypoints: List<Offset>,
        activeIndex: Int?,
        zoom: Float,
    ) {
        val invZoom = (1f / zoom.coerceAtLeast(0.35f)).coerceIn(0.55f, 2.2f)

        // Subtle '+' midpoint handles on segments so the user can drag any segment to insert a bend point
        val midHandles = ConnectorWaypointCodec.computeSegmentMidpointHandles(fullPolyline)
        val midRadius = 4.5f * invZoom
        for ((_, mid) in midHandles) {
            drawCircle(color = Color.White, radius = midRadius, center = mid)
            drawCircle(
                color = ArkivColors.AccentBlue.copy(alpha = 0.85f),
                radius = midRadius,
                center = mid,
                style = Stroke(1.25f * invZoom),
            )
            val arm = 2.1f * invZoom
            drawLine(ArkivColors.AccentBlue, Offset(mid.x - arm, mid.y), Offset(mid.x + arm, mid.y), 1.1f * invZoom)
            drawLine(ArkivColors.AccentBlue, Offset(mid.x, mid.y - arm), Offset(mid.x, mid.y + arm), 1.1f * invZoom)
        }

        // Crisp diamond handles at manual bend points
        val halfD = 5.4f * invZoom
        manualWaypoints.forEachIndexed { idx, pt ->
            val isDraggingThis = idx == activeIndex
            val d = if (isDraggingThis) halfD * 1.22f else halfD
            val diamond = Path().apply {
                moveTo(pt.x, pt.y - d)
                lineTo(pt.x + d, pt.y)
                lineTo(pt.x, pt.y + d)
                lineTo(pt.x - d, pt.y)
                close()
            }
            drawPath(diamond, color = if (isDraggingThis) ArkivColors.AccentBlue else Color.White)
            drawPath(
                diamond,
                color = if (isDraggingThis) Color.White else ArkivColors.AccentBlue,
                style = Stroke(1.65f * invZoom),
            )
        }
    }

    private fun DrawScope.drawSmartAlignmentGuides(
        guides: List<AlignmentGuideLine>,
        zoom: Float,
    ) {
        val invZoom = (1f / zoom.coerceAtLeast(0.35f)).coerceIn(0.5f, 2.4f)
        val guideDash = PathEffect.dashPathEffect(floatArrayOf(5f * invZoom, 3.5f * invZoom), 0f)
        for (guide in guides) {
            val guideColor = if (guide.isCenterAxis) Color(0xFF0284C7) else Color(0xFFE11D48)
            drawLine(
                color = guideColor,
                start = guide.startWorld,
                end = guide.endWorld,
                strokeWidth = 1.25f * invZoom,
                pathEffect = guideDash,
            )
            drawCircle(color = guideColor, radius = 2.6f * invZoom, center = guide.startWorld)
            drawCircle(color = guideColor, radius = 2.6f * invZoom, center = guide.endWorld)
        }
    }

    private fun visibilitySymbol(scope: String): String = when (scope.lowercase()) {
        "private" -> "-"
        "protected" -> "#"
        "package" -> "~"
        else -> "+"
    }
}
