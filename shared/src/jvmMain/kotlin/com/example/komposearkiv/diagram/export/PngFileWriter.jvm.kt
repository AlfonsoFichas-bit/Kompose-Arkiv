package com.example.komposearkiv.diagram.export

import java.io.File

actual object PngFileWriter {
    actual fun writePng(fileName: String, bytes: ByteArray): String {
        val dir = File(System.getProperty("user.dir"), "exports")
        if (!dir.exists()) dir.mkdirs()
        val sanitized = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val outFile = File(dir, "$sanitized.png")
        outFile.writeBytes(bytes)
        return outFile.absolutePath
    }
}
