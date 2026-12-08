package com.example.komposearkiv.settings

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties
import java.util.prefs.Preferences

actual object AppSettingsStorage {
    private const val APP_CONFIG_DIR_NAME = ".kompose-arkiv"
    private const val SETTINGS_FILE_NAME = "settings.properties"
    private const val LEGACY_SETTINGS_FILE_NAME = ".arkiv-settings.properties"
    private const val PREFS_NODE_PATH = "com/example/komposearkiv/settings"

    private fun userHomeDir(): File {
        val rawHome = System.getProperty("user.home").orEmpty().trim()
        val fallback = System.getProperty("user.dir").orEmpty().trim().ifEmpty { "." }
        return File(rawHome.ifEmpty { fallback })
    }

    private fun primarySettingsFile(): File {
        val dir = File(userHomeDir(), APP_CONFIG_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, SETTINGS_FILE_NAME)
    }

    /**
     * Locates the project root directory if launched from a multi-module Gradle working directory
     * (e.g., `:desktopApp` or root) so preferences also survive container home resets.
     */
    private fun workspaceMirrorSettingsFile(): File? = runCatching {
        val cwd = File(System.getProperty("user.dir").orEmpty().trim().ifEmpty { "." }).canonicalFile
        val projectRoot = when {
            File(cwd, "settings.gradle.kts").isFile -> cwd
            cwd.parentFile != null && File(cwd.parentFile, "settings.gradle.kts").isFile -> cwd.parentFile
            else -> null
        } ?: return null
        val dir = File(projectRoot, APP_CONFIG_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        File(dir, SETTINGS_FILE_NAME)
    }.getOrNull()

    private fun legacyCandidateFiles(): List<File> = runCatching {
        val cwd = File(System.getProperty("user.dir").orEmpty().trim().ifEmpty { "." }).canonicalFile
        buildList {
            add(File(cwd, "projects/$LEGACY_SETTINGS_FILE_NAME"))
            add(File(cwd, "desktopApp/projects/$LEGACY_SETTINGS_FILE_NAME"))
            cwd.parentFile?.let { parent ->
                add(File(parent, "projects/$LEGACY_SETTINGS_FILE_NAME"))
                add(File(parent, "desktopApp/projects/$LEGACY_SETTINGS_FILE_NAME"))
            }
        }
    }.getOrDefault(emptyList())

    actual fun storageDisplayPath(): String = primarySettingsFile().absolutePath

    internal fun readSettingsFromFile(file: File): AppSettings? = runCatching {
        if (!file.isFile) return null
        val props = Properties()
        file.inputStream().use { props.load(it) }
        if (props.isEmpty) return null
        val map = buildMap {
            for (name in props.stringPropertyNames()) {
                put(name, props.getProperty(name, ""))
            }
        }
        AppSettings.fromPropertyMap(map)
    }.getOrNull()

    internal fun writeSettingsToFileAtomically(file: File, settings: AppSettings, timestampMs: Long) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val props = Properties().apply {
            settings.toPropertyMap(timestampMs).forEach { (k, v) ->
                setProperty(k, v)
            }
        }
        val tempFile = File(parent ?: File("."), "${file.name}.tmp")
        tempFile.outputStream().use { out ->
            props.store(out, "Kompose-Arkiv Studio Preferences")
        }
        runCatching {
            Files.move(
                tempFile.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        }.onFailure {
            Files.move(
                tempFile.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }

    private fun readSettingsFromOsPreferences(): AppSettings? = runCatching {
        val node = Preferences.userRoot().node(PREFS_NODE_PATH)
        val hasLanguage = node.get(AppSettings.KEY_LANGUAGE, null) != null
        val hasTimestamp = node.get(AppSettings.KEY_SAVED_AT_EPOCH_MS, null) != null
        if (!hasLanguage && !hasTimestamp) return null
        val map = buildMap {
            for (key in AppSettings.ALL_PROPERTY_KEYS) {
                val value = node.get(key, null)
                if (value != null) {
                    put(key, value)
                }
            }
        }
        AppSettings.fromPropertyMap(map)
    }.getOrNull()

    private fun writeSettingsToOsPreferences(settings: AppSettings, timestampMs: Long) {
        runCatching {
            val node = Preferences.userRoot().node(PREFS_NODE_PATH)
            settings.toPropertyMap(timestampMs).forEach { (k, v) ->
                node.put(k, v)
            }
            node.flush()
        }
    }

    @Synchronized
    actual fun load(): AppSettings {
        val primaryFile = primarySettingsFile()
        val mirrorFile = workspaceMirrorSettingsFile()

        val candidates = mutableListOf<AppSettings>()
        readSettingsFromFile(primaryFile)?.let(candidates::add)
        if (mirrorFile != null && mirrorFile.absolutePath != primaryFile.absolutePath) {
            readSettingsFromFile(mirrorFile)?.let(candidates::add)
        }
        readSettingsFromOsPreferences()?.let(candidates::add)

        if (candidates.isEmpty()) {
            // Seamless one-time migration from legacy `projects/.arkiv-settings.properties`
            val legacyLoaded = legacyCandidateFiles()
                .filter { it.isFile }
                .sortedByDescending { it.lastModified() }
                .firstNotNullOfOrNull { readSettingsFromFile(it) }
            if (legacyLoaded != null) {
                save(legacyLoaded)
                return legacyLoaded
            }
            return AppSettings()
        }

        val newest = candidates.maxByOrNull { it.savedAtEpochMs } ?: AppSettings()
        // Self-heal primary `~/.kompose-arkiv/settings.properties` if loaded from mirror or OS prefs
        if (!primaryFile.isFile) {
            runCatching {
                val ts = newest.savedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                writeSettingsToFileAtomically(primaryFile, newest, ts)
            }
        }
        return newest
    }

    @Synchronized
    actual fun save(settings: AppSettings) {
        val now = System.currentTimeMillis()
        val stamped = settings.copy(savedAtEpochMs = now)
        val primaryFile = primarySettingsFile()
        runCatching {
            writeSettingsToFileAtomically(primaryFile, stamped, now)
        }
        val mirrorFile = workspaceMirrorSettingsFile()
        if (mirrorFile != null && mirrorFile.absolutePath != primaryFile.absolutePath) {
            runCatching {
                writeSettingsToFileAtomically(mirrorFile, stamped, now)
            }
        }
        writeSettingsToOsPreferences(stamped, now)
    }
}
