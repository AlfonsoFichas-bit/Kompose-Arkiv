package com.example.komposearkiv.diagram.export

import androidx.compose.ui.geometry.Offset
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.diagram.canvas.ConnectorRouter
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.ParallelConnectorSpec
import com.example.komposearkiv.diagram.canvas.toRect
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.chen.ChenErSvgExporter
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure native Kotlin vector SVG exporter for [DiagramRenderSnapshot].
 * Produces standalone W3C SVG 1.1 vector graphics with full UML 2.5, ERD Crow's Foot,
 * Sequence Lifeline/Fragment, Component, Deployment Node, Database, State, Activity, and Requirement shapes.
 */
object DiagramSvgExporter {

    fun exportToSvg(
        snapshot: DiagramRenderSnapshot,
        diagramName: String = "Diagram",
        routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
        fontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT,
        compositeObjectIds: Set<Int> = emptySet(),
    ): String {
        val objects = snapshot.diagramObjects
        val bounds = ChenErGeometry.computeExpandedDiagramBounds(objects, snapshot.elementsById)
        val minX = bounds[0]
        val minY = bounds[1]
        val maxX = bounds[2]
        val maxY = bounds[3]
        val margin = 48
        val originX = if (objects.isEmpty()) 0 else minX - margin
        val originY = if (objects.isEmpty()) 0 else minY - margin
        val width = if (objects.isEmpty()) 800 else max(480, (maxX - minX) + margin * 2)
        val height = if (objects.isEmpty()) 600 else max(360, (maxY - minY) + margin * 2)

        val rectByObjectId = objects.associate { it.objectId to it.toRect() }
        val lifelineIds = snapshot.elementsById.values
            .filter { it.objectType == "Lifeline" }
            .map { it.objectId }
            .toSet()

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="$originX $originY $width $height" width="$width" height="$height" font-family="${fontSpec.svgFontFamilyCss}">""")
            appendLine("""  <title>${escapeXml(diagramName)}</title>""")
            appendLine("""  <defs>""")
            appendLine("""    <filter id="fluentShadow" x="-4%" y="-4%" width="110%" height="112%">""")
            appendLine("""      <feDropShadow dx="0" dy="2" stdDeviation="2.5" flood-color="#0F172A" flood-opacity="0.07" />""")
            appendLine("""    </filter>""")
            appendLine("""  </defs>""")
            appendLine("""  <rect x="$originX" y="$originY" width="$width" height="$height" fill="#FFFFFF" />""")

            // 1. Containers first, then regular nodes (defer ChenAttribute until after antenna stems)
            val sortedObjects = objects.sortedWith(
                compareBy<EaDiagramObject> {
                    val t = snapshot.elementsById[it.objectId]?.objectType
                    if (t in setOf("Boundary", "Swimlane", "Fragment", "Package")) 0 else 1
                }.thenBy { it.sequence },
            )
            val deferredChenAttributes = ArrayList<EaDiagramObject>()

            for (obj in sortedObjects) {
                val el = snapshot.elementsById[obj.objectId] ?: continue
                if (el.objectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE) {
                    deferredChenAttributes.add(obj)
                    continue
                }
                val x = min(obj.rectLeft, obj.rectRight)
                val y = min(obj.rectTop, obj.rectBottom)
                val w = max(20, kotlin.math.abs(obj.rectRight - obj.rectLeft))
                val h = max(14, kotlin.math.abs(obj.rectBottom - obj.rectTop))
                val fillHex = rgbIntToHex(el.backcolor, "#FFFFFF")
                val strokeHex = rgbIntToHex(el.bordercolor, "#334155")
                val textHex = rgbIntToHex(el.fontcolor, "#0F172A")
                val strokeW = el.borderWidth.coerceIn(1, 5)

                when (el.objectType) {
                    ChenErGeometry.OBJ_CHEN_ENTITY,
                    ChenErGeometry.OBJ_CHEN_RELATIONSHIP,
                    ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
                    -> {
                        val subtypeCenters = if (el.objectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION) {
                            ChenErGeometry.collectConnectedSubtypeCenters(
                                specializationId = el.objectId,
                                triangleRect = rectByObjectId[el.objectId] ?: obj.toRect(),
                                connectors = snapshot.connectors,
                                rectByObjectId = rectByObjectId,
                                elementsById = snapshot.elementsById,
                            )
                        } else {
                            emptyList()
                        }
                        ChenErSvgExporter.appendNodeSvg(this, el, x, y, w, h, fontSpec.fontScale, subtypeCenters)
                    }

                    "Lifeline" -> {
                        val cx = x + w / 2
                        val headH = min(46, h)
                        val headFill = rgbIntToHex(el.backcolor, "#EFF6FF")
                        val headStroke = rgbIntToHex(el.bordercolor, "#0078D4")
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$headH" rx="5" fill="$headFill" stroke="$headStroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                        if (el.stereotype.isNotBlank()) {
                            appendLine("""  <text x="$cx" y="${y + 16}" text-anchor="middle" font-size="10" fill="#475569">«${escapeXml(el.stereotype)}»</text>""")
                            appendLine("""  <text x="$cx" y="${y + 32}" text-anchor="middle" font-size="12" font-weight="600" fill="$textHex">:${escapeXml(el.name)}</text>""")
                        } else {
                            appendLine("""  <text x="$cx" y="${y + 27}" text-anchor="middle" font-size="12" font-weight="600" fill="$textHex">:${escapeXml(el.name)}</text>""")
                        }
                        appendLine("""  <line x1="$cx" y1="${y + headH}" x2="$cx" y2="${y + h}" stroke="#64748B" stroke-width="1.5" stroke-dasharray="6,5" />""")
                        if (h > headH + 40) {
                            appendLine("""  <rect x="${cx - 6}" y="${y + headH + 18}" width="12" height="${h - headH - 36}" rx="2" fill="#DBEAFE" stroke="#0078D4" stroke-width="1.2" />""")
                        }
                    }

                    "Fragment" -> {
                        val op = el.stereotype.ifBlank { "alt" }
                        val tagW = max(46, op.length * 9 + 18)
                        val tagH = 22
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="3" fill="#F8FAFC" fill-opacity="0.35" stroke="#475569" stroke-width="1.4" />""")
                        appendLine("""  <polygon points="$x,$y ${x + tagW},$y ${x + tagW},${y + tagH - 7} ${x + tagW - 8},${y + tagH} $x,${y + tagH}" fill="#E2E8F0" stroke="#475569" stroke-width="1.2" />""")
                        appendLine("""  <text x="${x + 8}" y="${y + 15}" font-size="11" font-weight="700" fill="#1E293B">${escapeXml(op)}</text>""")
                        val guard = el.note.ifBlank { if (el.name.isNotBlank()) "[${el.name}]" else "" }
                        if (guard.isNotBlank()) {
                            appendLine("""  <text x="${x + tagW + 10}" y="${y + 15}" font-size="11" fill="#334155">${escapeXml(guard)}</text>""")
                        }
                    }

                    "UseCase" -> {
                        val cx = x + w / 2
                        val cy = y + h / 2
                        val ucFill = rgbIntToHex(el.backcolor, "#EFF6FF")
                        val ucStroke = rgbIntToHex(el.bordercolor, "#0078D4")
                        appendLine("""  <ellipse cx="$cx" cy="$cy" rx="${w / 2}" ry="${h / 2}" fill="$ucFill" stroke="$ucStroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                        if (el.stereotype.isNotBlank()) {
                            appendLine("""  <text x="$cx" y="${cy - 5}" text-anchor="middle" font-size="10" fill="#475569">«${escapeXml(el.stereotype)}»</text>""")
                            appendLine("""  <text x="$cx" y="${cy + 10}" text-anchor="middle" font-size="12" font-weight="600" fill="$textHex">${escapeXml(el.name)}</text>""")
                        } else {
                            appendLine("""  <text x="$cx" y="${cy + 4}" text-anchor="middle" font-size="12" font-weight="600" fill="$textHex">${escapeXml(el.name)}</text>""")
                        }
                    }

                    "Actor" -> {
                        val cx = x + w / 2
                        val actorStroke = rgbIntToHex(el.bordercolor, "#1E293B")
                        appendLine("""  <circle cx="$cx" cy="${y + 14}" r="9" fill="#FFFFFF" stroke="$actorStroke" stroke-width="1.9" />""")
                        appendLine("""  <line x1="$cx" y1="${y + 23}" x2="$cx" y2="${y + 49}" stroke="$actorStroke" stroke-width="1.9" />""")
                        appendLine("""  <line x1="${cx - 15}" y1="${y + 33}" x2="${cx + 15}" y2="${y + 33}" stroke="$actorStroke" stroke-width="1.9" />""")
                        appendLine("""  <line x1="$cx" y1="${y + 49}" x2="${cx - 13}" y2="${y + 68}" stroke="$actorStroke" stroke-width="1.9" />""")
                        appendLine("""  <line x1="$cx" y1="${y + 49}" x2="${cx + 13}" y2="${y + 68}" stroke="$actorStroke" stroke-width="1.9" />""")
                        appendLine("""  <text x="$cx" y="${y + h - 4}" text-anchor="middle" font-size="11.5" font-weight="600" fill="$textHex">${escapeXml(el.name)}</text>""")
                    }

                    "Database" -> {
                        val ry = min(14, max(8, h / 6))
                        val rx = w / 2
                        val cx = x + rx
                        val dbFill = rgbIntToHex(el.backcolor, "#F0F9FF")
                        val dbTopFill = rgbIntToHex(el.backcolor, "#E0F2FE")
                        val dbStroke = rgbIntToHex(el.bordercolor, "#0284C7")
                        appendLine("""  <path d="M $x ${y + ry} L $x ${y + h - ry} A $rx $ry 0 0 0 ${x + w} ${y + h - ry} L ${x + w} ${y + ry} Z" fill="$dbFill" stroke="$dbStroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                        appendLine("""  <ellipse cx="$cx" cy="${y + ry}" rx="$rx" ry="$ry" fill="$dbTopFill" stroke="$dbStroke" stroke-width="$strokeW" />""")
                        if (el.stereotype.isNotBlank()) {
                            appendLine("""  <text x="$cx" y="${y + h / 2}" text-anchor="middle" font-size="10" fill="#0369A1">«${escapeXml(el.stereotype)}»</text>""")
                            appendLine("""  <text x="$cx" y="${y + h / 2 + 15}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        } else {
                            appendLine("""  <text x="$cx" y="${y + h / 2 + 8}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        }
                    }

                    "Table" -> {
                        val stNorm = el.stereotype.trim().lowercase()
                        val isView = stNorm == "view" || stNorm == "vista"
                        val isJunction = "junc" in stNorm || "assoc" in stNorm || "bridge" in stNorm
                        val tblStroke = rgbIntToHex(el.bordercolor, if (isView) "#1D4ED8" else if (isJunction) "#B45309" else "#059669")
                        val headerFill = rgbIntToHex(el.backcolor, if (isView) "#EAF3FE" else if (isJunction) "#FEF7E0" else "#EAF7F0")
                        val kindLabel = if (isView) "VIEW" else if (isJunction) "ASSOC" else "TABLE"
                        val headerH = min(32, h)
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="5" fill="#FFFFFF" stroke="$tblStroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$headerH" rx="5" fill="$headerFill" />""")
                        if (h > headerH && headerH > 6) {
                            appendLine("""  <rect x="${x + 1}" y="${y + headerH - 6}" width="${w - 2}" height="6" fill="$headerFill" />""")
                            appendLine("""  <line x1="$x" y1="${y + headerH}" x2="${x + w}" y2="${y + headerH}" stroke="$tblStroke" stroke-width="1.1" />""")
                        }
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="5" fill="none" stroke="$tblStroke" stroke-width="$strokeW" />""")
                        appendLine("""  <text x="${x + 12}" y="${y + 21}" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        appendLine("""  <text x="${x + w - 10}" y="${y + 20}" text-anchor="end" font-size="9" font-weight="700" fill="$tblStroke">$kindLabel</text>""")

                        var rowY = y + headerH + 17
                        val attrs = snapshot.attributesByObjectId[el.objectId].orEmpty()
                        for (attr in attrs) {
                            if (rowY > y + h - 6) break
                            val keyKind = attr.stereotype.uppercase()
                            var nameOffset = x + 10
                            if (keyKind in setOf("PK", "FK", "UQ")) {
                                val (bg, fg) = when (keyKind) {
                                    "PK" -> "#FEF3C7" to "#B45309"
                                    "FK" -> "#DBEAFE" to "#1D4ED8"
                                    else -> "#F3E8FF" to "#6D28D9"
                                }
                                appendLine("""  <rect x="${x + 8}" y="${rowY - 10}" width="22" height="13" rx="3" fill="$bg" />""")
                                appendLine("""  <text x="${x + 19}" y="${rowY - 1}" text-anchor="middle" font-size="8.5" font-weight="700" fill="$fg">${escapeXml(keyKind)}</text>""")
                                nameOffset = x + 36
                            }
                            appendLine("""  <text x="$nameOffset" y="$rowY" font-size="11" font-weight="${if (keyKind == "PK") "600" else "400"}" fill="$textHex">${escapeXml(attr.name)}</text>""")
                            appendLine("""  <text x="${x + w - 10}" y="$rowY" text-anchor="end" font-size="10.5" fill="#64748B">${escapeXml(attr.type)}</text>""")
                            rowY += 18
                        }
                    }

                    "Node", "Device" -> {
                        val d = 12
                        val nodeFill = rgbIntToHex(el.backcolor, "#F8FAFC")
                        val nodeStroke = rgbIntToHex(el.bordercolor, "#334155")
                        val frontW = max(20, w - d)
                        val frontH = max(20, h - d)
                        val fx = x
                        val fy = y + d
                        appendLine("""  <polygon points="$fx,$fy ${fx + d},$y ${fx + frontW + d},$y ${fx + frontW},$fy" fill="#E2E8F0" stroke="$nodeStroke" stroke-width="$strokeW" />""")
                        appendLine("""  <polygon points="${fx + frontW},$fy ${fx + frontW + d},$y ${fx + frontW + d},${y + frontH} ${fx + frontW},${fy + frontH}" fill="#CBD5E1" stroke="$nodeStroke" stroke-width="$strokeW" />""")
                        appendLine("""  <rect x="$fx" y="$fy" width="$frontW" height="$frontH" fill="$nodeFill" stroke="$nodeStroke" stroke-width="$strokeW" />""")
                        if (el.stereotype.isNotBlank()) {
                            appendLine("""  <text x="${fx + frontW / 2}" y="${fy + 22}" text-anchor="middle" font-size="10" fill="#475569">«${escapeXml(el.stereotype)}»</text>""")
                            appendLine("""  <text x="${fx + frontW / 2}" y="${fy + 39}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        } else {
                            appendLine("""  <text x="${fx + frontW / 2}" y="${fy + 30}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        }
                    }

                    "Component" -> {
                        val compFill = rgbIntToHex(el.backcolor, "#F8FAFC")
                        val compStroke = rgbIntToHex(el.bordercolor, "#0078D4")
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="6" fill="$compFill" stroke="$compStroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                        val ix = x + w - 24
                        val iy = y + 10
                        appendLine("""  <rect x="$ix" y="$iy" width="14" height="16" rx="1.5" fill="#FFFFFF" stroke="$compStroke" stroke-width="1.2" />""")
                        appendLine("""  <rect x="${ix - 4}" y="${iy + 3}" width="7" height="4" fill="#FFFFFF" stroke="$compStroke" stroke-width="1.1" />""")
                        appendLine("""  <rect x="${ix - 4}" y="${iy + 9}" width="7" height="4" fill="#FFFFFF" stroke="$compStroke" stroke-width="1.1" />""")
                        val stereo = el.stereotype.ifBlank { "component" }
                        appendLine("""  <text x="${x + w / 2}" y="${y + 26}" text-anchor="middle" font-size="10" fill="#475569">«${escapeXml(stereo)}»</text>""")
                        appendLine("""  <text x="${x + w / 2}" y="${y + 45}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                    }

                    "Requirement" -> {
                        val statusColor = when (el.status.lowercase()) {
                            "approved", "implemented", "validated" -> "#10B981"
                            "mandatory" -> "#EF4444"
                            else -> "#0078D4"
                        }
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="6" fill="#FFFFFF" stroke="#CBD5E1" stroke-width="1.3" filter="url(#fluentShadow)" />""")
                        appendLine("""  <rect x="$x" y="$y" width="6" height="$h" rx="3" fill="$statusColor" />""")
                        val stereo = el.stereotype.ifBlank { "requirement" }
                        appendLine("""  <text x="${x + 14}" y="${y + 18}" font-size="9.5" font-weight="700" fill="$statusColor">«${escapeXml(stereo)}»  [${escapeXml(el.status)}]</text>""")
                        appendLine("""  <text x="${x + 14}" y="${y + 35}" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        if (el.note.isNotBlank() && h > 54) {
                            val snippet = el.note.take(46) + if (el.note.length > 46) "…" else ""
                            appendLine("""  <text x="${x + 14}" y="${y + 54}" font-size="10.5" fill="#475569">${escapeXml(snippet)}</text>""")
                        }
                    }

                    "State", "Action" -> {
                        val stFill = rgbIntToHex(el.backcolor, "#F8FAFC")
                        val stStroke = rgbIntToHex(el.bordercolor, "#0078D4")
                        val rx = if (el.objectType == "Action") min(18, h / 2) else 14
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="$rx" fill="$stFill" stroke="$stStroke" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                        if (el.objectType == "State" && h > 56) {
                            appendLine("""  <line x1="$x" y1="${y + 30}" x2="${x + w}" y2="${y + 30}" stroke="$stStroke" stroke-width="1" />""")
                            appendLine("""  <text x="${x + w / 2}" y="${y + 20}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                            val ops = snapshot.operationsByObjectId[el.objectId].orEmpty()
                            var ry = y + 46
                            ops.take(3).forEach { op ->
                                if (ry <= y + h - 6) {
                                    appendLine("""  <text x="${x + 10}" y="$ry" font-size="10.5" fill="#334155">${escapeXml("do / ${op.name}()")}</text>""")
                                    ry += 15
                                }
                            }
                        } else {
                            appendLine("""  <text x="${x + w / 2}" y="${y + h / 2 + 4}" text-anchor="middle" font-size="12" font-weight="600" fill="$textHex">${escapeXml(el.name)}</text>""")
                        }
                    }

                    "Decision", "Merge" -> {
                        val cx = x + w / 2
                        val cy = y + h / 2
                        appendLine("""  <polygon points="$cx,$y ${x + w},$cy $cx,${y + h} $x,$cy" fill="#FEFCE8" stroke="#CA8A04" stroke-width="1.8" />""")
                        if (el.name.isNotBlank()) {
                            appendLine("""  <text x="$cx" y="${y + h + 14}" text-anchor="middle" font-size="10.5" fill="$textHex">${escapeXml(el.name)}</text>""")
                        }
                    }

                    "InitialState", "StateNode" -> {
                        val r = min(w, h) / 2
                        appendLine("""  <circle cx="${x + w / 2}" cy="${y + h / 2}" r="$r" fill="#0F172A" />""")
                    }

                    "FinalState" -> {
                        val r = min(w, h) / 2
                        val cx = x + w / 2
                        val cy = y + h / 2
                        appendLine("""  <circle cx="$cx" cy="$cy" r="$r" fill="#FFFFFF" stroke="#0F172A" stroke-width="2" />""")
                        appendLine("""  <circle cx="$cx" cy="$cy" r="${max(3, r - 5)}" fill="#0F172A" />""")
                    }

                    "FlowFinal" -> {
                        val r = min(w, h) / 2
                        val cx = x + w / 2
                        val cy = y + h / 2
                        val d = (r * 0.68f).roundToInt()
                        appendLine("""  <circle cx="$cx" cy="$cy" r="$r" fill="#FFFFFF" stroke="#0F172A" stroke-width="2" />""")
                        appendLine("""  <line x1="${cx - d}" y1="${cy - d}" x2="${cx + d}" y2="${cy + d}" stroke="#0F172A" stroke-width="1.6" />""")
                        appendLine("""  <line x1="${cx - d}" y1="${cy + d}" x2="${cx + d}" y2="${cy - d}" stroke="#0F172A" stroke-width="1.6" />""")
                    }

                    "ForkJoin" -> {
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="3" fill="#0F172A" />""")
                    }

                    "Artifact" -> {
                        val artFill = rgbIntToHex(el.backcolor, "#FFFFFF")
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" fill="$artFill" stroke="$strokeHex" stroke-width="$strokeW" />""")
                        appendLine("""  <text x="${x + 10}" y="${y + 20}" font-size="10" font-style="italic" fill="#475569">«artifact»</text>""")
                        appendLine("""  <text x="${x + 10}" y="${y + 38}" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                    }

                    "Note" -> {
                        val fold = 14
                        appendLine("""  <polygon points="$x,$y ${x + w - fold},$y ${x + w},${y + fold} ${x + w},${y + h} $x,${y + h}" fill="#FEFCE8" stroke="#CA8A04" stroke-width="1.2" />""")
                        appendLine("""  <polyline points="${x + w - fold},$y ${x + w - fold},${y + fold} ${x + w},${y + fold}" fill="none" stroke="#CA8A04" stroke-width="1.2" />""")
                        appendLine("""  <text x="${x + 10}" y="${y + 20}" font-size="11.5" font-weight="600" fill="#713F12">${escapeXml(el.name)}</text>""")
                        if (el.note.isNotBlank()) {
                            el.note.chunked(32).take(4).forEachIndexed { idx, line ->
                                val ly = y + 36 + idx * 14
                                if (ly < y + h - 4) {
                                    appendLine("""  <text x="${x + 10}" y="$ly" font-size="10.5" fill="#854D0E">${escapeXml(line)}</text>""")
                                }
                            }
                        }
                    }

                    "Package" -> {
                        val tabW = min(84, w / 2)
                        val tabH = 18
                        val pkgFill = rgbIntToHex(el.backcolor, "#F8FAFC")
                        appendLine("""  <rect x="$x" y="$y" width="$tabW" height="$tabH" rx="2" fill="#E2E8F0" stroke="$strokeHex" stroke-width="$strokeW" />""")
                        appendLine("""  <rect x="$x" y="${y + tabH - 1}" width="$w" height="${max(20, h - tabH)}" rx="3" fill="$pkgFill" stroke="$strokeHex" stroke-width="$strokeW" />""")
                        appendLine("""  <text x="${x + 12}" y="${y + tabH + 22}" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                    }

                    "Swimlane" -> {
                        val headH = min(28, h)
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" fill="#F8FAFC" fill-opacity="0.45" stroke="#334155" stroke-width="1.4" />""")
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$headH" fill="#EAF0F8" stroke="#334155" stroke-width="1.2" />""")
                        appendLine("""  <text x="${x + w / 2}" y="${y + 19}" text-anchor="middle" font-size="11.5" font-weight="700" fill="#1E293B">${escapeXml(el.name)}</text>""")
                    }

                    "Boundary" -> {
                        val stLower = el.stereotype.trim().lowercase()
                        val dashed = stLower in setOf("context", "vpc", "subnet", "zone", "cloud", "enterprise")
                        val dashAttr = if (dashed) """ stroke-dasharray="8,5"""" else ""
                        val bndFill = rgbIntToHex(el.backcolor, "#FAFBFD")
                        val bndStroke = rgbIntToHex(el.bordercolor, "#334155")
                        val headH = min(28, h)
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="4" fill="$bndFill" stroke="$bndStroke" stroke-width="1.7"$dashAttr filter="url(#fluentShadow)" />""")
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$headH" rx="4" fill="#F1F5F9" />""")
                        if (h > headH + 4) {
                            appendLine("""  <line x1="$x" y1="${y + headH}" x2="${x + w}" y2="${y + headH}" stroke="#CBD5E1" stroke-width="1" />""")
                        }
                        val showStereo = el.stereotype.isNotBlank() && stLower !in setOf("system", "subject")
                        val label = if (showStereo) "«${el.stereotype}» ${el.name}" else el.name
                        appendLine("""  <text x="${x + w / 2}" y="${y + 19}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(label)}</text>""")
                    }

                    else -> {
                        val headerFill = when {
                            el.backcolor >= 0 -> fillHex
                            el.objectType == "Interface" -> "#EEF2FF"
                            el.objectType == "Enumeration" -> "#FEF3C7"
                            else -> "#EFF6FF"
                        }
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$h" rx="6" fill="$fillHex" stroke="$strokeHex" stroke-width="$strokeW" filter="url(#fluentShadow)" />""")
                        val headerH = if (el.stereotype.isNotBlank()) min(40, h) else min(32, h)
                        appendLine("""  <rect x="$x" y="$y" width="$w" height="$headerH" rx="6" fill="$headerFill" stroke="$strokeHex" stroke-width="1" />""")
                        if (el.stereotype.isNotBlank()) {
                            appendLine("""  <text x="${x + w / 2}" y="${y + 15}" text-anchor="middle" font-size="10" fill="#475569">«${escapeXml(el.stereotype)}»</text>""")
                            appendLine("""  <text x="${x + w / 2}" y="${y + 31}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        } else {
                            appendLine("""  <text x="${x + w / 2}" y="${y + 21}" text-anchor="middle" font-size="12" font-weight="700" fill="$textHex">${escapeXml(el.name)}</text>""")
                        }

                        var rowY = y + headerH + 16
                        val attrs = snapshot.attributesByObjectId[el.objectId].orEmpty()
                        for (attr in attrs) {
                            if (rowY > y + h - 6) break
                            val vis = when (attr.scope) {
                                "Private" -> "-"
                                "Protected" -> "#"
                                else -> "+"
                            }
                            appendLine("""  <text x="${x + 10}" y="$rowY" font-size="11" fill="$textHex">${escapeXml("$vis ${attr.name}: ${attr.type}")}</text>""")
                            rowY += 16
                        }
                        val ops = snapshot.operationsByObjectId[el.objectId].orEmpty()
                        if (ops.isNotEmpty() && rowY < y + h - 8) {
                            appendLine("""  <line x1="$x" y1="${rowY - 10}" x2="${x + w}" y2="${rowY - 10}" stroke="#CBD5E1" stroke-width="1" />""")
                            for (op in ops) {
                                if (rowY > y + h - 6) break
                                val vis = when (op.scope) {
                                    "Private" -> "-"
                                    "Protected" -> "#"
                                    else -> "+"
                                }
                                val paramsSig = op.params.joinToString(", ") { "${it.name}: ${it.type}" }
                                appendLine("""  <text x="${x + 10}" y="$rowY" font-size="11" fill="$textHex">${escapeXml("$vis ${op.name}($paramsSig): ${op.returnType}")}</text>""")
                                rowY += 16
                            }
                        }
                    }
                }
                if (obj.objectId in compositeObjectIds && w >= 36 && h >= 28) {
                    val bx = x + w - 26
                    val by = y + h - 17
                    appendLine("""  <rect x="$bx" y="$by" width="20" height="12" rx="6" fill="#EFF6FF" stroke="#0078D4" stroke-opacity="0.65" stroke-width="1" />""")
                    appendLine("""  <circle cx="${bx + 7}" cy="${by + 6}" r="2.8" fill="none" stroke="#0078D4" stroke-width="1.3" />""")
                    appendLine("""  <circle cx="${bx + 13}" cy="${by + 6}" r="2.8" fill="none" stroke="#0078D4" stroke-width="1.3" />""")
                    appendLine("""  <line x1="${bx + 8}" y1="${by + 6}" x2="${bx + 12}" y2="${by + 6}" stroke="#0078D4" stroke-width="1.3" />""")
                }
            }

            // 1b. Chen antenna stems before ChenAttribute circles + text halos
            snapshot.connectors.forEach { conn ->
                val srcType = snapshot.elementsById[conn.startObjectId]?.objectType
                val dstType = snapshot.elementsById[conn.endObjectId]?.objectType
                val isAntennaStem = conn.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
                    srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                    dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
                if (!isAntennaStem) return@forEach
                val srcRect = rectByObjectId[conn.startObjectId] ?: return@forEach
                val dstRect = rectByObjectId[conn.endObjectId] ?: return@forEach
                ChenErSvgExporter.appendConnectorSvg(
                    sb = this,
                    conn = conn,
                    srcRect = srcRect,
                    dstRect = dstRect,
                    srcType = srcType,
                    dstType = dstType,
                    routingMode = routingMode,
                    fontScale = fontSpec.fontScale,
                )
            }

            // 1c. ChenAttribute circles + label halos
            for (obj in deferredChenAttributes) {
                val el = snapshot.elementsById[obj.objectId] ?: continue
                val x = min(obj.rectLeft, obj.rectRight)
                val y = min(obj.rectTop, obj.rectBottom)
                val w = max(20, kotlin.math.abs(obj.rectRight - obj.rectLeft))
                val h = max(14, kotlin.math.abs(obj.rectBottom - obj.rectTop))
                ChenErSvgExporter.appendNodeSvg(this, el, x, y, w, h, fontSpec.fontScale)
            }

            // 2. Connectors & UML / Crow's Foot / ChenLink / ChenSpecLink Endings
            val parallelSpecs = ConnectorWaypointCodec.computeParallelSpecs(snapshot.connectors, lifelineIds)
            snapshot.connectors.forEachIndexed { idx, conn ->
                val srcEl = snapshot.elementsById[conn.startObjectId]
                val dstEl = snapshot.elementsById[conn.endObjectId]
                val srcType = srcEl?.objectType
                val dstType = dstEl?.objectType
                val isAntennaStem = conn.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK ||
                    srcType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
                    dstType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
                if (isAntennaStem) return@forEachIndexed

                val srcRect = rectByObjectId[conn.startObjectId] ?: return@forEachIndexed
                val dstRect = rectByObjectId[conn.endObjectId] ?: return@forEachIndexed
                val pSpec = parallelSpecs[conn.connectorId] ?: ParallelConnectorSpec.SINGLE
                val isChenLink = conn.connectorType in ChenErGeometry.CHEN_CONNECTOR_TYPES ||
                    srcType in ChenErGeometry.CHEN_OBJECT_TYPES ||
                    dstType in ChenErGeometry.CHEN_OBJECT_TYPES
                if (isChenLink && conn.connectorType != "NoteLink") {
                    ChenErSvgExporter.appendConnectorSvg(
                        sb = this,
                        conn = conn,
                        srcRect = srcRect,
                        dstRect = dstRect,
                        srcType = srcType,
                        dstType = dstType,
                        routingMode = routingMode,
                        fontScale = fontSpec.fontScale,
                        srcElement = srcEl,
                        dstElement = dstEl,
                        parallelSpec = pSpec,
                    )
                    return@forEachIndexed
                }

                val isSeqLifeline = conn.startObjectId in lifelineIds && conn.endObjectId in lifelineIds
                val pts = ConnectorRouter.computeWaypoints(
                    source = srcRect,
                    target = dstRect,
                    mode = routingMode,
                    connector = conn,
                    isLifelinePair = isSeqLifeline,
                    messageIndex = idx,
                    sourceType = srcType,
                    targetType = dstType,
                    parallelSpec = pSpec,
                )
                if (pts.size < 2) return@forEachIndexed
                val pointsAttr = pts.joinToString(" ") { "${it.x.roundToInt()},${it.y.roundToInt()}" }
                val dashed = conn.connectorType in setOf(
                    "Dependency",
                    "Realisation",
                    "Realization",
                    "Deployment",
                    "Abstraction",
                    "Extension",
                    "Include",
                    "Extend",
                    "ReturnMessage",
                    "NoteLink",
                )
                val dashAttr = if (dashed) """ stroke-dasharray="6,4"""" else ""
                val lineStroke = rgbIntToHex(conn.lineColor, if (conn.connectorType.startsWith("ER")) "#047857" else "#334155")
                appendLine("""  <polyline points="$pointsAttr" fill="none" stroke="$lineStroke" stroke-width="1.5"$dashAttr />""")

                // Source-side diamond, Nesting plus-circle, or ER Crow's Foot head
                val pStart = pts.first()
                val pSecond = pts[1]
                val startAngle = atan2(pSecond.y - pStart.y, pSecond.x - pStart.x)
                val revStartAngle = atan2(pStart.y - pSecond.y, pStart.x - pSecond.x)
                when (conn.connectorType) {
                    "Composition", "Aggregation" -> {
                        val dLen = 11f
                        val dHalf = 0.48f
                        val sx = pStart.x.roundToInt()
                        val sy = pStart.y.roundToInt()
                        val lx = (pStart.x + dLen * cos(startAngle - dHalf)).roundToInt()
                        val ly = (pStart.y + dLen * sin(startAngle - dHalf)).roundToInt()
                        val rx = (pStart.x + dLen * cos(startAngle + dHalf)).roundToInt()
                        val ry = (pStart.y + dLen * sin(startAngle + dHalf)).roundToInt()
                        val bx = (pStart.x + dLen * 1.85f * cos(startAngle)).roundToInt()
                        val by = (pStart.y + dLen * 1.85f * sin(startAngle)).roundToInt()
                        val fill = if (conn.connectorType == "Composition") "#1E293B" else "#FFFFFF"
                        appendLine("""  <polygon points="$sx,$sy $lx,$ly $bx,$by $rx,$ry" fill="$fill" stroke="#1E293B" stroke-width="1.4" />""")
                    }

                    "Nesting" -> {
                        val r = 6.5f
                        val cx = (pStart.x + cos(startAngle) * r).roundToInt()
                        val cy = (pStart.y + sin(startAngle) * r).roundToInt()
                        appendLine("""  <circle cx="$cx" cy="$cy" r="6.5" fill="#FFFFFF" stroke="$lineStroke" stroke-width="1.4" />""")
                        appendLine("""  <line x1="${cx - 4}" y1="$cy" x2="${cx + 4}" y2="$cy" stroke="$lineStroke" stroke-width="1.3" />""")
                        appendLine("""  <line x1="$cx" y1="${cy - 4}" x2="$cx" y2="${cy + 4}" stroke="$lineStroke" stroke-width="1.3" />""")
                    }

                    "EROneToMany", "ERZeroToMany", "EROneToOne" -> {
                        appendSvgCrowsFootHead(this, pStart, revStartAngle, conn.sourceCard.ifBlank { "1" }, lineStroke)
                    }

                    "ERManyToMany" -> {
                        appendSvgCrowsFootHead(this, pStart, revStartAngle, conn.sourceCard.ifBlank { "0..*" }, lineStroke)
                    }

                    "Association", "CommunicationPath" -> {
                        val toSource = conn.sourceIsNavigable ||
                            (conn.destIsNavigable && conn.direction == "Destination -> Source")
                        if (toSource) {
                            val sLen = 10.5f
                            val sx1 = (pStart.x - sLen * cos(revStartAngle - 0.45f)).roundToInt()
                            val sy1 = (pStart.y - sLen * sin(revStartAngle - 0.45f)).roundToInt()
                            val sx2 = (pStart.x - sLen * cos(revStartAngle + 0.45f)).roundToInt()
                            val sy2 = (pStart.y - sLen * sin(revStartAngle + 0.45f)).roundToInt()
                            appendLine("""  <polyline points="$sx1,$sy1 ${pStart.x.roundToInt()},${pStart.y.roundToInt()} $sx2,$sy2" fill="none" stroke="$lineStroke" stroke-width="1.5" />""")
                        }
                    }
                }

                // Target-side arrowhead or ER Crow's Foot
                val pPrev = pts[pts.size - 2]
                val pTip = pts.last()
                val angle = atan2(pTip.y - pPrev.y, pTip.x - pPrev.x)
                val aLen = 10.5f
                val x1 = (pTip.x - aLen * cos(angle - 0.45f)).roundToInt()
                val y1 = (pTip.y - aLen * sin(angle - 0.45f)).roundToInt()
                val x2 = (pTip.x - aLen * cos(angle + 0.45f)).roundToInt()
                val y2 = (pTip.y - aLen * sin(angle + 0.45f)).roundToInt()
                val tipX = pTip.x.roundToInt()
                val tipY = pTip.y.roundToInt()

                when (conn.connectorType) {
                    "Generalization", "Realisation", "Realization" -> {
                        appendLine("""  <polygon points="$tipX,$tipY $x1,$y1 $x2,$y2" fill="#FFFFFF" stroke="#334155" stroke-width="1.5" />""")
                    }

                    "Sequence", "SyncMessage" -> {
                        appendLine("""  <polygon points="$tipX,$tipY $x1,$y1 $x2,$y2" fill="#1E293B" stroke="#1E293B" stroke-width="1.2" />""")
                    }

                    "EROneToOne" -> {
                        appendSvgCrowsFootHead(this, pTip, angle, conn.destCard.ifBlank { "0..1" }, lineStroke)
                    }

                    "EROneToMany", "ERZeroToMany", "ERManyToMany" -> {
                        appendSvgCrowsFootHead(this, pTip, angle, conn.destCard.ifBlank { "0..*" }, lineStroke)
                    }

                    "Association", "CommunicationPath" -> {
                        val toSource = conn.sourceIsNavigable ||
                            (conn.destIsNavigable && conn.direction == "Destination -> Source")
                        val toTarget = !toSource && conn.destIsNavigable && conn.direction != "Unspecified"
                        if (toTarget) {
                            appendLine("""  <polyline points="$x1,$y1 $tipX,$tipY $x2,$y2" fill="none" stroke="$lineStroke" stroke-width="1.5" />""")
                        }
                    }

                    "Composition", "Aggregation" -> {
                        if (conn.destIsNavigable && conn.direction.contains("->")) {
                            appendLine("""  <polyline points="$x1,$y1 $tipX,$tipY $x2,$y2" fill="none" stroke="$lineStroke" stroke-width="1.5" />""")
                        }
                    }

                    "NoteLink", "Assembly", "Nesting" -> Unit

                    else -> {
                        appendLine("""  <polyline points="$x1,$y1 $tipX,$tipY $x2,$y2" fill="none" stroke="$lineStroke" stroke-width="1.5" />""")
                    }
                }

                // Role / Multiplicity labels
                val isPhysicalEr = conn.connectorType.startsWith("ER")
                val srcEndLabel = if (isPhysicalEr) conn.sourceRole.trim() else listOf(conn.sourceRole, conn.sourceCard).filter { it.isNotBlank() }.joinToString(" ")
                if (srcEndLabel.isNotBlank()) {
                    val sx = (pStart.x + 18f * cos(startAngle) - 8f * sin(startAngle)).roundToInt()
                    val sy = (pStart.y + 18f * sin(startAngle) + 8f * cos(startAngle)).roundToInt()
                    appendLine("""  <text x="$sx" y="$sy" font-size="10" fill="#475569">${escapeXml(srcEndLabel)}</text>""")
                }
                val dstEndLabel = if (isPhysicalEr) conn.destRole.trim() else listOf(conn.destRole, conn.destCard).filter { it.isNotBlank() }.joinToString(" ")
                if (dstEndLabel.isNotBlank()) {
                    val dx = (pTip.x - 20f * cos(angle) - 8f * sin(angle)).roundToInt()
                    val dy = (pTip.y - 20f * sin(angle) + 8f * cos(angle)).roundToInt()
                    appendLine("""  <text x="$dx" y="$dy" font-size="10" fill="#475569">${escapeXml(dstEndLabel)}</text>""")
                }

                val midIdx = pts.size / 2
                val mid = Offset((pts[midIdx - 1].x + pts[midIdx].x) * 0.5f, (pts[midIdx - 1].y + pts[midIdx].y) * 0.5f)
                val label = buildString {
                    if (conn.seqNo > 0 && isSeqLifeline) append("${conn.seqNo}: ")
                    if (conn.stereotype.isNotBlank()) append("«${conn.stereotype}» ")
                    if (conn.name.isNotBlank()) append(conn.name)
                }.trim()
                if (label.isNotBlank()) {
                    val pillW = max(36, label.length * 6 + 12)
                    appendLine("""  <rect x="${mid.x.roundToInt() - pillW / 2}" y="${(mid.y - 17f).roundToInt()}" width="$pillW" height="15" rx="3" fill="#FFFFFF" fill-opacity="0.9" />""")
                    appendLine("""  <text x="${mid.x.roundToInt()}" y="${(mid.y - 6f).roundToInt()}" text-anchor="middle" font-size="10.5" font-weight="500" fill="#1E293B">${escapeXml(label)}</text>""")
                }
            }

            appendLine("""</svg>""")
        }
    }

    private fun appendSvgCrowsFootHead(
        sb: StringBuilder,
        tip: Offset,
        angle: Float,
        cardinality: String,
        colorHex: String,
    ) {
        val dirX = cos(angle)
        val dirY = sin(angle)
        val perpX = -dirY
        val perpY = dirX

        val isMany = "*" in cardinality || "N" in cardinality.uppercase() || "M" in cardinality.uppercase()
        val isZero = "0" in cardinality

        if (isMany) {
            val forkBackX = (tip.x - dirX * 11f).roundToInt()
            val forkBackY = (tip.y - dirY * 11f).roundToInt()
            val w1x = (tip.x + perpX * 6.5f).roundToInt()
            val w1y = (tip.y + perpY * 6.5f).roundToInt()
            val w2x = (tip.x - perpX * 6.5f).roundToInt()
            val w2y = (tip.y - perpY * 6.5f).roundToInt()
            sb.appendLine("""  <line x1="$forkBackX" y1="$forkBackY" x2="$w1x" y2="$w1y" stroke="$colorHex" stroke-width="1.6" />""")
            sb.appendLine("""  <line x1="$forkBackX" y1="$forkBackY" x2="$w2x" y2="$w2y" stroke="$colorHex" stroke-width="1.6" />""")
            if (isZero) {
                val cx = (tip.x - dirX * 16f).roundToInt()
                val cy = (tip.y - dirY * 16f).roundToInt()
                sb.appendLine("""  <circle cx="$cx" cy="$cy" r="3.8" fill="#FFFFFF" stroke="$colorHex" stroke-width="1.4" />""")
            } else {
                val bx = tip.x - dirX * 14f
                val by = tip.y - dirY * 14f
                sb.appendLine("""  <line x1="${(bx - perpX * 5.5f).roundToInt()}" y1="${(by - perpY * 5.5f).roundToInt()}" x2="${(bx + perpX * 5.5f).roundToInt()}" y2="${(by + perpY * 5.5f).roundToInt()}" stroke="$colorHex" stroke-width="1.6" />""")
            }
        } else {
            val b1x = tip.x - dirX * 7f
            val b1y = tip.y - dirY * 7f
            sb.appendLine("""  <line x1="${(b1x - perpX * 5.5f).roundToInt()}" y1="${(b1y - perpY * 5.5f).roundToInt()}" x2="${(b1x + perpX * 5.5f).roundToInt()}" y2="${(b1y + perpY * 5.5f).roundToInt()}" stroke="$colorHex" stroke-width="1.6" />""")
            if (isZero) {
                val cx = (tip.x - dirX * 14.5f).roundToInt()
                val cy = (tip.y - dirY * 14.5f).roundToInt()
                sb.appendLine("""  <circle cx="$cx" cy="$cy" r="3.8" fill="#FFFFFF" stroke="$colorHex" stroke-width="1.4" />""")
            } else {
                val b2x = tip.x - dirX * 12f
                val b2y = tip.y - dirY * 12f
                sb.appendLine("""  <line x1="${(b2x - perpX * 5.5f).roundToInt()}" y1="${(b2y - perpY * 5.5f).roundToInt()}" x2="${(b2x + perpX * 5.5f).roundToInt()}" y2="${(b2y + perpY * 5.5f).roundToInt()}" stroke="$colorHex" stroke-width="1.6" />""")
            }
        }
    }

    private fun rgbIntToHex(rgb: Int, fallback: String): String {
        if (rgb < 0) return fallback
        val hex = (rgb and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
        return "#$hex"
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
