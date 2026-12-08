package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.chen.ChenErRenderer
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors

/**
 * Dedicated Fluent Inspector sections for Chen ER elements (`ChenEntity`, `ChenRelationship`, `ChenAttribute`)
 * and Chen ER connectors (`ChenLink`, `ChenAttrLink`), keeping `PropertiesInspectorPane.kt` modular.
 */
@Composable
internal fun ChenElementInspectorSection(
    element: EaElement,
    attachedAntennas: List<EaElement>,
    onUpdateElement: (EaElement) -> Unit,
    onAddChenAntennaAttribute: (parentObjectId: Int, attrName: String, isFkFilled: Boolean) -> Unit,
    onDeleteChenAntennaAttribute: (attrObjectId: Int) -> Unit,
) {
    when (element.objectType) {
        ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> {
            HorizontalDivider(color = ArkivColors.DividerHairline)
            SectionHeader(str("chen_spec_disjoint_header"))
            val isDisjoint = ChenErGeometry.isSpecializationDisjointArc(element.stereotype)
            val isTotal = ChenErGeometry.isSpecializationTotal(element.stereotype)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                QuickChip(
                    label = str("chen_spec_disjoint_arc"),
                    active = isDisjoint,
                ) {
                    onUpdateElement(
                        element.copy(
                            stereotype = ChenErGeometry.encodeSpecializationStereotype(
                                isDisjointArc = true,
                                isTotal = isTotal,
                            ),
                        ),
                    )
                }
                QuickChip(
                    label = str("chen_spec_overlapping"),
                    active = !isDisjoint,
                ) {
                    onUpdateElement(
                        element.copy(
                            stereotype = ChenErGeometry.encodeSpecializationStereotype(
                                isDisjointArc = false,
                                isTotal = isTotal,
                            ),
                        ),
                    )
                }
            }

            SectionHeader(str("chen_spec_completeness_header"))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                QuickChip(
                    label = str("chen_spec_partial"),
                    active = !isTotal,
                ) {
                    onUpdateElement(
                        element.copy(
                            stereotype = ChenErGeometry.encodeSpecializationStereotype(
                                isDisjointArc = isDisjoint,
                                isTotal = false,
                            ),
                        ),
                    )
                }
                QuickChip(
                    label = str("chen_spec_total"),
                    active = isTotal,
                ) {
                    onUpdateElement(
                        element.copy(
                            stereotype = ChenErGeometry.encodeSpecializationStereotype(
                                isDisjointArc = isDisjoint,
                                isTotal = true,
                            ),
                        ),
                    )
                }
            }

            SectionHeader(str("chen_spec_discrim_quick"))
            val defaultDiscrim = str("ws_node_default_chen_spec_discrim")
            val catDiscrim = str("chen_spec_discrim_cat")
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                QuickChip(
                    label = defaultDiscrim,
                    active = element.name.equals(defaultDiscrim, ignoreCase = true),
                ) {
                    onUpdateElement(element.copy(name = defaultDiscrim))
                }
                QuickChip(
                    label = catDiscrim,
                    active = element.name.equals(catDiscrim, ignoreCase = true),
                ) {
                    onUpdateElement(element.copy(name = catDiscrim))
                }
                QuickChip(
                    label = str("chen_spec_no_discrim"),
                    active = element.name.isBlank(),
                ) {
                    onUpdateElement(element.copy(name = ""))
                }
            }
        }

        ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> {
            HorizontalDivider(color = ArkivColors.DividerHairline)
            SectionHeader(str("chen_rel_cardinality_header"))
            val activeRatio = element.stereotype.ifBlank { element.multiplicity }.trim()
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("1:1", "1:N", "N:1", "N:M", "").forEach { ratio ->
                    val label = ratio.ifEmpty { str("chen_none") }
                    QuickChip(
                        label = label,
                        active = activeRatio.equals(ratio, ignoreCase = true),
                    ) {
                        onUpdateElement(element.copy(stereotype = ratio))
                    }
                }
            }
            ChenAttachedAntennasListSection(
                parentElement = element,
                attachedAntennas = attachedAntennas,
                onUpdateElement = onUpdateElement,
                onAddChenAntennaAttribute = onAddChenAntennaAttribute,
                onDeleteChenAntennaAttribute = onDeleteChenAntennaAttribute,
            )
        }

        ChenErGeometry.OBJ_CHEN_ENTITY -> {
            HorizontalDivider(color = ArkivColors.DividerHairline)
            SectionHeader(str("chen_entity_kind_header"))
            val isWeak = ChenErGeometry.isWeakEntity(element.stereotype)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                QuickChip(
                    label = str("chen_entity_strong"),
                    active = !isWeak,
                ) {
                    onUpdateElement(element.copy(stereotype = ""))
                }
                QuickChip(
                    label = str("chen_entity_weak"),
                    active = isWeak,
                ) {
                    onUpdateElement(element.copy(stereotype = "weak"))
                }
            }
            ChenAttachedAntennasListSection(
                parentElement = element,
                attachedAntennas = attachedAntennas,
                onUpdateElement = onUpdateElement,
                onAddChenAntennaAttribute = onAddChenAntennaAttribute,
                onDeleteChenAntennaAttribute = onDeleteChenAntennaAttribute,
            )
        }

        ChenErGeometry.OBJ_CHEN_ATTRIBUTE -> {
            HorizontalDivider(color = ArkivColors.DividerHairline)
            SectionHeader(str("chen_antenna_kind_header"))
            val isPk = ChenErGeometry.isPrimaryKeyAttribute(element.stereotype)
            val isFkFilled = ChenErGeometry.isFilledFkOrKeyAttribute(element.stereotype)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                AntennaPinKindRow(
                    title = str("chen_common_val_title"),
                    subtitle = str("chen_common_val_sub"),
                    filled = false,
                    selected = !isFkFilled,
                    onClick = { onUpdateElement(element.copy(stereotype = "")) },
                )
                AntennaPinKindRow(
                    title = str("chen_pk_val_title"),
                    subtitle = str("chen_pk_val_sub"),
                    filled = true,
                    selected = isPk,
                    onClick = { onUpdateElement(element.copy(stereotype = "PK")) },
                )
                AntennaPinKindRow(
                    title = str("chen_fk_val_title"),
                    subtitle = str("chen_fk_val_sub"),
                    filled = true,
                    selected = isFkFilled && !isPk,
                    onClick = { onUpdateElement(element.copy(stereotype = "FK")) },
                )
            }
        }
    }
}

@Composable
private fun ChenAttachedAntennasListSection(
    parentElement: EaElement,
    attachedAntennas: List<EaElement>,
    onUpdateElement: (EaElement) -> Unit,
    onAddChenAntennaAttribute: (parentObjectId: Int, attrName: String, isFkFilled: Boolean) -> Unit,
    onDeleteChenAntennaAttribute: (attrObjectId: Int) -> Unit,
) {
    HorizontalDivider(color = ArkivColors.DividerHairline)
    SectionHeader(str("chen_antenna_attrs_count", attachedAntennas.size))
    Text(
        text = str("chen_antenna_attrs_hint"),
        fontSize = 10.sp,
        color = ArkivColors.TextMuted,
    )

    attachedAntennas.forEach { pin ->
        val isPk = ChenErGeometry.isPrimaryKeyAttribute(pin.stereotype)
        val isFk = ChenErGeometry.isFilledFkOrKeyAttribute(pin.stereotype)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(ArkivColors.SurfaceSubtle)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White)
                    .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(3.dp))
                    .clickable {
                        val nextStereo = when {
                            !isFk -> "PK"
                            isPk -> "FK"
                            else -> ""
                        }
                        onUpdateElement(pin.copy(stereotype = nextStereo))
                    }
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AntennaPinCircleGlyph(filled = isFk)
                Text(
                    text = when {
                        isPk -> "PK"
                        isFk -> "FK"
                        else -> "VAL"
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isFk) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
                )
            }
            Text(
                text = pin.name,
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
                    .clickable { onDeleteChenAntennaAttribute(pin.objectId) }
                    .padding(3.dp),
            )
        }
    }

    var newPinName by remember(parentElement.objectId) { mutableStateOf("") }
    var newPinIsFk by remember(parentElement.objectId) { mutableStateOf(false) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        CompactInput(
            value = newPinName,
            placeholder = if (newPinIsFk) str("chen_keyfield_placeholder") else str("chen_attr_placeholder"),
            modifier = Modifier.weight(1f),
        ) { newPinName = it }

        QuickChip(
            label = if (newPinIsFk) "● Key" else str("chen_chip_common"),
            active = newPinIsFk,
        ) { newPinIsFk = !newPinIsFk }

        SmallActionButton("+") {
            val trimmed = newPinName.trim()
            if (trimmed.isNotEmpty()) {
                onAddChenAntennaAttribute(parentElement.objectId, trimmed, newPinIsFk)
                newPinName = ""
                newPinIsFk = false
            }
        }
    }
}

@Composable
private fun AntennaPinKindRow(
    title: String,
    subtitle: String,
    filled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) ArkivColors.SelectionBlueSubtle else ArkivColors.SurfaceSubtle)
            .border(
                width = 1.dp,
                color = if (selected) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                shape = RoundedCornerShape(5.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AntennaPinCircleGlyph(filled = filled)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
            )
            Text(
                text = subtitle,
                fontSize = 9.5.sp,
                color = ArkivColors.TextMuted,
            )
        }
    }
}

@Composable
private fun AntennaPinCircleGlyph(filled: Boolean) {
    Canvas(modifier = Modifier.size(12.dp)) {
        val r = size.minDimension * 0.42f
        if (filled) {
            drawCircle(color = ChenErRenderer.DefaultInkNavy, radius = r)
        } else {
            drawCircle(color = ChenErRenderer.DefaultAttributeHollowFill, radius = r)
            drawCircle(color = ChenErRenderer.DefaultInkNavy, radius = r, style = Stroke(width = 1.4f))
        }
    }
}

@Composable
internal fun ChenConnectorInspectorSection(
    connector: EaConnector,
    family: String = "",
    sourceObjectType: String? = null,
    targetObjectType: String? = null,
    participationCard: String = connector.destCard.ifBlank { connector.sourceCard },
    onParticipationCardChange: (String) -> Unit = {},
) {
    val isChenFamily = family == "Chen ER" || connector.connectorType in ChenErGeometry.CHEN_CONNECTOR_TYPES
    if (!isChenFamily) return

    val isAttrStem = sourceObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
        targetObjectType == ChenErGeometry.OBJ_CHEN_ATTRIBUTE ||
        connector.connectorType == ChenErGeometry.CONN_CHEN_ATTR_LINK
    if (isAttrStem) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("conn_chen_attr_link"))
        Text(
            text = str("chen_attr_link_hint"),
            fontSize = 10.5.sp,
            color = ArkivColors.TextMuted,
            lineHeight = 14.sp,
        )
        return
    }

    val isSpecBranch = sourceObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
        targetObjectType == ChenErGeometry.OBJ_CHEN_SPECIALIZATION ||
        connector.connectorType == ChenErGeometry.CONN_CHEN_SPEC_LINK
    if (isSpecBranch) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader(str("conn_chen_spec_link"))
        Text(
            text = str("chen_spec_link_hint"),
            fontSize = 10.5.sp,
            color = ArkivColors.TextMuted,
            lineHeight = 14.sp,
        )
        return
    }

    HorizontalDivider(color = ArkivColors.DividerHairline)
    SectionHeader(str("chen_participation_header"))
    InspectorField(
        label = str("chen_participation_card"),
        value = participationCard,
    ) { nextCard ->
        onParticipationCardChange(nextCard)
    }
}
