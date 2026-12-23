package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.PackageTreeNode
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.toolbox.UmlToolboxCatalog
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.FolderKind
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.ChevronRightIcon
import com.example.komposearkiv.ui.icons.FolderKindIcon

internal fun matchesBrowserFilter(node: PackageTreeNode, q: String): Boolean {
    if (q.isEmpty()) return true
    if (node.pkg.name.contains(q, ignoreCase = true)) return true
    if (node.diagrams.any { it.name.contains(q, ignoreCase = true) || it.diagramType.contains(q, ignoreCase = true) }) return true
    if (node.elements.any { it.name.contains(q, ignoreCase = true) || it.objectType.contains(q, ignoreCase = true) }) return true
    return node.children.any { matchesBrowserFilter(it, q) }
}

@Composable
internal fun PackageTreeNodeView(
    node: PackageTreeNode,
    depth: Int,
    totalPackageCount: Int,
    expandedPackageIds: Set<Int>,
    selectedPackageId: Int,
    selectedDiagramId: Int,
    activeDiagramType: String?,
    selectedElementId: Int?,
    placedObjectIdsOnDiagram: Set<Int>,
    filterQuery: String,
    onTogglePackage: (Int) -> Unit,
    onSelectPackage: (Int) -> Unit,
    onSelectDiagram: (EaDiagram) -> Unit,
    onSelectElement: (EaElement) -> Unit,
    onPlaceElementOnDiagram: (EaElement) -> Unit,
    onStartDragPayload: (CanvasDragPayload, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: (Offset) -> Unit,
    onCancelDrag: () -> Unit,
    onRequestPrompt: (BrowserNamePromptState) -> Unit,
    onQuickCreateSubpackageIn: (Int) -> Unit,
    onOpenDiagramLauncherForPackage: (Int) -> Unit,
    onDeleteDiagram: (EaDiagram) -> Unit,
    onDeletePackage: (Int) -> Unit,
) {
    if (!matchesBrowserFilter(node, filterQuery)) return

    val lang = LocalAppLanguage.current
    val isExpanded = filterQuery.isNotEmpty() || node.pkg.packageId in expandedPackageIds
    val isPkgSelected = node.pkg.packageId == selectedPackageId
    val indent = (6 + depth * 11).dp
    var showFolderContextMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (isPkgSelected) ArkivColors.SelectionBlueSubtle else Color.Transparent)
                .onSecondaryClick {
                    onSelectPackage(node.pkg.packageId)
                    showFolderContextMenu = true
                }
                .clickable {
                    onSelectPackage(node.pkg.packageId)
                    onTogglePackage(node.pkg.packageId)
                }
                .padding(start = indent, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isExpanded) {
                ChevronDownIcon(tint = ArkivColors.TextMuted, modifier = Modifier.size(10.dp))
            } else {
                ChevronRightIcon(tint = ArkivColors.TextMuted, modifier = Modifier.size(10.dp))
            }
            Spacer(Modifier.width(5.dp))
            FolderKindIcon(
                kind = FolderKind.Folder,
                selected = isPkgSelected,
                modifier = Modifier.size(13.5.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = node.pkg.name,
                fontSize = 12.sp,
                fontWeight = if (isPkgSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = ArkivColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (node.pkg.parentId != 0 && isPkgSelected) {
                Text(
                    text = "✕",
                    fontSize = 9.5.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { onDeletePackage(node.pkg.packageId) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        PackageFolderContextMenu(
            expanded = showFolderContextMenu,
            pkg = node.pkg,
            isNodeExpanded = isExpanded,
            onDismiss = { showFolderContextMenu = false },
            onCreateNamedSubpackage = {
                onRequestPrompt(
                    BrowserNamePromptState.CreateSubpackage(
                        parentPackageId = node.pkg.packageId,
                        parentPackageName = node.pkg.name,
                        suggestedName = "${lang.str("obj_package")} ${totalPackageCount + 1}",
                    ),
                )
            },
            onQuickCreateSubpackage = {
                onQuickCreateSubpackageIn(node.pkg.packageId)
            },
            onNewDiagramHere = {
                onOpenDiagramLauncherForPackage(node.pkg.packageId)
            },
            onRenamePackage = {
                onRequestPrompt(BrowserNamePromptState.RenamePackage(node.pkg))
            },
            onToggleExpand = {
                onTogglePackage(node.pkg.packageId)
            },
            onDeletePackage = {
                onDeletePackage(node.pkg.packageId)
            },
        )
    }

    if (isExpanded) {
        node.diagrams
            .filter { filterQuery.isEmpty() || it.name.contains(filterQuery, true) || it.diagramType.contains(filterQuery, true) || node.pkg.name.contains(filterQuery, true) }
            .forEach { diagram ->
                val selected = diagram.diagramId == selectedDiagramId
                var showDiagramMenu by remember(diagram.diagramId) { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) ArkivColors.SelectionBlue else Color.Transparent)
                            .onSecondaryClick { showDiagramMenu = true }
                            .draggableToCanvas(
                                key = "diag_${diagram.diagramId}",
                                payloadProvider = { CanvasDragPayload.RepositoryDiagram(diagram) },
                                onClick = { onSelectDiagram(diagram) },
                                onStartDrag = onStartDragPayload,
                                onUpdateDrag = onUpdateDrag,
                                onEndDrag = onEndDrag,
                                onCancelDrag = onCancelDrag,
                            )
                            .padding(start = indent + 16.dp, end = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (selected) ArkivColors.AccentBlue else Color(0xFFE2E8F0))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = diagramShortCode(diagram.diagramType),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else ArkivColors.TitleBlue,
                            )
                        }
                        Text(
                            text = diagram.name,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) ArkivColors.TitleBlue else ArkivColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "✕",
                            fontSize = 9.sp,
                            color = ArkivColors.TextSubtle,
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .clickable { onDeleteDiagram(diagram) }
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                        )
                    }

                    BrowserDiagramContextMenu(
                        expanded = showDiagramMenu,
                        diagram = diagram,
                        onDismiss = { showDiagramMenu = false },
                        onOpenDiagram = { onSelectDiagram(diagram) },
                        onRenameDiagram = {
                            onRequestPrompt(BrowserNamePromptState.RenameDiagram(diagram))
                        },
                        onDeleteDiagram = { onDeleteDiagram(diagram) },
                    )
                }
            }

        node.elements
            .filter { filterQuery.isEmpty() || it.name.contains(filterQuery, true) || it.objectType.contains(filterQuery, true) || node.pkg.name.contains(filterQuery, true) }
            .forEach { el ->
                val isSelected = el.objectId == selectedElementId
                val isOnDiagram = el.objectId in placedObjectIdsOnDiagram
                val canPlaceOnCurrentDiagram = !isOnDiagram &&
                    activeDiagramType != null &&
                    UmlToolboxCatalog.isObjectTypeAllowedInDiagram(activeDiagramType, el.objectType)
                var showElementMenu by remember(el.objectId) { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(25.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSelected) ArkivColors.SelectionBlueSubtle else Color.Transparent)
                            .onSecondaryClick {
                                onSelectElement(el)
                                showElementMenu = true
                            }
                            .draggableToCanvas(
                                key = "el_${el.objectId}",
                                payloadProvider = { CanvasDragPayload.RepositoryElement(el) },
                                onClick = { onSelectElement(el) },
                                onStartDrag = onStartDragPayload,
                                onUpdateDrag = onUpdateDrag,
                                onEndDrag = onEndDrag,
                                onCancelDrag = onCancelDrag,
                            )
                            .padding(start = indent + 18.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        val nodeGlyph = when (el.objectType) {
                            ChenErGeometry.OBJ_CHEN_ATTRIBUTE ->
                                if (ChenErGeometry.isFilledFkOrKeyAttribute(el.stereotype)) "●" else "○"
                            ChenErGeometry.OBJ_CHEN_ENTITY -> "▭"
                            ChenErGeometry.OBJ_CHEN_SPECIALIZATION -> "▽"
                            ChenErGeometry.OBJ_CHEN_RELATIONSHIP -> "◇"
                            "Table" -> "▦"
                            "Interface" -> "◯"
                            "Note" -> "✎"
                            else -> "◇"
                        }
                        Text(
                            text = nodeGlyph,
                            fontSize = 10.sp,
                            color = if (isSelected) ArkivColors.AccentBlue else ArkivColors.TextSubtle,
                        )
                        Text(
                            text = UmlTerminology.elementBrowserDisplayLabel(
                                name = el.name,
                                objectType = el.objectType,
                                stereotype = el.stereotype,
                                multiplicity = el.multiplicity,
                                lang = lang,
                            ),
                            fontSize = 11.sp,
                            color = if (isSelected) ArkivColors.AccentBlue else ArkivColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (canPlaceOnCurrentDiagram) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFFEFF6FF))
                                    .clickable { onPlaceElementOnDiagram(el) }
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text("+", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ArkivColors.AccentBlue)
                            }
                        }
                    }

                    BrowserElementContextMenu(
                        expanded = showElementMenu,
                        element = el,
                        canPlaceOnDiagram = canPlaceOnCurrentDiagram,
                        onDismiss = { showElementMenu = false },
                        onSelectInspect = { onSelectElement(el) },
                        onPlaceOnDiagram = { onPlaceElementOnDiagram(el) },
                    )
                }
            }

        node.children.forEach { child ->
            PackageTreeNodeView(
                node = child,
                depth = depth + 1,
                totalPackageCount = totalPackageCount,
                expandedPackageIds = expandedPackageIds,
                selectedPackageId = selectedPackageId,
                selectedDiagramId = selectedDiagramId,
                activeDiagramType = activeDiagramType,
                selectedElementId = selectedElementId,
                placedObjectIdsOnDiagram = placedObjectIdsOnDiagram,
                filterQuery = filterQuery,
                onTogglePackage = onTogglePackage,
                onSelectPackage = onSelectPackage,
                onSelectDiagram = onSelectDiagram,
                onSelectElement = onSelectElement,
                onPlaceElementOnDiagram = onPlaceElementOnDiagram,
                onStartDragPayload = onStartDragPayload,
                onUpdateDrag = onUpdateDrag,
                onEndDrag = onEndDrag,
                onCancelDrag = onCancelDrag,
                onRequestPrompt = onRequestPrompt,
                onQuickCreateSubpackageIn = onQuickCreateSubpackageIn,
                onOpenDiagramLauncherForPackage = onOpenDiagramLauncherForPackage,
                onDeleteDiagram = onDeleteDiagram,
                onDeletePackage = onDeletePackage,
            )
        }
    }
}
