package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ArkivAppLogo
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.workspace.RibbonActionAvailability

/**
 * Enterprise Architect-style Application Icon Button (`[Logo ▾]`) anchored at the leading left edge
 * of the Ribbon Tab Strip, styled in Fluent Design with a Quick-Access Options menu.
 */
@Composable
internal fun RibbonAppQuickMenuButton(
    projectName: String,
    lang: AppLanguage,
    availability: RibbonActionAvailability,
    onOpenStartPage: () -> Unit,
    onNewProjectClick: () -> Unit,
    onOpenArkClick: () -> Unit,
    onSaveDirectArkClick: () -> Unit,
    onSaveArkClick: () -> Unit,
    onCloseProjectClick: () -> Unit,
    onOpenDiagramLauncher: () -> Unit,
    onNavigateSqlClick: () -> Unit,
    onExportPngClick: () -> Unit,
    onExportSvgClick: () -> Unit,
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit,
    onOpenSettingsClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onExitAppClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .testTag("ribbon_app_quick_menu_button")
                .height(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (expanded) Color(0xFF283548) else Color(0xFF222938))
                .border(
                    width = 1.dp,
                    color = if (expanded) ArkivColors.FluentSkyIndicator else Color(0xFF334155),
                    shape = RoundedCornerShape(4.dp),
                )
                .clickable { expanded = true }
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ArkivAppLogo(modifier = Modifier.size(15.5.dp))
            ChevronDownIcon(
                tint = if (expanded) ArkivColors.FluentSkyIndicator else Color(0xFFCBD5E1),
                modifier = Modifier.size(8.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 276.dp, max = 320.dp)
                .background(ArkivColors.SurfaceWhite),
        ) {
            // Fluent Project Session Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                ArkivAppLogo(modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kompose-Arkiv",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArkivColors.TextPrimary,
                    )
                    Text(
                        text = lang.str("session_repository_label", projectName),
                        fontSize = 10.5.sp,
                        color = ArkivColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

            // 1. Repository & Project Quick Actions
            QuickMenuActionItem(
                label = str("docbar_start_page"),
                icon = FluentRibbonIconKind.HomeStart,
                enabled = availability.canOpenStartPage,
                onClick = {
                    expanded = false
                    onOpenStartPage()
                },
            )
            QuickMenuActionItem(
                label = str("menu_new_project_ark"),
                icon = FluentRibbonIconKind.NewProject,
                enabled = availability.canCreateNewProject,
                onClick = {
                    expanded = false
                    onNewProjectClick()
                },
            )
            QuickMenuActionItem(
                label = str("menu_open_existing_ark"),
                icon = FluentRibbonIconKind.FolderOpen,
                enabled = availability.canOpenProject,
                onClick = {
                    expanded = false
                    onOpenArkClick()
                },
            )
            QuickMenuActionItem(
                label = str("menu_quick_save_ark"),
                icon = FluentRibbonIconKind.FloppySave,
                shortcut = "Ctrl+S",
                enabled = availability.canSaveProject,
                onClick = {
                    expanded = false
                    onSaveDirectArkClick()
                },
            )
            QuickMenuActionItem(
                label = str("menu_save_copy_ark"),
                icon = FluentRibbonIconKind.SaveCopy,
                enabled = availability.canSaveProject,
                onClick = {
                    expanded = false
                    onSaveArkClick()
                },
            )
            QuickMenuActionItem(
                label = str("menu_close_project_ark"),
                icon = FluentRibbonIconKind.CloseProject,
                enabled = availability.canCloseProject,
                onClick = {
                    expanded = false
                    onCloseProjectClick()
                },
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 3.dp),
                color = ArkivColors.DividerHairline,
                thickness = 1.dp,
            )

            // 2. Quick Modeling, Search & Export Actions
            QuickMenuActionItem(
                label = str("ribbon_new_diagram"),
                icon = FluentRibbonIconKind.AddDiagram,
                shortcut = "Ctrl+N",
                enabled = availability.canCreateDiagram,
                onClick = {
                    expanded = false
                    onOpenDiagramLauncher()
                },
            )
            QuickMenuActionItem(
                label = str("ribbon_model_search"),
                icon = FluentRibbonIconKind.SearchModel,
                enabled = availability.canSearchModel,
                onClick = {
                    expanded = false
                    onNavigateSqlClick()
                },
            )
            QuickMenuActionItem(
                label = str("ribbon_export_diagram_png"),
                icon = FluentRibbonIconKind.ExportPng,
                enabled = availability.canExportDiagram,
                onClick = {
                    expanded = false
                    onExportPngClick()
                },
            )
            QuickMenuActionItem(
                label = str("ribbon_export_diagram_svg"),
                icon = FluentRibbonIconKind.ExportSvg,
                enabled = availability.canExportDiagram,
                onClick = {
                    expanded = false
                    onExportSvgClick()
                },
            )
            QuickMenuActionItem(
                label = str("ribbon_interchange_xmi"),
                icon = FluentRibbonIconKind.CodeBraces,
                enabled = availability.canOpenInterchange,
                onClick = {
                    expanded = false
                    onOpenEngineeringSubTab(EngineeringSubTab.Interchange)
                },
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 3.dp),
                color = ArkivColors.DividerHairline,
                thickness = 1.dp,
            )

            // 3. Baselines, Preferences & Exit
            QuickMenuActionItem(
                label = str("menu_baselines_locks"),
                icon = FluentRibbonIconKind.ShieldBaseline,
                enabled = availability.canOpenBaselines,
                onClick = {
                    expanded = false
                    onOpenEngineeringSubTab(EngineeringSubTab.Baselines)
                },
            )
            QuickMenuActionItem(
                label = str("menu_quick_settings"),
                icon = FluentRibbonIconKind.SettingsGear,
                shortcut = "Ctrl+,",
                enabled = availability.canOpenSettings,
                onClick = {
                    expanded = false
                    onOpenSettingsClick()
                },
            )
            val nextLangCode = lang.toggled().code.uppercase()
            QuickMenuActionItem(
                label = lang.str("menu_switch_next_language", nextLangCode),
                icon = FluentRibbonIconKind.GlobeLanguage,
                enabled = availability.canToggleLanguage,
                onClick = {
                    expanded = false
                    onToggleLanguage()
                },
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 3.dp),
                color = ArkivColors.DividerHairline,
                thickness = 1.dp,
            )

            DropdownMenuItem(
                modifier = Modifier
                    .testTag("ribbon_app_quick_menu_exit")
                    .height(32.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                leadingIcon = {
                    ExitPowerGlyph(tint = Color(0xFFDC2626))
                },
                text = {
                    Text(
                        text = str("menu_exit_app"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFDC2626),
                    )
                },
                onClick = {
                    expanded = false
                    onExitAppClick()
                },
            )
        }
    }
}

@Composable
private fun QuickMenuActionItem(
    label: String,
    icon: FluentRibbonIconKind,
    shortcut: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val iconTint = if (enabled) ArkivColors.AccentBlue else Color(0xFFCBD5E1)
    val textColor = if (enabled) ArkivColors.TextPrimary else Color(0xFF94A3B8)

    DropdownMenuItem(
        modifier = Modifier.height(32.dp),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        leadingIcon = {
            FluentRibbonIcon(
                kind = icon,
                tint = iconTint,
                modifier = Modifier.size(14.dp),
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (shortcut != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = shortcut,
                        fontSize = 10.5.sp,
                        color = if (enabled) ArkivColors.TextMuted else Color(0xFFCBD5E1),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun ExitPowerGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        // Door/frame bracket on left + exit arrow pointing right
        drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.52f, h * 0.18f), strokeWidth = 1.35f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.18f, h * 0.82f), strokeWidth = 1.35f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.52f, h * 0.82f), strokeWidth = 1.35f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.5f), Offset(w * 0.86f, h * 0.5f), strokeWidth = 1.35f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.3f), Offset(w * 0.86f, h * 0.5f), strokeWidth = 1.35f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.7f), Offset(w * 0.86f, h * 0.5f), strokeWidth = 1.35f, cap = StrokeCap.Round)
    }
}
