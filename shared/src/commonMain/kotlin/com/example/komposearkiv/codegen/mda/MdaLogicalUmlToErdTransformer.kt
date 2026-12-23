package com.example.komposearkiv.codegen.mda

import com.example.komposearkiv.codegen.MdaTransformResult
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.isManyParticipation
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.isOptionalParticipation
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.mapLogicalTypeToSql
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.resolveForeignKeyColumnName
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.toSnakeCase
import com.example.komposearkiv.core.data.DiagramModelBundle
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaDiagram

/**
 * Transforms Logical UML Class Diagrams (`Logical`) into Physical ERD (`Data Modeling` / Crow's Foot).
 */
internal object MdaLogicalUmlToErdTransformer {

    fun transformLogicalUmlToPhysicalErd(
        repo: ModelRepository,
        sourceDiagram: EaDiagram,
        bundle: DiagramModelBundle,
        targetDiagramName: String,
    ): MdaTransformResult? {
        val placementsByObjId = bundle.diagramObjects.associateBy { it.objectId }
        val classes = bundle.diagramObjects
            .mapNotNull { bundle.elementsById[it.objectId] }
            .filter { el ->
                el.objectType in setOf("Class", "Table") ||
                    (el.objectType == "Interface" && el.stereotype.equals("entity", ignoreCase = true))
            }
        if (classes.isEmpty()) return null

        val enumNames = bundle.elementsById.values
            .filter { it.objectType == "Enumeration" }
            .mapTo(HashSet()) { it.name.lowercase() }

        val draftsByClassId = LinkedHashMap<Int, MdaTableDraft>()
        val allTableDrafts = ArrayList<MdaTableDraft>()

        for (cls in classes) {
            val pl = placementsByObjId[cls.objectId]
            val cx = if (pl != null) (pl.rectLeft + pl.rectRight) / 2 else 220
            val cy = if (pl != null) (pl.rectTop + pl.rectBottom) / 2 else 180
            val tblName = toSnakeCase(cls.name).ifBlank { "table_${cls.objectId}" }
            val draft = MdaTableDraft(
                sourceElementId = cls.objectId,
                tableName = tblName,
                stereotype = "table",
                sourceCenterX = cx,
                sourceCenterY = cy,
            )

            val attrs = bundle.attributesByObjectId[cls.objectId].orEmpty()
            for (attr in attrs) {
                val colName = toSnakeCase(attr.name)
                val upperSt = attr.stereotype.trim().uppercase()
                val isPk = upperSt in setOf("PK", "ID") || colName == "id" || colName == "${tblName}_id"
                val keyBadge = when {
                    isPk && draft.columns.none { it.stereotype == "PK" } -> "PK"
                    upperSt in setOf("FK", "UQ") -> upperSt
                    else -> ""
                }
                val sqlType = if (attr.type.trim().lowercase() in enumNames) {
                    "VARCHAR(50)"
                } else {
                    mapLogicalTypeToSql(attr.type, colName, isPk)
                }
                draft.addColumnIfAbsent(colName, sqlType, keyBadge)
            }
            if (draft.columns.none { it.stereotype == "PK" }) {
                draft.addColumnIfAbsent("${tblName}_id", "BIGINT", "PK")
            }

            draftsByClassId[cls.objectId] = draft
            allTableDrafts += draft
        }

        val pendingLinks = ArrayList<MdaPendingErLink>()

        for (conn in bundle.connectors) {
            val srcDraft = draftsByClassId[conn.startObjectId] ?: continue
            val dstDraft = draftsByClassId[conn.endObjectId] ?: continue

            when (conn.connectorType) {
                "Generalization" -> {
                    // Subclass (start) -> Superclass (end)
                    val superPk = dstDraft.primaryKeyColumn()
                    srcDraft.addColumnIfAbsent(superPk.name, superPk.sqlType, "FK")
                    pendingLinks += MdaPendingErLink(
                        connectorType = "EROneToOne",
                        startTable = dstDraft,
                        endTable = srcDraft,
                        name = conn.name,
                        sourceCard = "1",
                        destCard = "0..1",
                        destRole = superPk.name,
                    )
                }

                "Composition", "Aggregation" -> {
                    // In EA/UML: whole is typically source (startObjectId where diamond sits) or aggregate end
                    val (whole, part) = if (conn.destIsAggregate > 0 && conn.sourceIsAggregate == 0) {
                        dstDraft to srcDraft
                    } else {
                        srcDraft to dstDraft
                    }
                    val wholePk = whole.primaryKeyColumn()
                    val fkCol = resolveForeignKeyColumnName(whole, part, wholePk.name, conn.destRole.ifBlank { conn.name })
                    part.addColumnIfAbsent(fkCol, wholePk.sqlType, "FK")
                    val mandatory = conn.connectorType == "Composition"
                    pendingLinks += MdaPendingErLink(
                        connectorType = if (mandatory) "EROneToMany" else "ERZeroToMany",
                        startTable = whole,
                        endTable = part,
                        name = conn.name,
                        sourceCard = "1",
                        destCard = if (mandatory) "1..*" else "0..*",
                        destRole = fkCol,
                    )
                }

                "Association", "EROneToMany", "ERZeroToMany", "EROneToOne", "ERManyToMany" -> {
                    val srcMany = isManyParticipation(conn.sourceCard) || conn.connectorType == "ERManyToMany"
                    val dstMany = isManyParticipation(conn.destCard) ||
                        conn.connectorType in setOf("EROneToMany", "ERZeroToMany", "ERManyToMany")

                    if (srcMany && dstMany && srcDraft !== dstDraft) {
                        val jName = "${srcDraft.tableName}_${dstDraft.tableName}"
                        val junction = MdaTableDraft(
                            sourceElementId = -conn.connectorId,
                            tableName = jName,
                            stereotype = "junction",
                            sourceCenterX = (srcDraft.sourceCenterX + dstDraft.sourceCenterX) / 2,
                            sourceCenterY = (srcDraft.sourceCenterY + dstDraft.sourceCenterY) / 2,
                        )
                        val pkA = srcDraft.primaryKeyColumn()
                        val pkB = dstDraft.primaryKeyColumn()
                        junction.addColumnIfAbsent(pkA.name, pkA.sqlType, "PK")
                        junction.addColumnIfAbsent(pkB.name, pkB.sqlType, "PK")
                        allTableDrafts += junction

                        pendingLinks += MdaPendingErLink("EROneToMany", srcDraft, junction, conn.name, "1", "0..*", pkA.name)
                        pendingLinks += MdaPendingErLink("EROneToMany", dstDraft, junction, conn.name, "1", "0..*", pkB.name)
                    } else if (srcMany && !dstMany) {
                        val parentPk = dstDraft.primaryKeyColumn()
                        val fkCol = resolveForeignKeyColumnName(dstDraft, srcDraft, parentPk.name, conn.sourceRole.ifBlank { conn.name })
                        srcDraft.addColumnIfAbsent(fkCol, parentPk.sqlType, "FK")
                        val opt = isOptionalParticipation(conn.sourceCard)
                        pendingLinks += MdaPendingErLink(
                            connectorType = if (opt) "ERZeroToMany" else "EROneToMany",
                            startTable = dstDraft,
                            endTable = srcDraft,
                            name = conn.name,
                            sourceCard = "1",
                            destCard = if (opt) "0..*" else "1..*",
                            destRole = fkCol,
                        )
                    } else if (!srcMany && !dstMany && (conn.destCard == "1" || conn.destCard == "0..1" || conn.connectorType == "EROneToOne")) {
                        val parentPk = srcDraft.primaryKeyColumn()
                        val fkCol = resolveForeignKeyColumnName(srcDraft, dstDraft, parentPk.name, conn.destRole.ifBlank { conn.name })
                        dstDraft.addColumnIfAbsent(fkCol, parentPk.sqlType, "FK")
                        pendingLinks += MdaPendingErLink(
                            connectorType = "EROneToOne",
                            startTable = srcDraft,
                            endTable = dstDraft,
                            name = conn.name,
                            sourceCard = "1",
                            destCard = conn.destCard.ifBlank { "0..1" },
                            destRole = fkCol,
                        )
                    } else {
                        // Default Association 1 -> 0..*
                        val parentPk = srcDraft.primaryKeyColumn()
                        val fkCol = resolveForeignKeyColumnName(srcDraft, dstDraft, parentPk.name, conn.destRole.ifBlank { conn.name })
                        dstDraft.addColumnIfAbsent(fkCol, parentPk.sqlType, "FK")
                        pendingLinks += MdaPendingErLink(
                            connectorType = "ERZeroToMany",
                            startTable = srcDraft,
                            endTable = dstDraft,
                            name = conn.name,
                            sourceCard = "1",
                            destCard = "0..*",
                            destRole = fkCol,
                        )
                    }
                }
            }
        }

        return MdaErdBuilder.persistPhysicalErdModel(
            repo = repo,
            packageId = sourceDiagram.packageId,
            targetDiagramName = targetDiagramName,
            tableDrafts = allTableDrafts,
            pendingLinks = pendingLinks,
        )
    }
}
