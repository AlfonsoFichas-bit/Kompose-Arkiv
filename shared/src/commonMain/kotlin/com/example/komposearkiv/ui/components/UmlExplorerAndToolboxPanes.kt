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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.PackageTreeNode
import com.example.komposearkiv.diagram.toolbox.ToolboxCategory
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.ChevronRightIcon
import com.example.komposearkiv.ui.icons.FolderKindIcon
import com.example.komposearkiv.model.FolderKind

@Composable
fun UmlPackageBrowserPane(
    roots: List<PackageTreeNode>,
    expandedPackageIds: Set<Int>,
    selectedDiagramId: Int,
    onTogglePackage: (Int) -> Unit,
    onSelectDiagram: (EaDiagram) -> Unit,
    onCreateDiagram: (diagramType: String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(206.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Project Browser",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextMuted,
                modifier = Modifier.weight(1f),
            )
            MiniAddDiagramChip("+ Class") { onCreateDiagram("Logical") }
            MiniAddDiagramChip("+ UC") { onCreateDiagram("Use Case") }
        }
        roots.forEach { node ->
            PackageTreeNodeView(
                node = node,
                depth = 0,
                expandedPackageIds = expandedPackageIds,
                selectedDiagramId = selectedDiagramId,
                onTogglePackage = onTogglePackage,
                onSelectDiagram = onSelectDiagram,
            )
        }
    }
}

@Composable
private fun PackageTreeNodeView(
    node: PackageTreeNode,
    depth: Int,
    expandedPackageIds: Set<Int>,
    selectedDiagramId: Int,
    onTogglePackage: (Int) -> Unit,
    onSelectDiagram: (EaDiagram) -> Unit,
) {
    val isExpanded = node.pkg.packageId in expandedPackageIds
    val indent = (8 + depth * 12).dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(5.dp))
            .clickable { onTogglePackage(node.pkg.packageId) }
            .padding(start = indent, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isExpanded) {
            ChevronDownIcon(tint = ArkivColors.TextMuted, modifier = Modifier.size(11.dp))
        } else {
            ChevronRightIcon(tint = ArkivColors.TextMuted, modifier = Modifier.size(11.dp))
        }
        Spacer(Modifier.width(6.dp))
        FolderKindIcon(
            kind = FolderKind.Folder,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = node.pkg.name,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = ArkivColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (isExpanded) {
        node.diagrams.forEach { diagram ->
            val selected = diagram.diagramId == selectedDiagramId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (selected) ArkivColors.SelectionBlue else Color.Transparent)
                    .clickable { onSelectDiagram(diagram) }
                    .padding(start = indent + 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (selected) ArkivColors.AccentBlue else Color(0xFF64748B)),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = diagram.name,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) ArkivColors.TitleBlue else ArkivColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        node.children.forEach { child ->
            PackageTreeNodeView(
                node = child,
                depth = depth + 1,
                expandedPackageIds = expandedPackageIds,
                selectedDiagramId = selectedDiagramId,
                onTogglePackage = onTogglePackage,
                onSelectDiagram = onSelectDiagram,
            )
        }
    }
}

@Composable
fun UmlToolboxPane(
    diagramType: String,
    categories: List<ToolboxCategory>,
    activeTool: ToolboxEntry?,
    onSelectTool: (ToolboxEntry?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(248.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(8.dp),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
        shadowElevation = 0.5.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Toolbox",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = diagramType,
                    fontSize = 11.sp,
                    color = ArkivColors.AccentBlue,
                    fontWeight = FontWeight.Medium,
                )
            }
            HorizontalDivider(color = ArkivColors.DividerHairline, thickness = 1.dp)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item {
                    val isPointer = activeTool == null
                    ToolboxRowItem(
                        title = "Pointer (Select / Move)",
                        subtitle = "Select, drag nodes, pan canvas",
                        badge = "PTR",
                        selected = isPointer,
                        onClick = { onSelectTool(null) },
                    )
                }

                categories.forEach { category ->
                    item {
                        Text(
                            text = category.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ArkivColors.TextMuted,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(category.items, key = { it.id }) { entry ->
                        val selected = activeTool?.id == entry.id
                        val badge = when (entry) {
                            is ToolboxEntry.NodeTool -> entry.objectType.take(3).uppercase()
                            is ToolboxEntry.ConnectorTool -> "LNK"
                        }
                        ToolboxRowItem(
                            title = entry.label,
                            subtitle = entry.description,
                            badge = badge,
                            selected = selected,
                            onClick = { onSelectTool(if (selected) null else entry) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAddDiagramChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(ArkivColors.SelectionBlueSubtle)
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = ArkivColors.AccentBlue,
        )
    }
}

@Composable
private fun ToolboxRowItem(
    title: String,
    subtitle: String,
    badge: String,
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
                color = if (selected) ArkivColors.AccentBlue else Color.Transparent,
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (selected) ArkivColors.AccentBlue else Color(0xFFEFF3F8)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badge,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else ArkivColors.TitleBlue,
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = ArkivColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = ArkivColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
