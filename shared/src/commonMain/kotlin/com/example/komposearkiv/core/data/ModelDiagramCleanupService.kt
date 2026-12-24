package com.example.komposearkiv.core.data

import com.example.komposearkiv.diagram.chen.ChenErGeometry

data class DiagramDeletionResult(
    val diagramDeleted: Boolean,
    val deletedExclusiveObjectIds: Set<Int>,
)

/**
 * Coordinates repository-consistent diagram deletion from the Project Browser.
 *
 * Removes the target diagram, its placements/links, diagram-scoped connectors, and all
 * model elements ([com.example.komposearkiv.core.model.EaElement]) that belonged exclusively
 * to that diagram (i.e., elements not placed on any other remaining diagram in the project),
 * while preserving shared elements that remain referenced on other diagrams.
 */
object ModelDiagramCleanupService {

    fun deleteDiagramAndExclusiveComponents(
        repo: ModelRepository,
        diagramId: Int,
    ): DiagramDeletionResult {
        if (diagramId <= 0 || repo.getDiagram(diagramId) == null) {
            return DiagramDeletionResult(diagramDeleted = false, deletedExclusiveObjectIds = emptySet())
        }

        val targetObjectIds = repo.getDiagramObjects(diagramId)
            .mapTo(LinkedHashSet()) { it.objectId }
        val otherDiagrams = repo.getAllDiagrams()
            .filter { it.diagramId != diagramId }

        val sharedOnOtherDiagramsIds = HashSet<Int>()
        for (other in otherDiagrams) {
            for (placement in repo.getDiagramObjects(other.diagramId)) {
                sharedOnOtherDiagramsIds.add(placement.objectId)
            }
        }

        val exclusiveObjectIds = LinkedHashSet<Int>()
        for (objId in targetObjectIds) {
            if (objId !in sharedOnOtherDiagramsIds) {
                exclusiveObjectIds.add(objId)
            }
        }

        if (exclusiveObjectIds.isNotEmpty()) {
            collectExclusiveChildAndSatelliteElements(
                repo = repo,
                exclusiveObjectIds = exclusiveObjectIds,
                sharedOnOtherDiagramsIds = sharedOnOtherDiagramsIds,
            )
        }

        var deleted = false
        repo.runInTransaction {
            // 1. Unlink any remaining composite sub-diagrams whose parent element is being removed
            if (exclusiveObjectIds.isNotEmpty()) {
                for (other in otherDiagrams) {
                    if (other.parentId in exclusiveObjectIds) {
                        repo.saveDiagram(other.copy(parentId = 0))
                    }
                }
            }

            // 2. Delete diagram-scoped connectors (e.g., Sequence messages bound to this diagramId)
            repo.getAllConnectors()
                .filter { it.diagramId == diagramId }
                .forEach { conn -> repo.deleteConnector(conn.connectorId) }

            // 3. Delete the diagram record and its placement/link rows
            deleted = repo.deleteDiagram(diagramId)

            // 4. Delete elements exclusively owned by this diagram (cascades attributes, ops, tags & connectors)
            exclusiveObjectIds.forEach { objId ->
                repo.deleteElement(objId)
            }
        }

        return DiagramDeletionResult(
            diagramDeleted = deleted,
            deletedExclusiveObjectIds = exclusiveObjectIds,
        )
    }

    private fun collectExclusiveChildAndSatelliteElements(
        repo: ModelRepository,
        exclusiveObjectIds: MutableSet<Int>,
        sharedOnOtherDiagramsIds: Set<Int>,
    ) {
        val allElements = repo.getAllElements()
        val elementsById = allElements.associateBy { it.objectId }

        // Include nested child elements (parentId pointing to an exclusive parent) not used elsewhere
        var addedAny = true
        while (addedAny) {
            addedAny = false
            for (el in allElements) {
                if (el.parentId > 0 &&
                    el.parentId in exclusiveObjectIds &&
                    el.objectId !in exclusiveObjectIds &&
                    el.objectId !in sharedOnOtherDiagramsIds
                ) {
                    exclusiveObjectIds.add(el.objectId)
                    addedAny = true
                }
            }
        }

        // Include satellite Chen ER antenna attributes connected solely to exclusive elements
        val snapshotExclusive = exclusiveObjectIds.toList()
        for (ownerId in snapshotExclusive) {
            for (conn in repo.getConnectorsForObject(ownerId)) {
                val peerId = if (conn.startObjectId == ownerId) conn.endObjectId else conn.startObjectId
                if (peerId in exclusiveObjectIds || peerId in sharedOnOtherDiagramsIds) continue
                val peer = elementsById[peerId] ?: continue
                if (peer.objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE) {
                    val peerConns = repo.getConnectorsForObject(peerId)
                    val attachedOnlyToExclusive = peerConns.all { c ->
                        val otherEnd = if (c.startObjectId == peerId) c.endObjectId else c.startObjectId
                        otherEnd in exclusiveObjectIds
                    }
                    if (attachedOnlyToExclusive) {
                        exclusiveObjectIds.add(peerId)
                    }
                }
            }
        }
    }
}
