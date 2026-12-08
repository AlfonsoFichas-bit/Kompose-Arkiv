package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import kotlinx.coroutines.delay

@Composable
fun PropertiesInspectorPane(
    selectedElement: EaElement?,
    selectedConnector: EaConnector?,
    attributes: List<EaAttribute>,
    operations: List<EaOperation>,
    taggedValues: List<EaTaggedValue>,
    activeRightTab: String = "Properties",
    onSelectRightTab: (String) -> Unit = {},
    onUpdateElement: (EaElement) -> Unit,
    onUpdateConnector: (EaConnector) -> Unit,
    onAddAttribute: (objectId: Int, name: String, type: String, stereotype: String) -> Unit,
    onUpdateAttribute: (EaAttribute) -> Unit = {},
    onDeleteAttribute: (Int) -> Unit = {},
    onAddOperationWithParams: (EaOperation) -> Unit = {},
    onUpdateOperation: (EaOperation) -> Unit = {},
    onDeleteOperation: (Int) -> Unit = {},
    onSaveTaggedValue: (EaTaggedValue) -> Unit,
    onDeleteTaggedValue: (Int) -> Unit,
    attachedChenAntennas: List<EaElement> = emptyList(),
    onAddChenAntennaAttribute: (parentObjectId: Int, attrName: String, isFkFilled: Boolean) -> Unit = { _, _, _ -> },
    onDeleteChenAntennaAttribute: (attrObjectId: Int) -> Unit = {},
    activeDiagramType: String? = null,
    selectedConnectorSourceType: String? = null,
    selectedConnectorTargetType: String? = null,
    compositeChildDiagram: EaDiagram? = null,
    onOpenOrCreateCompositeDiagram: (Int) -> Unit = {},
    onUnlinkCompositeDiagram: (Int) -> Unit = {},
    onFindInDiagramsClick: (Int) -> Unit = {},
    onResetConnectorWaypoints: (Int) -> Unit = {},
    onReverseConnector: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    Surface(
        modifier = modifier
            .width(292.dp)
            .fillMaxHeight(),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InspectorModeTab(str("dock_properties"), active = activeRightTab == "Properties") {
                    onSelectRightTab("Properties")
                }
                InspectorModeTab(str("dock_notes"), active = activeRightTab == "Notes") {
                    onSelectRightTab("Notes")
                }
                Spacer(Modifier.weight(1f))
                val badge = when {
                    selectedElement != null -> UmlTerminology.objectTypeLabel(selectedElement.objectType, lang)
                    selectedConnector != null -> {
                        val badgeQualifier = if (selectedConnector.connectorType == ChenErGeometry.CONN_CHEN_LINK) {
                            selectedConnector.destCard.ifBlank { selectedConnector.stereotype }
                        } else {
                            selectedConnector.stereotype
                        }
                        UmlTerminology.connectorTypeLabel(selectedConnector.connectorType, badgeQualifier, lang)
                    }
                    else -> null
                }
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(ArkivColors.SelectionBlueSubtle)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArkivColors.AccentBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            HorizontalDivider(color = ArkivColors.PaneBorder, thickness = 1.dp)

            if (activeRightTab == "Notes") {
                NotesInspectorContent(
                    selectedElement = selectedElement,
                    selectedConnector = selectedConnector,
                    onUpdateElement = onUpdateElement,
                    onUpdateConnector = onUpdateConnector,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        selectedElement != null -> {
                            ElementPropertiesContent(
                                element = selectedElement,
                                attributes = attributes,
                                operations = operations,
                                taggedValues = taggedValues,
                                onUpdateElement = onUpdateElement,
                                onAddAttribute = onAddAttribute,
                                onUpdateAttribute = onUpdateAttribute,
                                onDeleteAttribute = onDeleteAttribute,
                                onAddOperationWithParams = onAddOperationWithParams,
                                onUpdateOperation = onUpdateOperation,
                                onDeleteOperation = onDeleteOperation,
                                onSaveTaggedValue = onSaveTaggedValue,
                                onDeleteTaggedValue = onDeleteTaggedValue,
                                attachedChenAntennas = attachedChenAntennas,
                                onAddChenAntennaAttribute = onAddChenAntennaAttribute,
                                onDeleteChenAntennaAttribute = onDeleteChenAntennaAttribute,
                                compositeChildDiagram = compositeChildDiagram,
                                onOpenOrCreateCompositeDiagram = onOpenOrCreateCompositeDiagram,
                                onUnlinkCompositeDiagram = onUnlinkCompositeDiagram,
                                onFindInDiagramsClick = onFindInDiagramsClick,
                            )
                        }
                        selectedConnector != null -> {
                            ConnectorPropertiesContent(
                                connector = selectedConnector,
                                onUpdateConnector = onUpdateConnector,
                                diagramType = activeDiagramType,
                                sourceObjectType = selectedConnectorSourceType,
                                targetObjectType = selectedConnectorTargetType,
                                onResetConnectorWaypoints = onResetConnectorWaypoints,
                                onReverseConnector = onReverseConnector,
                            )
                        }
                        else -> {
                            Text(
                                text = str("insp_props_empty_selection"),
                                fontSize = 11.5.sp,
                                color = ArkivColors.TextMuted,
                                lineHeight = 17.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElementPropertiesContent(
    element: EaElement,
    attributes: List<EaAttribute>,
    operations: List<EaOperation>,
    taggedValues: List<EaTaggedValue>,
    onUpdateElement: (EaElement) -> Unit,
    onAddAttribute: (Int, String, String, String) -> Unit,
    onUpdateAttribute: (EaAttribute) -> Unit,
    onDeleteAttribute: (Int) -> Unit,
    onAddOperationWithParams: (EaOperation) -> Unit,
    onUpdateOperation: (EaOperation) -> Unit,
    onDeleteOperation: (Int) -> Unit,
    onSaveTaggedValue: (EaTaggedValue) -> Unit,
    onDeleteTaggedValue: (Int) -> Unit,
    attachedChenAntennas: List<EaElement>,
    onAddChenAntennaAttribute: (Int, String, Boolean) -> Unit,
    onDeleteChenAntennaAttribute: (Int) -> Unit,
    compositeChildDiagram: EaDiagram?,
    onOpenOrCreateCompositeDiagram: (Int) -> Unit,
    onUnlinkCompositeDiagram: (Int) -> Unit,
    onFindInDiagramsClick: (Int) -> Unit,
) = key(element.objectId) {
    val latestElement by rememberUpdatedState(element)
    val latestUpdateElement by rememberUpdatedState(onUpdateElement)

    var name by remember { mutableStateOf(element.name) }
    var stereotype by remember { mutableStateOf(element.stereotype) }
    var alias by remember { mutableStateOf(element.alias) }
    var version by remember { mutableStateOf(element.version) }
    var notes by remember { mutableStateOf(element.note) }
    var dirtyTick by remember { mutableStateOf(0) }

    fun buildDraft(base: EaElement): EaElement = base.copy(
        name = name,
        stereotype = stereotype,
        alias = alias,
        version = version,
        note = notes,
    )

    LaunchedEffect(element.name, element.stereotype, element.alias, element.version, element.note) {
        if (dirtyTick == 0) {
            if (name != element.name) name = element.name
            if (stereotype != element.stereotype) stereotype = element.stereotype
            if (alias != element.alias) alias = element.alias
            if (version != element.version) version = element.version
            if (notes != element.note) notes = element.note
        }
    }

    LaunchedEffect(dirtyTick) {
        if (dirtyTick == 0) return@LaunchedEffect
        delay(INSPECTOR_DEBOUNCE_MS)
        dirtyTick = 0
        latestUpdateElement(buildDraft(latestElement))
    }

    DisposableEffect(Unit) {
        onDispose {
            if (dirtyTick > 0) {
                dirtyTick = 0
                latestUpdateElement(buildDraft(latestElement))
            }
        }
    }

    val lang = LocalAppLanguage.current
    val objType = element.objectType
    val isChenType = objType in ChenErGeometry.CHEN_OBJECT_TYPES
    val isTable = objType == "Table"
    val isMicroNode = objType in setOf(
        ChenErGeometry.OBJ_CHEN_ATTRIBUTE,
        ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
        "Note",
        "Decision",
        "ForkJoin",
        "StateNode",
    )

    SectionHeader(str("insp_el_identity"))
    val nameFieldLabel = when (objType) {
        ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> str("chen_spec_discrim_field")
        "Note" -> str("insp_note_title_label")
        else -> str("insp_name")
    }
    InspectorField(nameFieldLabel, name) {
        name = it
        dirtyTick++
    }

    val primaryQualifierLabel: String? = when (objType) {
        ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> str("insp_cardinality")
        ChenErGeometry.OBJ_CHEN_ENTITY,
        ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
        ChenErGeometry.OBJ_CHEN_ATTRIBUTE,
        "Table",
        "Note",
        "Decision",
        "ForkJoin",
        "StateNode",
        -> null
        "Requirement" -> str("insp_req_category")
        "Fragment" -> str("insp_seq_fragment_op")
        else -> str("insp_stereotype")
    }
    val showVersionField = !isMicroNode && objType != "Fragment"

    if (primaryQualifierLabel != null && showVersionField) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) {
                InspectorField(primaryQualifierLabel, stereotype) {
                    stereotype = it
                    dirtyTick++
                }
            }
            Box(Modifier.weight(0.65f)) {
                InspectorField(str("insp_version"), version) {
                    version = it
                    dirtyTick++
                }
            }
        }
    } else if (primaryQualifierLabel != null) {
        InspectorField(primaryQualifierLabel, stereotype) {
            stereotype = it
            dirtyTick++
        }
    } else if (showVersionField) {
        val aliasInlineLabel = when (objType) {
            "Table", ChenErGeometry.OBJ_CHEN_ENTITY -> str("insp_er_schema_alias")
            else -> null
        }
        if (aliasInlineLabel != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) {
                    InspectorField(aliasInlineLabel, alias) {
                        alias = it
                        dirtyTick++
                    }
                }
                Box(Modifier.weight(0.6f)) {
                    InspectorField(str("insp_version"), version) {
                        version = it
                        dirtyTick++
                    }
                }
            }
        } else {
            InspectorField(str("insp_version"), version) {
                version = it
                dirtyTick++
            }
        }
    }

    if (isTable) {
        Text(str("insp_er_table_kind"), fontSize = 11.sp, color = ArkivColors.TextSecondary)
        val normKind = stereotype.trim().lowercase()
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            QuickChip(
                label = str("insp_er_kind_table"),
                active = normKind in setOf("", "table", "entity", "tabla"),
            ) {
                dirtyTick = 0
                stereotype = "table"
                onUpdateElement(buildDraft(latestElement).copy(stereotype = "table"))
            }
            QuickChip(
                label = str("insp_er_kind_view"),
                active = normKind in setOf("view", "vista"),
            ) {
                dirtyTick = 0
                stereotype = "view"
                onUpdateElement(buildDraft(latestElement).copy(stereotype = "view"))
            }
            QuickChip(
                label = str("insp_er_kind_junction"),
                active = normKind in setOf("junction", "associative", "join"),
            ) {
                dirtyTick = 0
                stereotype = "junction"
                onUpdateElement(buildDraft(latestElement).copy(stereotype = "junction"))
            }
        }
    } else if (objType == "Fragment") {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("alt", "opt", "loop", "par").forEach { op ->
                QuickChip(
                    label = op,
                    active = stereotype.trim().equals(op, ignoreCase = true),
                ) {
                    dirtyTick = 0
                    stereotype = op
                    onUpdateElement(buildDraft(latestElement).copy(stereotype = op))
                }
            }
        }
    }

    val standaloneAliasLabel: String? = when {
        isMicroNode || objType == "Fragment" || objType == ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> null
        isTable || objType == ChenErGeometry.OBJ_CHEN_ENTITY -> null // rendered inline beside Version above
        objType == "Requirement" -> str("insp_req_id_label")
        else -> str("insp_alias_code_id")
    }
    if (standaloneAliasLabel != null) {
        InspectorField(standaloneAliasLabel, alias) {
            alias = it
            dirtyTick++
        }
    }

    if (!isMicroNode && objType != "Fragment") {
        Text(str("insp_lifecycle_modifiers"), fontSize = 11.sp, color = ArkivColors.TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Proposed", "Approved", "Implemented", "Validated").forEach { st ->
                val sel = element.status.equals(st, ignoreCase = true)
                QuickChip(UmlTerminology.lifecycleStatusLabel(st, lang), active = sel) {
                    dirtyTick = 0
                    onUpdateElement(buildDraft(latestElement).copy(status = st))
                }
            }
        }
    }

    val supportsAbstractModifier = objType in setOf("Class", "Interface", "Actor", "UseCase", "Component")
    val hasCustomColors = element.backcolor >= 0 || element.bordercolor >= 0 || element.fontcolor >= 0
    if (supportsAbstractModifier || hasCustomColors) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (supportsAbstractModifier) {
                QuickChip(
                    label = if (element.isAbstract) {
                        str("insp_abstract_yes")
                    } else {
                        str("insp_abstract_no")
                    },
                    active = element.isAbstract,
                ) {
                    dirtyTick = 0
                    onUpdateElement(buildDraft(latestElement).copy(isAbstract = !element.isAbstract))
                }
            }
            if (hasCustomColors) {
                QuickChip(str("insp_reset_colors")) {
                    dirtyTick = 0
                    onUpdateElement(buildDraft(latestElement).copy(backcolor = -1, bordercolor = -1, fontcolor = -1))
                }
            }
        }
    }

    InspectorField(str("insp_summary_notes"), notes, singleLine = false, minHeightDp = 56) {
        notes = it
        dirtyTick++
    }

    val canBeComposite = ModelNavigationService.isCompositeCapable(objType)
    if (canBeComposite || compositeChildDiagram != null || objType != ChenErGeometry.OBJ_CHEN_ATTRIBUTE) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("insp_composite_section"))
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            if (compositeChildDiagram != null) {
                QuickChip(
                    label = "∞ ${str("composite_open_subdiagram", compositeChildDiagram.name)}",
                    active = true,
                ) {
                    onOpenOrCreateCompositeDiagram(element.objectId)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    QuickChip(str("composite_unlink_subdiagram")) {
                        onUnlinkCompositeDiagram(element.objectId)
                    }
                    QuickChip("⌕ ${str("ctx_find_in_diagrams")}") {
                        onFindInDiagramsClick(element.objectId)
                    }
                }
            } else {
                if (canBeComposite) {
                    QuickChip("∞ ${str("composite_create_subdiagram")}") {
                        onOpenOrCreateCompositeDiagram(element.objectId)
                    }
                }
                if (objType != ChenErGeometry.OBJ_CHEN_ATTRIBUTE) {
                    QuickChip("⌕ ${str("ctx_find_in_diagrams")}") {
                        onFindInDiagramsClick(element.objectId)
                    }
                }
            }
        }
    }

    if (element.objectType in ChenErGeometry.CHEN_OBJECT_TYPES) {
        ChenElementInspectorSection(
            element = element,
            attachedAntennas = attachedChenAntennas,
            onUpdateElement = { updated ->
                if (updated.objectId == element.objectId) {
                    dirtyTick = 0
                    name = updated.name
                    stereotype = updated.stereotype
                    onUpdateElement(
                        buildDraft(latestElement).copy(
                            name = updated.name,
                            stereotype = updated.stereotype,
                            multiplicity = updated.multiplicity,
                        ),
                    )
                } else {
                    onUpdateElement(updated)
                }
            },
            onAddChenAntennaAttribute = onAddChenAntennaAttribute,
            onDeleteChenAntennaAttribute = onDeleteChenAntennaAttribute,
        )
    }

    val supportsAttributes = element.objectType in setOf("Class", "Interface", "Enumeration", "DataType", "Entity", "Table")
    if (supportsAttributes) {
        val isTable = element.objectType == "Table"
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(
            if (isTable) {
                str("insp_table_columns_count", attributes.size)
            } else {
                str("insp_attributes_count", attributes.size)
            },
        )

        attributes.forEach { attr ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isTable) {
                    val keyLabel = attr.stereotype.ifBlank { "COL" }
                    Text(
                        text = keyLabel,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (keyLabel.uppercase()) {
                            "PK" -> Color(0xFFB45309)
                            "FK" -> ArkivColors.AccentBlue
                            "UQ" -> Color(0xFF6D28D9)
                            else -> ArkivColors.TextMuted
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White)
                            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(3.dp))
                            .clickable {
                                onUpdateAttribute(attr.copy(stereotype = nextColumnKey(attr.stereotype)))
                            }
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                } else {
                    Text(
                        text = scopeSymbol(attr.scope),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArkivColors.AccentBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { onUpdateAttribute(attr.copy(scope = nextScope(attr.scope))) }
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
                Text(
                    text = if (element.objectType == "Enumeration") attr.name else "${attr.name}: ${attr.type}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = ArkivColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "✕",
                    fontSize = 10.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onDeleteAttribute(attr.id) }
                        .padding(3.dp),
                )
            }
        }

        var newAttrName by remember { mutableStateOf("") }
        var newAttrType by remember { mutableStateOf(if (isTable) "UUID" else "String") }
        var newAttrKey by remember { mutableStateOf("") }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            CompactInput(
                newAttrName,
                if (isTable) str("insp_col_name_placeholder") else str("insp_attr_name_placeholder"),
                Modifier.weight(1f),
            ) { newAttrName = it }
            if (element.objectType != "Enumeration") {
                CompactInput(newAttrType, str("insp_type_placeholder"), Modifier.weight(0.75f)) { newAttrType = it }
            }
            if (isTable) {
                QuickChip(newAttrKey.ifBlank { "col" }, active = newAttrKey.isNotBlank()) {
                    newAttrKey = nextColumnKey(newAttrKey)
                }
            }
            SmallActionButton("+") {
                if (newAttrName.isNotBlank()) {
                    onAddAttribute(
                        element.objectId,
                        newAttrName.trim(),
                        newAttrType.trim().ifBlank { "String" },
                        newAttrKey,
                    )
                    newAttrName = ""
                    newAttrKey = ""
                }
            }
        }
    }

    val supportsOperations = element.objectType in setOf("Class", "Interface", "Component", "Entity")
    if (supportsOperations) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("insp_operations_count", operations.size))
        operations.forEach { op ->
            val p = op.params.joinToString(", ") { "${it.name}: ${it.type}" }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = scopeSymbol(op.scope),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ArkivColors.AccentBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onUpdateOperation(op.copy(scope = nextScope(op.scope))) }
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
                Text(
                    text = "${op.name}($p): ${op.returnType}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = ArkivColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "✕",
                    fontSize = 10.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onDeleteOperation(op.operationId) }
                        .padding(3.dp),
                )
            }
        }
        var newOpSig by remember { mutableStateOf("") }
        var newOpRet by remember { mutableStateOf("void") }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            CompactInput(newOpSig, str("insp_method_placeholder"), Modifier.weight(1.1f)) { newOpSig = it }
            CompactInput(newOpRet, str("insp_return_placeholder"), Modifier.weight(0.65f)) { newOpRet = it }
            SmallActionButton("+") {
                if (newOpSig.isNotBlank()) {
                    val parsed = parseOperationSignature(element.objectId, newOpSig.trim(), newOpRet.trim().ifBlank { "void" })
                    onAddOperationWithParams(parsed)
                    newOpSig = ""
                }
            }
        }
    }

    val showTaggedValues = !isChenType && objType != "Note" || objType in setOf(
        ChenErGeometry.OBJ_CHEN_ENTITY,
        ChenErGeometry.OBJ_CHEN_RELATIONSHIP,
    ) && taggedValues.isNotEmpty()
    if (showTaggedValues) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("insp_tagged_values_count", taggedValues.size))

        var newTagKey by remember { mutableStateOf("") }
        var newTagVal by remember { mutableStateOf("") }

        taggedValues.forEach { tv ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(ArkivColors.SurfaceSubtle)
                    .border(1.dp, ArkivColors.PaneBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tv.property, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextPrimary)
                    Text(tv.value, fontSize = 10.5.sp, color = ArkivColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = "✕",
                    fontSize = 10.5.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onDeleteTaggedValue(tv.propertyId) }
                        .padding(3.dp),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            CompactInput(newTagKey, str("insp_tag_placeholder"), Modifier.weight(1f)) { newTagKey = it }
            CompactInput(newTagVal, str("insp_value_placeholder"), Modifier.weight(1f)) { newTagVal = it }
            SmallActionButton("+") {
                if (newTagKey.isNotBlank()) {
                    onSaveTaggedValue(EaTaggedValue(objectId = element.objectId, property = newTagKey.trim(), value = newTagVal.trim()))
                    newTagKey = ""
                    newTagVal = ""
                }
            }
        }
    }
}
