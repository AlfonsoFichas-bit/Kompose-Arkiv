package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.chen.ChenErGeometry

data class ElementDiagramUsage(
    val diagram: EaDiagram,
    val packagePath: String,
    val placement: EaDiagramObject,
)

/**
 * Repository navigation & cross-diagram traceability service supporting:
 * 1. **Find in All Diagrams (`Ctrl+U`)**: Locates every diagram where an [EaElement] is placed.
 * 2. **Composite Elements & Child Sub-Diagrams**: Links architectural elements to child sub-diagrams
 *    via `EaDiagram.parentId == EaElement.objectId` (mirroring Enterprise Architect's `t_diagram.ParentID`).
 */
object ModelNavigationService {

    private val NON_COMPOSITE_OBJECT_TYPES = setOf(
        ChenErGeometry.OBJ_CHEN_ATTRIBUTE,
        ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
        "Note",
        "Comment",
        "Constraint",
        "InitialState",
        "FinalState",
        "FlowFinal",
        "StateNode",
        "Decision",
        "ForkJoin",
        "Port",
        "ProvidedInterface",
        "RequiredInterface",
    )

    fun isCompositeCapable(objectType: String): Boolean =
        objectType.isNotBlank() && objectType !in NON_COMPOSITE_OBJECT_TYPES

    /**
     * O(D) lookup of all element IDs that currently own a linked composite child diagram (`parentId > 0`).
     */
    fun computeCompositeElementIds(allDiagrams: List<EaDiagram>): Set<Int> {
        if (allDiagrams.isEmpty()) return emptySet()
        val result = HashSet<Int>()
        for (diag in allDiagrams) {
            if (diag.parentId > 0) {
                result.add(diag.parentId)
            }
        }
        return result
    }

    fun findCompositeChildDiagram(
        repo: ModelRepository,
        objectId: Int,
        allDiagrams: List<EaDiagram> = repo.getAllDiagrams(),
    ): EaDiagram? {
        if (objectId <= 0) return null
        return allDiagrams.firstOrNull { it.parentId == objectId }
    }

    fun defaultChildDiagramTypeFor(
        element: EaElement,
        hostDiagramType: String? = null,
    ): String = when (element.objectType) {
        "Component" -> "Component"
        "Node", "Device", "Artifact", "ExecutionEnvironment" -> "Deployment"
        "State" -> "Statechart"
        "Activity", "Action", "UseCase" -> "Activity"
        "Requirement" -> "Requirements"
        "Table", "Database" -> "Data Modeling"
        ChenErGeometry.OBJ_CHEN_ENTITY, ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> ChenErGeometry.CHEN_DIAGRAM_TYPE
        "Package" -> hostDiagramType ?: "Package"
        else -> hostDiagramType ?: "Logical"
    }

    /**
     * Creates (or returns if already linked) a child sub-diagram owned by [element].
     */
    fun createCompositeChildDiagram(
        repo: ModelRepository,
        element: EaElement,
        hostDiagramType: String? = null,
        customName: String? = null,
        defaultStyleEx: String = "",
    ): EaDiagram {
        val existing = findCompositeChildDiagram(repo, element.objectId)
        if (existing != null) return existing

        val childType = defaultChildDiagramTypeFor(element, hostDiagramType)
        val baseTitle = customName?.trim()?.takeIf { it.isNotEmpty() }
            ?: element.name.trim().ifEmpty { element.objectType }

        return repo.saveDiagram(
            EaDiagram(
                packageId = element.packageId,
                parentId = element.objectId,
                name = baseTitle,
                diagramType = childType,
                styleEx = defaultStyleEx,
            ),
        )
    }

    /**
     * Detaches any child sub-diagram from [elementObjectId] without deleting the diagram from the repository.
     */
    fun unlinkCompositeChildDiagram(
        repo: ModelRepository,
        elementObjectId: Int,
    ): Boolean {
        if (elementObjectId <= 0) return false
        val linked = repo.getAllDiagrams().filter { it.parentId == elementObjectId }
        if (linked.isEmpty()) return false
        repo.runInTransaction {
            linked.forEach { diag ->
                repo.saveDiagram(diag.copy(parentId = 0))
            }
        }
        return true
    }

    /**
     * Finds every diagram in [repo] containing a placement for [objectId], ordered by package path and diagram name.
     */
    fun findDiagramsContainingElement(
        repo: ModelRepository,
        objectId: Int,
    ): List<ElementDiagramUsage> {
        if (objectId <= 0) return emptyList()
        val allDiagrams = repo.getAllDiagrams()
        if (allDiagrams.isEmpty()) return emptyList()
        val pkgById = repo.getAllPackages().associateBy { it.packageId }

        val usages = ArrayList<ElementDiagramUsage>()
        for (diag in allDiagrams) {
            val placement = repo.getDiagramObjects(diag.diagramId).firstOrNull { it.objectId == objectId }
            if (placement != null) {
                usages += ElementDiagramUsage(
                    diagram = diag,
                    packagePath = buildPackageBreadcrumb(diag.packageId, pkgById),
                    placement = placement,
                )
            }
        }
        return usages.sortedWith(
            compareBy<ElementDiagramUsage> { it.packagePath.lowercase() }
                .thenBy { it.diagram.name.lowercase() },
        )
    }

    private fun buildPackageBreadcrumb(
        packageId: Int,
        pkgById: Map<Int, EaPackage>,
    ): String {
        val parts = ArrayList<String>(4)
        val visited = HashSet<Int>(4)
        var cursor = packageId
        while (cursor > 0 && visited.add(cursor)) {
            val pkg = pkgById[cursor] ?: break
            parts.add(pkg.name)
            cursor = pkg.parentId
        }
        return if (parts.isEmpty()) "" else parts.asReversed().joinToString(" / ")
    }
}
