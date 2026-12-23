package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
