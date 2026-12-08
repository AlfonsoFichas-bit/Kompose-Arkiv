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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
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
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors

/**
 * Enterprise Architect Specification Manager — document-style tabular specification editor
 * for Requirements, Use Cases, Domain Classes, Database Tables, and Architecture Components.
 */
@Composable
fun SpecificationManagerPane(
    repo: ModelRepository,
    selectedPackageId: Int,
    modelRevision: Int,
    selectedElementId: Int?,
    onSelectElement: (EaElement) -> Unit,
    onModelMutated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    var typeFilter by remember { mutableStateOf<String?>(null) }
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var searchField by remember { mutableStateOf(TextFieldValue("")) }
    var scopeAllPackages by remember { mutableStateOf(true) }

    var newElementTitleField by remember { mutableStateOf(TextFieldValue("")) }
    var newElementType by remember { mutableStateOf("Requirement") }

    val searchText = searchField.text
    val submitNewSpecification: () -> Unit = {
        val trimmed = newElementTitleField.text.trim()
        if (trimmed.isNotBlank()) {
            val targetPkg = selectedPackageId.coerceAtLeast(1)
            val stereo = when (newElementType) {
                "Requirement" -> "Functional"
                "Table" -> "table"
                else -> ""
            }
            val created = repo.saveElement(
                EaElement(
                    packageId = targetPkg,
                    objectType = newElementType,
                    name = trimmed,
                    stereotype = stereo,
                    status = "Proposed",
                ),
            )
            newElementTitleField = TextFieldValue("")
            onSelectElement(created)
            onModelMutated()
        }
    }

    val elements = remember(repo, selectedPackageId, modelRevision, typeFilter, statusFilter, searchText, scopeAllPackages) {
        val base = if (scopeAllPackages) repo.getAllElements() else repo.getElementsByPackage(selectedPackageId)
        base.filter { el ->
            (typeFilter == null || el.objectType == typeFilter) &&
                (statusFilter == null || el.status.equals(statusFilter, ignoreCase = true)) &&
                (searchText.isBlank() || el.name.contains(searchText, ignoreCase = true) || el.note.contains(searchText, ignoreCase = true))
        }.sortedWith(compareBy<EaElement> { it.objectType }.thenBy { it.name })
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Specification Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = str("mode_spec_manager"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                FilterChip(
                    label = if (scopeAllPackages) {
                        str("spec_scope_all")
                    } else {
                        str("spec_scope_pkg")
                    },
                    active = !scopeAllPackages,
                ) {
                    scopeAllPackages = !scopeAllPackages
                }
                Spacer(Modifier.width(6.dp))
                listOf(
                    null to str("spec_filter_all_types"),
                    "Requirement" to str("spec_filter_requirements"),
                    "UseCase" to str("spec_filter_use_cases"),
                    "Class" to str("spec_filter_classes"),
                    "Table" to str("spec_filter_tables"),
                    "ChenEntity" to str("spec_filter_chen_entities"),
                    "Component" to str("spec_filter_components"),
                ).forEach { (t, lbl) ->
                    FilterChip(lbl, active = typeFilter == t) { typeFilter = t }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(190.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                        .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchField.text.isEmpty()) {
                        Text(str("spec_search_placeholder"), fontSize = 11.sp, color = ArkivColors.TextSubtle)
                    }
                    BasicTextField(
                        value = searchField,
                        onValueChange = { searchField = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextPrimary),
                        cursorBrush = SolidColor(ArkivColors.AccentBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .desktopTextFieldDeleteSupport(
                                value = searchField,
                                onValueChange = { searchField = it },
                                onEscape = { searchField = TextFieldValue("") },
                            ),
                    )
                }
            }
            HorizontalDivider(color = ArkivColors.PaneBorder)

            // Quick Inline Add Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(str("spec_new_item_label"), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = ArkivColors.TextSecondary)
                listOf("Requirement", "UseCase", "Class", "Table", "Component").forEach { kind ->
                    FilterChip(UmlTerminology.objectTypeLabel(kind, lang), active = newElementType == kind) { newElementType = kind }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(27.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                        .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (newElementTitleField.text.isEmpty()) {
                        Text(
                            str("spec_new_title_placeholder"),
                            fontSize = 11.sp,
                            color = ArkivColors.TextSubtle,
                        )
                    }
                    BasicTextField(
                        value = newElementTitleField,
                        onValueChange = { newElementTitleField = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextPrimary),
                        cursorBrush = SolidColor(ArkivColors.AccentBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .desktopTextFieldDeleteSupport(
                                value = newElementTitleField,
                                onValueChange = { newElementTitleField = it },
                                onEnter = submitNewSpecification,
                                onEscape = { newElementTitleField = TextFieldValue("") },
                            ),
                    )
                }
                Box(
                    modifier = Modifier
                        .height(27.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ArkivColors.AccentBlue)
                        .clickable(onClick = submitNewSpecification)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(str("spec_add_btn"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
            HorizontalDivider(color = ArkivColors.PaneBorder)

            // Column Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF1F5F9))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(str("spec_col_id"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ArkivColors.TextMuted, modifier = Modifier.width(48.dp))
                Text(str("insp_type_placeholder"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ArkivColors.TextMuted, modifier = Modifier.width(120.dp))
                Text(str("spec_col_name_title"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ArkivColors.TextMuted, modifier = Modifier.width(205.dp))
                Text(
                    UmlTerminology.stereotypeColumnLabelForType(typeFilter, lang),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ArkivColors.TextMuted,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.width(136.dp),
                )
                Text(str("spec_col_status"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ArkivColors.TextMuted, modifier = Modifier.width(110.dp))
                Text(str("spec_col_notes"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ArkivColors.TextMuted, modifier = Modifier.weight(1f))
            }
            HorizontalDivider(color = ArkivColors.PaneBorder)

            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(elements, key = { it.objectId }) { el ->
                    SpecificationRow(
                        element = el,
                        selected = el.objectId == selectedElementId,
                        onSelect = { onSelectElement(el) },
                        onUpdate = { updated ->
                            repo.saveElement(updated)
                            onModelMutated()
                        },
                    )
                    HorizontalDivider(color = ArkivColors.DividerHairline)
                }
            }
        }
    }
}

@Composable
private fun SpecificationRow(
    element: EaElement,
    selected: Boolean,
    onSelect: () -> Unit,
    onUpdate: (EaElement) -> Unit,
) {
    val lang = LocalAppLanguage.current
    var nameField by remember(element.objectId) {
        mutableStateOf(TextFieldValue(element.name, TextRange(element.name.length)))
    }
    var stereotypeField by remember(element.objectId) {
        mutableStateOf(TextFieldValue(element.stereotype, TextRange(element.stereotype.length)))
    }
    var noteField by remember(element.objectId) {
        mutableStateOf(TextFieldValue(element.note, TextRange(element.note.length)))
    }
    LaunchedEffect(element.name) {
        if (nameField.text != element.name) nameField = TextFieldValue(element.name, TextRange(element.name.length))
    }
    LaunchedEffect(element.stereotype) {
        if (stereotypeField.text != element.stereotype) stereotypeField = TextFieldValue(element.stereotype, TextRange(element.stereotype.length))
    }
    LaunchedEffect(element.note) {
        if (noteField.text != element.note) noteField = TextFieldValue(element.note, TextRange(element.note.length))
    }

    val statusCycle = listOf("Proposed", "Approved", "Implemented", "Validated")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) ArkivColors.SelectionBlueSubtle else Color.White)
            .clickable(onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "#${element.objectId}",
            fontSize = 11.sp,
            color = ArkivColors.TextMuted,
            modifier = Modifier.width(48.dp),
        )
        Box(modifier = Modifier.width(120.dp).padding(end = 6.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFEFF6FF))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    UmlTerminology.objectTypeLabel(element.objectType, lang),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.AccentBlue,
                    maxLines = 1,
                )
            }
        }
        Box(modifier = Modifier.width(205.dp).padding(end = 8.dp)) {
            BasicTextField(
                value = nameField,
                onValueChange = { next ->
                    val changed = next.text != nameField.text
                    nameField = next
                    if (changed) onUpdate(element.copy(name = next.text))
                },
                singleLine = true,
                textStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextPrimary),
                cursorBrush = SolidColor(ArkivColors.AccentBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopTextFieldDeleteSupport(
                        value = nameField,
                        onValueChange = { next ->
                            val changed = next.text != nameField.text
                            nameField = next
                            if (changed) onUpdate(element.copy(name = next.text))
                        },
                    ),
            )
        }
        Box(modifier = Modifier.width(136.dp).padding(end = 8.dp)) {
            if (stereotypeField.text.isEmpty()) {
                Text("—", fontSize = 11.sp, color = ArkivColors.TextSubtle)
            }
            BasicTextField(
                value = stereotypeField,
                onValueChange = { next ->
                    val changed = next.text != stereotypeField.text
                    stereotypeField = next
                    if (changed) onUpdate(element.copy(stereotype = next.text))
                },
                singleLine = true,
                textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextSecondary),
                cursorBrush = SolidColor(ArkivColors.AccentBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopTextFieldDeleteSupport(
                        value = stereotypeField,
                        onValueChange = { next ->
                            val changed = next.text != stereotypeField.text
                            stereotypeField = next
                            if (changed) onUpdate(element.copy(stereotype = next.text))
                        },
                    ),
            )
        }
        Box(modifier = Modifier.width(110.dp)) {
            val statusColor = when (element.status.lowercase()) {
                "approved", "validated" -> Color(0xFF15803D)
                "implemented" -> ArkivColors.AccentBlue
                else -> Color(0xFFB45309)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(statusColor.copy(alpha = 0.12f))
                    .clickable {
                        val idx = statusCycle.indexOfFirst { it.equals(element.status, ignoreCase = true) }
                        val next = statusCycle[(idx + 1) % statusCycle.size]
                        onUpdate(element.copy(status = next))
                    }
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    UmlTerminology.lifecycleStatusLabel(element.status.ifBlank { "Proposed" }, lang),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            if (noteField.text.isEmpty()) {
                Text(
                    str("spec_row_notes_placeholder"),
                    fontSize = 11.5.sp,
                    color = ArkivColors.TextSubtle,
                )
            }
            BasicTextField(
                value = noteField,
                onValueChange = { next ->
                    val changed = next.text != noteField.text
                    noteField = next
                    if (changed) onUpdate(element.copy(note = next.text))
                },
                textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextSecondary),
                cursorBrush = SolidColor(ArkivColors.AccentBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopTextFieldDeleteSupport(
                        value = noteField,
                        onValueChange = { next ->
                            val changed = next.text != noteField.text
                            noteField = next
                            if (changed) onUpdate(element.copy(note = next.text))
                        },
                    ),
            )
        }
    }
}

@Composable
private fun FilterChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) ArkivColors.SelectionBlueSubtle else Color.White)
            .border(1.dp, if (active) ArkivColors.AccentBlue else ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
        )
    }
}
