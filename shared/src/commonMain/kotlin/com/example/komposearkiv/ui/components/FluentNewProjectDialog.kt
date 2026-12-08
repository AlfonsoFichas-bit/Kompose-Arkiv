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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.settings.LocalAppUiFontFamily
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme
import com.example.komposearkiv.ui.icons.ArkivAppLogo

/**
 * Fluent Design Modal to create a new local `.ark` Project Repository
 * with explicit save directory selection and live target `.ark` path preview.
 */
@Composable
fun FluentNewProjectDialog(
    suggestedProjectName: String = "proyecto-uml",
    initialDirectoryPath: String = ArkivProjectStorage.defaultProjectsDirectoryPath(),
    uiFontFamilyName: String = "",
    uiFontScalePercent: Int = 100,
    onDismiss: () -> Unit,
    onCreateProject: (
        projectName: String,
        targetDirectoryPath: String,
        seedReferenceArchitecture: Boolean,
        openDiagramLauncherNext: Boolean,
    ) -> Unit,
) {
    var projectName by remember(suggestedProjectName) { mutableStateOf(suggestedProjectName) }
    var targetDirectoryPath by remember(initialDirectoryPath) { mutableStateOf(initialDirectoryPath) }
    var seedReference by remember { mutableStateOf(false) }
    var openLauncherNext by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ArkivTheme(
            uiFontFamilyName = uiFontFamilyName,
            uiFontScalePercent = uiFontScalePercent,
        ) {
        Surface(
            modifier = Modifier.width(545.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shadowElevation = 14.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(ArkivColors.MicaTitleBar)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArkivAppLogo(modifier = Modifier.size(23.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = str("newproj_header_title"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "✕",
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp),
                    )
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(str("newproj_filename_label"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextPrimary)
                        FluentModalTextField(
                            value = projectName,
                            onValueChange = { projectName = it },
                            placeholder = str("newproj_filename_placeholder"),
                        )
                        val cleanName = projectName.trim().ifBlank { suggestedProjectName }.removeSuffix(".ark")
                        Text(
                            text = str("newproj_isolated_hint", cleanName),
                            fontSize = 10.5.sp,
                            color = ArkivColors.TextMuted,
                        )
                    }

                    FluentProjectLocationField(
                        directoryPath = targetDirectoryPath,
                        onDirectoryPathChange = { targetDirectoryPath = it },
                        previewProjectName = projectName.trim().ifBlank { suggestedProjectName },
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(str("newproj_template_label"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextPrimary)

                        ProjectTemplateOptionTile(
                            title = str("newproj_blank_title"),
                            subtitle = str("newproj_blank_subtitle"),
                            selected = !seedReference,
                            onClick = {
                                seedReference = false
                                openLauncherNext = true
                            },
                        )

                        ProjectTemplateOptionTile(
                            title = str("newproj_sample_title"),
                            subtitle = str("newproj_sample_subtitle"),
                            selected = seedReference,
                            onClick = {
                                seedReference = true
                                openLauncherNext = false
                            },
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, ArkivColors.PaneBorder, RoundedCornerShape(6.dp))
                            .clickable { openLauncherNext = !openLauncherNext }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (openLauncherNext) ArkivColors.AccentBlue else Color.White)
                                .border(1.dp, if (openLauncherNext) ArkivColors.AccentBlue else ArkivColors.ControlBorder, RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (openLauncherNext) {
                                Text("✓", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Text(
                            text = str("newproj_open_launcher_check"),
                            fontSize = 11.5.sp,
                            color = ArkivColors.TextPrimary,
                        )
                    }

                    HorizontalDivider(color = ArkivColors.PaneBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        FluentDialogButton(str("btn_cancel"), primary = false, onClick = onDismiss)
                        Spacer(Modifier.width(8.dp))
                        FluentDialogButton(
                            label = str("newproj_create_btn"),
                            primary = true,
                            onClick = {
                                val effectiveDir = targetDirectoryPath.trim()
                                    .ifBlank { ArkivProjectStorage.defaultProjectsDirectoryPath() }
                                onCreateProject(
                                    projectName.trim().ifBlank { suggestedProjectName },
                                    effectiveDir,
                                    seedReference,
                                    openLauncherNext,
                                )
                            },
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ProjectTemplateOptionTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ArkivColors.AccentBlue else ArkivColors.PaneBorder,
                shape = RoundedCornerShape(7.dp),
            )
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .border(1.5.dp, if (selected) ArkivColors.AccentBlue else Color(0xFF94A3B8), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ArkivColors.AccentBlue),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextPrimary)
            Text(subtitle, fontSize = 10.5.sp, color = ArkivColors.TextSecondary, lineHeight = 14.sp)
        }
    }
}

@Composable
internal fun FluentModalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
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
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color.White)
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (tfv.text.isEmpty()) {
            Text(placeholder, fontSize = 12.sp, color = ArkivColors.TextSubtle)
        }
        val handleEdit: (TextFieldValue) -> Unit = { next ->
            val changed = next.text != tfv.text
            tfv = next
            if (changed) onValueChange(next.text)
        }
        val uiFont = LocalAppUiFontFamily.current
        BasicTextField(
            value = tfv,
            onValueChange = handleEdit,
            singleLine = true,
            textStyle = TextStyle(fontSize = 12.sp, color = ArkivColors.TextPrimary, fontFamily = uiFont),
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
internal fun LauncherModeChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
        )
    }
}

@Composable
internal fun FluentDialogButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (primary) ArkivColors.AccentBlue else Color.White)
            .border(
                width = 1.dp,
                color = if (primary) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                shape = RoundedCornerShape(5.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) Color.White else ArkivColors.TextPrimary,
        )
    }
}
