package com.example.komposearkiv.diagram.export

import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.i18n.activeRuntimeLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.AppSettingsStorage
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.path
import java.awt.GraphicsEnvironment
import java.io.File

actual object PngFileWriter {
    @Volatile
    private var lastExportDirectoryPath: String = ""

    private fun headlessExportsDir(): File {
        val dir = File(ArkivProjectStorage.userHomeDirectoryPath(), ".kompose-arkiv/exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun resolveInitialSaveDirectory(initialDirectoryPath: String): File {
        val candidate = when {
            initialDirectoryPath.isNotBlank() -> initialDirectoryPath
            lastExportDirectoryPath.isNotBlank() -> lastExportDirectoryPath
            else -> runCatching {
                AppSettingsStorage.load().effectiveProjectDirectory(ArkivProjectStorage.userHomeDirectoryPath())
            }.getOrDefault(ArkivProjectStorage.userHomeDirectoryPath())
        }
        return File(ArkivProjectStorage.resolveExistingBrowseDirectoryPath(candidate))
    }

    private fun sanitizeBaseName(fileName: String, extensionToStrip: String = ""): String {
        var cleaned = fileName.trim().ifBlank { "export" }
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .removeSuffix(".png")
            .removeSuffix(".PNG")
            .removeSuffix(".svg")
            .removeSuffix(".SVG")
        if (extensionToStrip.isNotBlank()) {
            val dotExt = ".${extensionToStrip.trimStart('.')}"
            if (cleaned.endsWith(dotExt, ignoreCase = true)) {
                cleaned = cleaned.dropLast(dotExt.length)
            }
        }
        return cleaned.ifBlank { "export" }
    }

    private fun ensureFileWithExtension(selectedPath: String, fallbackDir: File, cleanExt: String): File {
        val raw = File(selectedPath)
        val target = if (raw.name.endsWith(".$cleanExt", ignoreCase = true)) {
            raw
        } else {
            File(raw.parentFile ?: fallbackDir, "${raw.name}.$cleanExt")
        }
        target.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
            lastExportDirectoryPath = parent.absolutePath
        }
        return target
    }

    actual fun writePng(fileName: String, bytes: ByteArray): String {
        val outFile = File(headlessExportsDir(), "${sanitizeBaseName(fileName, "png")}.png")
        outFile.writeBytes(bytes)
        return outFile.absolutePath
    }

    actual fun writeTextExport(fileName: String, extension: String, content: String): String {
        val cleanExt = extension.trimStart('.').ifBlank { "txt" }
        val outFile = File(headlessExportsDir(), "${sanitizeBaseName(fileName, cleanExt)}.$cleanExt")
        outFile.writeText(content, Charsets.UTF_8)
        return outFile.absolutePath
    }

    actual suspend fun savePngWithDialogAsync(
        defaultFileName: String,
        bytes: ByteArray,
        initialDirectoryPath: String,
    ): String? {
        if (GraphicsEnvironment.isHeadless()) {
            return writePng(defaultFileName, bytes)
        }
        val startDir = resolveInitialSaveDirectory(initialDirectoryPath)
        val suggested = sanitizeBaseName(defaultFileName, "png")
        val picked = FileKit.openFileSaver(
            suggestedName = suggested,
            defaultExtension = "png",
            directory = PlatformFile(startDir.absolutePath),
            dialogSettings = FileKitDialogSettings(
                title = activeRuntimeLanguage.str("filedlg_save_png"),
            ),
        ) ?: return null

        val target = ensureFileWithExtension(picked.path, startDir, "png")
        target.writeBytes(bytes)
        return target.absolutePath
    }

    actual suspend fun saveSvgWithDialogAsync(
        defaultFileName: String,
        svgContent: String,
        initialDirectoryPath: String,
    ): String? {
        return saveTextWithDialogAsync(
            defaultFileName = defaultFileName,
            extension = "svg",
            content = svgContent,
            dialogTitle = activeRuntimeLanguage.str("filedlg_save_svg"),
            initialDirectoryPath = initialDirectoryPath,
        )
    }

    actual suspend fun saveTextWithDialogAsync(
        defaultFileName: String,
        extension: String,
        content: String,
        dialogTitle: String,
        initialDirectoryPath: String,
    ): String? {
        val cleanExt = extension.trimStart('.').ifBlank { "txt" }
        if (GraphicsEnvironment.isHeadless()) {
            return writeTextExport(defaultFileName, cleanExt, content)
        }
        val startDir = resolveInitialSaveDirectory(initialDirectoryPath)
        val suggested = sanitizeBaseName(defaultFileName, cleanExt)
        val effectiveTitle = dialogTitle.ifBlank {
            activeRuntimeLanguage.str("filedlg_save_generic_ext", cleanExt.uppercase())
        }
        val picked = FileKit.openFileSaver(
            suggestedName = suggested,
            defaultExtension = cleanExt,
            directory = PlatformFile(startDir.absolutePath),
            dialogSettings = FileKitDialogSettings(
                title = effectiveTitle,
            ),
        ) ?: return null

        val target = ensureFileWithExtension(picked.path, startDir, cleanExt)
        target.writeText(content, Charsets.UTF_8)
        return target.absolutePath
    }

    actual suspend fun openTextFileWithDialogAsync(
        extensions: List<String>,
        dialogTitle: String,
        initialDirectoryPath: String,
    ): Pair<String, String>? {
        if (GraphicsEnvironment.isHeadless()) return null
        val startDir = resolveInitialSaveDirectory(initialDirectoryPath)
        val cleanExts = extensions.map { it.trimStart('.').lowercase() }.filter { it.isNotBlank() }
        val effectiveTitle = dialogTitle.ifBlank {
            activeRuntimeLanguage.str("filedlg_open_interchange")
        }
        val picked = FileKit.openFilePicker(
            type = if (cleanExts.isEmpty()) FileKitType.File() else FileKitType.File(extensions = cleanExts),
            directory = PlatformFile(startDir.absolutePath),
            dialogSettings = FileKitDialogSettings(title = effectiveTitle),
        ) ?: return null

        val file = File(picked.path)
        if (!file.exists() || !file.isFile) return null
        file.parentFile?.let { lastExportDirectoryPath = it.absolutePath }
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        return file.absolutePath to text
    }
}
