package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement

data class TraceabilityMatrixData(
    val rowElements: List<EaElement>,
    val colElements: List<EaElement>,
    val cells: Map<Pair<Int, Int>, List<EaConnector>>,
)

object TraceabilityMatrixBuilder {
    fun build(
        repo: ModelRepository,
        sourceTypeFilter: String? = null,
        targetTypeFilter: String? = null,
        packageIdFilter: Int? = null,
    ): TraceabilityMatrixData {
        val allElements = repo.getAllElements()
            .let { list -> if (packageIdFilter != null) list.filter { it.packageId == packageIdFilter } else list }

        val rows = allElements
            .let { list -> if (!sourceTypeFilter.isNullOrBlank()) list.filter { it.objectType == sourceTypeFilter } else list }
            .sortedBy { it.name.lowercase() }

        val cols = allElements
            .let { list -> if (!targetTypeFilter.isNullOrBlank()) list.filter { it.objectType == targetTypeFilter } else list }
            .sortedBy { it.name.lowercase() }

        val rowIds = rows.map { it.objectId }.toSet()
        val colIds = cols.map { it.objectId }.toSet()

        val cells = LinkedHashMap<Pair<Int, Int>, MutableList<EaConnector>>()
        for (conn in repo.getAllConnectors()) {
            if (conn.startObjectId in rowIds && conn.endObjectId in colIds) {
                cells.getOrPut(conn.startObjectId to conn.endObjectId) { mutableListOf() }.add(conn)
            }
        }

        return TraceabilityMatrixData(
            rowElements = rows,
            colElements = cols,
            cells = cells,
        )
    }
}
