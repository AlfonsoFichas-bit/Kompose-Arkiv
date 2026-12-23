package com.example.komposearkiv.interchange

import com.example.komposearkiv.interchange.xmi.XmiExporter
import com.example.komposearkiv.interchange.xmi.XmiImporter

/**
 * Pure-Kotlin OMG XMI 2.5 / UML 2.5 serializer and XXE-safe XML importer facade.
 *
 * Delegates serialization to [XmiExporter] and XXE-safe DOM scanning/import to [XmiImporter].
 */
object XmiInterchangeCodec : InterchangeCodec {
    override val format: InterchangeFormat = InterchangeFormat.XMI_2_5

    override fun export(slice: ExportableModelSlice): String = XmiExporter.export(slice)

    override fun parse(content: String): ParsedInterchangeModel = XmiImporter.parse(content)
}
