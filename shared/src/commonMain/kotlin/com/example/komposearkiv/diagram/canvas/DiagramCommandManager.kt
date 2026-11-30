package com.example.komposearkiv.diagram.canvas

import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement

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

    override fun execute(repo: ModelRepository) {
        val el = savedElement?.let { repo.saveElement(it) } ?: repo.saveElement(initialElement).also { savedElement = it }
        val placement = savedPlacement?.let { repo.saveDiagramObject(it) }
            ?: repo.saveDiagramObject(initialPlacement.copy(diagramId = diagramId, objectId = el.objectId)).also {
                savedPlacement = it
            }
        savedPlacement = placement
    }

    override fun undo(repo: ModelRepository) {
        savedPlacement?.let { repo.deleteDiagramObject(it.instanceId) }
        savedElement?.let { repo.deleteElement(it.objectId) }
    }
}

class MoveDiagramObjectsCommand(
    private val before: List<EaDiagramObject>,
    private val after: List<EaDiagramObject>,
) : DiagramCommand {
    override val label: String = "Move Element"

    override fun execute(repo: ModelRepository) {
        after.forEach { repo.saveDiagramObject(it) }
    }

    override fun undo(repo: ModelRepository) {
        before.forEach { repo.saveDiagramObject(it) }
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
