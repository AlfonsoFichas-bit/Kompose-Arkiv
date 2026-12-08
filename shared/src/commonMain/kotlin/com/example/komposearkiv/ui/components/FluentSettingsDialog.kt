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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.diagram.typography.SystemFontRegistry
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.AppSettings
import com.example.komposearkiv.settings.AppSettingsStorage
import com.example.komposearkiv.settings.LocalAppUiFontFamily
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon
import androidx.compose.runtime.CompositionLocalProvider

enum class SettingsCategoryTab {
    Language,
    Typography,
    RepositoryAndShortcuts,
}

/**
 * Stitch Fluent 2 Application Settings Window (`Ventana de Configuración`).
 * Centralizes Language selection (English / Español), Application Interface Font
 * (from installed OS fonts) & UI Scale, Default Diagram Typography, and `.ark` repository controls.
 */
@Composable
fun FluentSettingsDialog(
    settings: AppSettings,
    hasActiveProject: Boolean,
    activeProjectLabel: String,
    activeProjectPath: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectUiFontFamily: (String) -> Unit,
    onSelectUiFontScale: (Int) -> Unit,
    onDefaultDiagramFontChange: (DiagramFontSpec) -> Unit,
    onToggleAutoCheckpoint: (Boolean) -> Unit,
    onDefaultProjectDirectoryChange: (String) -> Unit = {},
    onSaveProjectNow: () -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
    onSaveAndClose: () -> Unit = onDismiss,
    initialCategory: SettingsCategoryTab = SettingsCategoryTab.Language,
) {
    val lang = settings.language
    var activeTab by remember { mutableStateOf(initialCategory) }
    val settingsStoragePath = remember { AppSettingsStorage.storageDisplayPath() }

    Dialog(
        onDismissRequest = onSaveAndClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ArkivTheme(
            uiFontFamilyName = settings.uiFontFamilyName,
            uiFontScalePercent = settings.uiFontScalePercent,
        ) {
        CompositionLocalProvider(LocalAppLanguage provides lang) {
        Surface(
            modifier = Modifier
                .width(720.dp)
                .height(555.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shadowElevation = 16.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Dark Mica Window Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(ArkivColors.MicaTitleBar)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FluentRibbonIcon(
                        kind = FluentRibbonIconKind.SettingsGear,
                        tint = ArkivColors.FluentSkyIndicator,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = str("settings_window_title"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF283548))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("Ctrl+,", fontSize = 10.sp, color = Color(0xFF94A3B8))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "✕",
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onSaveAndClose)
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }

                // Body: Left Navigation Rail + Right Settings Content
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .width(196.dp)
                            .fillMaxHeight()
                            .background(ArkivColors.SurfaceSubtle)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = str("settings_section_header"),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArkivColors.TextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        SettingsNavButton(
                            label = str("settings_nav_language"),
                            subtitle = lang.str("lang_display_name"),
                            icon = FluentRibbonIconKind.GlobeLanguage,
                            selected = activeTab == SettingsCategoryTab.Language,
                            onClick = { activeTab = SettingsCategoryTab.Language },
                        )
                        SettingsNavButton(
                            label = str("settings_nav_program_font"),
                            subtitle = if (settings.uiFontFamilyName.isBlank()) {
                                str("settings_nav_system_default")
                            } else {
                                settings.uiFontFamilyName
                            },
                            icon = FluentRibbonIconKind.TypographyFont,
                            selected = activeTab == SettingsCategoryTab.Typography,
                            onClick = { activeTab = SettingsCategoryTab.Typography },
                        )
                        SettingsNavButton(
                            label = str("settings_nav_repo_shortcuts"),
                            subtitle = str("settings_nav_ctrl_s_storage"),
                            icon = FluentRibbonIconKind.FloppySave,
                            selected = activeTab == SettingsCategoryTab.RepositoryAndShortcuts,
                            onClick = { activeTab = SettingsCategoryTab.RepositoryAndShortcuts },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(ArkivColors.PaneBorder),
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(18.dp),
                    ) {
                        when (activeTab) {
                            SettingsCategoryTab.Language -> {
                                LanguageSettingsPanel(
                                    currentLanguage = settings.language,
                                    onSelectLanguage = onSelectLanguage,
                                )
                            }

                            SettingsCategoryTab.Typography -> {
                                TypographySettingsPanel(
                                    settings = settings,
                                    onSelectUiFontFamily = onSelectUiFontFamily,
                                    onSelectUiFontScale = onSelectUiFontScale,
                                    onDefaultDiagramFontChange = onDefaultDiagramFontChange,
                                )
                            }

                            SettingsCategoryTab.RepositoryAndShortcuts -> {
                                RepositoryAndShortcutsPanel(
                                    settings = settings,
                                    hasActiveProject = hasActiveProject,
                                    activeProjectLabel = activeProjectLabel,
                                    activeProjectPath = activeProjectPath,
                                    onToggleAutoCheckpoint = onToggleAutoCheckpoint,
                                    onDefaultProjectDirectoryChange = onDefaultProjectDirectoryChange,
                                    onSaveProjectNow = onSaveProjectNow,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = ArkivColors.PaneBorder, thickness = 1.dp)

                // Footer Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(ArkivColors.SurfaceSubtle)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
                            .background(Color.White)
                            .clickable(onClick = onResetDefaults)
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = str("btn_reset_defaults"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = ArkivColors.TextSecondary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(ArkivColors.GreenArchive),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = str("settings_autosaved_badge"),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ArkivColors.GreenArchive,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = settingsStoragePath,
                                fontSize = 9.5.sp,
                                color = ArkivColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(ArkivColors.AccentBlue)
                            .clickable(onClick = onSaveAndClose)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FluentRibbonIcon(
                            kind = FluentRibbonIconKind.FloppySave,
                            tint = Color.White,
                            modifier = Modifier.size(12.5.dp),
                        )
                        Text(
                            text = str("btn_save_and_close"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun SettingsNavButton(
    label: String,
    subtitle: String,
    icon: FluentRibbonIconKind,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) ArkivColors.SelectionBlueSubtle else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) ArkivColors.AccentBlue.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ArkivColors.AccentBlue),
            )
        }
        FluentRibbonIcon(
            kind = icon,
            tint = if (selected) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
            modifier = Modifier.size(15.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = ArkivColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LanguageSettingsPanel(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = str("settings_lang_heading"),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            Text(
                text = str("settings_lang_desc"),
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = ArkivColors.TextMuted,
            )
        }

        // Dynamically rendered from AppLanguage.entries + each language's strings.xml metadata!
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppLanguage.entries.reversed().forEach { langOpt ->
                LanguageChoiceCard(
                    badge = langOpt.badge,
                    title = langOpt.str("lang_display_name"),
                    subtitle = langOpt.str("lang_standard_subtitle"),
                    examples = langOpt.str("lang_terminology_examples"),
                    selected = currentLanguage == langOpt,
                    onClick = { onSelectLanguage(langOpt) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = str("settings_xml_arch_title"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TitleBlue,
                )
                Text(
                    text = str("settings_xml_arch_body"),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = ArkivColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun LanguageChoiceCard(
    badge: String,
    title: String,
    subtitle: String,
    examples: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) ArkivColors.SelectionBlueSubtle else Color.White,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) ArkivColors.AccentBlue else Color(0xFFE2E8F0))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badge,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else ArkivColors.TextSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(ArkivColors.AccentBlue),
                    )
                }
            }
            Text(subtitle, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = ArkivColors.TextSecondary)
            Text(examples, fontSize = 10.sp, color = ArkivColors.TextMuted)
        }
    }
}

@Composable
private fun TypographySettingsPanel(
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

@Composable
private fun RepositoryAndShortcutsPanel(
    settings: AppSettings,
    hasActiveProject: Boolean,
    activeProjectLabel: String,
    activeProjectPath: String,
    onToggleAutoCheckpoint: (Boolean) -> Unit,
    onDefaultProjectDirectoryChange: (String) -> Unit,
    onSaveProjectNow: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = str("settings_repo_heading"),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = ArkivColors.TextPrimary,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasActiveProject) {
                                str("settings_active_project_prefix", activeProjectLabel)
                            } else {
                                str("settings_no_active_project")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ArkivColors.TextPrimary,
                        )
                        if (activeProjectPath.isNotBlank()) {
                            Text(
                                text = activeProjectPath,
                                fontSize = 10.sp,
                                color = ArkivColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(ArkivColors.AccentBlue)
                            .clickable(onClick = onSaveProjectNow)
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        FluentRibbonIcon(FluentRibbonIconKind.FloppySave, Color.White, Modifier.size(13.dp))
                        Text(
                            text = str("settings_save_ark_btn"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { onToggleAutoCheckpoint(!settings.autoCheckpointOnEdit) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (settings.autoCheckpointOnEdit) ArkivColors.AccentBlue else Color.White)
                            .border(1.dp, if (settings.autoCheckpointOnEdit) ArkivColors.AccentBlue else ArkivColors.ControlBorder, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (settings.autoCheckpointOnEdit) {
                            Text("✓", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Text(
                        text = str("settings_wal_checkbox"),
                        fontSize = 11.sp,
                        color = ArkivColors.TextSecondary,
                    )
                }

                HorizontalDivider(color = ArkivColors.PaneBorder)

                val fallbackDefaultDir = remember {
                    com.example.komposearkiv.core.data.ArkivProjectStorage.defaultProjectsDirectoryPath()
                }
                FluentProjectLocationField(
                    directoryPath = settings.effectiveProjectDirectory(fallbackDefaultDir),
                    onDirectoryPathChange = onDefaultProjectDirectoryChange,
                    defaultDirectoryPath = fallbackDefaultDir,
                    label = str("settings_default_proj_dir_label"),
                    supportingHint = str("settings_default_proj_dir_hint"),
                )
            }
        }

        // Keyboard shortcuts table
        val shortcuts = remember(lang) {
            listOf(
                "Ctrl + S" to lang.str("settings_sc_ctrl_s"),
                "Ctrl + N" to lang.str("settings_sc_ctrl_n"),
                "Ctrl + Q" to lang.str("settings_sc_ctrl_q"),
                "Ctrl + F" to lang.str("settings_sc_ctrl_f"),
                "Ctrl + ," to lang.str("settings_sc_ctrl_comma"),
                "Ctrl + Z / Ctrl + Y" to lang.str("settings_sc_undo_redo"),
                "Ctrl + Shift + P" to lang.str("settings_sc_export_png"),
                "Ctrl + Shift + S" to lang.str("settings_sc_export_svg"),
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = Color.White,
            border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                shortcuts.forEach { (keys, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(126.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFF1F5F9))
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(keys, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TitleBlue)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(desc, fontSize = 11.sp, color = ArkivColors.TextSecondary)
                    }
                }
            }
        }
    }
}
