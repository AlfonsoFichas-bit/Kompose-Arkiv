package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.export.PngFileWriter
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.interchange.InterchangeFormat
import com.example.komposearkiv.interchange.ModelInterchangeService
import com.example.komposearkiv.theme.ArkivColors
import kotlinx.coroutines.launch

/**
 * Dedicated Engineering Workbench tab for standard Model Interchange:
 * OMG XMI 2.5 (`.xmi`), PlantUML (`.puml`), and Mermaid (`.mmd`) export & import.
 */
@Composable
fun ModelInterchangeTab(
    repo: ModelRepository,
    selectedPackageId: Int,
    activeDiagram: EaDiagram?,
    defaultDiagramStyleEx: String = "",
    defaultSaveDirectoryPath: String = "",
    onModelMutated: () -> Unit,
    onOpenImportedDiagram: (EaDiagram) -> Unit = {},
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var selectedFormat by remember { mutableStateOf(InterchangeFormat.XMI_2_5) }
    var exportActiveDiagramScope by remember(activeDiagram?.diagramId) {
        mutableStateOf(activeDiagram != null)
    }
    var openAfterImport by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }
    var editorField by remember { mutableStateOf(TextFieldValue("")) }

    fun generateExportIntoEditor(fmt: InterchangeFormat, useDiagramScope: Boolean) {
        if (useDiagramScope && activeDiagram != null) {
            val exported = ModelInterchangeService.exportDiagram(repo, activeDiagram.diagramId, fmt)
            editorField = TextFieldValue(exported, TextRange(0))
            status = lang.str("wb_ic_status_exported_diag", activeDiagram.name, fmt.displayName)
        } else {
            val exported = ModelInterchangeService.exportPackage(repo, selectedPackageId, fmt)
            val pkgName = repo.getPackage(selectedPackageId)?.name ?: "Model"
            editorField = TextFieldValue(exported, TextRange(0))
            status = if (useDiagramScope && activeDiagram == null) {
                lang.str("wb_ic_status_no_active_diag")
            } else {
                lang.str("wb_ic_status_exported_pkg", pkgName, fmt.displayName)
            }
        }
    }

    LaunchedEffect(activeDiagram?.diagramId, selectedPackageId) {
        if (editorField.text.isBlank()) {
            generateExportIntoEditor(selectedFormat, exportActiveDiagramScope)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header banner
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = str("wb_ic_title"),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            Text(
                text = str("wb_ic_subtitle"),
                fontSize = 11.5.sp,
                color = ArkivColors.TextSecondary,
            )
        }

        // Row 1: Format Selector + Scope Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = str("wb_ic_format_label"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextSecondary,
            )
            InterchangeFormat.entries.forEach { fmt ->
                val active = fmt == selectedFormat
                InterchangePill(
                    label = fmt.displayName,
                    selected = active,
                    onClick = {
                        selectedFormat = fmt
                        generateExportIntoEditor(fmt, exportActiveDiagramScope)
                    },
                )
            }

            Spacer(Modifier.weight(1f))

            InterchangePill(
                label = str("wb_ic_scope_diagram"),
                selected = exportActiveDiagramScope && activeDiagram != null,
                enabled = activeDiagram != null,
                onClick = {
                    exportActiveDiagramScope = true
                    generateExportIntoEditor(selectedFormat, true)
                },
            )
            InterchangePill(
                label = str("wb_ic_scope_package"),
                selected = !exportActiveDiagramScope || activeDiagram == null,
                onClick = {
                    exportActiveDiagramScope = false
                    generateExportIntoEditor(selectedFormat, false)
                },
            )
        }

        // Row 2: Action Toolbar (Generate Export, Save to Disk, Open File, Import into Package)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InterchangeActionButton(
                label = str("wb_ic_export_btn"),
                primary = false,
                onClick = { generateExportIntoEditor(selectedFormat, exportActiveDiagramScope) },
            )
            InterchangeActionButton(
                label = str("wb_ic_save_file_btn"),
                primary = false,
                onClick = {
                    val contentToSave = if (editorField.text.isBlank()) {
                        generateExportIntoEditor(selectedFormat, exportActiveDiagramScope)
                        editorField.text
                    } else {
                        editorField.text
                    }
                    val baseName = if (exportActiveDiagramScope && activeDiagram != null) {
                        activeDiagram.name
                    } else {
                        repo.getPackage(selectedPackageId)?.name ?: "model"
                    }
                    scope.launch {
                        val outPath = PngFileWriter.saveTextWithDialogAsync(
                            defaultFileName = baseName,
                            extension = selectedFormat.defaultExtension,
                            content = contentToSave,
                            dialogTitle = lang.str("filedlg_save_interchange", selectedFormat.displayName),
                            initialDirectoryPath = defaultSaveDirectoryPath,
                        )
                        status = if (outPath != null) {
                            lang.str("wb_ic_status_saved_file", outPath)
                        } else {
                            lang.str("wb_status_save_cancelled")
                        }
                    }
                },
            )
            InterchangeActionButton(
                label = str("wb_ic_load_file_btn"),
                primary = false,
                onClick = {
                    scope.launch {
                        val picked = PngFileWriter.openTextFileWithDialogAsync(
                            extensions = InterchangeFormat.ALL_PICKER_EXTENSIONS,
                            dialogTitle = lang.str("filedlg_open_interchange"),
                            initialDirectoryPath = defaultSaveDirectoryPath,
                        )
                        if (picked != null) {
                            val (filePath, fileContent) = picked
                            val detected = ModelInterchangeService.detectFormat(fileContent, filePath)
                            selectedFormat = detected
                            editorField = TextFieldValue(fileContent, TextRange(0))
                            status = lang.str("wb_ic_status_loaded_file", filePath)
                        }
                    }
                },
            )

            Spacer(Modifier.weight(1f))

            InterchangePill(
                label = if (openAfterImport) "✓ ${str("wb_ic_open_diagram_chk")}" else str("wb_ic_open_diagram_chk"),
                selected = openAfterImport,
                onClick = { openAfterImport = !openAfterImport },
            )

            InterchangeActionButton(
                label = str("wb_ic_import_btn"),
                primary = true,
                onClick = {
                    val raw = editorField.text.trim()
                    if (raw.isEmpty()) {
                        status = lang.str("wb_ic_status_empty")
                    } else {
                        val detected = ModelInterchangeService.detectFormat(raw)
                        selectedFormat = detected
                        val result = ModelInterchangeService.importIntoPackage(
                            repo = repo,
                            targetPackageId = selectedPackageId,
                            content = raw,
                            format = detected,
                            defaultDiagramStyleEx = defaultDiagramStyleEx,
                        )
                        onModelMutated()
                        status = lang.str(
                            "wb_ic_status_imported",
                            result.format.displayName,
                            result.elementCount,
                            result.connectorCount,
                        )
                        if (openAfterImport) {
                            onOpenImportedDiagram(result.createdDiagram)
                        }
                    }
                },
            )
        }

        if (status.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(ArkivColors.SelectionBlueSubtle)
                    .border(1.dp, ArkivColors.AccentBlue.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = status,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = ArkivColors.AccentBlue,
                )
            }
        }

        // Monospace Specification Buffer
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            BasicTextField(
                value = editorField,
                onValueChange = { editorField = it },
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Color(0xFFE2E8F0),
                ),
                cursorBrush = SolidColor(Color(0xFF38BDF8)),
                modifier = Modifier
                    .fillMaxSize()
                    .desktopTextFieldDeleteSupport(
                        value = editorField,
                        onValueChange = { editorField = it },
                    ),
            )
        }
    }
}

@Composable
private fun InterchangePill(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bg = when {
        !enabled -> Color(0xFFF1F5F9)
        selected -> ArkivColors.SelectionBlueSubtle
        else -> Color.White
    }
    val border = when {
        !enabled -> Color(0xFFE2E8F0)
        selected -> ArkivColors.AccentBlue
        else -> ArkivColors.ControlBorder
    }
    val fg = when {
        !enabled -> Color(0xFF94A3B8)
        selected -> ArkivColors.AccentBlue
        else -> ArkivColors.TextSecondary
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
        )
    }
}

@Composable
private fun InterchangeActionButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (primary) ArkivColors.AccentBlue else ArkivColors.SurfaceSubtle)
            .border(
                width = 1.dp,
                color = if (primary) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                shape = RoundedCornerShape(5.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) Color.White else ArkivColors.TextPrimary,
        )
    }
}
