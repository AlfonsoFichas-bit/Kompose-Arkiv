package com.example.komposearkiv.codegen.mda

import com.example.komposearkiv.codegen.MdaTransformResult
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.inferSqlType
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.isManyParticipation
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.isOptionalParticipation
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.mapLogicalTypeToSql
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.resolveForeignKeyColumnName
import com.example.komposearkiv.codegen.mda.MdaSqlTypeMapper.toSnakeCase
import com.example.komposearkiv.core.data.DiagramModelBundle
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import kotlin.math.roundToInt

/**
 * Transforms Conceptual Chen ER (`Chen ER`) diagrams into Physical ERD (`Data Modeling` / Crow's Foot).
 */
internal object MdaChenToErdTransformer {

    fun transformChenToPhysicalErd(
        repo: ModelRepository,
        sourceDiagram: EaDiagram,
        bundle: DiagramModelBundle,
        targetDiagramName: String,
    ): MdaTransformResult? {
        val placementsByObjId = bundle.diagramObjects.associateBy { it.objectId }
        val entities = bundle.diagramObjects
            .mapNotNull { bundle.elementsById[it.objectId] }
            .filter { it.objectType == ChenErGeometry.OBJ_CHEN_ENTITY }
        if (entities.isEmpty()) return null

        // Map parentId -> attached ChenAttribute elements
        val antennasByParent = HashMap<Int, MutableList<EaElement>>()
        for (conn in bundle.connectors) {
            val srcEl = bundle.elementsById[conn.startObjectId] ?: continue
            val dstEl = bundle.elementsById[conn.endObjectId] ?: continue
            if (dstEl.objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE && srcEl.objectType != ChenErGeometry.OBJ_CHEN_ATTRIBUTE) {
                antennasByParent.getOrPut(srcEl.objectId) { mutableListOf() }.add(dstEl)
            } else if (srcEl.objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE && dstEl.objectType != ChenErGeometry.OBJ_CHEN_ATTRIBUTE) {
                antennasByParent.getOrPut(dstEl.objectId) { mutableListOf() }.add(srcEl)
            }
        }

        // Identify specialization hierarchies first so subtype tables inherit supertype PK cleanly
        val specializations = bundle.diagramObjects
            .mapNotNull { bundle.elementsById[it.objectId] }
            .filter { it.objectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION }

        data class ResolvedSpec(
            val specEl: EaElement,
            val superEntityId: Int,
            val subtypeEntityIds: List<Int>,
        )

        val resolvedSpecs = ArrayList<ResolvedSpec>()
        val subtypeIdsSet = HashSet<Int>()
        for (spec in specializations) {
            val specRect = placementsByObjId[spec.objectId]?.toRect() ?: continue
            val connectedEntityIds = bundle.connectors.mapNotNull { c ->
                val otherId = when {
                    c.startObjectId == spec.objectId -> c.endObjectId
                    c.endObjectId == spec.objectId -> c.startObjectId
                    else -> null
                }
                otherId?.takeIf { bundle.elementsById[it]?.objectType == ChenErGeometry.OBJ_CHEN_ENTITY }
            }.distinct()
            if (connectedEntityIds.size < 2) continue

            val sortedByY = connectedEntityIds.sortedBy { id ->
                placementsByObjId[id]?.toRect()?.center?.y ?: 0f
            }
            val above = connectedEntityIds.filter { id ->
                val r = placementsByObjId[id]?.toRect()
                r != null && r.center.y <= specRect.center.y + 4f
            }
            val superId = above.minByOrNull { placementsByObjId[it]?.toRect()?.center?.y ?: 0f } ?: sortedByY.first()
            val subIds = connectedEntityIds.filter { it != superId }
            if (subIds.isNotEmpty()) {
                resolvedSpecs += ResolvedSpec(spec, superId, subIds)
                subtypeIdsSet.addAll(subIds)
            }
        }

        val draftsByEntityId = LinkedHashMap<Int, MdaTableDraft>()
        val allTableDrafts = ArrayList<MdaTableDraft>()

        for (entity in entities) {
            val pl = placementsByObjId[entity.objectId]
            val cx = if (pl != null) (pl.rectLeft + pl.rectRight) / 2 else 220
            val cy = if (pl != null) (pl.rectTop + pl.rectBottom) / 2 else 180
            val tblName = toSnakeCase(entity.name).ifBlank { "entity_${entity.objectId}" }
            val draft = MdaTableDraft(
                sourceElementId = entity.objectId,
                tableName = tblName,
                stereotype = "table",
                sourceCenterX = cx,
                sourceCenterY = cy,
            )

            val pins = antennasByParent[entity.objectId].orEmpty()
            val explicitAttrs = bundle.attributesByObjectId[entity.objectId].orEmpty()

            // Add PK pins first, then regular pins
            val pkPins = pins.filter { ChenErGeometry.isPrimaryKeyAttribute(it.stereotype) }
                .ifEmpty { pins.filter { ChenErGeometry.isFilledFkOrKeyAttribute(it.stereotype) }.take(1) }

            for (pkPin in pkPins) {
                val colName = toSnakeCase(pkPin.name).ifBlank { "${tblName}_id" }
                draft.addColumnIfAbsent(colName, inferSqlType(colName, isKey = true), "PK")
            }
            for (pin in pins) {
                if (pin in pkPins) continue
                val colName = toSnakeCase(pin.name).ifBlank { "attr_${pin.objectId}" }
                val isFk = ChenErGeometry.isFilledFkOrKeyAttribute(pin.stereotype)
                draft.addColumnIfAbsent(colName, inferSqlType(colName, isKey = isFk), if (isFk) "FK" else "")
            }
            for (attr in explicitAttrs) {
                val colName = toSnakeCase(attr.name)
                val st = attr.stereotype.uppercase().takeIf { it in setOf("PK", "FK", "UQ") }.orEmpty()
                val sqlT = mapLogicalTypeToSql(attr.type, colName, st == "PK" || st == "FK")
                draft.addColumnIfAbsent(colName, sqlT, st)
            }

            // Synthesize PK if none defined and entity is not a subtype waiting for supertype PK inheritance
            if (draft.columns.none { it.stereotype.equals("PK", ignoreCase = true) } && entity.objectId !in subtypeIdsSet) {
                draft.addColumnIfAbsent("${tblName}_id", "BIGINT", "PK")
            }

            draftsByEntityId[entity.objectId] = draft
            allTableDrafts += draft
        }

        val pendingLinks = ArrayList<MdaPendingErLink>()

        // Apply Specialization shared-PK propagation + discriminator column
        for (spec in resolvedSpecs) {
            val superDraft = draftsByEntityId[spec.superEntityId] ?: continue
            val superPk = superDraft.primaryKeyColumn()
            val discrim = spec.specEl.name.trim()
            if (discrim.isNotEmpty()) {
                superDraft.addColumnIfAbsent(toSnakeCase(discrim), "VARCHAR(40)", "")
            }
            val isTotal = ChenErGeometry.isSpecializationTotal(spec.specEl.stereotype)
            for (subId in spec.subtypeEntityIds) {
                val subDraft = draftsByEntityId[subId] ?: continue
                if (subDraft.columns.none { it.stereotype.equals("PK", ignoreCase = true) }) {
                    subDraft.addColumnIfAbsent(superPk.name, superPk.sqlType, "PK")
                } else {
                    subDraft.addColumnIfAbsent(superPk.name, superPk.sqlType, "FK")
                }
                pendingLinks += MdaPendingErLink(
                    connectorType = "EROneToOne",
                    startTable = superDraft,
                    endTable = subDraft,
                    name = discrim,
                    sourceCard = "1",
                    destCard = if (isTotal) "1" else "0..1",
                    destRole = superPk.name,
                )
            }
        }

        // Transform ChenRelationship diamonds
        val diamonds = bundle.diagramObjects
            .mapNotNull { bundle.elementsById[it.objectId] }
            .filter { it.objectType == ChenErGeometry.OBJ_CHEN_RELATIONSHIP }

        data class DiamondEnd(
            val entityDraft: MdaTableDraft,
            val connector: EaConnector,
            val rawCardinality: String,
        )

        for (diamond in diamonds) {
            val ends = ArrayList<DiamondEnd>()
            for (conn in bundle.connectors) {
                if (conn.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK) continue
                val entityId = when {
                    conn.startObjectId == diamond.objectId -> conn.endObjectId
                    conn.endObjectId == diamond.objectId -> conn.startObjectId
                    else -> null
                } ?: continue
                val entityDraft = draftsByEntityId[entityId] ?: continue
                val card = conn.destCard.ifBlank { conn.sourceCard }.trim()
                ends += DiamondEnd(entityDraft, conn, card)
            }
            if (ends.size < 2) continue

            val diamondPins = antennasByParent[diamond.objectId].orEmpty()
            val ratio = diamond.stereotype.ifBlank { diamond.multiplicity }.trim().uppercase()
            val isManyToMany = ends.size > 2 ||
                ratio in setOf("N:M", "M:N", "*:*", "N..M") ||
                ends.count { isManyParticipation(it.rawCardinality) } >= 2

            val isOneToOne = !isManyToMany && (
                ratio == "1:1" ||
                    (ends.none { isManyParticipation(it.rawCardinality) } && ratio !in setOf("1:N", "N:1"))
                )

            if (isManyToMany) {
                val dPl = placementsByObjId[diamond.objectId]
                val cx = if (dPl != null) (dPl.rectLeft + dPl.rectRight) / 2 else ends.map { it.entityDraft.sourceCenterX }.average().roundToInt()
                val cy = if (dPl != null) (dPl.rectTop + dPl.rectBottom) / 2 else ends.map { it.entityDraft.sourceCenterY }.average().roundToInt()
                val baseAssocName = "${ends[0].entityDraft.tableName}_${ends[1].entityDraft.tableName}"
                val verbSlug = toSnakeCase(diamond.name)
                val junctionName = if (ends[0].entityDraft.sourceElementId == ends[1].entityDraft.sourceElementId && verbSlug.isNotBlank()) {
                    "${ends[0].entityDraft.tableName}_$verbSlug"
                } else {
                    baseAssocName
                }
                val junction = MdaTableDraft(
                    sourceElementId = diamond.objectId,
                    tableName = junctionName,
                    stereotype = "junction",
                    sourceCenterX = cx,
                    sourceCenterY = cy,
                )
                ends.forEachIndexed { endIdx, end ->
                    val parentPk = end.entityDraft.primaryKeyColumn()
                    val rolePrefix = toSnakeCase(end.connector.name)
                    val fkName = when {
                        ends[0].entityDraft.sourceElementId == ends[1].entityDraft.sourceElementId && rolePrefix.isNotBlank() ->
                            "${rolePrefix}_${parentPk.name}"
                        ends[0].entityDraft.sourceElementId == ends[1].entityDraft.sourceElementId ->
                            "${parentPk.name}_${endIdx + 1}"
                        else -> parentPk.name
                    }
                    junction.addColumnIfAbsent(fkName, parentPk.sqlType, "PK")
                    val optional = isOptionalParticipation(end.rawCardinality)
                    pendingLinks += MdaPendingErLink(
                        connectorType = if (optional) "ERZeroToMany" else "EROneToMany",
                        startTable = end.entityDraft,
                        endTable = junction,
                        name = end.connector.name.ifBlank { diamond.name },
                        sourceCard = "1",
                        destCard = if (optional) "0..*" else "1..*",
                        destRole = fkName,
                    )
                }
                for (dPin in diamondPins) {
                    val cName = toSnakeCase(dPin.name).ifBlank { "attr_${dPin.objectId}" }
                    junction.addColumnIfAbsent(cName, inferSqlType(cName, isKey = false), "")
                }
                allTableDrafts += junction
            } else if (isOneToOne) {
                val ordered = ends.sortedBy { it.entityDraft.sourceCenterX }
                val parentEnd = ordered.firstOrNull { !isOptionalParticipation(it.rawCardinality) } ?: ordered[0]
                val childEnd = if (parentEnd === ordered[0]) ordered[1] else ordered[0]
                val parentPk = parentEnd.entityDraft.primaryKeyColumn()
                val fkCol = resolveForeignKeyColumnName(parentEnd.entityDraft, childEnd.entityDraft, parentPk.name, diamond.name)
                childEnd.entityDraft.addColumnIfAbsent(fkCol, parentPk.sqlType, "FK")
                for (dPin in diamondPins) {
                    val cName = toSnakeCase(dPin.name)
                    childEnd.entityDraft.addColumnIfAbsent(cName, inferSqlType(cName, isKey = false), "")
                }
                val optional = isOptionalParticipation(childEnd.rawCardinality)
                pendingLinks += MdaPendingErLink(
                    connectorType = "EROneToOne",
                    startTable = parentEnd.entityDraft,
                    endTable = childEnd.entityDraft,
                    name = diamond.name,
                    sourceCard = "1",
                    destCard = if (optional) "0..1" else "1",
                    destRole = fkCol,
                )
            } else {
                // 1:N or N:1
                val ordered = ends.sortedBy { it.entityDraft.sourceCenterX }
                val manyEnd = ends.firstOrNull { isManyParticipation(it.rawCardinality) }
                    ?: if (ratio == "N:1") ordered.first() else ordered.last()
                val oneEnd = ends.firstOrNull { it !== manyEnd } ?: ordered.first()
                val parentPk = oneEnd.entityDraft.primaryKeyColumn()
                val fkCol = resolveForeignKeyColumnName(oneEnd.entityDraft, manyEnd.entityDraft, parentPk.name, diamond.name)
                manyEnd.entityDraft.addColumnIfAbsent(fkCol, parentPk.sqlType, "FK")
                for (dPin in diamondPins) {
                    val cName = toSnakeCase(dPin.name)
                    manyEnd.entityDraft.addColumnIfAbsent(cName, inferSqlType(cName, isKey = false), "")
                }
                val optional = isOptionalParticipation(manyEnd.rawCardinality)
                pendingLinks += MdaPendingErLink(
                    connectorType = if (optional) "ERZeroToMany" else "EROneToMany",
                    startTable = oneEnd.entityDraft,
                    endTable = manyEnd.entityDraft,
                    name = diamond.name,
                    sourceCard = "1",
                    destCard = if (optional) "0..*" else "1..*",
                    destRole = fkCol,
                )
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
