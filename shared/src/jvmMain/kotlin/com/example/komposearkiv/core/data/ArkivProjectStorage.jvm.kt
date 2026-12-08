package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.i18n.activeRuntimeLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.AppSettingsStorage
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.runBlocking
import java.io.Closeable
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual object ArkivProjectStorage {
    private const val APP_DATA_DIR_NAME = ".kompose-arkiv"
    private const val RECENT_REGISTRY_FILENAME = "recent-projects.txt"
    private const val LEGACY_RECENT_REGISTRY_FILENAME = ".arkiv-recent-projects.txt"
    private const val MAX_TRACKED_RECENT_PATHS = 40

    private fun userHomeDir(): File {
        val rawHome = System.getProperty("user.home").orEmpty().trim()
        val fallback = System.getProperty("user.dir").orEmpty().trim().ifEmpty { "." }
        val resolved = File(rawHome.ifEmpty { fallback })
        return if (resolved.isDirectory) resolved else File(fallback)
    }

    private fun appDataDir(): File {
        val dir = File(userHomeDir(), APP_DATA_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Internal directory inside `~/.kompose-arkiv/projects` reserved for the built-in
     * sample reference model (`kompose-arkiv.ark`) and temporary `__unit_test_*` files.
     */
    private fun internalAppProjectsDir(): File {
        val dir = File(appDataDir(), "projects")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun legacyWorkspaceProjectDirs(): List<File> = runCatching {
        val cwd = File(System.getProperty("user.dir").orEmpty().trim().ifEmpty { "." }).canonicalFile
        buildList {
            add(File(cwd, "projects"))
            add(File(cwd, "desktopApp/projects"))
            cwd.parentFile?.let { parent ->
                add(File(parent, "projects"))
                add(File(parent, "desktopApp/projects"))
            }
        }.filter { it.isDirectory }
    }.getOrDefault(emptyList())

    private fun recentRegistryFile(): File = File(appDataDir(), RECENT_REGISTRY_FILENAME)

    private fun workspaceMirrorRecentRegistryFile(): File? = runCatching {
        val cwd = File(System.getProperty("user.dir").orEmpty().trim().ifEmpty { "." }).canonicalFile
        val root = when {
            File(cwd, "settings.gradle.kts").isFile -> cwd
            cwd.parentFile != null && File(cwd.parentFile, "settings.gradle.kts").isFile -> cwd.parentFile
            else -> null
        } ?: return null
        val dir = File(root, APP_DATA_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        File(dir, RECENT_REGISTRY_FILENAME)
    }.getOrNull()

    actual fun userHomeDirectoryPath(): String = userHomeDir().absolutePath

    /**
     * Default directory for user `.ark` projects is the OS user home folder:
     * - Linux: `/home/<nombre_de_usuario>`
     * - Windows: `C:\Users\<nombre_de_usuario>`
     * - macOS: `/Users/<nombre_de_usuario>`
     */
    actual fun defaultProjectsDirectoryPath(): String = userHomeDirectoryPath()

    actual fun resolveExistingBrowseDirectoryPath(candidatePath: String): String {
        val home = userHomeDir()
        val cleaned = candidatePath.trim()
        if (cleaned.isEmpty()) return home.absolutePath
        val candidate = File(cleaned)
        return when {
            candidate.isDirectory -> candidate.absolutePath
            candidate.parentFile?.isDirectory == true -> candidate.parentFile.absolutePath
            else -> home.absolutePath
        }
    }

    private fun preferredDialogDirectory(): File {
        val configured = runCatching {
            AppSettingsStorage.load().effectiveProjectDirectory(userHomeDirectoryPath())
        }.getOrDefault(userHomeDirectoryPath())
        return File(resolveExistingBrowseDirectoryPath(configured))
    }

    private fun resolveTargetDirectory(
        directoryPath: String,
        createIfMissing: Boolean,
        isInternalUnitTest: Boolean = false,
    ): File {
        val cleaned = directoryPath.trim()
        if (cleaned.isEmpty()) {
            return if (isInternalUnitTest) internalAppProjectsDir() else userHomeDir()
        }
        val candidate = File(cleaned)
        if (createIfMissing) {
            val ok = runCatching {
                if (!candidate.exists()) candidate.mkdirs()
                candidate.isDirectory
            }.getOrDefault(false)
            return if (ok) {
                candidate
            } else if (isInternalUnitTest) {
                internalAppProjectsDir()
            } else {
                userHomeDir()
            }
        }
        return candidate
    }

    private fun registerKnownProjectFile(file: File) {
        if (file.name.startsWith("__unit_test_")) return
        runCatching {
            val canonical = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
            val reg = recentRegistryFile()
            val mirror = workspaceMirrorRecentRegistryFile()
            val existing = buildList {
                if (reg.isFile) addAll(reg.readLines())
                if (mirror != null && mirror.isFile) addAll(mirror.readLines())
            }.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

            val updated = (listOf(canonical) + existing.filterNot { it == canonical })
                .take(MAX_TRACKED_RECENT_PATHS)
            val content = updated.joinToString("\n")
            reg.writeText(content)
            if (mirror != null && mirror.absolutePath != reg.absolutePath) {
                runCatching { mirror.writeText(content) }
            }
        }
    }

    private fun loadKnownExternalProjectFiles(): List<File> = runCatching {
        val regFiles = buildList {
            add(recentRegistryFile())
            workspaceMirrorRecentRegistryFile()?.let(::add)
            legacyWorkspaceProjectDirs().forEach { legacyDir ->
                add(File(legacyDir, LEGACY_RECENT_REGISTRY_FILENAME))
            }
        }.filter { it.isFile }

        regFiles
            .flatMap { it.readLines() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .map { File(it) }
            .filter { it.isFile && it.name.endsWith(".ark", ignoreCase = true) && !it.name.startsWith("__unit_test_") }
    }.getOrDefault(emptyList())

    actual fun pickProjectDirectory(initialDirectoryPath: String): String? = runCatching {
        val startPath = resolveExistingBrowseDirectoryPath(initialDirectoryPath)
        val picked = runBlocking {
            FileKit.openDirectoryPicker(
                directory = PlatformFile(startPath),
                dialogSettings = FileKitDialogSettings(
                    title = activeRuntimeLanguage.str("filedlg_pick_project_dir"),
                ),
            )
        }
        picked?.path
    }.getOrNull()

    actual fun previewTargetProjectFilePath(projectFileName: String, directoryPath: String): String {
        val rawTitle = projectFileName.trim().removeSuffix(".ark").removeSuffix(".ARK").trim()
        val displayTitle = rawTitle.ifBlank { activeRuntimeLanguage.str("proj_default_uml_title") }
        val isTest = displayTitle.startsWith("__unit_test_")
        val targetDir = resolveTargetDirectory(directoryPath, createIfMissing = false, isInternalUnitTest = isTest)
        val uniqueStem = suggestUniqueProjectName(displayTitle, targetDir.path)
        return File(targetDir, "$uniqueStem.ark").absolutePath
    }

    actual fun closeProject(project: OpenedArkProject?) {
        runCatching {
            (project?.repository as? Closeable)?.close()
        }
    }

    actual fun suggestUniqueProjectName(baseName: String, directoryPath: String): String {
        val sanitized = sanitizeFileStem(baseName)
        val isTest = sanitized.startsWith("__unit_test_")
        val dir = resolveTargetDirectory(directoryPath, createIfMissing = false, isInternalUnitTest = isTest)
        if (!dir.exists() || !File(dir, "$sanitized.ark").exists()) {
            return sanitized
        }
        var idx = 2
        while (File(dir, "$sanitized-$idx.ark").exists()) {
            idx++
        }
        return "$sanitized-$idx"
    }

    actual fun openDefaultProject(): OpenedArkProject {
        val defaultFile = File(internalAppProjectsDir(), "kompose-arkiv.ark")
        return openOrSeedFile(
            file = defaultFile,
            seedSample = true,
            rootDisplayName = activeRuntimeLanguage.str("proj_default_sample_root"),
            forceCleanStart = false,
        )
    }

    actual suspend fun pickAndOpenProjectAsync(initialDirectoryPath: String): OpenedArkProject? {
        val startDir = if (initialDirectoryPath.isNotBlank()) {
            File(resolveExistingBrowseDirectoryPath(initialDirectoryPath))
        } else {
            preferredDialogDirectory()
        }
        val picked = FileKit.openFilePicker(
            type = FileKitType.File(extensions = listOf("ark")),
            directory = PlatformFile(startDir.absolutePath),
            dialogSettings = FileKitDialogSettings(
                title = activeRuntimeLanguage.str("filedlg_open_ark"),
            ),
        ) ?: return null

        val target = File(picked.path)
        return openOrSeedFile(
            file = target,
            seedSample = false,
            rootDisplayName = target.nameWithoutExtension,
            forceCleanStart = false,
        )
    }

    actual fun pickAndOpenProject(): OpenedArkProject? =
        runCatching { runBlocking { pickAndOpenProjectAsync() } }.getOrNull()

    actual fun openProjectAtPath(path: String): OpenedArkProject? {
        val f = File(path)
        if (!f.exists()) return null
        return openOrSeedFile(
            file = f,
            seedSample = false,
            rootDisplayName = f.nameWithoutExtension,
            forceCleanStart = false,
        )
    }

    actual fun createNewProject(
        projectFileName: String,
        seedSampleModel: Boolean,
        targetDirectoryPath: String,
    ): OpenedArkProject {
        val rawTitle = projectFileName.trim().removeSuffix(".ark").removeSuffix(".ARK").trim()
        val displayTitle = rawTitle.ifBlank { activeRuntimeLanguage.str("proj_default_uml_title") }
        val isTest = displayTitle.startsWith("__unit_test_")
        val targetDir = resolveTargetDirectory(
            directoryPath = targetDirectoryPath,
            createIfMissing = true,
            isInternalUnitTest = isTest,
        )
        val uniqueStem = suggestUniqueProjectName(displayTitle, targetDir.absolutePath)
        val target = File(targetDir, "$uniqueStem.ark")
        deleteSqliteArtifacts(target)
        return openOrSeedFile(
            file = target,
            seedSample = seedSampleModel,
            rootDisplayName = displayTitle,
            forceCleanStart = true,
        )
    }

    actual fun saveActiveProject(project: OpenedArkProject?): String? {
        val active = project ?: return null
        val sqliteRepo = active.repository as? SqliteModelRepository
        if (sqliteRepo != null) {
            val ok = sqliteRepo.flushToDisk()
            if (ok) registerKnownProjectFile(sqliteRepo.databaseFile)
            return if (ok) sqliteRepo.databaseFile.absolutePath else null
        }
        if (active.projectPath.isNotBlank()) {
            val target = File(active.projectPath)
            val destRepo = SqliteModelRepository(target)
            destRepo.resetAllModelData()
            copyAll(active.repository, destRepo)
            destRepo.flushToDisk()
            destRepo.close()
            registerKnownProjectFile(target)
            return target.absolutePath
        }
        return null
    }

    actual suspend fun pickAndSaveProjectCopyAsync(
        current: ModelRepository,
        initialDirectoryPath: String,
    ): String? {
        val startDir = if (initialDirectoryPath.isNotBlank()) {
            File(resolveExistingBrowseDirectoryPath(initialDirectoryPath))
        } else {
            preferredDialogDirectory()
        }
        val suggestedStem = suggestUniqueProjectName("project-copy", startDir.absolutePath)
        val picked = FileKit.openFileSaver(
            suggestedName = suggestedStem,
            defaultExtension = "ark",
            directory = PlatformFile(startDir.absolutePath),
            dialogSettings = FileKitDialogSettings(
                title = activeRuntimeLanguage.str("filedlg_save_ark_as"),
            ),
        ) ?: return null

        val rawTarget = File(picked.path)
        val target = if (rawTarget.name.endsWith(".ark", ignoreCase = true)) {
            rawTarget
        } else {
            File(rawTarget.parentFile ?: startDir, "${rawTarget.name}.ark")
        }
        deleteSqliteArtifacts(target)

        val destRepo = SqliteModelRepository(target)
        destRepo.resetAllModelData()
        copyAll(current, destRepo)
        destRepo.flushToDisk()
        destRepo.close()
        registerKnownProjectFile(target)
        return target.absolutePath
    }

    actual fun pickAndSaveProjectCopy(current: ModelRepository): String? =
        runCatching { runBlocking { pickAndSaveProjectCopyAsync(current) } }.getOrNull()

    actual fun listAvailableProjects(): List<ArkProjectSummary> {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val scanDirs = buildList {
            add(userHomeDir())
            add(preferredDialogDirectory())
            add(internalAppProjectsDir())
            addAll(legacyWorkspaceProjectDirs())
        }.distinctBy { dir -> runCatching { dir.canonicalPath }.getOrElse { dir.absolutePath } }

        val localFiles = scanDirs.flatMap { dir ->
            dir.listFiles { f ->
                f.isFile && f.name.endsWith(".ark", ignoreCase = true) && !f.name.startsWith("__unit_test_")
            }?.toList().orEmpty()
        }
        val trackedFiles = loadKnownExternalProjectFiles()

        val deduplicated = LinkedHashMap<String, File>()
        (trackedFiles + localFiles).forEach { f ->
            val key = runCatching { f.canonicalPath }.getOrElse { f.absolutePath }
            deduplicated.putIfAbsent(key, f)
        }

        return deduplicated.values
            .sortedByDescending { it.lastModified() }
            .map { f ->
                ArkProjectSummary(
                    name = f.nameWithoutExtension,
                    path = f.absolutePath,
                    sizeKb = (f.length() / 1024L).coerceAtLeast(1L),
                    modifiedLabel = fmt.format(Date(f.lastModified())),
                )
            }
    }

    private fun sanitizeFileStem(raw: String): String {
        val trimmed = raw.trim().removeSuffix(".ark").removeSuffix(".ARK").trim()
        val cleaned = trimmed
            .replace(Regex("[^a-zA-Z0-9._-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
        return cleaned.ifBlank { "proyecto-uml" }
    }

    private fun deleteSqliteArtifacts(arkFile: File) {
        val wal = File(arkFile.parentFile, "${arkFile.name}-wal")
        val shm = File(arkFile.parentFile, "${arkFile.name}-shm")
        val journal = File(arkFile.parentFile, "${arkFile.name}-journal")
        runCatching { if (wal.exists()) wal.delete() }
        runCatching { if (shm.exists()) shm.delete() }
        runCatching { if (journal.exists()) journal.delete() }
        runCatching { if (arkFile.exists()) arkFile.delete() }
    }

    private fun openOrSeedFile(
        file: File,
        seedSample: Boolean,
        rootDisplayName: String,
        forceCleanStart: Boolean,
    ): OpenedArkProject {
        file.parentFile?.mkdirs()
        val repo = SqliteModelRepository(file)
        if (forceCleanStart) {
            repo.resetAllModelData()
        }
        if (repo.getAllPackages().isEmpty()) {
            if (seedSample) {
                val (sample, _) = SampleUmlModelFactory.createSeededRepository()
                copyAll(sample, repo)
            } else {
                // Blank project: ONLY create a single clean root package named after the user's project
                repo.savePackage(
                    EaPackage(
                        name = rootDisplayName.ifBlank { file.nameWithoutExtension },
                        parentId = 0,
                        tpos = 1,
                    ),
                )
            }
        }
        registerKnownProjectFile(file)
        val firstDiagramId = repo.getAllDiagrams().firstOrNull()?.diagramId ?: 0
        return OpenedArkProject(
            repository = repo,
            initialDiagramId = firstDiagramId,
            projectLabel = file.name,
            projectPath = file.absolutePath,
        )
    }

    private fun copyAll(src: ModelRepository, dst: ModelRepository) = dst.runInTransaction {
        val pkgIdMap = mutableMapOf<Int, Int>()
        for (pkg in src.getAllPackages()) {
            val mappedParent = if (pkg.parentId == 0) 0 else pkgIdMap[pkg.parentId] ?: 0
            val saved = dst.savePackage(pkg.copy(packageId = 0, parentId = mappedParent))
            pkgIdMap[pkg.packageId] = saved.packageId
        }

        val objIdMap = mutableMapOf<Int, Int>()
        for (el in src.getAllElements()) {
            val mappedPkg = pkgIdMap[el.packageId] ?: 1
            val saved = dst.saveElement(el.copy(objectId = 0, packageId = mappedPkg))
            objIdMap[el.objectId] = saved.objectId

            src.getAttributes(el.objectId).forEach { attr ->
                dst.saveAttribute(attr.copy(id = 0, objectId = saved.objectId))
            }
            src.getOperations(el.objectId).forEach { op ->
                dst.saveOperation(op.copy(operationId = 0, objectId = saved.objectId))
            }
            src.getTaggedValues(el.objectId).forEach { tv ->
                dst.saveTaggedValue(tv.copy(propertyId = 0, objectId = saved.objectId))
            }
        }

        val diagIdMap = mutableMapOf<Int, Int>()
        for (diag in src.getAllDiagrams()) {
            val mappedPkg = pkgIdMap[diag.packageId] ?: 1
            val mappedParentObj = if (diag.parentId > 0) (objIdMap[diag.parentId] ?: 0) else 0
            val savedDiag = dst.saveDiagram(diag.copy(diagramId = 0, packageId = mappedPkg, parentId = mappedParentObj))
            diagIdMap[diag.diagramId] = savedDiag.diagramId

            src.getDiagramObjects(diag.diagramId).forEach { placement ->
                val mappedObj = objIdMap[placement.objectId] ?: return@forEach
                dst.saveDiagramObject(placement.copy(instanceId = 0, diagramId = savedDiag.diagramId, objectId = mappedObj))
            }
        }

        val connIdMap = mutableMapOf<Int, Int>()
        for (conn in src.getAllConnectors()) {
            val s = objIdMap[conn.startObjectId] ?: continue
            val e = objIdMap[conn.endObjectId] ?: continue
            val d = diagIdMap[conn.diagramId] ?: 0
            val savedConn = dst.saveConnector(conn.copy(connectorId = 0, startObjectId = s, endObjectId = e, diagramId = d))
            connIdMap[conn.connectorId] = savedConn.connectorId
        }

        for (diag in src.getAllDiagrams()) {
            val mappedDiag = diagIdMap[diag.diagramId] ?: continue
            src.getDiagramLinks(diag.diagramId).forEach { link ->
                val mappedConn = connIdMap[link.connectorId] ?: return@forEach
                dst.saveDiagramLink(link.copy(instanceId = 0, diagramId = mappedDiag, connectorId = mappedConn))
            }
        }
    }
}
