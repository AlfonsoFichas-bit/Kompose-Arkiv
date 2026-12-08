package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.ConnectorRelationshipPresets
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlinx.coroutines.delay

internal const val INSPECTOR_DEBOUNCE_MS = 150L

@Composable
internal fun InspectorModeTab(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) Color.White else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (active) ArkivColors.ControlBorder else Color.Transparent,
                shape = RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
        )
    }
}

@Composable
internal fun NotesInspectorContent(
    selectedElement: EaElement?,
    selectedConnector: EaConnector?,
    onUpdateElement: (EaElement) -> Unit,
    onUpdateConnector: (EaConnector) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            selectedElement != null -> key("el_notes_${selectedElement.objectId}") {
                val latestElement by rememberUpdatedState(selectedElement)
                val latestUpdate by rememberUpdatedState(onUpdateElement)
                var notesField by remember {
                    mutableStateOf(TextFieldValue(selectedElement.note, TextRange(selectedElement.note.length)))
                }
                var pendingNote by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(selectedElement.note) {
                    if (pendingNote == null && selectedElement.note != notesField.text) {
                        val safePos = notesField.selection.start.coerceAtMost(selectedElement.note.length)
                        notesField = TextFieldValue(selectedElement.note, TextRange(safePos))
                    }
                }
                LaunchedEffect(pendingNote) {
                    val draft = pendingNote ?: return@LaunchedEffect
                    delay(INSPECTOR_DEBOUNCE_MS)
                    pendingNote = null
                    latestUpdate(latestElement.copy(note = draft))
                }
                DisposableEffect(Unit) {
                    onDispose {
                        val draft = pendingNote
                        if (draft != null) {
                            pendingNote = null
                            latestUpdate(latestElement.copy(note = draft))
                        }
                    }
                }

                Text(
                    text = "${selectedElement.name} (${UmlTerminology.objectTypeLabel(selectedElement.objectType, lang)})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                if (selectedElement.objectType == "State") {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        QuickChip("+ entry/") {
                            val updated = (notesField.text + "\nentry / init()").trim()
                            notesField = TextFieldValue(updated, TextRange(updated.length))
                            pendingNote = null
                            onUpdateElement(latestElement.copy(note = updated))
                        }
                        QuickChip("+ do/") {
                            val updated = (notesField.text + "\ndo / process()").trim()
                            notesField = TextFieldValue(updated, TextRange(updated.length))
                            pendingNote = null
                            onUpdateElement(latestElement.copy(note = updated))
                        }
                        QuickChip("+ exit/") {
                            val updated = (notesField.text + "\nexit / cleanup()").trim()
                            notesField = TextFieldValue(updated, TextRange(updated.length))
                            pendingNote = null
                            onUpdateElement(latestElement.copy(note = updated))
                        }
                    }
                } else if (selectedElement.objectType == "Requirement") {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        QuickChip(str("insp_chip_add_acceptance")) {
                            val template = lang.str("insp_acceptance_template")
                            val updated = (notesField.text + "\n$template").trim()
                            notesField = TextFieldValue(updated, TextRange(updated.length))
                            pendingNote = null
                            onUpdateElement(latestElement.copy(note = updated))
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(ArkivColors.SurfaceSubtle)
                        .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                ) {
                    if (notesField.text.isEmpty()) {
                        Text(
                            text = str("insp_notes_placeholder"),
                            fontSize = 11.5.sp,
                            color = ArkivColors.TextSubtle,
                        )
                    }
                    val handleNoteEdit: (TextFieldValue) -> Unit = { next ->
                        val textChanged = next.text != notesField.text
                        notesField = next
                        if (textChanged) {
                            pendingNote = next.text
                        }
                    }
                    BasicTextField(
                        value = notesField,
                        onValueChange = handleNoteEdit,
                        textStyle = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, color = ArkivColors.TextPrimary),
                        cursorBrush = SolidColor(ArkivColors.AccentBlue),
                        modifier = Modifier
                            .fillMaxSize()
                            .desktopTextFieldDeleteSupport(
                                value = notesField,
                                onValueChange = handleNoteEdit,
                            ),
                    )
                }
            }

            selectedConnector != null -> key("conn_notes_${selectedConnector.connectorId}") {
                val latestConn by rememberUpdatedState(selectedConnector)
                val latestUpdateConn by rememberUpdatedState(onUpdateConnector)
                var connNotesField by remember {
                    mutableStateOf(TextFieldValue(selectedConnector.notes, TextRange(selectedConnector.notes.length)))
                }
                var pendingConnNote by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(selectedConnector.notes) {
                    if (pendingConnNote == null && selectedConnector.notes != connNotesField.text) {
                        val safePos = connNotesField.selection.start.coerceAtMost(selectedConnector.notes.length)
                        connNotesField = TextFieldValue(selectedConnector.notes, TextRange(safePos))
                    }
                }
                LaunchedEffect(pendingConnNote) {
                    val draft = pendingConnNote ?: return@LaunchedEffect
                    delay(INSPECTOR_DEBOUNCE_MS)
                    pendingConnNote = null
                    latestUpdateConn(latestConn.copy(notes = draft))
                }
                DisposableEffect(Unit) {
                    onDispose {
                        val draft = pendingConnNote
                        if (draft != null) {
                            pendingConnNote = null
                            latestUpdateConn(latestConn.copy(notes = draft))
                        }
                    }
                }

                Text(
                    text = "${UmlTerminology.connectorTypeLabel(selectedConnector.connectorType, selectedConnector.stereotype, lang)} ${selectedConnector.name}".trim(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(ArkivColors.SurfaceSubtle)
                        .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                ) {
                    val handleConnEdit: (TextFieldValue) -> Unit = { next ->
                        val textChanged = next.text != connNotesField.text
                        connNotesField = next
                        if (textChanged) {
                            pendingConnNote = next.text
                        }
                    }
                    BasicTextField(
                        value = connNotesField,
                        onValueChange = handleConnEdit,
                        textStyle = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, color = ArkivColors.TextPrimary),
                        cursorBrush = SolidColor(ArkivColors.AccentBlue),
                        modifier = Modifier
                            .fillMaxSize()
                            .desktopTextFieldDeleteSupport(
                                value = connNotesField,
                                onValueChange = handleConnEdit,
                            ),
                    )
                }
            }

            else -> {
                Text(
                    text = str("insp_notes_empty_selection"),
                    fontSize = 11.5.sp,
                    color = ArkivColors.TextMuted,
                )
            }
        }
    }
}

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

internal fun parseOperationSignature(objectId: Int, rawSig: String, returnType: String): EaOperation {
    val openIdx = rawSig.indexOf('(')
    val closeIdx = rawSig.lastIndexOf(')')
    if (openIdx <= 0 || closeIdx <= openIdx) {
        return EaOperation(objectId = objectId, name = rawSig, returnType = returnType)
    }
    val opName = rawSig.substring(0, openIdx).trim()
    val inside = rawSig.substring(openIdx + 1, closeIdx).trim()
    val params = if (inside.isEmpty()) {
        emptyList()
    } else {
        inside.split(",").mapIndexedNotNull { idx, token ->
            val parts = token.split(":")
            val pName = parts[0].trim()
            if (pName.isEmpty()) null
            else EaOperationParam(
                operationId = 0,
                name = pName,
                type = parts.getOrNull(1)?.trim()?.ifBlank { "String" } ?: "String",
                pos = idx + 1,
            )
        }
    }
    return EaOperation(objectId = objectId, name = opName, returnType = returnType, params = params)
}

@Composable
internal fun QuickChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) ArkivColors.SelectionBlueSubtle else ArkivColors.SurfaceSubtle)
            .border(
                width = 1.dp,
                color = if (active) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                shape = RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
        )
    }
}

@Composable
internal fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = ArkivColors.TextMuted,
    )
}

@Composable
internal fun InspectorField(
    label: String,
    value: String,
    singleLine: Boolean = true,
    minHeightDp: Int = 27,
    onValueChange: (String) -> Unit,
) {
    var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (value != tfv.text) {
            val safeStart = tfv.selection.start.coerceIn(0, value.length)
            val safeEnd = tfv.selection.end.coerceIn(0, value.length)
            tfv = tfv.copy(text = value, selection = TextRange(safeStart, safeEnd))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, fontSize = 10.5.sp, color = ArkivColors.TextSecondary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeightDp.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(ArkivColors.SurfaceSubtle)
                .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            val handleEdit: (TextFieldValue) -> Unit = { next ->
                val changed = next.text != tfv.text
                tfv = next
                if (changed) onValueChange(next.text)
            }
            BasicTextField(
                value = tfv,
                onValueChange = handleEdit,
                singleLine = singleLine,
                textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextPrimary),
                cursorBrush = SolidColor(ArkivColors.AccentBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopTextFieldDeleteSupport(
                        value = tfv,
                        onValueChange = handleEdit,
                    ),
            )
        }
    }
}

@Composable
internal fun CompactInput(
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    var tfv by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (value != tfv.text) {
            val safeStart = tfv.selection.start.coerceIn(0, value.length)
            val safeEnd = tfv.selection.end.coerceIn(0, value.length)
            tfv = tfv.copy(text = value, selection = TextRange(safeStart, safeEnd))
        }
    }

    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ArkivColors.SurfaceSubtle)
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (tfv.text.isEmpty()) {
            Text(placeholder, fontSize = 10.5.sp, color = ArkivColors.TextSubtle, maxLines = 1)
        }
        val handleEdit: (TextFieldValue) -> Unit = { next ->
            val changed = next.text != tfv.text
            tfv = next
            if (changed) onValueChange(next.text)
        }
        BasicTextField(
            value = tfv,
            onValueChange = handleEdit,
            singleLine = true,
            textStyle = TextStyle(fontSize = 11.sp, color = ArkivColors.TextPrimary),
            cursorBrush = SolidColor(ArkivColors.AccentBlue),
            modifier = Modifier
                .fillMaxWidth()
                .desktopTextFieldDeleteSupport(
                    value = tfv,
                    onValueChange = handleEdit,
                ),
        )
    }
}

@Composable
internal fun SmallActionButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ArkivColors.AccentBlue)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

internal fun scopeSymbol(scope: String): String = when (scope.lowercase()) {
    "private" -> "-"
    "protected" -> "#"
    "package" -> "~"
    else -> "+"
}

internal fun nextScope(scope: String): String = when (scope.lowercase()) {
    "private" -> "Public"
    "public" -> "Protected"
    else -> "Private"
}

internal fun nextColumnKey(current: String): String = when (current.uppercase()) {
    "" -> "PK"
    "PK" -> "FK"
    "FK" -> "UQ"
    else -> ""
}
