package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.path

/**
 * Stitch Fluent 2 folder selector for choosing where `.ark` projects are saved on disk.
 * Uses FileKit's multiplatform `rememberDirectoryPickerLauncher` to open the modern native OS
 * directory dialog (Windows 10/11 Explorer, macOS Finder, Linux GTK/XDG Portal, Android/iOS ready),
 * opening by default in the user's home directory (`/home/<user>` or `C:\Users\<user>`).
 */
@Composable
fun FluentProjectLocationField(
    directoryPath: String,
    onDirectoryPathChange: (String) -> Unit,
    defaultDirectoryPath: String = remember { ArkivProjectStorage.userHomeDirectoryPath() },
    label: String = str("newproj_location_label"),
    previewProjectName: String? = null,
    supportingHint: String? = null,
) {
    val effectiveDir = directoryPath.trim().ifBlank { defaultDirectoryPath }
    val isCustomDir = effectiveDir != defaultDirectoryPath
    val browseStartDirPath = remember(effectiveDir) {
        ArkivProjectStorage.resolveExistingBrowseDirectoryPath(effectiveDir)
    }
    val directoryPickerLauncher = rememberDirectoryPickerLauncher(
        directory = PlatformFile(browseStartDirPath),
    ) { pickedDirectory ->
        if (pickedDirectory != null) {
            onDirectoryPathChange(pickedDirectory.path)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            if (isCustomDir) {
                Text(
                    text = str("newproj_use_default_folder"),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = ArkivColors.AccentBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onDirectoryPathChange(defaultDirectoryPath) }
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                FluentModalTextField(
                    value = directoryPath,
                    onValueChange = onDirectoryPathChange,
                    placeholder = str("newproj_location_placeholder"),
                )
            }
            FluentBrowseFolderButton(
                onClick = { directoryPickerLauncher.launch() },
            )
        }

        if (previewProjectName != null) {
            val resolvedFile = remember(previewProjectName, effectiveDir) {
                ArkivProjectStorage.previewTargetProjectFilePath(previewProjectName, effectiveDir)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFFF1F5F9))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FluentRibbonIcon(
                    kind = FluentRibbonIconKind.FloppySave,
                    tint = ArkivColors.AccentBlue,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = str("newproj_target_file_preview", resolvedFile),
                    fontSize = 10.5.sp,
                    color = ArkivColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (!supportingHint.isNullOrBlank()) {
            Text(
                text = supportingHint,
                fontSize = 10.5.sp,
                color = ArkivColors.TextMuted,
            )
        }
    }
}

/**
 * Compact folder selector row tailored for the Diagram Launcher footer when initializing
 * a new `.ark` repository alongside a diagram.
 */
@Composable
fun FluentCompactProjectLocationField(
    directoryPath: String,
    onDirectoryPathChange: (String) -> Unit,
    previewProjectName: String,
    modifier: Modifier = Modifier,
) {
    val defaultDir = remember { ArkivProjectStorage.userHomeDirectoryPath() }
    val effectiveDir = directoryPath.trim().ifBlank { defaultDir }
    val browseStartDirPath = remember(effectiveDir) {
        ArkivProjectStorage.resolveExistingBrowseDirectoryPath(effectiveDir)
    }
    val directoryPickerLauncher = rememberDirectoryPickerLauncher(
        directory = PlatformFile(browseStartDirPath),
    ) { pickedDirectory ->
        if (pickedDirectory != null) {
            onDirectoryPathChange(pickedDirectory.path)
        }
    }
    val resolvedFile = remember(previewProjectName, effectiveDir) {
        ArkivProjectStorage.previewTargetProjectFilePath(previewProjectName, effectiveDir)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = str("launcher_repo_location_label"),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextSecondary,
            )
            Text(
                text = resolvedFile,
                fontSize = 10.sp,
                color = ArkivColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                FluentModalTextField(
                    value = directoryPath,
                    onValueChange = onDirectoryPathChange,
                    placeholder = str("newproj_location_placeholder"),
                )
            }
            FluentBrowseFolderButton(
                onClick = { directoryPickerLauncher.launch() },
            )
        }
    }
}

@Composable
private fun FluentBrowseFolderButton(
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FluentRibbonIcon(
            kind = FluentRibbonIconKind.FolderOpen,
            tint = ArkivColors.AccentBlue,
            modifier = Modifier.size(13.5.dp),
        )
        Text(
            text = str("newproj_browse_folder_btn"),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = ArkivColors.TextPrimary,
        )
    }
}
