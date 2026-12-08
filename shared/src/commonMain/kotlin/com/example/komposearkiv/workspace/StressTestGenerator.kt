package com.example.komposearkiv.workspace

import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot

object StressTestGenerator {
    fun buildSnapshot(count: Int = 1000): DiagramRenderSnapshot {
        val cols = 40
        val placements = ArrayList<EaDiagramObject>(count)
        val elements = HashMap<Int, EaElement>(count)
        for (i in 0 until count) {
            val id = 10_000 + i
            val col = i % cols
            val row = i / cols
            val x = 40 + col * 210
            val y = 40 + row * 140
            placements += EaDiagramObject(
                instanceId = id,
                diagramId = -1,
                objectId = id,
                rectLeft = x,
                rectTop = y,
                rectRight = x + 170,
                rectBottom = y + 100,
                sequence = i,
            )
            elements[id] = EaElement(
                objectId = id,
                packageId = 0,
                objectType = if (i % 5 == 0) "Component" else "Class",
                name = "Node_$i",
            )
        }
        return DiagramRenderSnapshot(
            diagramObjects = placements,
            elementsById = elements,
            attributesByObjectId = emptyMap(),
            operationsByObjectId = emptyMap(),
            connectors = emptyList(),
        )
    }
}
