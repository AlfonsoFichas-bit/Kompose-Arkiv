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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.diagram.typography.SystemFontRegistry
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.AppSettings
import com.example.komposearkiv.settings.LocalAppUiFontFamily
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon

@Composable
internal fun TypographySettingsPanel(
    settings: AppSettings,
    onSelectUiFontFamily: (String) -> Unit,
    onSelectUiFontScale: (Int) -> Unit,
    onDefaultDiagramFontChange: (DiagramFontSpec) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val uiFont = LocalAppUiFontFamily.current
    val allSystemFonts = remember { SystemFontRegistry.availableFontFamilies() }
    var searchField by remember { mutableStateOf(TextFieldValue("")) }
    val filteredFonts = remember(allSystemFonts, searchField.text) {
        val q = searchField.text.trim()
        if (q.isEmpty()) allSystemFonts else allSystemFonts.filter { it.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = str("settings_font_heading"),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            Text(
                text = str("settings_font_desc"),
                fontSize = 11.sp,
                color = ArkivColors.TextMuted,
            )
        }

        // Search input + Scale pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchMagnifierIcon(tint = ArkivColors.TextMuted, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchField.text.isEmpty()) {
                        Text(
                            text = str("settings_font_filter_placeholder"),
                            fontSize = 11.sp,
                            color = ArkivColors.TextSubtle,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = searchField,
                        onValueChange = { searchField = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextPrimary, fontFamily = uiFont),
                        cursorBrush = SolidColor(ArkivColors.AccentBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .desktopTextFieldDeleteSupport(
                                value = searchField,
                                onValueChange = { searchField = it },
                                onEscape = { searchField = TextFieldValue("", TextRange.Zero) },
                            ),
                    )
                }
                if (searchField.text.isNotEmpty()) {
                    Text(
                        text = "✕",
                        fontSize = 10.sp,
                        color = ArkivColors.TextMuted,
                        modifier = Modifier.clickable { searchField = TextFieldValue("") },
                    )
                }
            }

            // UI Text Scale selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                AppSettings.UI_FONT_SCALE_PRESETS.forEach { pct ->
                    val active = settings.normalizedScalePercent == pct
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (active) ArkivColors.AccentBlue else Color(0xFFF1F5F9))
                            .border(
                                width = 1.dp,
                                color = if (active) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                                shape = RoundedCornerShape(4.dp),
                            )
                            .clickable { onSelectUiFontScale(pct) }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "$pct%",
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else ArkivColors.TextSecondary,
                        )
                    }
                }
            }
        }

        // Scrollable list of OS installed fonts rendered in their own typeface
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(6.dp),
            color = Color.White,
            border = BorderStroke(1.dp, ArkivColors.ControlBorder),
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                item(key = "__system_default__") {
                    val isDefaultSelected = settings.uiFontFamilyName.isBlank()
                    UiFontListRow(
                        label = settings.copy(uiFontFamilyName = "").uiFontDisplayLabel(lang),
                        previewFamily = FontFamily.SansSerif,
                        selected = isDefaultSelected,
                        badge = str("settings_font_default_badge"),
                        onClick = { onSelectUiFontFamily("") },
                    )
                }
                items(filteredFonts, key = { it }) { family ->
                    val isSelected = settings.uiFontFamilyName.equals(family, ignoreCase = true)
                    val previewFamily = remember(family) { SystemFontRegistry.resolveFontFamily(family) }
                    UiFontListRow(
                        label = family,
                        previewFamily = previewFamily,
                        selected = isSelected,
                        badge = null,
                        onClick = { onSelectUiFontFamily(family) },
                    )
                }
            }
        }

        // Default Diagram Canvas Font + Live Preview strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = str("settings_diag_font_title"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ArkivColors.TextPrimary,
                        )
                        Text(
                            text = str("settings_diag_font_desc"),
                            fontSize = 10.sp,
                            color = ArkivColors.TextMuted,
                        )
                    }
                    FluentWordFontPicker(
                        fontSpec = settings.defaultDiagramFontSpec,
                        onFontSpecChange = onDefaultDiagramFontChange,
                        compact = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun UiFontListRow(
    label: String,
    previewFamily: FontFamily,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) ArkivColors.SelectionBlueSubtle else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (selected) "✓" else " ",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = ArkivColors.AccentBlue,
            modifier = Modifier.width(18.dp),
        )
        Text(
            text = label,
            fontFamily = previewFamily,
            fontSize = 12.5.sp,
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
                    .background(Color(0xFFE2E8F0))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(badge, fontSize = 9.5.sp, color = ArkivColors.TextSecondary)
            }
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = "UML • AaBbCc 123",
            fontFamily = previewFamily,
            fontSize = 11.sp,
            color = ArkivColors.TextMuted,
        )
    }
}
