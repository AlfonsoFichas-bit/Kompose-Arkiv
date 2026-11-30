package com.example.komposearkiv.integrations

import com.example.komposearkiv.core.data.ModelRepository

/**
 * BPSIM discrete-event simulation & VEA execution profiling (`docs/01-overview.md`, `docs/11-clone-plan.md` Fase 8).
 */
data class BpsimStepEvent(
    val stepIndex: Int,
    val elementId: Int,
    val elementName: String,
    val objectType: String,
    val elapsedMinutes: Double,
)

data class BpsimSimulationReport(
    val tokensSimulated: Int,
    val totalElapsedMinutes: Double,
    val visitCounts: Map<Int, Int>,
    val trace: List<BpsimStepEvent>,
)

class BpsimSimulator {
    fun runSimulation(
        repo: ModelRepository,
        packageId: Int,
        tokenCount: Int = 10,
        defaultTaskMinutes: Double = 5.0,
        taskDurationsByElementId: Map<Int, Double> = emptyMap(),
    ): BpsimSimulationReport {
        val elements = repo.getElementsByPackage(packageId)
        val byId = elements.associateBy { it.objectId }
        val connectors = repo.getAllConnectors()
            .filter { it.startObjectId in byId && it.endObjectId in byId }

        val adj = mutableMapOf<Int, MutableList<Int>>()
        val inDegree = mutableMapOf<Int, Int>().withDefault { 0 }
        for (c in connectors) {
            adj.getOrPut(c.startObjectId) { mutableListOf() }.add(c.endObjectId)
            inDegree[c.endObjectId] = inDegree.getValue(c.endObjectId) + 1
        }

        val startNodes = elements.filter { inDegree.getValue(it.objectId) == 0 }
            .ifEmpty { elements.take(1) }

        val visits = linkedMapOf<Int, Int>()
        val trace = mutableListOf<BpsimStepEvent>()
        var totalTime = 0.0
        var stepIdx = 0

        for (token in 0 until tokenCount) {
            val visitedInRun = mutableSetOf<Int>()
            var currentId: Int? = startNodes[token % startNodes.size].objectId
            while (currentId != null && visitedInRun.add(currentId)) {
                val el = byId[currentId] ?: break
                val duration = taskDurationsByElementId[currentId] ?: defaultTaskMinutes
                visits[currentId] = (visits[currentId] ?: 0) + 1
                totalTime += duration
                trace += BpsimStepEvent(
                    stepIndex = stepIdx++,
                    elementId = el.objectId,
                    elementName = el.name,
                    objectType = el.objectType,
                    elapsedMinutes = duration,
                )
                val nextList = adj[currentId].orEmpty()
                currentId = if (nextList.isEmpty()) null else nextList[token % nextList.size]
            }
        }

        return BpsimSimulationReport(
            tokensSimulated = tokenCount,
            totalElapsedMinutes = totalTime,
            visitCounts = visits,
            trace = trace,
        )
    }
}

data class ProfilerSample(
    val operationName: String,
    val durationMs: Long,
    val callCount: Int,
)

class ExecutionProfiler {
    private val totals = linkedMapOf<String, Pair<Long, Int>>()

    fun record(operationName: String, durationMs: Long) {
        val prev = totals[operationName] ?: (0L to 0)
        totals[operationName] = (prev.first + durationMs) to (prev.second + 1)
    }

    fun getHotspots(): List<ProfilerSample> =
        totals.entries
            .map { (name, stats) -> ProfilerSample(name, stats.first, stats.second) }
            .sortedByDescending { it.durationMs }
}
