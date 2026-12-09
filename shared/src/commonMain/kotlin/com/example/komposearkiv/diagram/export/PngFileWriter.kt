package com.example.komposearkiv.diagram.export

expect object PngFileWriter {
    fun writePng(fileName: String, bytes: ByteArray): String
    fun writeTextExport(fileName: String, extension: String, content: String): String
    suspend fun savePngWithDialogAsync(
        defaultFileName: String,
        bytes: ByteArray,
        initialDirectoryPath: String = "",
    ): String?
    suspend fun saveSvgWithDialogAsync(
        defaultFileName: String,
        svgContent: String,
        initialDirectoryPath: String = "",
    ): String?
    suspend fun saveTextWithDialogAsync(
        defaultFileName: String,
        extension: String,
        content: String,
        dialogTitle: String = "",
        initialDirectoryPath: String = "",
    ): String?
    suspend fun openTextFileWithDialogAsync(
        extensions: List<String>,
        dialogTitle: String = "",
        initialDirectoryPath: String = "",
    ): Pair<String, String>?
}
