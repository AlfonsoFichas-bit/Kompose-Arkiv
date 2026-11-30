package com.example.komposearkiv.diagram.export

expect object PngFileWriter {
    fun writePng(fileName: String, bytes: ByteArray): String
}
