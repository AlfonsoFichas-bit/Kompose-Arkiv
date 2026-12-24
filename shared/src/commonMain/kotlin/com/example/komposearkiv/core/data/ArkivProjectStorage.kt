package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.EaPackage

data class OpenedArkProject(
    val repository: ModelRepository,
    val initialDiagramId: Int,
    val projectLabel: String,
    val projectPath: String = "",
    val initialPackages: List<EaPackage> = emptyList(),
)

data class ArkProjectSummary(
    val name: String,
    val path: String,
    val sizeKb: Long,
    val modifiedLabel: String,
)

expect object ArkivProjectStorage {
    fun userHomeDirectoryPath(): String
    fun defaultProjectsDirectoryPath(): String
    fun resolveExistingBrowseDirectoryPath(candidatePath: String = ""): String
    fun pickProjectDirectory(initialDirectoryPath: String = ""): String?
    fun previewTargetProjectFilePath(projectFileName: String, directoryPath: String = ""): String
    fun openDefaultProject(): OpenedArkProject
    suspend fun openDefaultProjectAsync(): OpenedArkProject
    fun pickAndOpenProject(): OpenedArkProject?
    suspend fun pickAndOpenProjectAsync(initialDirectoryPath: String = ""): OpenedArkProject?
    fun openProjectAtPath(path: String): OpenedArkProject?
    suspend fun openProjectAtPathAsync(path: String): OpenedArkProject?
    fun createNewProject(
        projectFileName: String,
        seedSampleModel: Boolean = true,
        targetDirectoryPath: String = "",
    ): OpenedArkProject
    suspend fun createNewProjectAsync(
        projectFileName: String,
        seedSampleModel: Boolean = true,
        targetDirectoryPath: String = "",
    ): OpenedArkProject
    fun saveActiveProject(project: OpenedArkProject?): String?
    fun pickAndSaveProjectCopy(current: ModelRepository): String?
    suspend fun pickAndSaveProjectCopyAsync(current: ModelRepository, initialDirectoryPath: String = ""): String?
    fun listAvailableProjects(preferredDirectoryPath: String = ""): List<ArkProjectSummary>
    suspend fun listAvailableProjectsAsync(preferredDirectoryPath: String = ""): List<ArkProjectSummary>
    fun suggestUniqueProjectName(baseName: String = "proyecto-uml", directoryPath: String = ""): String
    fun closeProject(project: OpenedArkProject?)
    suspend fun closeProjectAsync(project: OpenedArkProject?, flushBeforeClose: Boolean = false)
}
