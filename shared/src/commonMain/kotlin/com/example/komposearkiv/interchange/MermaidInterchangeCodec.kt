package com.example.komposearkiv.interchange

import com.example.komposearkiv.interchange.mermaid.MermaidExporter
import com.example.komposearkiv.interchange.mermaid.MermaidImporter

/**
 * Mermaid (`.mmd`) exporter and importer facade supporting:
 * - `classDiagram` (UML 2.5 Classes, Interfaces, Enums, Attributes, Operations, Generalizations, Associations)
 * - `erDiagram` (Crow's Foot & Conceptual ER Entities, Typed PK/FK Columns, Cardinality Lines)
 * - `sequenceDiagram` (Actors, Participants, Sync/Async/Reply Messages)
 */
object MermaidInterchangeCodec : InterchangeCodec {
    override val format: InterchangeFormat = InterchangeFormat.MERMAID

    override fun export(slice: ExportableModelSlice): String = MermaidExporter.export(slice)

    override fun parse(content: String): ParsedInterchangeModel = MermaidImporter.parse(content)
}
