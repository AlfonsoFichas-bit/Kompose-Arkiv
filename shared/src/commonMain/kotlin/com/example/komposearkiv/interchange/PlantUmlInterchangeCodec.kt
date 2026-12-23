package com.example.komposearkiv.interchange

import com.example.komposearkiv.interchange.plantuml.PlantUmlExporter
import com.example.komposearkiv.interchange.plantuml.PlantUmlImporter

/**
 * PlantUML (`.puml` — `@startuml ... @enduml`) exporter and importer facade supporting:
 * - UML Class / Interface / Enum / Component / Use Case & Physical ERD (`entity`) diagrams
 * - UML Sequence diagrams (`participant`, `actor`, `->`, `->>`, `-->`)
 */
object PlantUmlInterchangeCodec : InterchangeCodec {
    override val format: InterchangeFormat = InterchangeFormat.PLANTUML

    override fun export(slice: ExportableModelSlice): String = PlantUmlExporter.export(slice)

    override fun parse(content: String): ParsedInterchangeModel = PlantUmlImporter.parse(content)
}
