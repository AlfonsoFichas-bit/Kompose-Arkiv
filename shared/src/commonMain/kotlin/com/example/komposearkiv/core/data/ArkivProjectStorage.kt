package com.example.komposearkiv.core.data

data class OpenedArkProject(
    val repository: ModelRepository,
    val initialDiagramId: Int,
    val projectLabel: String,
    val projectPath: String = "",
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
    fun pickAndOpenProject(): OpenedArkProject?
    suspend fun pickAndOpenProjectAsync(initialDirectoryPath: String = ""): OpenedArkProject?
    fun openProjectAtPath(path: String): OpenedArkProject?
    fun createNewProject(
        projectFileName: String,
        seedSampleModel: Boolean = true,
        targetDirectoryPath: String = "",
    ): OpenedArkProject
    fun saveActiveProject(project: OpenedArkProject?): String?
    fun pickAndSaveProjectCopy(current: ModelRepository): String?
    suspend fun pickAndSaveProjectCopyAsync(current: ModelRepository, initialDirectoryPath: String = ""): String?
    fun listAvailableProjects(): List<ArkProjectSummary>
    fun suggestUniqueProjectName(baseName: String = "proyecto-uml", directoryPath: String = ""): String
    fun closeProject(project: OpenedArkProject?)
}
