package com.example.komposearkiv.interchange

import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.layout.CLayoutManager
import com.example.komposearkiv.diagram.layout.LayoutRect
import kotlin.math.max

/**
 * Application-level Model Interchange facade coordinating [XmiInterchangeCodec],
 * [PlantUmlInterchangeCodec], and [MermaidInterchangeCodec] with [ModelRepository]
 * persistence and [CLayoutManager] automatic diagram geometry synthesis.
 */
object ModelInterchangeService {

    private val codecs: Map<InterchangeFormat, InterchangeCodec> = mapOf(
        InterchangeFormat.XMI_2_5 to XmiInterchangeCodec,
        InterchangeFormat.PLANTUML to PlantUmlInterchangeCodec,
        InterchangeFormat.MERMAID to MermaidInterchangeCodec,
    )

    fun codecFor(format: InterchangeFormat): InterchangeCodec =
        codecs.getValue(format)

    /**
     * Auto-detects [InterchangeFormat] from file extension or content header.
     */
    fun detectFormat(content: String, fileNameHint: String = ""): InterchangeFormat {
        val lowerFile = fileNameHint.trim().lowercase()
        when {
            lowerFile.endsWith(".xmi") || lowerFile.endsWith(".xml") -> return InterchangeFormat.XMI_2_5
            lowerFile.endsWith(".puml") || lowerFile.endsWith(".plantuml") ||
                lowerFile.endsWith(".iuml") || lowerFile.endsWith(".pu") -> return InterchangeFormat.PLANTUML
            lowerFile.endsWith(".mmd") || lowerFile.endsWith(".mermaid") -> return InterchangeFormat.MERMAID
        }

        val trimmed = content.trimStart()
        return when {
            trimmed.startsWith("<?xml", ignoreCase = true) ||
                trimmed.startsWith("<xmi:", ignoreCase = true) ||
                trimmed.startsWith("<uml:", ignoreCase = true) ||
                trimmed.contains("<packagedElement", ignoreCase = true) -> InterchangeFormat.XMI_2_5
            trimmed.startsWith("@startuml", ignoreCase = true) ||
                trimmed.contains("@enduml", ignoreCase = true) -> InterchangeFormat.PLANTUML
            trimmed.startsWith("classDiagram", ignoreCase = true) ||
                trimmed.startsWith("erDiagram", ignoreCase = true) ||
                trimmed.startsWith("sequenceDiagram", ignoreCase = true) -> InterchangeFormat.MERMAID
            else -> InterchangeFormat.PLANTUML
        }
    }

    /**
     * Exports a single [diagramId] (its placed elements, attributes, operations, connectors, and geometry).
     */
    fun exportDiagram(
        repo: ModelRepository,
        diagramId: Int,
        format: InterchangeFormat,
    ): String {
        val diagram = repo.getDiagram(diagramId)
            ?: return exportPackage(repo, repo.getAllPackages().firstOrNull()?.packageId ?: 1, format)
        val pkg = repo.getPackage(diagram.packageId)
            ?: EaPackage(packageId = diagram.packageId, name = "Model")
        val bundle = repo.loadDiagramBundle(diagramId)
        val elements = bundle.diagramObjects
            .sortedBy { it.sequence }
            .mapNotNull { bundle.elementsById[it.objectId] }
            .distinctBy { it.objectId }
        val placementsByObjId = bundle.diagramObjects.associateBy { it.objectId }

        val slice = ExportableModelSlice(
            modelName = diagram.name,
            rootPackage = pkg,
            diagram = diagram,
            elements = elements,
            attributesByObjectId = bundle.attributesByObjectId,
            operationsByObjectId = bundle.operationsByObjectId,
            connectors = bundle.connectors,
            placementsByObjectId = placementsByObjId,
        )
        return codecFor(format).export(slice)
    }

    /**
     * Exports all elements and relationships within [packageId] (plus child subpackages if [includeSubpackages] is true).
     */
    fun exportPackage(
        repo: ModelRepository,
        packageId: Int,
        format: InterchangeFormat,
        includeSubpackages: Boolean = true,
    ): String {
        val allPkgs = repo.getAllPackages()
        val rootPkg = repo.getPackage(packageId)
            ?: allPkgs.firstOrNull { it.parentId == 0 }
            ?: allPkgs.firstOrNull()
            ?: EaPackage(packageId = 1, name = "Model")

        val pkgIds = if (includeSubpackages) {
            collectDescendantPackageIds(rootPkg.packageId, allPkgs)
        } else {
            setOf(rootPkg.packageId)
        }

        val elements = pkgIds.flatMap { pid -> repo.getElementsByPackage(pid) }
            .distinctBy { it.objectId }
        val elemIds = elements.map { it.objectId }.toSet()
        val attrsByObj = elemIds.associateWith { repo.getAttributes(it) }
        val opsByObj = elemIds.associateWith { repo.getOperations(it) }
        val connectors = elemIds.flatMap { repo.getConnectorsForObject(it) }
            .distinctBy { it.connectorId }
            .filter { it.startObjectId in elemIds && it.endObjectId in elemIds }

        val primaryDiag = pkgIds.flatMap { repo.getDiagramsByPackage(it) }.firstOrNull()
        val placements = primaryDiag?.let { d ->
            repo.getDiagramObjects(d.diagramId).associateBy { it.objectId }
        }.orEmpty()

        val slice = ExportableModelSlice(
            modelName = rootPkg.name,
            rootPackage = rootPkg,
            diagram = primaryDiag,
            elements = elements,
            attributesByObjectId = attrsByObj,
            operationsByObjectId = opsByObj,
            connectors = connectors,
            placementsByObjectId = placements,
        )
        return codecFor(format).export(slice)
    }

    /**
     * Parses [content] using [format] (or auto-detected format when `null`) and materializes
     * the elements, attributes, operations, connectors, and a laid-out [EaDiagram] inside [targetPackageId].
     */
    fun importIntoPackage(
        repo: ModelRepository,
        targetPackageId: Int,
        content: String,
        format: InterchangeFormat? = null,
        customDiagramName: String? = null,
        defaultDiagramStyleEx: String = "",
    ): InterchangeImportResult {
        val effectiveFormat = format ?: detectFormat(content)
        val parsed = codecFor(effectiveFormat).parse(content)
        val resolvedPkgId = resolveValidPackageId(repo, targetPackageId)
        val finalDiagramName = customDiagramName?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed.diagramName.ifBlank { "Imported ${effectiveFormat.displayName}" }

        return repo.runInTransaction {
            val createdDiagram = repo.saveDiagram(
                EaDiagram(
                    packageId = resolvedPkgId,
                    name = finalDiagramName,
                    diagramType = parsed.diagramType.ifBlank { "Logical" },
                    styleEx = defaultDiagramStyleEx,
                ),
            )

            val extToObjectId = LinkedHashMap<String, Int>()
            val nameToObjectId = LinkedHashMap<String, Int>()
            val createdElements = mutableListOf<Pair<ParsedElementSpec, EaElement>>()

            parsed.elements.forEachIndexed { idx, spec ->
                val savedEl = repo.saveElement(
                    EaElement(
                        packageId = resolvedPkgId,
                        objectType = spec.objectType,
                        name = spec.name,
                        alias = spec.alias,
                        stereotype = spec.stereotype,
                        note = spec.note,
                        scope = spec.scope,
                        visibility = spec.scope,
                        isAbstract = spec.isAbstract,
                        backcolor = spec.backcolor,
                        bordercolor = spec.bordercolor,
                        fontcolor = spec.fontcolor,
                        tpos = idx + 1,
                    ),
                )
                extToObjectId[spec.externalId] = savedEl.objectId
                nameToObjectId.putIfAbsent(spec.name, savedEl.objectId)
                createdElements += spec to savedEl

                spec.attributes.forEachIndexed { aIdx, attr ->
                    repo.saveAttribute(
                        EaAttribute(
                            objectId = savedEl.objectId,
                            name = attr.name,
                            type = attr.type,
                            scope = attr.scope,
                            stereotype = attr.stereotype,
                            defaultValue = attr.defaultValue,
                            isStatic = attr.isStatic,
                            notes = attr.notes,
                            pos = aIdx,
                        ),
                    )
                }

                spec.operations.forEachIndexed { oIdx, op ->
                    val savedOp = repo.saveOperation(
                        EaOperation(
                            objectId = savedEl.objectId,
                            name = op.name,
                            returnType = op.returnType,
                            scope = op.scope,
                            stereotype = op.stereotype,
                            isAbstract = op.isAbstract,
                            isStatic = op.isStatic,
                            pos = oIdx,
                        ),
                    )
                    op.params.forEachIndexed { pIdx, p ->
                        repo.saveOperationParam(
                            EaOperationParam(
                                operationId = savedOp.operationId,
                                name = p.name,
                                type = p.type,
                                kind = p.kind,
                                pos = pIdx,
                            ),
                        )
                    }
                }
            }

            val createdConnectors = mutableListOf<EaConnector>()
            val isSeq = createdDiagram.diagramType == "Sequence"
            parsed.connectors.forEachIndexed { cIdx, cSpec ->
                val srcId = extToObjectId[cSpec.sourceExternalId]
                    ?: nameToObjectId[cSpec.sourceExternalId]
                    ?: return@forEachIndexed
                val dstId = extToObjectId[cSpec.targetExternalId]
                    ?: nameToObjectId[cSpec.targetExternalId]
                    ?: return@forEachIndexed

                val seqNum = if (cSpec.seqNo > 0) cSpec.seqNo else cIdx + 1
                val msgY = if (isSeq) {
                    if (cSpec.ptStartY > 0) cSpec.ptStartY else 64 + cIdx * 44
                } else {
                    cSpec.ptStartY
                }
                val nonDirectional = cSpec.connectorType in NON_DIRECTIONAL_CONNECTOR_TYPES
                val savedConn = repo.saveConnector(
                    EaConnector(
                        connectorType = cSpec.connectorType,
                        name = cSpec.name,
                        stereotype = cSpec.stereotype,
                        startObjectId = srcId,
                        endObjectId = dstId,
                        diagramId = createdDiagram.diagramId,
                        sourceCard = cSpec.sourceCard,
                        destCard = cSpec.destCard,
                        sourceRole = cSpec.sourceRole,
                        destRole = cSpec.destRole,
                        sourceIsAggregate = when (cSpec.connectorType) {
                            "Aggregation" -> 1
                            "Composition" -> 2
                            else -> 0
                        },
                        destIsNavigable = !nonDirectional,
                        direction = if (nonDirectional) "Unspecified" else "Source -> Destination",
                        seqNo = seqNum,
                        ptStartY = msgY,
                        ptEndY = if (isSeq && cSpec.ptEndY <= 0) msgY else cSpec.ptEndY,
                    ),
                )
                createdConnectors += savedConn
            }

            materializeDiagramPlacements(
                repo = repo,
                diagram = createdDiagram,
                createdElements = createdElements,
                createdConnectors = createdConnectors,
            )

            InterchangeImportResult(
                format = effectiveFormat,
                createdDiagram = createdDiagram,
                importedElementIds = createdElements.map { it.second.objectId },
                importedConnectorIds = createdConnectors.map { it.connectorId },
            )
        }
    }

    private fun materializeDiagramPlacements(
        repo: ModelRepository,
        diagram: EaDiagram,
        createdElements: List<Pair<ParsedElementSpec, EaElement>>,
        createdConnectors: List<EaConnector>,
    ) {
        if (createdElements.isEmpty()) return

        val allHaveExplicitCoords = createdElements.all { it.first.placement != null }
        if (allHaveExplicitCoords) {
            createdElements.forEachIndexed { idx, (spec, el) ->
                val pl = spec.placement!!
                repo.saveDiagramObject(
                    EaDiagramObject(
                        diagramId = diagram.diagramId,
                        objectId = el.objectId,
                        rectLeft = pl.left,
                        rectTop = pl.top,
                        rectRight = pl.right,
                        rectBottom = pl.bottom,
                        sequence = if (pl.sequence > 0) pl.sequence else idx + 1,
                    ),
                )
            }
            return
        }

        if (diagram.diagramType == "Sequence") {
            val lifelineHeight = max(320, 130 + createdConnectors.size * 46)
            var cursorX = 70
            createdElements.forEachIndexed { idx, (spec, el) ->
                val w = if (el.objectType == "Actor") 96 else max(140, spec.name.length * 8 + 44)
                val h = if (el.objectType == "Note") 76 else lifelineHeight
                repo.saveDiagramObject(
                    EaDiagramObject(
                        diagramId = diagram.diagramId,
                        objectId = el.objectId,
                        rectLeft = cursorX,
                        rectTop = 56,
                        rectRight = cursorX + w,
                        rectBottom = 56 + h,
                        sequence = idx + 1,
                    ),
                )
                cursorX += w + 84
            }
            return
        }

        // Compute content-aware initial bounding boxes and run CLayoutManager hierarchical auto-layout
        val initialRects = createdElements.mapIndexed { idx, (spec, el) ->
            val (w, h) = estimateElementDimensions(spec, el)
            val col = idx % 4
            val row = idx / 4
            val left = 64 + col * 260
            val top = 64 + row * 210
            LayoutRect(left = left, top = top, right = left + w, bottom = top + h)
        }

        val lm = CLayoutManager()
        lm.initialize()
        lm.setDocumentSize(1400, 1000)
        createdElements.forEachIndexed { idx, (_, el) ->
            lm.addObject(
                id = el.objectId.toLong(),
                idx = idx,
                flag = false,
                name = el.name,
                rect = initialRects[idx],
                objectType = el.objectType,
            )
        }
        createdConnectors.forEachIndexed { idx, conn ->
            lm.addLink(
                id = conn.connectorId.toLong(),
                srcIdx = idx,
                dstIdx = idx,
                label = conn.name,
                srcObj = conn.startObjectId.toLong(),
                dstObj = conn.endObjectId.toLong(),
            )
        }
        val laidOut = lm.doLayout("Hierarchical")
        createdElements.forEachIndexed { idx, (_, el) ->
            val rect = if (laidOut) lm.getObject(idx)?.rect ?: initialRects[idx] else initialRects[idx]
            repo.saveDiagramObject(
                EaDiagramObject(
                    diagramId = diagram.diagramId,
                    objectId = el.objectId,
                    rectLeft = rect.left,
                    rectTop = rect.top,
                    rectRight = rect.right,
                    rectBottom = rect.bottom,
                    sequence = idx + 1,
                ),
            )
        }
    }

    private fun estimateElementDimensions(spec: ParsedElementSpec, el: EaElement): Pair<Int, Int> {
        return when (el.objectType) {
            "Actor" -> 84 to 118
            "UseCase" -> 165 to 80
            "ChenEntity" -> 150 to 64
            "ChenRelationship" -> 144 to 86
            "ChenAttribute" -> 28 to 28
            else -> {
                val longestMember = maxOf(
                    el.name.length + el.stereotype.length + 4,
                    spec.attributes.maxOfOrNull { it.name.length + it.type.length + 6 } ?: 0,
                    spec.operations.maxOfOrNull { op ->
                        op.name.length + op.returnType.length + op.params.sumOf { it.name.length + it.type.length + 3 } + 6
                    } ?: 0,
                )
                val width = (longestMember * 7 + 46).coerceIn(190, 340)
                val memberRows = spec.attributes.size + spec.operations.size
                val height = (68 + memberRows * 20).coerceIn(104, 380)
                width to height
            }
        }
    }

    private fun collectDescendantPackageIds(rootPkgId: Int, allPackages: List<EaPackage>): Set<Int> {
        val byParent = allPackages.groupBy { it.parentId }
        val visited = LinkedHashSet<Int>()
        val queue = ArrayDeque<Int>()
        visited += rootPkgId
        queue.addLast(rootPkgId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (child in byParent[cur].orEmpty()) {
                if (visited.add(child.packageId)) {
                    queue.addLast(child.packageId)
                }
            }
        }
        return visited
    }

    private fun resolveValidPackageId(repo: ModelRepository, requestedPkgId: Int): Int {
        if (repo.getPackage(requestedPkgId) != null) return requestedPkgId
        val all = repo.getAllPackages()
        if (all.isNotEmpty()) return (all.firstOrNull { it.parentId == 0 } ?: all.first()).packageId
        return repo.savePackage(EaPackage(name = "Model", parentId = 0, tpos = 1)).packageId
    }

    private val NON_DIRECTIONAL_CONNECTOR_TYPES = setOf(
        "NoteLink",
        "Assembly",
        "CommunicationPath",
        "Nesting",
        "ChenLink",
        "ChenAttrLink",
        "ChenSpecLink",
    )
}
