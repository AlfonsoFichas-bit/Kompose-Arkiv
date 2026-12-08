package com.example.komposearkiv.codegen

import com.example.komposearkiv.core.data.DiagramModelBundle
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.layout.CLayoutManager
import com.example.komposearkiv.diagram.layout.LayoutRect
import kotlin.math.max
import kotlin.math.roundToInt

data class MdaTransformResult(
    val diagram: EaDiagram,
    val tableCount: Int,
    val relationshipCount: Int,
)

/**
 * Enterprise Architect-style Model-Driven Architecture (MDA) transformation engine.
 *
 * Transforms:
 * 1. **Conceptual Chen ER (`Chen ER`) → Physical ERD (`Data Modeling` / Crow’s Foot)**:
 *    - `ChenEntity` + attached `ChenAttribute` antenna pins → SQL `Table` with typed PK/regular columns.
 *    - `ChenSpecialization` (`▽`) hierarchies → supertype discriminator column + shared-PK subtype tables + `EROneToOne`.
 *    - `ChenRelationship` (`1:N` / `N:1` / `1:1`) → Foreign Key propagation onto child table + `EROneToMany` / `EROneToOne`.
 *    - `ChenRelationship` (`N:M` or ternary) + diamond attributes → Associative `junction` `Table` with composite PK/FKs.
 * 2. **Logical UML Class Diagram (`Logical`) → Physical ERD (`Data Modeling` / Crow’s Foot)**:
 *    - `Class` + `EaAttribute`s → SQL `Table` with mapped DDL types and primary keys.
 *    - `Generalization` → shared-PK subtype `EROneToOne` link.
 *    - `1..*` / `Composition` / `Aggregation` → FK column propagation + `EROneToMany`.
 *    - `*..*` many-to-many `Association` → Associative `junction` `Table` + two `EROneToMany` links.
 */
object MdaModelTransformer {

    private data class ColumnSpec(
        val name: String,
        val sqlType: String,
        val stereotype: String = "",
    )

    private data class TableDraft(
        val sourceElementId: Int,
        val tableName: String,
        val stereotype: String = "table",
        val columns: MutableList<ColumnSpec> = mutableListOf(),
        var savedElement: EaElement? = null,
        val sourceCenterX: Int = 200,
        val sourceCenterY: Int = 180,
    ) {
        fun primaryKeyColumn(): ColumnSpec =
            columns.firstOrNull { it.stereotype.equals("PK", ignoreCase = true) }
                ?: ColumnSpec("${tableName}_id", "BIGINT", "PK").also { columns.add(0, it) }

        fun addColumnIfAbsent(name: String, sqlType: String, stereotype: String = ""): ColumnSpec {
            val clean = toSnakeCase(name).ifBlank { "col_${columns.size + 1}" }
            val existing = columns.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            if (existing != null) return existing
            val spec = ColumnSpec(clean, sqlType, stereotype)
            if (stereotype.equals("PK", ignoreCase = true)) {
                val firstNonPk = columns.indexOfFirst { !it.stereotype.equals("PK", ignoreCase = true) }
                if (firstNonPk >= 0) columns.add(firstNonPk, spec) else columns.add(spec)
            } else {
                columns.add(spec)
            }
            return spec
        }
    }

    private data class PendingErLink(
        val connectorType: String,
        val startTable: TableDraft,
        val endTable: TableDraft,
        val name: String = "",
        val sourceCard: String = "1",
        val destCard: String = "0..*",
        val destRole: String = "",
    )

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
                transformChenToPhysicalErd(repo, sourceDiagram, bundle, targetDiagramName)
            "Logical" ->
                transformLogicalUmlToPhysicalErd(repo, sourceDiagram, bundle, targetDiagramName)
            else -> null
        }
    }

    private fun transformChenToPhysicalErd(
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

        val draftsByEntityId = LinkedHashMap<Int, TableDraft>()
        val allTableDrafts = ArrayList<TableDraft>()

        for (entity in entities) {
            val pl = placementsByObjId[entity.objectId]
            val cx = if (pl != null) (pl.rectLeft + pl.rectRight) / 2 else 220
            val cy = if (pl != null) (pl.rectTop + pl.rectBottom) / 2 else 180
            val tblName = toSnakeCase(entity.name).ifBlank { "entity_${entity.objectId}" }
            val draft = TableDraft(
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

        val pendingLinks = ArrayList<PendingErLink>()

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
                pendingLinks += PendingErLink(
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
            val entityDraft: TableDraft,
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
                val junction = TableDraft(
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
                    pendingLinks += PendingErLink(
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
                pendingLinks += PendingErLink(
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
                pendingLinks += PendingErLink(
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

        return persistPhysicalErdModel(
            repo = repo,
            packageId = sourceDiagram.packageId,
            targetDiagramName = targetDiagramName,
            tableDrafts = allTableDrafts,
            pendingLinks = pendingLinks,
        )
    }

    private fun transformLogicalUmlToPhysicalErd(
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

        val draftsByClassId = LinkedHashMap<Int, TableDraft>()
        val allTableDrafts = ArrayList<TableDraft>()

        for (cls in classes) {
            val pl = placementsByObjId[cls.objectId]
            val cx = if (pl != null) (pl.rectLeft + pl.rectRight) / 2 else 220
            val cy = if (pl != null) (pl.rectTop + pl.rectBottom) / 2 else 180
            val tblName = toSnakeCase(cls.name).ifBlank { "table_${cls.objectId}" }
            val draft = TableDraft(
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

        val pendingLinks = ArrayList<PendingErLink>()

        for (conn in bundle.connectors) {
            val srcDraft = draftsByClassId[conn.startObjectId] ?: continue
            val dstDraft = draftsByClassId[conn.endObjectId] ?: continue

            when (conn.connectorType) {
                "Generalization" -> {
                    // Subclass (start) -> Superclass (end)
                    val superPk = dstDraft.primaryKeyColumn()
                    srcDraft.addColumnIfAbsent(superPk.name, superPk.sqlType, "FK")
                    pendingLinks += PendingErLink(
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
                    pendingLinks += PendingErLink(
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
                        val junction = TableDraft(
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

                        pendingLinks += PendingErLink("EROneToMany", srcDraft, junction, conn.name, "1", "0..*", pkA.name)
                        pendingLinks += PendingErLink("EROneToMany", dstDraft, junction, conn.name, "1", "0..*", pkB.name)
                    } else if (srcMany && !dstMany) {
                        val parentPk = dstDraft.primaryKeyColumn()
                        val fkCol = resolveForeignKeyColumnName(dstDraft, srcDraft, parentPk.name, conn.sourceRole.ifBlank { conn.name })
                        srcDraft.addColumnIfAbsent(fkCol, parentPk.sqlType, "FK")
                        val opt = isOptionalParticipation(conn.sourceCard)
                        pendingLinks += PendingErLink(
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
                        pendingLinks += PendingErLink(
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
                        pendingLinks += PendingErLink(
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

        return persistPhysicalErdModel(
            repo = repo,
            packageId = sourceDiagram.packageId,
            targetDiagramName = targetDiagramName,
            tableDrafts = allTableDrafts,
            pendingLinks = pendingLinks,
        )
    }

    private fun persistPhysicalErdModel(
        repo: ModelRepository,
        packageId: Int,
        targetDiagramName: String,
        tableDrafts: List<TableDraft>,
        pendingLinks: List<PendingErLink>,
    ): MdaTransformResult = repo.runInTransaction {
        val createdDiagram = repo.saveDiagram(
            EaDiagram(
                packageId = packageId,
                name = targetDiagramName,
                diagramType = "Data Modeling",
                cx = 1600,
                cy = 1100,
            ),
        )

        val initialPlacements = ArrayList<EaDiagramObject>(tableDrafts.size)
        tableDrafts.forEachIndexed { idx, draft ->
            // Ensure primary key exists
            draft.primaryKeyColumn()
            val savedEl = repo.saveElement(
                EaElement(
                    packageId = packageId,
                    objectType = "Table",
                    name = draft.tableName,
                    stereotype = draft.stereotype,
                    tpos = idx + 1,
                ),
            )
            draft.savedElement = savedEl
            draft.columns.forEachIndexed { colIdx, col ->
                repo.saveAttribute(
                    EaAttribute(
                        objectId = savedEl.objectId,
                        name = col.name,
                        type = col.sqlType,
                        stereotype = col.stereotype,
                        pos = colIdx + 1,
                    ),
                )
            }

            val maxLineChars = draft.columns.maxOfOrNull { it.name.length + it.sqlType.length + 6 } ?: 20
            val width = max(216, (maxLineChars * 7.2f).roundToInt().coerceAtMost(310))
            val height = max(92, 42 + draft.columns.size * 19)
            val left = (draft.sourceCenterX - width / 2).coerceAtLeast(48)
            val top = (draft.sourceCenterY - height / 2).coerceAtLeast(48)
            initialPlacements += EaDiagramObject(
                diagramId = createdDiagram.diagramId,
                objectId = savedEl.objectId,
                rectLeft = left,
                rectTop = top,
                rectRight = left + width,
                rectBottom = top + height,
                sequence = idx + 1,
            )
        }

        val savedConnectors = ArrayList<EaConnector>(pendingLinks.size)
        for (link in pendingLinks) {
            val srcId = link.startTable.savedElement?.objectId ?: continue
            val dstId = link.endTable.savedElement?.objectId ?: continue
            savedConnectors += repo.saveConnector(
                EaConnector(
                    connectorType = link.connectorType,
                    name = link.name,
                    startObjectId = srcId,
                    endObjectId = dstId,
                    diagramId = createdDiagram.diagramId,
                    sourceCard = link.sourceCard,
                    destCard = link.destCard,
                    destRole = link.destRole,
                ),
            )
        }

        // Run hierarchical auto-layout so generated SQL tables with multi-column compartments never overlap
        val lm = CLayoutManager()
        lm.initialize()
        lm.setDocumentSize(1600, 1100)
        initialPlacements.forEachIndexed { idx, pl ->
            val tbl = tableDrafts[idx]
            lm.addObject(
                id = pl.objectId.toLong(),
                idx = idx,
                flag = false,
                name = tbl.tableName,
                rect = LayoutRect(pl.rectLeft, pl.rectTop, pl.rectRight, pl.rectBottom),
                objectType = "Table",
            )
        }
        savedConnectors.forEachIndexed { idx, c ->
            lm.addLink(
                id = c.connectorId.toLong(),
                srcIdx = idx,
                dstIdx = idx,
                label = c.name,
                srcObj = c.startObjectId.toLong(),
                dstObj = c.endObjectId.toLong(),
            )
        }
        val laidOut = if (initialPlacements.size >= 2 && lm.doLayout("Hierarchical")) {
            initialPlacements.mapIndexed { idx, pl ->
                val r = lm.getObject(idx)?.rect
                if (r != null) {
                    pl.copy(rectLeft = r.left, rectTop = r.top, rectRight = r.right, rectBottom = r.bottom)
                } else {
                    pl
                }
            }
        } else {
            initialPlacements
        }
        laidOut.forEach { repo.saveDiagramObject(it) }

        MdaTransformResult(
            diagram = createdDiagram,
            tableCount = tableDrafts.size,
            relationshipCount = savedConnectors.size,
        )
    }

    private fun resolveForeignKeyColumnName(
        parent: TableDraft,
        child: TableDraft,
        parentPkName: String,
        roleHint: String,
    ): String {
        val baseFk = if (parentPkName.equals("id", ignoreCase = true)) {
            "${parent.tableName}_id"
        } else {
            parentPkName
        }
        if (parent === child) {
            val slug = toSnakeCase(roleHint).ifBlank { "parent" }
            return "${slug}_$baseFk"
        }
        return baseFk
    }

    private fun isManyParticipation(card: String): Boolean {
        val norm = card.trim().uppercase()
        return "*" in norm || "N" in norm || "M" in norm
    }

    private fun isOptionalParticipation(card: String): Boolean {
        val norm = card.trim()
        return norm.isEmpty() || "0" in norm
    }

    internal fun toSnakeCase(raw: String): String {
        if (raw.isBlank()) return ""
        val ascii = raw.trim()
            .replace('á', 'a').replace('Á', 'A')
            .replace('é', 'e').replace('É', 'E')
            .replace('í', 'i').replace('Í', 'I')
            .replace('ó', 'o').replace('Ó', 'O')
            .replace('ú', 'u').replace('Ú', 'U')
            .replace('ü', 'u').replace('Ü', 'U')
            .replace('ñ', 'n').replace('Ñ', 'N')
        val sb = StringBuilder(ascii.length + 6)
        var prevUnderscore = false
        ascii.forEachIndexed { i, ch ->
            when {
                ch.isLetterOrDigit() -> {
                    val isCamelBoundary = ch.isUpperCase() && i > 0 && (
                        ascii[i - 1].isLowerCase() ||
                            (ascii[i - 1].isUpperCase() && i + 1 < ascii.length && ascii[i + 1].isLowerCase())
                        )
                    if (isCamelBoundary && !prevUnderscore && sb.isNotEmpty()) {
                        sb.append('_')
                    }
                    sb.append(ch.lowercaseChar())
                    prevUnderscore = false
                }
                else -> {
                    if (!prevUnderscore && sb.isNotEmpty()) {
                        sb.append('_')
                        prevUnderscore = true
                    }
                }
            }
        }
        return sb.toString().trim('_')
    }

    private fun inferSqlType(columnName: String, isKey: Boolean): String {
        val n = columnName.lowercase()
        return when {
            "uuid" in n || "guid" in n -> "VARCHAR(36)"
            isKey || n == "id" || n.endsWith("_id") || n.startsWith("id_") || n.startsWith("cod_") || n.startsWith("codigo") -> "BIGINT"
            "timestamp" in n || "created_at" in n || "updated_at" in n || "fecha_hora" in n -> "TIMESTAMP"
            "fecha" in n || "date" in n || "nacimiento" in n -> "DATE"
            "monto" in n || "precio" in n || "total" in n || "saldo" in n || "importe" in n || "salario" in n || "price" in n || "amount" in n || "cost" in n -> "DECIMAL(12,2)"
            "cantidad" in n || "stock" in n || "edad" in n || "numero" in n || "count" in n || "qty" in n || "orden" in n -> "INT"
            n.startsWith("es_") || n.startsWith("is_") || n.startsWith("has_") || "activo" in n || "enabled" in n -> "BOOLEAN"
            "email" in n || "correo" in n -> "VARCHAR(160)"
            "descripcion" in n || "detalle" in n || "nota" in n || "notes" in n -> "TEXT"
            else -> "VARCHAR(120)"
        }
    }

    private fun mapLogicalTypeToSql(rawType: String, columnName: String, isKey: Boolean): String {
        val t = rawType.trim().substringBefore('<').substringBefore('?').lowercase()
        return when (t) {
            "int", "integer", "short", "byte" -> "INT"
            "long", "bigint", "int64" -> "BIGINT"
            "double", "float", "bigdecimal", "decimal", "number", "currency", "money" -> "DECIMAL(12,2)"
            "boolean", "bool" -> "BOOLEAN"
            "localdate", "date" -> "DATE"
            "localdatetime", "instant", "offsetdatetime", "zoneddatetime", "datetime", "timestamp" -> "TIMESTAMP"
            "uuid", "guid" -> "VARCHAR(36)"
            "text", "clob" -> "TEXT"
            "string", "charsequence", "" -> inferSqlType(columnName, isKey)
            else -> if (isKey) "BIGINT" else "VARCHAR(120)"
        }
    }
}
