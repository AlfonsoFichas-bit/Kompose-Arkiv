package com.example.komposearkiv.core.data

data class OpenedArkProject(
    val repository: ModelRepository,
    val initialDiagramId: Int,
    val projectLabel: String,
)

expect object ArkivProjectStorage {
    fun openDefaultProject(): OpenedArkProject
    fun pickAndOpenProject(): OpenedArkProject?
    fun pickAndSaveProjectCopy(current: ModelRepository): String?
}
