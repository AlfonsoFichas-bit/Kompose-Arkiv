package com.example.komposearkiv.codegen.mda

import com.example.komposearkiv.codegen.MdaTransformResult
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.layout.CLayoutManager
import com.example.komposearkiv.diagram.layout.LayoutRect
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Materializes [MdaTableDraft]s and [MdaPendingErLink]s into a transactional Physical ERD
 * (`Data Modeling`) diagram and runs hierarchical auto-layout so generated tables never overlap.
 */
internal object MdaErdBuilder {

    fun persistPhysicalErdModel(
        repo: ModelRepository,
        packageId: Int,
        targetDiagramName: String,
        tableDrafts: List<MdaTableDraft>,
        pendingLinks: List<MdaPendingErLink>,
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
}
