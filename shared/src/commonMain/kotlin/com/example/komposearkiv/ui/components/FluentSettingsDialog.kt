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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.AppSettings
import com.example.komposearkiv.settings.AppSettingsStorage
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind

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
