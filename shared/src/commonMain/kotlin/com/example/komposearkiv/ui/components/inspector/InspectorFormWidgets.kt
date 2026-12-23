package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.theme.ArkivColors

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
