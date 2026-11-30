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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.theme.ArkivColors

@Composable
fun PropertiesInspectorPane(
    selectedElement: EaElement?,
    selectedConnector: EaConnector?,
    attributes: List<EaAttribute>,
    operations: List<EaOperation>,
    taggedValues: List<EaTaggedValue>,
    onUpdateElement: (EaElement) -> Unit,
    onUpdateConnector: (EaConnector) -> Unit,
    onAddAttribute: (Int, String, String) -> Unit,
    onUpdateAttribute: (EaAttribute) -> Unit = {},
    onDeleteAttribute: (Int) -> Unit = {},
    onAddOperation: (Int, String, String) -> Unit,
    onUpdateOperation: (EaOperation) -> Unit = {},
    onDeleteOperation: (Int) -> Unit = {},
    onSaveTaggedValue: (EaTaggedValue) -> Unit,
    onDeleteTaggedValue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(280.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(8.dp),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        shadowElevation = 0.5.dp,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Properties",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                val badge = selectedElement?.objectType ?: selectedConnector?.connectorType
                if (badge != null) {
                    Text(
                        text = badge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = ArkivColors.AccentBlue,
                    )
                }
            }
            HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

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
                            onAddOperation = onAddOperation,
                            onUpdateOperation = onUpdateOperation,
                            onDeleteOperation = onDeleteOperation,
                            onSaveTaggedValue = onSaveTaggedValue,
                            onDeleteTaggedValue = onDeleteTaggedValue,
                        )
                    }
                    selectedConnector != null -> {
                        ConnectorPropertiesContent(
                            connector = selectedConnector,
                            onUpdateConnector = onUpdateConnector,
                        )
                    }
                    else -> {
                        Text(
                            text = "Select an element or connector in the diagram to inspect and edit its properties, notes, and tagged values.",
                            fontSize = 12.sp,
                            color = ArkivColors.TextMuted,
                            lineHeight = 17.sp,
                        )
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
    onAddAttribute: (Int, String, String) -> Unit,
    onUpdateAttribute: (EaAttribute) -> Unit,
    onDeleteAttribute: (Int) -> Unit,
    onAddOperation: (Int, String, String) -> Unit,
    onUpdateOperation: (EaOperation) -> Unit,
    onDeleteOperation: (Int) -> Unit,
    onSaveTaggedValue: (EaTaggedValue) -> Unit,
    onDeleteTaggedValue: (Int) -> Unit,
) {
    var name by remember(element.objectId, element.name) { mutableStateOf(element.name) }
    var stereotype by remember(element.objectId, element.stereotype) { mutableStateOf(element.stereotype) }
    var alias by remember(element.objectId, element.alias) { mutableStateOf(element.alias) }
    var status by remember(element.objectId, element.status) { mutableStateOf(element.status) }
    var notes by remember(element.objectId, element.note) { mutableStateOf(element.note) }

    SectionHeader("General")
    InspectorField("Name", name) {
        name = it
        onUpdateElement(element.copy(name = it))
    }
    InspectorField("Stereotype", stereotype) {
        stereotype = it
        onUpdateElement(element.copy(stereotype = it))
    }
    InspectorField("Alias", alias) {
        alias = it
        onUpdateElement(element.copy(alias = it))
    }
    InspectorField("Status", status) {
        status = it
        onUpdateElement(element.copy(status = it))
    }
    InspectorField("Notes", notes, singleLine = false, minHeightDp = 68) {
        notes = it
        onUpdateElement(element.copy(note = it))
    }

    HorizontalDivider(color = ArkivColors.DividerHairline)
    SectionHeader("Tagged Values (${taggedValues.size})")

    var newTagKey by remember(element.objectId) { mutableStateOf("") }
    var newTagVal by remember(element.objectId) { mutableStateOf("") }

    taggedValues.forEach { tv ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(ArkivColors.SurfaceSubtle)
                .border(1.dp, ArkivColors.PaneBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tv.property, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextPrimary)
                Text(tv.value, fontSize = 11.sp, color = ArkivColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = "✕",
                fontSize = 11.sp,
                color = ArkivColors.TextMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onDeleteTaggedValue(tv.propertyId) }
                    .padding(4.dp),
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        CompactInput(newTagKey, "Tag", Modifier.weight(1f)) { newTagKey = it }
        CompactInput(newTagVal, "Value", Modifier.weight(1f)) { newTagVal = it }
        SmallActionButton("+") {
            if (newTagKey.isNotBlank()) {
                onSaveTaggedValue(EaTaggedValue(objectId = element.objectId, property = newTagKey.trim(), value = newTagVal.trim()))
                newTagKey = ""
                newTagVal = ""
            }
        }
    }

    if (element.objectType in setOf("Class", "Interface", "Enumeration", "Entity")) {
        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader("Attributes (${attributes.size})")
        attributes.forEach { attr ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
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
                Text(
                    text = "${attr.name}: ${attr.type}",
                    fontSize = 11.5.sp,
                    color = ArkivColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "✕",
                    fontSize = 10.5.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onDeleteAttribute(attr.id) }
                        .padding(3.dp),
                )
            }
        }
        var newAttrName by remember(element.objectId) { mutableStateOf("") }
        var newAttrType by remember(element.objectId) { mutableStateOf("String") }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            CompactInput(newAttrName, "attr", Modifier.weight(1f)) { newAttrName = it }
            CompactInput(newAttrType, "Type", Modifier.weight(0.8f)) { newAttrType = it }
            SmallActionButton("+") {
                if (newAttrName.isNotBlank()) {
                    onAddAttribute(element.objectId, newAttrName.trim(), newAttrType.trim().ifBlank { "String" })
                    newAttrName = ""
                }
            }
        }

        HorizontalDivider(color = ArkivColors.DividerHairline)
        SectionHeader("Operations (${operations.size})")
        operations.forEach { op ->
            val p = op.params.joinToString(", ") { "${it.name}: ${it.type}" }
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    fontSize = 11.5.sp,
                    color = ArkivColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "✕",
                    fontSize = 10.5.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onDeleteOperation(op.operationId) }
                        .padding(3.dp),
                )
            }
        }
        var newOpName by remember(element.objectId) { mutableStateOf("") }
        var newOpRet by remember(element.objectId) { mutableStateOf("void") }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            CompactInput(newOpName, "method", Modifier.weight(1f)) { newOpName = it }
            CompactInput(newOpRet, "void", Modifier.weight(0.8f)) { newOpRet = it }
            SmallActionButton("+") {
                if (newOpName.isNotBlank()) {
                    onAddOperation(element.objectId, newOpName.trim(), newOpRet.trim().ifBlank { "void" })
                    newOpName = ""
                }
            }
        }
    }
}

@Composable
private fun ConnectorPropertiesContent(
    connector: EaConnector,
    onUpdateConnector: (EaConnector) -> Unit,
) {
    var name by remember(connector.connectorId, connector.name) { mutableStateOf(connector.name) }
    var stereotype by remember(connector.connectorId, connector.stereotype) { mutableStateOf(connector.stereotype) }
    var sourceCard by remember(connector.connectorId, connector.sourceCard) { mutableStateOf(connector.sourceCard) }
    var destCard by remember(connector.connectorId, connector.destCard) { mutableStateOf(connector.destCard) }
    var notes by remember(connector.connectorId, connector.notes) { mutableStateOf(connector.notes) }

    SectionHeader("Connector")
    InspectorField("Name", name) {
        name = it
        onUpdateConnector(connector.copy(name = it))
    }
    InspectorField("Stereotype", stereotype) {
        stereotype = it
        onUpdateConnector(connector.copy(stereotype = it))
    }
    InspectorField("Source Multiplicity", sourceCard) {
        sourceCard = it
        onUpdateConnector(connector.copy(sourceCard = it))
    }
    InspectorField("Target Multiplicity", destCard) {
        destCard = it
        onUpdateConnector(connector.copy(destCard = it))
    }
    InspectorField("Notes", notes, singleLine = false, minHeightDp = 64) {
        notes = it
        onUpdateConnector(connector.copy(notes = it))
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = ArkivColors.TextMuted,
    )
}

@Composable
private fun InspectorField(
    label: String,
    value: String,
    singleLine: Boolean = true,
    minHeightDp: Int = 28,
    onValueChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text = label, fontSize = 11.sp, color = ArkivColors.TextSecondary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeightDp.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(ArkivColors.SurfaceSubtle)
                .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(fontSize = 12.sp, color = ArkivColors.TextPrimary),
                cursorBrush = SolidColor(ArkivColors.AccentBlue),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CompactInput(
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ArkivColors.SurfaceSubtle)
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(placeholder, fontSize = 11.sp, color = ArkivColors.TextSubtle)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 11.sp, color = ArkivColors.TextPrimary),
            cursorBrush = SolidColor(ArkivColors.AccentBlue),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SmallActionButton(label: String, onClick: () -> Unit) {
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

private fun scopeSymbol(scope: String): String = when (scope.lowercase()) {
    "private" -> "-"
    "protected" -> "#"
    "package" -> "~"
    else -> "+"
}

private fun nextScope(scope: String): String = when (scope.lowercase()) {
    "private" -> "Public"
    "public" -> "Protected"
    else -> "Private"
}
