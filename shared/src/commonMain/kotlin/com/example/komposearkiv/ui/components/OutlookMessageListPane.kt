package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.komposearkiv.model.EmailMessage
import com.example.komposearkiv.model.MailListTab
import com.example.komposearkiv.theme.OutlookColors
import com.example.komposearkiv.ui.icons.AvatarPortrait
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.ChevronRightIcon
import com.example.komposearkiv.ui.icons.FilterLinesIcon
import com.example.komposearkiv.ui.icons.PinnedFilledIcon
import com.example.komposearkiv.ui.icons.SelectCheckSquareIcon

@Composable
fun OutlookMessageListPane(
    selectedTab: MailListTab,
    onSelectTab: (MailListTab) -> Unit,
    messages: List<EmailMessage>,
    selectedMessageId: String,
    onSelectMessage: (EmailMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    var collapsedGroups by remember { mutableStateOf(emptySet<String>()) }
    val grouped = remember(messages) {
        messages.groupBy { it.group }
    }

    Surface(
        modifier = modifier
            .width(318.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(8.dp),
        color = OutlookColors.SurfaceWhite,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, OutlookColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Focused / Other header
            MessageListHeader(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
            )
            HorizontalDivider(thickness = 1.dp, color = OutlookColors.DividerHairline)

            LazyColumn(modifier = Modifier.weight(1f)) {
                grouped.forEach { (groupName, groupMessages) ->
                    val isCollapsed = groupName in collapsedGroups
                    item(key = "header_$groupName") {
                        MessageGroupHeader(
                            title = groupName,
                            expanded = !isCollapsed,
                            onClick = {
                                collapsedGroups = if (isCollapsed) {
                                    collapsedGroups - groupName
                                } else {
                                    collapsedGroups + groupName
                                }
                            },
                        )
                    }
                    if (!isCollapsed) {
                        items(groupMessages, key = { it.id }) { msg ->
                            EmailMessageRow(
                                message = msg,
                                selected = msg.id == selectedMessageId,
                                onClick = { onSelectMessage(msg) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageListHeader(
    selectedTab: MailListTab,
    onSelectTab: (MailListTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(44.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxHeight(),
        ) {
            MailListTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = tab.label,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) OutlookColors.TextPrimary else OutlookColors.TextMuted,
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(2.5.dp)
                            .background(
                                color = if (isSelected) OutlookColors.OutlookBlue else Color.Transparent,
                                shape = RoundedCornerShape(2.dp),
                            ),
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { },
                contentAlignment = Alignment.Center,
            ) {
                SelectCheckSquareIcon(modifier = Modifier.size(14.dp))
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { },
                contentAlignment = Alignment.Center,
            ) {
                FilterLinesIcon(modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun MessageGroupHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFAFBFD))
                .clickable(onClick = onClick)
                .padding(start = 18.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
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
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = OutlookColors.TextSecondary,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = OutlookColors.DividerHairline)
    }
}

@Composable
private fun EmailMessageRow(
    message: EmailMessage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val rowBg = if (selected) OutlookColors.SelectionBlue else Color.Transparent
    val showLeftBar = message.isUnread || selected

    Column(modifier = Modifier.fillMaxWidth().background(rowBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left unread / selection vertical indicator bar
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(if (showLeftBar) OutlookColors.UnreadIndicatorBlue else Color.Transparent),
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Optional thread chevron
                Box(
                    modifier = Modifier.width(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (message.hasThreadChevron) {
                        ChevronRightIcon(
                            tint = OutlookColors.TextMuted,
                            modifier = Modifier.size(9.dp),
                        )
                    }
                }

                Spacer(Modifier.width(2.dp))

                AvatarPortrait(
                    appearance = message.avatar,
                    size = 30.dp,
                )

                Spacer(Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    // Sender + optional Pin icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = message.sender,
                            fontSize = 12.5.sp,
                            fontWeight = if (message.isUnread) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (message.isUnread) OutlookColors.OutlookBlue else OutlookColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (message.isPinned) {
                            Spacer(Modifier.width(6.dp))
                            PinnedFilledIcon(modifier = Modifier.size(12.dp))
                        }
                    }

                    // Subject + Timestamp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = message.subject,
                            fontSize = 12.sp,
                            fontWeight = if (message.isUnread) FontWeight.SemiBold else FontWeight.Normal,
                            color = OutlookColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = message.timestamp,
                            fontSize = 11.sp,
                            fontWeight = if (message.isUnread) FontWeight.Medium else FontWeight.Normal,
                            color = if (message.isUnread) OutlookColors.TextPrimary else OutlookColors.TextMuted,
                        )
                    }

                    // Preview
                    Text(
                        text = message.preview,
                        fontSize = 11.5.sp,
                        color = OutlookColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = if (selected) Color(0xFFBBD7F4) else OutlookColors.DividerHairline,
        )
    }
}
