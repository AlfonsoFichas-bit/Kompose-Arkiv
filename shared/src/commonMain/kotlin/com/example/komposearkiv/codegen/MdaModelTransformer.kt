package com.example.komposearkiv.codegen

import com.example.komposearkiv.codegen.mda.MdaChenToErdTransformer
import com.example.komposearkiv.codegen.mda.MdaLogicalUmlToErdTransformer
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.chen.ChenErGeometry

data class MdaTransformResult(
    val diagram: EaDiagram,
    val tableCount: Int,
    val relationshipCount: Int,
)

/**
 * Enterprise Architect-style Model-Driven Architecture (MDA) transformation engine facade.
 *
 * Delegates domain rules and ERD layout generation to focused internal modules:
 * - [MdaChenToErdTransformer]: Conceptual Chen ER (`Chen ER`) → Physical ERD (`Data Modeling` / Crow's Foot)
 * - [MdaLogicalUmlToErdTransformer]: Logical UML Class Diagram (`Logical`) → Physical ERD (`Data Modeling` / Crow's Foot)
 * - [MdaSqlTypeMapper]: `snake_case` identifier normalization, SQL DDL type mapping, and FK resolution
 * - [com.example.komposearkiv.codegen.mda.MdaErdBuilder]: Transactional ERD materialization and hierarchical layout
 */
object MdaModelTransformer {

    fun isTransformableToPhysicalErd(diagramType: String?): Boolean =
        diagramType == ChenErGeometry.CHEN_DIAGRAM_TYPE || diagramType == "Logical"

    fun transformToPhysicalErd(
        repo: ModelRepository,
        sourceDiagram: EaDiagram,
        targetDiagramName: String,
    ): MdaTransformResult? {
        if (!isTransformableToPhysicalErd(sourceDiagram.diagramType)) return null
        val bundle = repo.loadDiagramBundle(sourceDiagram.diagramId)
        if (bundle.diagramObjects.isEmpty()) return null

        return when (sourceDiagram.diagramType) {
            ChenErGeometry.CHEN_DIAGRAM_TYPE ->
                MdaChenToErdTransformer.transformChenToPhysicalErd(repo, sourceDiagram, bundle, targetDiagramName)
            "Logical" ->
                MdaLogicalUmlToErdTransformer.transformLogicalUmlToPhysicalErd(repo, sourceDiagram, bundle, targetDiagramName)
            else -> null
        }
    }

    internal fun toSnakeCase(raw: String): String = MdaSqlTypeMapper.toSnakeCase(raw)
}
