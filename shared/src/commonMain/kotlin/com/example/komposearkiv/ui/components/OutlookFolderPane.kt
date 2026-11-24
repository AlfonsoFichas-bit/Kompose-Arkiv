package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.komposearkiv.model.FolderGroup
import com.example.komposearkiv.model.FolderItem
import com.example.komposearkiv.theme.OutlookColors
import com.example.komposearkiv.ui.icons.AddAccountPersonIcon
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.ChevronRightIcon
import com.example.komposearkiv.ui.icons.FolderKindIcon

@Composable
fun OutlookFolderPane(
    groups: List<FolderGroup>,
    expandedGroupIds: Set<String>,
    selectedFolderId: String,
    onToggleGroup: (String) -> Unit,
    onSelectFolder: (FolderItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(196.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 12.dp),
    ) {
        groups.forEach { group ->
            val isExpanded = group.id in expandedGroupIds
            FolderGroupHeader(
                title = group.title,
                expanded = isExpanded,
                onClick = { onToggleGroup(group.id) },
            )
            if (isExpanded) {
                group.folders.forEach { folder ->
                    FolderRow(
                        folder = folder,
                        selected = folder.id == selectedFolderId,
                        onClick = { onSelectFolder(folder) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        Spacer(Modifier.height(4.dp))

        // Add account footer action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .clickable { }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AddAccountPersonIcon(modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Add account",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = OutlookColors.OutlookBlue,
            )
        }
    }
}

@Composable
private fun FolderGroupHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (expanded) {
                ChevronDownIcon(modifier = Modifier.size(9.dp))
            } else {
                ChevronRightIcon(modifier = Modifier.size(9.dp))
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = OutlookColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FolderRow(
    folder: FolderItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) OutlookColors.SelectionBlue else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FolderKindIcon(
            kind = folder.kind,
            selected = selected,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = folder.name,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = OutlookColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (folder.unreadCount != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = folder.unreadCount.toString(),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = OutlookColors.OutlookBlue,
            )
        }
    }
}
