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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.theme.ArkivTheme
import com.example.komposearkiv.ui.icons.ArkivAppLogo
import com.example.komposearkiv.ui.icons.ChevronDownIcon

/**
 * Fluent Design Modal Launcher to create a new Software Engineering / UML Diagram.
 * Matches the Stitch Fluent UI language (`#1E232D` Mica header, `#0078D4` accent, crisp `#E2E8F0` cards).
 */
@Composable
fun FluentDiagramLauncherDialog(
    initialDiagramType: String = "Logical",
    initialPerspective: EaPerspective = EaPerspective.AllPerspectives,
    hasActiveProject: Boolean,
    activeProjectLabel: String,
    packages: List<EaPackage>,
    defaultPackageId: Int,
    suggestedProjectName: String = "proyecto-uml",
    initialProjectDirectoryPath: String = ArkivProjectStorage.defaultProjectsDirectoryPath(),
    uiFontFamilyName: String = "",
    uiFontScalePercent: Int = 100,
    onDismiss: () -> Unit,
    onConfirmCreate: (
        diagramType: String,
        diagramName: String,
        targetPackageId: Int,
        seedStarterBlueprint: Boolean,
        newProjectNameIfNone: String,
        targetProjectDirectoryIfNone: String,
    ) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val allTemplates = remember(lang) { softwareDiagramTemplates(lang) }
    val allCatLabel = lang.str("persp_all")
    val structCat = lang.str("tmpl_cat_uml_structural")
    val behavCat = lang.str("tmpl_cat_uml_behavioral")
    val dataCat = lang.str("tmpl_cat_db_erd")
    val archCat = lang.str("tmpl_cat_arch_specs")

    val categories = remember(lang) {
        listOf(allCatLabel, structCat, behavCat, dataCat, archCat)
    }
    val initialTemplate = remember(initialDiagramType, allTemplates) {
        allTemplates.firstOrNull { it.diagramType == initialDiagramType }
            ?: allTemplates.first()
    }
    var selectedCategory by remember(initialPerspective, initialTemplate, lang) {
        val mapped = when (initialPerspective) {
            EaPerspective.AllPerspectives -> allCatLabel
            EaPerspective.UmlCore -> if (initialTemplate.category == behavCat) behavCat else structCat
            EaPerspective.SoftwareArch -> archCat
            EaPerspective.DataEngineering -> dataCat
            EaPerspective.RequirementsSpecs -> archCat
        }
        val effective = if (mapped == allCatLabel || initialTemplate.category == mapped) {
            mapped
        } else {
            allCatLabel
        }
        mutableStateOf(effective)
    }
    var selectedTemplate by remember(allTemplates) { mutableStateOf(initialTemplate) }
    var diagramName by remember(lang) { mutableStateOf(initialTemplate.defaultName) }
    var nameCustomized by remember { mutableStateOf(false) }
    var seedStarterBlueprint by remember { mutableStateOf(false) }
    var newProjectName by remember(suggestedProjectName) { mutableStateOf(suggestedProjectName) }
    var newProjectDirectory by remember(initialProjectDirectoryPath) { mutableStateOf(initialProjectDirectoryPath) }

    val selectablePackages = remember(packages) { packages }
    var selectedPkgId by remember(packages, defaultPackageId) {
        val valid = selectablePackages.firstOrNull { it.packageId == defaultPackageId }?.packageId
            ?: selectablePackages.firstOrNull()?.packageId
            ?: 1
        mutableStateOf(valid)
    }
    var showPackageDropdown by remember { mutableStateOf(false) }

    val visibleTemplates = remember(selectedCategory, allTemplates) {
        if (selectedCategory == allCatLabel) {
            allTemplates
        } else {
            allTemplates.filter { it.category == selectedCategory }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ArkivTheme(
            uiFontFamilyName = uiFontFamilyName,
            uiFontScalePercent = uiFontScalePercent,
        ) {
        Surface(
            modifier = Modifier
                .width(880.dp)
                .height(if (hasActiveProject) 590.dp else 642.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shadowElevation = 14.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(ArkivColors.MicaTitleBar)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArkivAppLogo(modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = str("launcher_header_title"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Text(
                            text = if (hasActiveProject) {
                                str("launcher_header_active_repo", activeProjectLabel)
                            } else {
                                str("launcher_header_no_repo")
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("✕", fontSize = 13.sp, color = Color(0xFFCBD5E1))
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .width(196.dp)
                            .fillMaxHeight()
                            .background(Color(0xFFF8FAFC))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = str("launcher_persp_group"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArkivColors.TextSubtle,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        categories.forEach { cat ->
                            val isSelected = cat == selectedCategory
                            val count = if (cat == allCatLabel) {
                                allTemplates.size
                            } else {
                                allTemplates.count { it.category == cat }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) ArkivColors.SelectionBlueSubtle else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) ArkivColors.AccentBlue.copy(alpha = 0.45f) else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp),
                                    )
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = count.toString(),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) ArkivColors.AccentBlue else ArkivColors.TextMuted,
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, ArkivColors.PaneBorder),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = selectedTemplate.title,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ArkivColors.TextPrimary,
                                )
                                Text(
                                    text = selectedTemplate.nativeElements,
                                    fontSize = 10.sp,
                                    lineHeight = 13.5.sp,
                                    color = ArkivColors.AccentBlue,
                                )
                            }
                        }
                    }

                    Box(Modifier.width(1.dp).fillMaxHeight().background(ArkivColors.PaneBorder))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color.White)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        visibleTemplates.chunked(2).forEach { rowTemplates ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowTemplates.forEach { tmpl ->
                                    val isSelected = tmpl.diagramType == selectedTemplate.diagramType
                                    DiagramTemplateCard(
                                        template = tmpl,
                                        selected = isSelected,
                                        onClick = {
                                            selectedTemplate = tmpl
                                            if (!nameCustomized) {
                                                diagramName = tmpl.defaultName
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowTemplates.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ArkivColors.PaneBorder, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(str("launcher_diagram_name_label"), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextSecondary)
                            FluentModalTextField(
                                value = diagramName,
                                onValueChange = {
                                    diagramName = it
                                    nameCustomized = true
                                },
                                placeholder = str("launcher_diagram_name_placeholder"),
                            )
                        }

                        if (hasActiveProject) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(str("launcher_target_pkg_label"), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextSecondary)
                                val currentPkgName = selectablePackages.firstOrNull { it.packageId == selectedPkgId }?.name ?: "Model"
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(32.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color.White)
                                            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
                                            .clickable { showPackageDropdown = true }
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = currentPkgName,
                                            fontSize = 12.sp,
                                            color = ArkivColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        ChevronDownIcon(modifier = Modifier.size(10.dp))
                                    }
                                    DropdownMenu(
                                        expanded = showPackageDropdown,
                                        onDismissRequest = { showPackageDropdown = false },
                                    ) {
                                        selectablePackages.forEach { pkg ->
                                            DropdownMenuItem(
                                                text = { Text(pkg.name, fontSize = 12.sp) },
                                                onClick = {
                                                    selectedPkgId = pkg.packageId
                                                    showPackageDropdown = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(str("launcher_init_repo_label"), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextSecondary)
                                FluentModalTextField(
                                    value = newProjectName,
                                    onValueChange = { newProjectName = it },
                                    placeholder = str("launcher_init_repo_placeholder"),
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(str("launcher_initial_content_label"), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextSecondary)
                            Row(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFE2E8F0))
                                    .padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LauncherModeChip(
                                    label = str("launcher_blank_canvas"),
                                    active = !seedStarterBlueprint,
                                    onClick = { seedStarterBlueprint = false },
                                )
                                LauncherModeChip(
                                    label = str("launcher_starter_blueprint"),
                                    active = seedStarterBlueprint,
                                    onClick = { seedStarterBlueprint = true },
                                )
                            }
                        }
                    }

                    if (!hasActiveProject) {
                        FluentCompactProjectLocationField(
                            directoryPath = newProjectDirectory,
                            onDirectoryPathChange = { newProjectDirectory = it },
                            previewProjectName = newProjectName.trim().ifBlank { suggestedProjectName },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = str("launcher_export_hint"),
                            fontSize = 11.sp,
                            color = ArkivColors.TextMuted,
                            modifier = Modifier.weight(1f),
                        )
                        FluentDialogButton(label = str("btn_cancel"), primary = false, onClick = onDismiss)
                        Spacer(Modifier.width(8.dp))
                        FluentDialogButton(
                            label = str("launcher_create_open_btn"),
                            primary = true,
                            onClick = {
                                val finalName = diagramName.trim().ifBlank { selectedTemplate.defaultName }
                                val effectiveDir = newProjectDirectory.trim()
                                    .ifBlank { ArkivProjectStorage.defaultProjectsDirectoryPath() }
                                onConfirmCreate(
                                    selectedTemplate.diagramType,
                                    finalName,
                                    selectedPkgId,
                                    seedStarterBlueprint,
                                    newProjectName.trim().ifBlank { suggestedProjectName },
                                    effectiveDir,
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
