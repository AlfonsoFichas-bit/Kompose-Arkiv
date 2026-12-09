package com.example.komposearkiv.diagram.clipboard

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DiagramCommand
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import kotlin.math.roundToInt

/**
 * Enterprise Architect paste semantics:
 * - [AsNew]: Deep-clones copied elements (attributes, operations, tagged values, and internal connectors)
 *   into the target diagram's package with fresh `objectId`s.
 * - [AsLink]: Places visual `EaDiagramObject` references pointing to the exact same underlying repository
 *   `EaElement`s onto another compatible diagram without duplicating model elements.
 */
enum class PasteMode {
    AsNew,
    AsLink,
}

data class CopiedElementEntry(
    val element: EaElement,
    val placement: EaDiagramObject,
    val attributes: List<EaAttribute>,
    val operations: List<EaOperation>,
    val taggedValues: List<EaTaggedValue>,
)

data class DiagramClipboardPayload(
    val sourceDiagramId: Int,
    val sourceDiagramType: String,
    val entries: List<CopiedElementEntry>,
    val internalConnectors: List<EaConnector>,
) {
    val isEmpty: Boolean
        get() = entries.isEmpty()

    val boundingLeft: Int
        get() = entries.minOfOrNull { it.placement.rectLeft } ?: 0

    val boundingTop: Int
        get() = entries.minOfOrNull { it.placement.rectTop } ?: 0
}

sealed interface PastePreparationResult {
    data object EmptyClipboard : PastePreparationResult
    data object NoCompatibleElements : PastePreparationResult
    data object AllElementsAlreadyOnDiagram : PastePreparationResult
    data class Ready(
        val command: PasteDiagramElementsCommand,
        val skippedIncompatibleCount: Int,
        val skippedAlreadyPlacedCount: Int,
    ) : PastePreparationResult
}

/**
 * Atomic, idempotent [DiagramCommand] executing and undoing either [PasteMode.AsNew] or [PasteMode.AsLink].
 * Preserves assigned IDs across undo/redo cycles so subsequent commands remain consistent.
 */
class PasteDiagramElementsCommand(
    val mode: PasteMode,
    private val targetDiagramId: Int,
    private val targetPackageId: Int,
    private val entriesToPaste: List<CopiedElementEntry>,
    private val connectorsToClone: List<EaConnector>,
    private val deltaX: Int,
    private val deltaY: Int,
    private val baseSequence: Int,
) : DiagramCommand {

    override val label: String = when (mode) {
        PasteMode.AsNew -> "Paste Elements as New"
        PasteMode.AsLink -> "Paste Elements as Link"
    }

    private var executedOnce = false
    private val savedElements = mutableListOf<EaElement>()
    private val savedAttributes = mutableListOf<EaAttribute>()
    private val savedOperations = mutableListOf<EaOperation>()
    private val savedTaggedValues = mutableListOf<EaTaggedValue>()
    private val savedPlacements = mutableListOf<EaDiagramObject>()
    private val savedConnectors = mutableListOf<EaConnector>()

    val pastedObjectIds: Set<Int>
        get() = savedPlacements.map { it.objectId }.toSet()

    val pastedCount: Int
        get() = savedPlacements.size

    override fun execute(repo: ModelRepository) {
        if (executedOnce) {
            redoExisting(repo)
            return
        }
        executedOnce = true
        when (mode) {
            PasteMode.AsLink -> executeFirstAsLink(repo)
            PasteMode.AsNew -> executeFirstAsNew(repo)
        }
    }

    private fun executeFirstAsLink(repo: ModelRepository) {
        repo.runInTransaction {
            entriesToPaste.forEachIndexed { index, entry ->
                // Guard against element deleted from repository since copy
                if (repo.getElement(entry.element.objectId) == null) return@forEachIndexed
                val pl = entry.placement
                val isContainer = entry.element.objectType in CONTAINER_TYPES
                val savedPl = repo.saveDiagramObject(
                    EaDiagramObject(
                        diagramId = targetDiagramId,
                        objectId = entry.element.objectId,
                        rectLeft = pl.rectLeft + deltaX,
                        rectTop = pl.rectTop + deltaY,
                        rectRight = pl.rectRight + deltaX,
                        rectBottom = pl.rectBottom + deltaY,
                        sequence = if (isContainer) 0 else baseSequence + index + 1,
                        objectStyle = pl.objectStyle,
                    ),
                )
                savedPlacements += savedPl
            }
        }
    }

    private fun executeFirstAsNew(repo: ModelRepository) {
        repo.runInTransaction {
            val existingNamesInPkg = repo.getElementsByPackage(targetPackageId)
                .map { it.name.lowercase() }
                .toMutableSet()
            val oldToNewObjectId = HashMap<Int, Int>(entriesToPaste.size)

            entriesToPaste.forEachIndexed { index, entry ->
                val srcEl = entry.element
                val clonedName = allocateClonedName(srcEl, existingNamesInPkg)
                if (shouldDisambiguateName(srcEl.objectType)) {
                    existingNamesInPkg += clonedName.lowercase()
                }
                val savedEl = repo.saveElement(
                    srcEl.copy(
                        objectId = 0,
                        packageId = targetPackageId,
                        eaGuid = "",
                        name = clonedName,
                        // Do not copy composite child-diagram pointer (`classifier` when pointing to a sub-diagram)
                        tpos = srcEl.tpos,
                    ),
                )
                savedElements += savedEl
                oldToNewObjectId[srcEl.objectId] = savedEl.objectId

                entry.attributes.forEach { attr ->
                    savedAttributes += repo.saveAttribute(
                        attr.copy(
                            id = 0,
                            objectId = savedEl.objectId,
                            eaGuid = "",
                        ),
                    )
                }

                entry.operations.forEach { op ->
                    val savedOp = repo.saveOperation(
                        op.copy(
                            operationId = 0,
                            objectId = savedEl.objectId,
                            eaGuid = "",
                            params = emptyList(),
                        ),
                    )
                    val clonedParams = op.params.map { param ->
                        repo.saveOperationParam(
                            param.copy(
                                operationId = savedOp.operationId,
                                eaGuid = "",
                            ),
                        )
                    }
                    savedOperations += savedOp.copy(params = clonedParams)
                }

                entry.taggedValues.forEach { tv ->
                    savedTaggedValues += repo.saveTaggedValue(
                        tv.copy(
                            propertyId = 0,
                            objectId = savedEl.objectId,
                            eaGuid = "",
                        ),
                    )
                }

                val pl = entry.placement
                val isContainer = savedEl.objectType in CONTAINER_TYPES
                savedPlacements += repo.saveDiagramObject(
                    EaDiagramObject(
                        diagramId = targetDiagramId,
                        objectId = savedEl.objectId,
                        rectLeft = pl.rectLeft + deltaX,
                        rectTop = pl.rectTop + deltaY,
                        rectRight = pl.rectRight + deltaX,
                        rectBottom = pl.rectBottom + deltaY,
                        sequence = if (isContainer) 0 else baseSequence + index + 1,
                        objectStyle = pl.objectStyle,
                    ),
                )
            }

            connectorsToClone.forEach { conn ->
                val newStart = oldToNewObjectId[conn.startObjectId] ?: return@forEach
                val newEnd = oldToNewObjectId[conn.endObjectId] ?: return@forEach
                val shiftedStyleEx = translateConnectorWaypoints(conn.styleEx, deltaX, deltaY)
                savedConnectors += repo.saveConnector(
                    conn.copy(
                        connectorId = 0,
                        startObjectId = newStart,
                        endObjectId = newEnd,
                        diagramId = targetDiagramId,
                        styleEx = shiftedStyleEx,
                        eaGuid = "",
                    ),
                )
            }
        }
    }

    private fun redoExisting(repo: ModelRepository) {
        repo.runInTransaction {
            if (mode == PasteMode.AsNew) {
                savedElements.forEach { repo.saveElement(it) }
                savedAttributes.forEach { repo.saveAttribute(it) }
                savedOperations.forEach { op ->
                    repo.saveOperation(op.copy(params = emptyList()))
                    op.params.forEach { repo.saveOperationParam(it) }
                }
                savedTaggedValues.forEach { repo.saveTaggedValue(it) }
            }
            savedPlacements.forEach { pl ->
                if (repo.getElement(pl.objectId) != null) {
                    repo.saveDiagramObject(pl)
                }
            }
            if (mode == PasteMode.AsNew) {
                savedConnectors.forEach { repo.saveConnector(it) }
            }
        }
    }

    override fun undo(repo: ModelRepository) {
        repo.runInTransaction {
            if (mode == PasteMode.AsNew) {
                savedConnectors.forEach { repo.deleteConnector(it.connectorId) }
            }
            savedPlacements.forEach { repo.deleteDiagramObject(it.instanceId) }
            if (mode == PasteMode.AsNew) {
                savedTaggedValues.forEach { repo.deleteTaggedValue(it.propertyId) }
                savedOperations.forEach { repo.deleteOperation(it.operationId) }
                savedAttributes.forEach { repo.deleteAttribute(it.id) }
                savedElements.forEach { repo.deleteElement(it.objectId) }
            }
        }
    }

    private fun shouldDisambiguateName(objectType: String): Boolean =
        objectType !in NON_DISAMBIGUATED_OBJECT_TYPES

    private fun allocateClonedName(srcEl: EaElement, existingLowerNames: Set<String>): String {
        val base = srcEl.name.trim()
        if (base.isEmpty() || !shouldDisambiguateName(srcEl.objectType)) return srcEl.name
        if (base.lowercase() !in existingLowerNames) return base
        val stem = base.replace(COPY_SUFFIX_REGEX, "")
        var idx = 1
        while (true) {
            val suffix = if (idx == 1) "Copy" else "Copy$idx"
            val candidate = "${stem}_$suffix"
            if (candidate.lowercase() !in existingLowerNames) {
                return candidate
            }
            idx++
        }
    }

    private fun translateConnectorWaypoints(styleEx: String, dx: Int, dy: Int): String {
        if (styleEx.isBlank() || (dx == 0 && dy == 0)) return styleEx
        val pts = ConnectorWaypointCodec.decodeWaypoints(styleEx)
        if (pts.isEmpty()) return styleEx
        val shifted = pts.map { Offset(it.x + dx.toFloat(), it.y + dy.toFloat()) }
        return ConnectorWaypointCodec.encodeWaypoints(styleEx, shifted)
    }

    companion object {
        private val CONTAINER_TYPES = setOf("Boundary", "Swimlane", "Fragment", "ActivityPartition")
        private val NON_DISAMBIGUATED_OBJECT_TYPES = setOf(
            ChenErGeometry.OBJ_CHEN_ATTRIBUTE,
            ChenErGeometry.OBJ_CHEN_RELATIONSHIP,
            ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
            "Note",
            "Decision",
            "ForkJoin",
            "StateNode",
        )
        private val COPY_SUFFIX_REGEX = Regex("_Copy\\d*$", RegexOption.IGNORE_CASE)
    }
}

/**
 * Pure domain service capturing selected diagram elements into an immutable [DiagramClipboardPayload]
 * and preparing metamodel-validated [PasteDiagramElementsCommand] instances.
 */
object DiagramClipboardService {

    private const val CASCADE_STEP_PX = 28

    fun captureSelection(
        repo: ModelRepository,
        sourceDiagram: EaDiagram,
        snapshot: DiagramRenderSnapshot,
        selectedObjectIds: Set<Int>,
    ): DiagramClipboardPayload? {
        if (selectedObjectIds.isEmpty()) return null

        // Automatically include attached Chen ER antenna pins when copying ChenEntity / ChenRelationship
        val expandedIds = LinkedHashSet<Int>(selectedObjectIds)
        val attachedPinIds = ChenErGeometry.collectAttachedAttributeIds(
            parentObjectIds = selectedObjectIds,
            connectors = snapshot.connectors,
            elementsById = snapshot.elementsById,
        )
        expandedIds.addAll(attachedPinIds)

        val placementsByObjectId = snapshot.diagramObjects.associateBy { it.objectId }
        val entries = expandedIds.mapNotNull { objId ->
            val placement = placementsByObjectId[objId] ?: return@mapNotNull null
            val element = snapshot.elementsById[objId] ?: repo.getElement(objId) ?: return@mapNotNull null
            val attrs = snapshot.attributesByObjectId[objId] ?: repo.getAttributes(objId)
            val ops = snapshot.operationsByObjectId[objId] ?: repo.getOperations(objId)
            val tags = repo.getTaggedValues(objId)
            CopiedElementEntry(
                element = element,
                placement = placement,
                attributes = attrs,
                operations = ops,
                taggedValues = tags,
            )
        }
        if (entries.isEmpty()) return null

        val copiedIdSet = entries.map { it.element.objectId }.toSet()
        val internalConnectors = snapshot.connectors.filter { conn ->
            conn.startObjectId in copiedIdSet && conn.endObjectId in copiedIdSet
        }

        return DiagramClipboardPayload(
            sourceDiagramId = sourceDiagram.diagramId,
            sourceDiagramType = sourceDiagram.diagramType,
            entries = entries,
            internalConnectors = internalConnectors,
        )
    }

    fun preparePaste(
        payload: DiagramClipboardPayload?,
        targetDiagram: EaDiagram,
        targetSnapshot: DiagramRenderSnapshot,
        mode: PasteMode,
        pasteStep: Int = 1,
        targetWorldOrigin: Offset? = null,
    ): PastePreparationResult {
        if (payload == null || payload.isEmpty) {
            return PastePreparationResult.EmptyClipboard
        }

        val compatibleEntries = payload.entries.filter { entry ->
            UmlToolboxCatalog.isObjectTypeAllowedInDiagram(targetDiagram.diagramType, entry.element.objectType)
        }
        val skippedIncompatible = payload.entries.size - compatibleEntries.size
        if (compatibleEntries.isEmpty()) {
            return PastePreparationResult.NoCompatibleElements
        }

        val existingIdsOnTarget = targetSnapshot.diagramObjects.map { it.objectId }.toSet()
        val finalEntries = when (mode) {
            PasteMode.AsNew -> compatibleEntries
            PasteMode.AsLink -> compatibleEntries.filter { it.element.objectId !in existingIdsOnTarget }
        }
        val skippedAlreadyPlaced = compatibleEntries.size - finalEntries.size
        if (finalEntries.isEmpty()) {
            return PastePreparationResult.AllElementsAlreadyOnDiagram
        }

        val minLeft = finalEntries.minOf { it.placement.rectLeft }
        val minTop = finalEntries.minOf { it.placement.rectTop }
        val step = pasteStep.coerceAtLeast(1)
        val (deltaX, deltaY) = if (targetWorldOrigin != null) {
            (targetWorldOrigin.x.roundToInt() - minLeft) to (targetWorldOrigin.y.roundToInt() - minTop)
        } else if (mode == PasteMode.AsLink && payload.sourceDiagramId != targetDiagram.diagramId && step == 1) {
            // Keep original coordinates on first Paste-as-Link onto a clean target diagram unless colliding
            val hasCoordCollision = finalEntries.any { entry ->
                targetSnapshot.diagramObjects.any { existing ->
                    existing.rectLeft == entry.placement.rectLeft && existing.rectTop == entry.placement.rectTop
                }
            }
            if (hasCoordCollision) CASCADE_STEP_PX to CASCADE_STEP_PX else 0 to 0
        } else {
            (CASCADE_STEP_PX * step) to (CASCADE_STEP_PX * step)
        }

        val finalOldIds = finalEntries.map { it.element.objectId }.toSet()
        val connectorsToClone = if (mode == PasteMode.AsNew) {
            payload.internalConnectors.filter {
                it.startObjectId in finalOldIds && it.endObjectId in finalOldIds
            }
        } else {
            emptyList()
        }

        val maxSeq = (targetSnapshot.diagramObjects.maxOfOrNull { it.sequence } ?: 0)
            .coerceAtLeast(targetSnapshot.diagramObjects.size)

        val command = PasteDiagramElementsCommand(
            mode = mode,
            targetDiagramId = targetDiagram.diagramId,
            targetPackageId = targetDiagram.packageId,
            entriesToPaste = finalEntries,
            connectorsToClone = connectorsToClone,
            deltaX = deltaX,
            deltaY = deltaY,
            baseSequence = maxSeq,
        )
        return PastePreparationResult.Ready(
            command = command,
            skippedIncompatibleCount = skippedIncompatible,
            skippedAlreadyPlacedCount = skippedAlreadyPlaced,
        )
    }

    fun prepareDuplicate(
        repo: ModelRepository,
        diagram: EaDiagram,
        snapshot: DiagramRenderSnapshot,
        selectedObjectIds: Set<Int>,
    ): PastePreparationResult {
        val captured = captureSelection(repo, diagram, snapshot, selectedObjectIds)
            ?: return PastePreparationResult.EmptyClipboard
        return preparePaste(
            payload = captured,
            targetDiagram = diagram,
            targetSnapshot = snapshot,
            mode = PasteMode.AsNew,
            pasteStep = 1,
            targetWorldOrigin = null,
        )
    }
}
