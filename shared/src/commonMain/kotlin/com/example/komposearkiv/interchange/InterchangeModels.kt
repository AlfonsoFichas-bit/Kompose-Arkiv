package com.example.komposearkiv.interchange

import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaPackage

/**
 * Supported standard model interchange formats.
 */
enum class InterchangeFormat(
    val displayName: String,
    val defaultExtension: String,
    val filePickerExtensions: List<String>,
) {
    XMI_2_5(
        displayName = "XMI 2.5 (OMG UML)",
        defaultExtension = "xmi",
        filePickerExtensions = listOf("xmi", "xml"),
    ),
    PLANTUML(
        displayName = "PlantUML (.puml)",
        defaultExtension = "puml",
        filePickerExtensions = listOf("puml", "plantuml", "iuml", "pu", "txt"),
    ),
    MERMAID(
        displayName = "Mermaid (.mmd)",
        defaultExtension = "mmd",
        filePickerExtensions = listOf("mmd", "mermaid", "txt"),
    );

    companion object {
        val ALL_PICKER_EXTENSIONS: List<String> =
            entries.flatMap { it.filePickerExtensions }.distinct()
    }
}

/**
 * Snapshot of a diagram or package ready to be serialized by an [InterchangeCodec].
 */
data class ExportableModelSlice(
    val modelName: String,
    val rootPackage: EaPackage,
    val diagram: EaDiagram?,
    val elements: List<EaElement>,
    val attributesByObjectId: Map<Int, List<EaAttribute>>,
    val operationsByObjectId: Map<Int, List<EaOperation>>,
    val connectors: List<EaConnector>,
    val placementsByObjectId: Map<Int, EaDiagramObject>,
)

data class ParsedParamSpec(
    val name: String,
    val type: String = "String",
    val kind: String = "in",
)

data class ParsedAttributeSpec(
    val name: String,
    val type: String = "String",
    val scope: String = "Private",
    val stereotype: String = "",
    val defaultValue: String = "",
    val isStatic: Boolean = false,
    val notes: String = "",
)

data class ParsedOperationSpec(
    val name: String,
    val returnType: String = "void",
    val scope: String = "Public",
    val stereotype: String = "",
    val isAbstract: Boolean = false,
    val isStatic: Boolean = false,
    val params: List<ParsedParamSpec> = emptyList(),
)

data class ParsedPlacementSpec(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val sequence: Int = 0,
)

data class ParsedElementSpec(
    val externalId: String,
    val name: String,
    val objectType: String = "Class",
    val stereotype: String = "",
    val alias: String = "",
    val note: String = "",
    val scope: String = "Public",
    val isAbstract: Boolean = false,
    val backcolor: Int = -1,
    val bordercolor: Int = -1,
    val fontcolor: Int = -1,
    val attributes: List<ParsedAttributeSpec> = emptyList(),
    val operations: List<ParsedOperationSpec> = emptyList(),
    val placement: ParsedPlacementSpec? = null,
)

data class ParsedConnectorSpec(
    val sourceExternalId: String,
    val targetExternalId: String,
    val connectorType: String = "Association",
    val name: String = "",
    val stereotype: String = "",
    val sourceCard: String = "",
    val destCard: String = "",
    val sourceRole: String = "",
    val destRole: String = "",
    val seqNo: Int = 0,
    val ptStartY: Int = 0,
    val ptEndY: Int = 0,
)

data class ParsedInterchangeModel(
    val diagramName: String,
    val diagramType: String,
    val elements: List<ParsedElementSpec>,
    val connectors: List<ParsedConnectorSpec>,
)

data class InterchangeImportResult(
    val format: InterchangeFormat,
    val createdDiagram: EaDiagram,
    val importedElementIds: List<Int>,
    val importedConnectorIds: List<Int>,
) {
    val elementCount: Int get() = importedElementIds.size
    val connectorCount: Int get() = importedConnectorIds.size
}

/**
 * Pure format codec contract separating wire-format parsing/serialization from repository transactions.
 */
interface InterchangeCodec {
    val format: InterchangeFormat
    fun export(slice: ExportableModelSlice): String
    fun parse(content: String): ParsedInterchangeModel
}
