package com.example.komposearkiv.diagram.canvas

import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Undo/Redo Command abstraction operating over [ModelRepository] for diagram edits.
 */
interface DiagramCommand {
    val label: String
    fun execute(repo: ModelRepository)
    fun undo(repo: ModelRepository)
}

class DiagramCommandManager(private val maxHistory: Int = 100) {
    private val undoStack = ArrayDeque<DiagramCommand>()
    private val redoStack = ArrayDeque<DiagramCommand>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun execute(command: DiagramCommand, repo: ModelRepository) {
        command.execute(repo)
        undoStack.addLast(command)
        if (undoStack.size > maxHistory) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(repo: ModelRepository): Boolean {
        val cmd = undoStack.removeLastOrNull() ?: return false
        cmd.undo(repo)
        redoStack.addLast(cmd)
        return true
    }

    fun redo(repo: ModelRepository): Boolean {
        val cmd = redoStack.removeLastOrNull() ?: return false
        cmd.execute(repo)
        undoStack.addLast(cmd)
        return true
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}

class AddElementToDiagramCommand(
    private val diagramId: Int,
    private val initialElement: EaElement,
    private val initialPlacement: EaDiagramObject,
) : DiagramCommand {
    override val label: String = "Add ${initialElement.objectType}"
    private var savedElement: EaElement? = null
    private var savedPlacement: EaDiagramObject? = null

    val createdElementId: Int?
        get() = savedElement?.objectId

    override fun execute(repo: ModelRepository) {
        repo.runInTransaction {
            val el = savedElement?.let { repo.saveElement(it) } ?: repo.saveElement(initialElement).also { savedElement = it }
            val placement = savedPlacement?.let { repo.saveDiagramObject(it) }
                ?: repo.saveDiagramObject(initialPlacement.copy(diagramId = diagramId, objectId = el.objectId)).also {
                    savedPlacement = it
                }
            savedPlacement = placement
        }
    }

    override fun undo(repo: ModelRepository) {
        repo.runInTransaction {
            savedPlacement?.let { repo.deleteDiagramObject(it.instanceId) }
            savedElement?.let { repo.deleteElement(it.objectId) }
        }
    }
}

class PlaceExistingElementCommand(
    private val initialPlacement: EaDiagramObject,
) : DiagramCommand {
    override val label: String = "Place Element on Diagram"
    private var savedPlacement: EaDiagramObject? = null

    override fun execute(repo: ModelRepository) {
        savedPlacement = savedPlacement?.let { repo.saveDiagramObject(it) }
            ?: repo.saveDiagramObject(initialPlacement)
    }

    override fun undo(repo: ModelRepository) {
        savedPlacement?.let { repo.deleteDiagramObject(it.instanceId) }
    }
}

class MoveDiagramObjectsCommand(
    private val before: List<EaDiagramObject>,
    private val after: List<EaDiagramObject>,
) : DiagramCommand {
    override val label: String = "Move Element"

    override fun execute(repo: ModelRepository) {
        repo.runInTransaction {
            after.forEach { repo.saveDiagramObject(it) }
        }
    }

    override fun undo(repo: ModelRepository) {
        repo.runInTransaction {
            before.forEach { repo.saveDiagramObject(it) }
        }
    }
}

class UpdateElementsStyleCommand(
    private val before: List<EaElement>,
    private val after: List<EaElement>,
    override val label: String = "Update Style",
) : DiagramCommand {
    override fun execute(repo: ModelRepository) {
        repo.runInTransaction {
            after.forEach { repo.saveElement(it) }
        }
    }

    override fun undo(repo: ModelRepository) {
        repo.runInTransaction {
            before.forEach { repo.saveElement(it) }
        }
    }
}

class RenameElementCommand(
    private val objectId: Int,
    private val oldName: String,
    private val newName: String,
) : DiagramCommand {
    override val label: String = "Rename Element"

    override fun execute(repo: ModelRepository) {
        repo.getElement(objectId)?.let { repo.saveElement(it.copy(name = newName)) }
    }

    override fun undo(repo: ModelRepository) {
        repo.getElement(objectId)?.let { repo.saveElement(it.copy(name = oldName)) }
    }
}

class RenameConnectorCommand(
    private val connectorId: Int,
    private val oldName: String,
    private val newName: String,
) : DiagramCommand {
    override val label: String = "Rename Connector"

    override fun execute(repo: ModelRepository) {
        repo.getConnector(connectorId)?.let { repo.saveConnector(it.copy(name = newName)) }
    }

    override fun undo(repo: ModelRepository) {
        repo.getConnector(connectorId)?.let { repo.saveConnector(it.copy(name = oldName)) }
    }
}

class UpdateConnectorCommand(
    private val before: EaConnector,
    private val after: EaConnector,
    override val label: String = "Update Connector",
) : DiagramCommand {
    override fun execute(repo: ModelRepository) {
        repo.saveConnector(after)
    }

    override fun undo(repo: ModelRepository) {
        repo.saveConnector(before)
    }
}

class AddConnectorCommand(
    private val initialConnector: EaConnector,
) : DiagramCommand {
    override val label: String = "Add ${initialConnector.connectorType}"
    private var savedConnector: EaConnector? = null

    override fun execute(repo: ModelRepository) {
        savedConnector = savedConnector?.let { repo.saveConnector(it) } ?: repo.saveConnector(initialConnector)
    }

    override fun undo(repo: ModelRepository) {
        savedConnector?.let { repo.deleteConnector(it.connectorId) }
    }
}

class DeleteDiagramObjectCommand(
    private val placement: EaDiagramObject,
) : DiagramCommand {
    override val label: String = "Remove from Diagram"

    override fun execute(repo: ModelRepository) {
        repo.deleteDiagramObject(placement.instanceId)
    }

    override fun undo(repo: ModelRepository) {
        repo.saveDiagramObject(placement)
    }
}

class DeleteConnectorCommand(
    private val connector: EaConnector,
) : DiagramCommand {
    override val label: String = "Delete Connector"

    override fun execute(repo: ModelRepository) {
        repo.deleteConnector(connector.connectorId)
    }

    override fun undo(repo: ModelRepository) {
        repo.saveConnector(connector)
    }
}

class ChangeZOrderCommand(
    private val before: List<EaDiagramObject>,
    private val after: List<EaDiagramObject>,
    override val label: String = "Change Z-Order",
) : DiagramCommand {
    override fun execute(repo: ModelRepository) {
        repo.runInTransaction {
            after.forEach { repo.saveDiagramObject(it) }
        }
    }

    override fun undo(repo: ModelRepository) {
        repo.runInTransaction {
            before.forEach { repo.saveDiagramObject(it) }
        }
    }
}

class ReverseConnectorCommand(
    private val before: EaConnector,
) : DiagramCommand {
    override val label: String = "Reverse Connector"

    val reversedConnector: EaConnector = run {
        val manualPts = ConnectorWaypointCodec.decodeWaypoints(before.styleEx)
        val reversedStyleEx = if (manualPts.isNotEmpty()) {
            ConnectorWaypointCodec.encodeWaypoints(before.styleEx, manualPts.reversed())
        } else {
            before.styleEx
        }
        before.copy(
            startObjectId = before.endObjectId,
            endObjectId = before.startObjectId,
            sourceCard = before.destCard,
            destCard = before.sourceCard,
            sourceRole = before.destRole,
            destRole = before.sourceRole,
            sourceIsNavigable = before.destIsNavigable,
            destIsNavigable = before.sourceIsNavigable,
            sourceIsAggregate = before.destIsAggregate,
            destIsAggregate = before.sourceIsAggregate,
            styleEx = reversedStyleEx,
        )
    }

    override fun execute(repo: ModelRepository) {
        repo.saveConnector(reversedConnector)
    }

    override fun undo(repo: ModelRepository) {
        repo.saveConnector(before)
    }
}

enum class DiagramAlignmentAction {
    AlignLeft,
    AlignCenterHorizontal,
    AlignRight,
    AlignTop,
    AlignMiddleVertical,
    AlignBottom,
    DistributeHorizontally,
    DistributeVertically,
    MatchWidth,
    MatchHeight,
    MatchBothSizes,
}

/**
 * Alignment, distribution, and sizing operations matching Enterprise Architect's Layout ribbon.
 */
object DiagramAlignmentHelper {
    fun apply(objects: List<EaDiagramObject>, action: DiagramAlignmentAction): List<EaDiagramObject> {
        if (objects.size < 2) return objects
        return when (action) {
            DiagramAlignmentAction.AlignLeft -> {
                val targetLeft = objects.minOf { it.rectLeft }
                objects.map { obj ->
                    val w = obj.rectRight - obj.rectLeft
                    obj.copy(rectLeft = targetLeft, rectRight = targetLeft + w)
                }
            }
            DiagramAlignmentAction.AlignRight -> {
                val targetRight = objects.maxOf { it.rectRight }
                objects.map { obj ->
                    val w = obj.rectRight - obj.rectLeft
                    obj.copy(rectLeft = targetRight - w, rectRight = targetRight)
                }
            }
            DiagramAlignmentAction.AlignCenterHorizontal -> {
                val avgCx = objects.map { (it.rectLeft + it.rectRight) * 0.5f }.average().roundToInt()
                objects.map { obj ->
                    val w = obj.rectRight - obj.rectLeft
                    val newLeft = avgCx - w / 2
                    obj.copy(rectLeft = newLeft, rectRight = newLeft + w)
                }
            }
            DiagramAlignmentAction.AlignTop -> {
                val targetTop = objects.minOf { it.rectTop }
                objects.map { obj ->
                    val h = obj.rectBottom - obj.rectTop
                    obj.copy(rectTop = targetTop, rectBottom = targetTop + h)
                }
            }
            DiagramAlignmentAction.AlignBottom -> {
                val targetBottom = objects.maxOf { it.rectBottom }
                objects.map { obj ->
                    val h = obj.rectBottom - obj.rectTop
                    obj.copy(rectTop = targetBottom - h, rectBottom = targetBottom)
                }
            }
            DiagramAlignmentAction.AlignMiddleVertical -> {
                val avgCy = objects.map { (it.rectTop + it.rectBottom) * 0.5f }.average().roundToInt()
                objects.map { obj ->
                    val h = obj.rectBottom - obj.rectTop
                    val newTop = avgCy - h / 2
                    obj.copy(rectTop = newTop, rectBottom = newTop + h)
                }
            }
            DiagramAlignmentAction.DistributeHorizontally -> {
                if (objects.size < 3) return objects
                val sorted = objects.sortedBy { it.rectLeft }
                val minLeft = sorted.first().rectLeft
                val maxRight = sorted.last().rectRight
                val totalWidths = sorted.sumOf { it.rectRight - it.rectLeft }
                val gap = ((maxRight - minLeft - totalWidths).toFloat() / (sorted.size - 1)).roundToInt()
                var cursor = minLeft
                val byId = HashMap<Int, EaDiagramObject>(sorted.size)
                for (obj in sorted) {
                    val w = obj.rectRight - obj.rectLeft
                    byId[obj.instanceId] = obj.copy(rectLeft = cursor, rectRight = cursor + w)
                    cursor += w + gap
                }
                objects.map { byId[it.instanceId] ?: it }
            }
            DiagramAlignmentAction.DistributeVertically -> {
                if (objects.size < 3) return objects
                val sorted = objects.sortedBy { it.rectTop }
                val minTop = sorted.first().rectTop
                val maxBottom = sorted.last().rectBottom
                val totalHeights = sorted.sumOf { it.rectBottom - it.rectTop }
                val gap = ((maxBottom - minTop - totalHeights).toFloat() / (sorted.size - 1)).roundToInt()
                var cursor = minTop
                val byId = HashMap<Int, EaDiagramObject>(sorted.size)
                for (obj in sorted) {
                    val h = obj.rectBottom - obj.rectTop
                    byId[obj.instanceId] = obj.copy(rectTop = cursor, rectBottom = cursor + h)
                    cursor += h + gap
                }
                objects.map { byId[it.instanceId] ?: it }
            }
            DiagramAlignmentAction.MatchWidth -> {
                val w = max(60, objects.first().let { it.rectRight - it.rectLeft })
                objects.map { it.copy(rectRight = it.rectLeft + w) }
            }
            DiagramAlignmentAction.MatchHeight -> {
                val h = max(40, objects.first().let { it.rectBottom - it.rectTop })
                objects.map { it.copy(rectBottom = it.rectTop + h) }
            }
            DiagramAlignmentAction.MatchBothSizes -> {
                val w = max(60, objects.first().let { it.rectRight - it.rectLeft })
                val h = max(40, objects.first().let { it.rectBottom - it.rectTop })
                objects.map { it.copy(rectRight = it.rectLeft + w, rectBottom = it.rectTop + h) }
            }
        }
    }
}
