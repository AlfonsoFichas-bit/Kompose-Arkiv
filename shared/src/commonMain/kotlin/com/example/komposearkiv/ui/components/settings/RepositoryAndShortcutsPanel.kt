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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.AppSettings
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind

@Composable
internal fun RepositoryAndShortcutsPanel(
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
                    ArkivProjectStorage.defaultProjectsDirectoryPath()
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
