package com.example.komposearkiv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.ConnectorRelationshipPresets
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConnectorPropertiesContent(
    connector: EaConnector,
    onUpdateConnector: (EaConnector) -> Unit,
    diagramType: String? = null,
    sourceObjectType: String? = null,
    targetObjectType: String? = null,
    onResetConnectorWaypoints: (Int) -> Unit = {},
    onReverseConnector: (Int) -> Unit = {},
) = key(connector.connectorId) {
    val latestConnector by rememberUpdatedState(connector)
    val latestUpdate by rememberUpdatedState(onUpdateConnector)

    var name by remember { mutableStateOf(connector.name) }
    var stereotype by remember { mutableStateOf(connector.stereotype) }
    var sourceRole by remember { mutableStateOf(connector.sourceRole) }
    var destRole by remember { mutableStateOf(connector.destRole) }
    var sourceCard by remember { mutableStateOf(connector.sourceCard) }
    var destCard by remember { mutableStateOf(connector.destCard) }
    var seqNoText by remember { mutableStateOf(connector.seqNo.toString()) }
    var yOffsetText by remember { mutableStateOf(connector.ptStartY.toString()) }
    var notes by remember { mutableStateOf(connector.notes) }
    var dirtyTick by remember { mutableStateOf(0) }

    fun buildDraft(base: EaConnector): EaConnector {
        val parsedSeq = seqNoText.toIntOrNull() ?: base.seqNo
        val parsedY = yOffsetText.toIntOrNull()
        return base.copy(
            name = name,
            stereotype = stereotype,
            sourceRole = sourceRole,
            destRole = destRole,
            sourceCard = sourceCard,
            destCard = destCard,
            seqNo = parsedSeq,
            ptStartY = parsedY ?: base.ptStartY,
            ptEndY = parsedY ?: base.ptEndY,
            notes = notes,
        )
    }

    LaunchedEffect(connector) {
        if (dirtyTick == 0) {
            if (name != connector.name) name = connector.name
            if (stereotype != connector.stereotype) stereotype = connector.stereotype
            if (sourceRole != connector.sourceRole) sourceRole = connector.sourceRole
            if (destRole != connector.destRole) destRole = connector.destRole
            if (sourceCard != connector.sourceCard) sourceCard = connector.sourceCard
            if (destCard != connector.destCard) destCard = connector.destCard
            if (seqNoText != connector.seqNo.toString()) seqNoText = connector.seqNo.toString()
            if (yOffsetText != connector.ptStartY.toString()) yOffsetText = connector.ptStartY.toString()
            if (notes != connector.notes) notes = connector.notes
        }
    }

    LaunchedEffect(dirtyTick) {
        if (dirtyTick == 0) return@LaunchedEffect
        delay(INSPECTOR_DEBOUNCE_MS)
        dirtyTick = 0
        latestUpdate(buildDraft(latestConnector))
    }

    DisposableEffect(Unit) {
        onDispose {
            if (dirtyTick > 0) {
                dirtyTick = 0
                latestUpdate(buildDraft(latestConnector))
            }
        }
    }

    val lang = LocalAppLanguage.current
    val cType = connector.connectorType
    val family = ConnectorRelationshipPresets.resolveEffectiveFamily(
        diagramType = diagramType,
        connector = connector,
        sourceObjectType = sourceObjectType,
        targetObjectType = targetObjectType,
    )
    val relOptions = ConnectorRelationshipPresets.optionsFor(
        diagramType = diagramType,
        connector = connector,
        sourceObjectType = sourceObjectType,
        targetObjectType = targetObjectType,
        lang = lang,
    )
    val isChenAttrEndpoint = sourceObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
        targetObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE
    val isChenConn = family == "Chen ER" || cType in ChenErGeometry.CHEN_CONNECTOR_TYPES
    val isErConn = family == "Data Modeling" || cType in setOf("EROneToMany", "EROneToOne", "ERZeroToMany", "ERManyToMany")
    val isSeqConn = family == "Sequence" || cType in setOf("Sequence", "AsyncMessage", "ReturnMessage")
    val isFlowConn = family in setOf("Activity", "Statechart") || cType in setOf("ControlFlow", "ObjectFlow", "StateFlow")
    val isNoteConn = family == "Note" || cType == "NoteLink"
    val supportsConnectorLabel = !isNoteConn && !isChenAttrEndpoint && cType != ChenErGeometry.CONN_CHEN_ATTR_LINK

    SectionHeader(str("insp_conn_semantics"))
    if (supportsConnectorLabel) {
        val labelFieldTitle = when {
            isSeqConn -> str("insp_conn_msg_sig")
            isFlowConn -> str("insp_conn_guard_label")
            isChenConn || isErConn -> str("insp_conn_er_label")
            else -> str("insp_conn_label_sig")
        }
        InspectorField(labelFieldTitle, name) {
            name = it
            dirtyTick++
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = str("insp_conn_double_click_hint"),
                fontSize = 9.5.sp,
                color = ArkivColors.TextMuted,
                modifier = Modifier.weight(1f),
            )
            if (name.isNotBlank()) {
                QuickChip(str("chen_conn_clear_label")) {
                    dirtyTick = 0
                    name = ""
                    onUpdateConnector(buildDraft(latestConnector).copy(name = ""))
                }
            }
        }
    }

    if (!isChenConn && !isErConn && !isNoteConn) {
        InspectorField(str("insp_stereotype"), stereotype) {
            stereotype = it
            dirtyTick++
        }
    }

    Text(str("insp_rel_type"), fontSize = 11.sp, color = ArkivColors.TextSecondary)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        relOptions.forEach { option ->
            QuickChip(
                label = option.label,
                active = option.isActive(connector),
            ) {
                dirtyTick = 0
                val next = option.apply(buildDraft(latestConnector))
                name = next.name
                stereotype = next.stereotype
                sourceCard = next.sourceCard
                destCard = next.destCard
                onUpdateConnector(next)
            }
        }
    }

    if (!isChenConn && !isErConn && !isNoteConn &&
        cType in setOf("Association", "Aggregation", "Composition", "CommunicationPath")
    ) {
        Text(str("chen_arrow_direction"), fontSize = 10.5.sp, color = ArkivColors.TextSecondary)
        val hasSourceArrow = cType in setOf("Association", "CommunicationPath") &&
            (connector.sourceIsNavigable || (connector.destIsNavigable && connector.direction == "Destination -> Source"))
        val hasTargetArrow = !hasSourceArrow && connector.destIsNavigable && connector.direction != "Unspecified"
        val noArrow = !hasSourceArrow && !hasTargetArrow
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            QuickChip(
                label = str("chen_arrow_to_target"),
                active = hasTargetArrow,
            ) {
                dirtyTick = 0
                onUpdateConnector(
                    buildDraft(latestConnector).copy(
                        sourceIsNavigable = false,
                        destIsNavigable = true,
                        direction = "Source -> Destination",
                    ),
                )
            }
            if (cType in setOf("Association", "CommunicationPath")) {
                QuickChip(
                    label = str("chen_arrow_to_source"),
                    active = hasSourceArrow,
                ) {
                    dirtyTick = 0
                    onUpdateConnector(
                        buildDraft(latestConnector).copy(
                            sourceIsNavigable = true,
                            destIsNavigable = false,
                            direction = "Destination -> Source",
                        ),
                    )
                }
            }
            QuickChip(
                label = str("chen_arrow_none"),
                active = noArrow,
            ) {
                dirtyTick = 0
                onUpdateConnector(
                    buildDraft(latestConnector).copy(
                        sourceIsNavigable = false,
                        destIsNavigable = false,
                        direction = "Unspecified",
                    ),
                )
            }
        }
    }

    ChenConnectorInspectorSection(
        connector = connector,
        family = family,
        sourceObjectType = sourceObjectType,
        targetObjectType = targetObjectType,
        participationCard = destCard.ifBlank { sourceCard },
        onParticipationCardChange = { nextCard ->
            sourceCard = ""
            destCard = nextCard
            dirtyTick++
        },
    )

    if (isErConn && !isNoteConn) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("insp_er_card_roles"))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            listOf(
                Triple("1", "0..*", "ERZeroToMany"),
                Triple("1", "1..*", "EROneToMany"),
                Triple("1", "0..1", "EROneToOne"),
                Triple("0..*", "0..*", "ERManyToMany"),
            ).forEach { (srcPreset, dstPreset, presetType) ->
                val isActive = sourceCard.trim() == srcPreset && destCard.trim() == dstPreset
                QuickChip(
                    label = "$srcPreset → $dstPreset",
                    active = isActive,
                ) {
                    dirtyTick = 0
                    sourceCard = srcPreset
                    destCard = dstPreset
                    stereotype = ""
                    onUpdateConnector(
                        buildDraft(latestConnector).copy(
                            connectorType = presetType,
                            stereotype = "",
                            sourceCard = srcPreset,
                            destCard = dstPreset,
                        ),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                InspectorField(str("insp_source_role"), sourceRole) {
                    sourceRole = it
                    dirtyTick++
                }
            }
            Box(Modifier.weight(0.75f)) {
                InspectorField(str("insp_source_card"), sourceCard) {
                    sourceCard = it
                    dirtyTick++
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                InspectorField(str("insp_er_fk_role"), destRole) {
                    destRole = it
                    dirtyTick++
                }
            }
            Box(Modifier.weight(0.75f)) {
                InspectorField(str("insp_target_card"), destCard) {
                    destCard = it
                    dirtyTick++
                }
            }
        }
    } else if (!isChenConn && !isNoteConn && cType in setOf("Association", "Aggregation", "Composition")) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("insp_mult_roles"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                InspectorField(str("insp_source_role"), sourceRole) {
                    sourceRole = it
                    dirtyTick++
                }
            }
            Box(Modifier.weight(0.75f)) {
                InspectorField(str("insp_source_mult"), sourceCard) {
                    sourceCard = it
                    dirtyTick++
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                InspectorField(str("insp_target_role"), destRole) {
                    destRole = it
                    dirtyTick++
                }
            }
            Box(Modifier.weight(0.75f)) {
                InspectorField(str("insp_target_mult"), destCard) {
                    destCard = it
                    dirtyTick++
                }
            }
        }
    }

    if (isSeqConn && !isNoteConn) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("insp_seq_timing"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                InspectorField(str("insp_seq_num"), seqNoText) {
                    seqNoText = it
                    if (it.toIntOrNull() != null) dirtyTick++
                }
            }
            Box(Modifier.weight(1f)) {
                InspectorField(str("insp_lifeline_y"), yOffsetText) {
                    yOffsetText = it
                    if (it.toIntOrNull() != null) dirtyTick++
                }
            }
        }
    }

    if (!isChenAttrEndpoint && cType != ChenErGeometry.CONN_CHEN_ATTR_LINK) {
        val manualBendCount = ConnectorWaypointCodec.decodeWaypoints(connector.styleEx).size
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            QuickChip("⇄ ${str("ctx_reverse_connector")}") {
                dirtyTick = 0
                onReverseConnector(connector.connectorId)
            }
            if (manualBendCount > 0) {
                QuickChip(
                    label = "↺ ${str("ctx_reset_bend_points")} ($manualBendCount)",
                    active = true,
                ) {
                    dirtyTick = 0
                    onResetConnectorWaypoints(connector.connectorId)
                }
            }
        }
    }

    InspectorField(str("dock_notes"), notes, singleLine = false, minHeightDp = 56) {
        notes = it
        dirtyTick++
    }
}
