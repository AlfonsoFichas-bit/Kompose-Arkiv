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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.diagram.typography.SystemFontRegistry
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon

/**
 * Microsoft Word-style Fluent Ribbon Font Family & Point Size Selector.
 * Lists all fonts installed on the operating system with live typeface previews,
 * instant search filtering, point size dropdown, and A+ / A- quick scaling buttons.
 */
@Composable
fun FluentWordFontPicker(
    fontSpec: DiagramFontSpec,
    onFontSpecChange: (DiagramFontSpec) -> Unit,
    compact: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var showFamilyPopup by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    var filterField by remember { mutableStateOf(TextFieldValue("")) }

    LaunchedEffect(enabled) {
        if (!enabled) {
            showFamilyPopup = false
            showSizeMenu = false
        }
    }

    val allSystemFonts = remember { SystemFontRegistry.availableFontFamilies() }
    val filteredFonts = remember(allSystemFonts, filterField.text) {
        val q = filterField.text.trim()
        if (q.isEmpty()) {
            allSystemFonts
        } else {
            allSystemFonts.filter { it.contains(q, ignoreCase = true) }
        }
    }

    val activePreviewFamily = remember(fontSpec.familyName) {
        if (fontSpec.familyName.isBlank()) FontFamily.Default
        else SystemFontRegistry.resolveFontFamily(fontSpec.familyName)
    }

    val surfaceBg = if (enabled) Color.White else Color(0xFFF1F5F9)
    val borderCol = when {
        !enabled -> Color(0xFFE2E8F0)
        showFamilyPopup -> ArkivColors.AccentBlue
        else -> ArkivColors.ControlBorder
    }
    val textCol = if (enabled) ArkivColors.TextPrimary else Color(0xFF94A3B8)
    val chevronCol = if (enabled) Color(0xFF64748B) else Color(0xFFCBD5E1)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        // 1. Word-style Font Family Combobox
        Box {
            Row(
                modifier = Modifier
                    .width(if (compact) 138.dp else 156.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 2.dp, bottomEnd = 2.dp))
                    .background(surfaceBg)
                    .border(
                        width = 1.dp,
                        color = borderCol,
                        shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 2.dp, bottomEnd = 2.dp),
                    )
                    .clickable(enabled = enabled) {
                        filterField = TextFieldValue("")
                        showFamilyPopup = !showFamilyPopup
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "A",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) ArkivColors.AccentBlue else Color(0xFF94A3B8),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (fontSpec.familyName.isBlank()) str("fontpicker_default_fluent") else fontSpec.displayLabel,
                    fontSize = 11.5.sp,
                    fontFamily = activePreviewFamily,
                    color = textCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                ChevronDownIcon(tint = chevronCol, modifier = Modifier.size(9.dp))
            }

            if (enabled && showFamilyPopup) {
                Popup(
                    alignment = Alignment.TopStart,
                    onDismissRequest = { showFamilyPopup = false },
                    properties = PopupProperties(focusable = true),
                ) {
                    Surface(
                        modifier = Modifier
                            .padding(top = 30.dp)
                            .width(276.dp)
                            .height(332.dp),
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
                        shadowElevation = 10.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Search bar inside font dropdown
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ArkivColors.SurfaceSubtle)
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SearchMagnifierIcon(
                                    tint = ArkivColors.AccentBlue,
                                    modifier = Modifier.size(12.dp),
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (filterField.text.isEmpty()) {
                                        Text(
                                            text = str("fontpicker_search_placeholder"),
                                            fontSize = 11.sp,
                                            color = ArkivColors.TextSubtle,
                                            maxLines = 1,
                                        )
                                    }
                                    BasicTextField(
                                        value = filterField,
                                        onValueChange = { filterField = it },
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextPrimary),
                                        cursorBrush = SolidColor(ArkivColors.AccentBlue),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .desktopTextFieldDeleteSupport(
                                                value = filterField,
                                                onValueChange = { filterField = it },
                                                onEnter = {
                                                    val firstMatch = filteredFonts.firstOrNull()
                                                    if (firstMatch != null) {
                                                        onFontSpecChange(fontSpec.copy(familyName = firstMatch))
                                                        showFamilyPopup = false
                                                    }
                                                },
                                                onEscape = { showFamilyPopup = false },
                                            ),
                                    )
                                }
                                Text(
                                    text = "${filteredFonts.size}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ArkivColors.TextMuted,
                                )
                            }

                            HorizontalDivider(color = ArkivColors.DividerHairline)

                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                            ) {
                                if (filterField.text.isBlank()) {
                                    item(key = "__default_fluent_font__") {
                                        FontFamilyRow(
                                            label = str("fontpicker_fluent_default_row"),
                                            previewFamily = FontFamily.Default,
                                            selected = fontSpec.familyName.isBlank(),
                                            badge = "Fluent",
                                            onClick = {
                                                onFontSpecChange(fontSpec.copy(familyName = ""))
                                                showFamilyPopup = false
                                            },
                                        )
                                    }
                                }

                                items(filteredFonts, key = { it }) { familyName ->
                                    val isSelected = fontSpec.familyName.equals(familyName, ignoreCase = true)
                                    val rowFamily = remember(familyName) {
                                        SystemFontRegistry.resolveFontFamily(familyName)
                                    }
                                    FontFamilyRow(
                                        label = familyName,
                                        previewFamily = rowFamily,
                                        selected = isSelected,
                                        badge = null,
                                        onClick = {
                                            onFontSpecChange(fontSpec.copy(familyName = familyName))
                                            showFamilyPopup = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Word-style Point Size Combobox (e.g. "12 ▾")
        Box {
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(surfaceBg)
                    .border(1.dp, if (enabled) ArkivColors.ControlBorder else Color(0xFFE2E8F0), RoundedCornerShape(2.dp))
                    .clickable(enabled = enabled) { showSizeMenu = true }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "${fontSpec.normalizedSizePt}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textCol,
                )
                ChevronDownIcon(tint = chevronCol, modifier = Modifier.size(8.dp))
            }

            DropdownMenu(
                expanded = enabled && showSizeMenu,
                onDismissRequest = { showSizeMenu = false },
            ) {
                DiagramFontSpec.WORD_FONT_SIZES_PT.forEach { sizePt ->
                    val active = sizePt == fontSpec.normalizedSizePt
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "$sizePt pt",
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
                            )
                        },
                        onClick = {
                            showSizeMenu = false
                            onFontSpecChange(fontSpec.copy(fontSizePt = sizePt))
                        },
                    )
                }
            }
        }

        // 3. Word-style Grow Font (A▲) & Shrink Font (A▼) quick buttons
        if (!compact) {
            WordFontStepButton(
                label = "A▲",
                enabled = enabled,
                onClick = { onFontSpecChange(fontSpec.stepSize(+1)) },
            )
            WordFontStepButton(
                label = "A▼",
                enabled = enabled,
                onClick = { onFontSpecChange(fontSpec.stepSize(-1)) },
            )
        }
    }
}

@Composable
private fun FontFamilyRow(
    label: String,
    previewFamily: FontFamily,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) ArkivColors.SelectionBlueSubtle else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (selected) "✓" else " ",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = ArkivColors.AccentBlue,
            modifier = Modifier.width(12.dp),
        )
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontFamily = previewFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(ArkivColors.SelectionBlueSubtle)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(badge, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.AccentBlue)
            }
        } else {
            Text(
                text = "AaBb",
                fontSize = 10.5.sp,
                fontFamily = previewFamily,
                color = ArkivColors.TextMuted,
            )
        }
    }
}

@Composable
private fun WordFontStepButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
            .border(1.dp, if (enabled) ArkivColors.ControlBorder else Color(0xFFE2E8F0), RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) ArkivColors.TextPrimary else Color(0xFF94A3B8),
        )
    }
}
