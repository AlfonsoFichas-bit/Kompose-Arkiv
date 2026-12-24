package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaReferenceCatalog
import com.example.komposearkiv.core.model.PackageTreeNode
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.FolderKind
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.FolderKindIcon
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon

@Composable
fun UmlPackageBrowserPane(
    roots: List<PackageTreeNode>,
    expandedPackageIds: Set<Int>,
    selectedPackageId: Int,
    selectedDiagramId: Int,
    hasActiveProject: Boolean = true,
    activeProjectLabel: String = "",
    activeDiagramType: String? = null,
    selectedElementId: Int? = null,
    placedObjectIdsOnDiagram: Set<Int> = emptySet(),
    filterQuery: String = "",
    onFilterChange: (String) -> Unit = {},
    onTogglePackage: (Int) -> Unit,
    onSelectPackage: (Int) -> Unit = {},
    onExpandAllPackages: () -> Unit = {},
    onCollapseSubpackages: () -> Unit = {},
    onSelectDiagram: (EaDiagram) -> Unit,
    onSelectElement: (EaElement) -> Unit = {},
    onPlaceElementOnDiagram: (EaElement) -> Unit = {},
    onStartDragPayload: (CanvasDragPayload, Offset) -> Unit = { _, _ -> },
    onUpdateDrag: (Offset) -> Unit = {},
    onEndDrag: (Offset) -> Unit = {},
    onCancelDrag: () -> Unit = {},
    onAddSubPackage: () -> Unit = {},
    onCreateSubPackageIn: (parentPackageId: Int, customName: String?) -> Unit = { _, _ -> },
    onCreateSubPackageUnderRoot: (customName: String?) -> Unit = {},
    onRenamePackage: (packageId: Int, newName: String) -> Unit = { _, _ -> },
    onRenameDiagram: (diagramId: Int, newName: String) -> Unit = { _, _ -> },
    onOpenDiagramLauncher: () -> Unit = {},
    onOpenDiagramLauncherForPackage: (packageId: Int) -> Unit = { onOpenDiagramLauncher() },
    onCreateDiagram: (diagramType: String) -> Unit = {},
    onDeleteDiagram: (EaDiagram) -> Unit = {},
    onDeletePackage: (Int) -> Unit = {},
    onOpenNewProjectModal: () -> Unit = {},
    onOpenExistingProject: () -> Unit = {},
    onCloseProject: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    var showNewDiagramMenu by remember { mutableStateOf(false) }
    var showEmptyAreaContextMenu by remember { mutableStateOf(false) }
    var activeNamePrompt by remember { mutableStateOf<BrowserNamePromptState?>(null) }

    val principalRootPkg: EaPackage? = remember(roots) {
        roots.firstOrNull { it.pkg.parentId == 0 }?.pkg ?: roots.firstOrNull()?.pkg
    }
    val totalPackageCount = remember(roots) {
        fun countNodes(nodes: List<PackageTreeNode>): Int =
            nodes.sumOf { 1 + countNodes(it.children) }
        countNodes(roots)
    }

    var filterField by remember {
        mutableStateOf(TextFieldValue(filterQuery, TextRange(filterQuery.length)))
    }
    LaunchedEffect(filterQuery) {
        if (filterField.text != filterQuery) {
            filterField = TextFieldValue(filterQuery, TextRange(filterQuery.length))
        }
    }

    Surface(
        modifier = modifier
            .width(238.dp)
            .fillMaxHeight(),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = str("browser_title"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (hasActiveProject) {
                    MiniActionChip(str("browser_chip_add_pkg"), onClick = onAddSubPackage)
                    MiniActionChip(str("browser_chip_add_diag"), primary = true, onClick = onOpenDiagramLauncher)
                    Box {
                        MiniActionChip("▾", primary = false) { showNewDiagramMenu = true }
                        DropdownMenu(
                            expanded = showNewDiagramMenu,
                            onDismissRequest = { showNewDiagramMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        str("browser_launcher_menu"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ArkivColors.AccentBlue,
                                    )
                                },
                                onClick = {
                                    showNewDiagramMenu = false
                                    onOpenDiagramLauncher()
                                },
                            )
                            EaReferenceCatalog.diagramTypes.take(12).forEach { dt ->
                                DropdownMenuItem(
                                    text = { Text(UmlTerminology.diagramTypeTitle(dt.diagramType, lang), fontSize = 12.sp) },
                                    onClick = {
                                        showNewDiagramMenu = false
                                        onCreateDiagram(dt.diagramType)
                                    },
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = ArkivColors.PaneBorder, thickness = 1.dp)

            if (!hasActiveProject) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = str("browser_no_project_title"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArkivColors.TextPrimary,
                    )
                    Text(
                        text = str("browser_no_project_hint"),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = ArkivColors.TextMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniActionChip(str("browser_chip_new_project"), primary = true, onClick = onOpenNewProjectModal)
                        MiniActionChip(str("ribbon_open_ark"), primary = false, onClick = onOpenExistingProject)
                    }
                }
            } else {
                if (activeProjectLabel.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC))
                            .onSecondaryClick {
                                principalRootPkg?.let { onSelectPackage(it.packageId) }
                                showEmptyAreaContextMenu = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FolderKindIcon(
                            kind = FolderKind.Folder,
                            selected = true,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = activeProjectLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ArkivColors.TitleBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFF1F5F9))
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(3.dp))
                                .clickable(onClick = onCloseProject)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "${str("browser_chip_close_project")} ✕",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = ArkivColors.TextSecondary,
                            )
                        }
                    }
                    HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)
                }

                // Inline Tree Filter synced with Document Bar 'Find Package...'
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(25.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                            .border(
                                width = 1.dp,
                                color = if (filterQuery.isNotEmpty()) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                                shape = RoundedCornerShape(4.dp),
                            )
                            .padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchMagnifierIcon(tint = ArkivColors.TextMuted, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(5.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (filterField.text.isEmpty()) {
                                Text(
                                    text = str("browser_filter_placeholder"),
                                    fontSize = 10.5.sp,
                                    color = ArkivColors.TextSubtle,
                                    maxLines = 1,
                                )
                            }
                            BasicTextField(
                                value = filterField,
                                onValueChange = { next ->
                                    filterField = next
                                    if (next.text != filterQuery) {
                                        onFilterChange(next.text)
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 11.sp, color = ArkivColors.TextPrimary),
                                cursorBrush = SolidColor(ArkivColors.AccentBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .desktopTextFieldDeleteSupport(
                                        value = filterField,
                                        onValueChange = { next ->
                                            filterField = next
                                            if (next.text != filterQuery) {
                                                onFilterChange(next.text)
                                            }
                                        },
                                        onEscape = {
                                            filterField = TextFieldValue("")
                                            onFilterChange("")
                                        },
                                    ),
                            )
                        }
                        if (filterField.text.isNotEmpty()) {
                            Text(
                                text = "✕",
                                fontSize = 9.5.sp,
                                color = ArkivColors.TextMuted,
                                modifier = Modifier.clickable {
                                    filterField = TextFieldValue("")
                                    onFilterChange("")
                                },
                            )
                        }
                    }
                }
                HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

                val trimmedFilter = filterQuery.trim()
                val matchingRoots = remember(roots, trimmedFilter) {
                    roots.filter { matchesBrowserFilter(it, trimmedFilter) }
                }

                // Tree container: right-clicking anywhere outside a specific folder opens the
                // Principal-Root-Nested Context Menu; left-clicking blank space resets selection to Principal Root.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSecondaryClick {
                            principalRootPkg?.let { onSelectPackage(it.packageId) }
                            showEmptyAreaContextMenu = true
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            principalRootPkg?.let { onSelectPackage(it.packageId) }
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    ) {
                        if (matchingRoots.isEmpty() && trimmedFilter.isNotEmpty()) {
                            Text(
                                text = str("browser_filter_empty", trimmedFilter),
                                fontSize = 11.sp,
                                color = ArkivColors.TextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            )
                        } else {
                            matchingRoots.forEach { node ->
                                PackageTreeNodeView(
                                    node = node,
                                    depth = 0,
                                    totalPackageCount = totalPackageCount,
                                    expandedPackageIds = expandedPackageIds,
                                    selectedPackageId = selectedPackageId,
                                    selectedDiagramId = selectedDiagramId,
                                    activeDiagramType = activeDiagramType,
                                    selectedElementId = selectedElementId,
                                    placedObjectIdsOnDiagram = placedObjectIdsOnDiagram,
                                    filterQuery = trimmedFilter,
                                    onTogglePackage = onTogglePackage,
                                    onSelectPackage = onSelectPackage,
                                    onSelectDiagram = onSelectDiagram,
                                    onSelectElement = onSelectElement,
                                    onPlaceElementOnDiagram = onPlaceElementOnDiagram,
                                    onStartDragPayload = onStartDragPayload,
                                    onUpdateDrag = onUpdateDrag,
                                    onEndDrag = onEndDrag,
                                    onCancelDrag = onCancelDrag,
                                    onRequestPrompt = { prompt -> activeNamePrompt = prompt },
                                    onQuickCreateSubpackageIn = { parentPkgId ->
                                        onCreateSubPackageIn(parentPkgId, null)
                                    },
                                    onOpenDiagramLauncherForPackage = onOpenDiagramLauncherForPackage,
                                    onDeleteDiagram = onDeleteDiagram,
                                    onDeletePackage = onDeletePackage,
                                )
                            }
                        }

                        // Dedicated empty footer hint & right-click target zone below nodes
                        Spacer(Modifier.height(28.dp))
                    }

                    BrowserEmptyAreaContextMenu(
                        expanded = showEmptyAreaContextMenu,
                        principalRootPackage = principalRootPkg,
                        onDismiss = { showEmptyAreaContextMenu = false },
                        onCreateNamedSubpackageUnderRoot = {
                            val root = principalRootPkg
                            if (root != null) {
                                activeNamePrompt = BrowserNamePromptState.CreateSubpackage(
                                    parentPackageId = root.packageId,
                                    parentPackageName = root.name,
                                    suggestedName = "${lang.str("obj_package")} ${totalPackageCount + 1}",
                                )
                            } else {
                                onCreateSubPackageUnderRoot(null)
                            }
                        },
                        onQuickSubpackageUnderRoot = {
                            onCreateSubPackageUnderRoot(null)
                        },
                        onNewDiagramUnderRoot = {
                            val root = principalRootPkg
                            if (root != null) {
                                onOpenDiagramLauncherForPackage(root.packageId)
                            } else {
                                onOpenDiagramLauncher()
                            }
                        },
                        onExpandAll = onExpandAllPackages,
                        onCollapseSubpackages = onCollapseSubpackages,
                    )
                }
            }
        }
    }

    val prompt = activeNamePrompt
    if (prompt != null) {
        FluentBrowserNameDialog(
            prompt = prompt,
            onConfirm = { enteredName ->
                activeNamePrompt = null
                when (prompt) {
                    is BrowserNamePromptState.CreateSubpackage -> {
                        onCreateSubPackageIn(prompt.parentPackageId, enteredName)
                    }
                    is BrowserNamePromptState.RenamePackage -> {
                        onRenamePackage(prompt.pkg.packageId, enteredName)
                    }
                    is BrowserNamePromptState.RenameDiagram -> {
                        onRenameDiagram(prompt.diagram.diagramId, enteredName)
                    }
                }
            },
            onDismiss = { activeNamePrompt = null },
        )
    }
}

@Composable
private fun MiniActionChip(
    label: String,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (primary) ArkivColors.AccentBlue else ArkivColors.SelectionBlueSubtle)
            .border(
                width = 1.dp,
                color = if (primary) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                shape = RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) Color.White else ArkivColors.AccentBlue,
        )
    }
}
