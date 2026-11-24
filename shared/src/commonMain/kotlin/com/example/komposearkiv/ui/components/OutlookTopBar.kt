package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.theme.OutlookColors
import com.example.komposearkiv.ui.icons.CalendarReminderIcon
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.HamburgerMenuIcon
import com.example.komposearkiv.ui.icons.OutlookAppLogo
import com.example.komposearkiv.ui.icons.RibbonIconType
import com.example.komposearkiv.ui.icons.RibbonVectorIcon
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon

@Composable
fun OutlookTitleBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(OutlookColors.ShellHeaderBackground)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlookAppLogo(modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Text(
            text = "Outlook",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = OutlookColors.OutlookTitleBlue,
        )

        Spacer(Modifier.width(172.dp))

        // Global Search Bar aligned over the message pane
        Box(
            modifier = Modifier
                .width(280.dp)
                .height(27.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(OutlookColors.SurfaceWhite)
                .border(1.dp, OutlookColors.PaneBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 9.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SearchMagnifierIcon(
                    tint = OutlookColors.TextMuted,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(7.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search",
                            fontSize = 12.sp,
                            color = OutlookColors.TextSubtle,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 12.sp,
                            color = OutlookColors.TextPrimary,
                        ),
                        cursorBrush = SolidColor(OutlookColors.OutlookBlue),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Windows 11-style subtle caption buttons
        WindowCaptionButtons(
            onMinimize = onMinimize,
            onMaximize = onMaximize,
            onClose = onClose,
        )
    }
}

@Composable
private fun WindowCaptionButtons(
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 32.dp)
                .clickable(onClick = onMinimize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(9.dp)) {
                drawLine(
                    color = OutlookColors.TextMuted,
                    start = Offset(0f, size.height * 0.55f),
                    end = Offset(size.width, size.height * 0.55f),
                    strokeWidth = 1.2f,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 32.dp)
                .clickable(onClick = onMaximize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(8.dp)) {
                drawRect(
                    color = OutlookColors.TextMuted,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    style = Stroke(width = 1.1f),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 32.dp)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(8.dp)) {
                drawLine(
                    color = OutlookColors.TextMuted,
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.2f,
                )
                drawLine(
                    color = OutlookColors.TextMuted,
                    start = Offset(size.width, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 1.2f,
                )
            }
        }
    }
}

@Composable
fun OutlookCommandHeader(
    selectedTab: RibbonTab,
    onSelectTab: (RibbonTab) -> Unit,
    onToggleFolderPane: () -> Unit,
    onNewMailClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Tab bar + Upcoming meeting widget
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onToggleFolderPane),
                contentAlignment = Alignment.Center,
            ) {
                HamburgerMenuIcon(modifier = Modifier.size(15.dp))
            }

            Spacer(Modifier.width(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RibbonTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) OutlookColors.TextPrimary else OutlookColors.TextSecondary,
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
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

            // Right upcoming meeting card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 6.dp),
            ) {
                CalendarReminderIcon(
                    tint = OutlookColors.TextSecondary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy((-1).dp)) {
                    Text(
                        text = "Lunch with Jane",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OutlookColors.TextPrimary,
                        lineHeight = 13.sp,
                    )
                    Text(
                        text = "in 30 min at Fourth Coffee",
                        fontSize = 10.5.sp,
                        color = OutlookColors.TextMuted,
                        lineHeight = 12.sp,
                    )
                }
            }
        }

        // Ribbon Toolbar Surface
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(42.dp),
            shape = RoundedCornerShape(7.dp),
            color = OutlookColors.SurfaceWhite,
            shadowElevation = 1.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, OutlookColors.PaneBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    // Primary Split Button: New mail
                    NewMailSplitButton(onClick = onNewMailClick)

                    Spacer(Modifier.width(4.dp))

                    RibbonIconButton(RibbonIconType.Delete)
                    RibbonIconButton(RibbonIconType.Archive)
                    RibbonIconButton(RibbonIconType.ShieldAlert, hasDropdown = true)
                    RibbonIconButton(RibbonIconType.Sweep)
                    RibbonIconButton(RibbonIconType.MoveTo, hasDropdown = true)

                    ToolbarVerticalDivider()

                    RibbonIconButton(RibbonIconType.Reply)
                    RibbonIconButton(RibbonIconType.ReplyAll)
                    RibbonIconButton(RibbonIconType.Forward, hasDropdown = true)

                    ToolbarVerticalDivider()

                    // Quick steps framed pill
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .border(1.dp, OutlookColors.PaneBorder, RoundedCornerShape(4.dp))
                            .background(OutlookColors.SurfaceSubtle)
                            .clickable { }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RibbonVectorIcon(RibbonIconType.QuickSteps, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Quick steps",
                            fontSize = 12.sp,
                            color = OutlookColors.TextPrimary,
                        )
                        Spacer(Modifier.width(5.dp))
                        ChevronDownIcon(modifier = Modifier.size(9.dp))
                    }

                    ToolbarVerticalDivider()

                    // Read/Unread labeled action
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { }
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RibbonVectorIcon(RibbonIconType.ReadUnread, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Read/Unread",
                            fontSize = 12.sp,
                            color = OutlookColors.TextPrimary,
                        )
                    }

                    RibbonIconButton(RibbonIconType.Categorize, hasDropdown = true)
                    RibbonIconButton(RibbonIconType.Flag, hasDropdown = true)
                    RibbonIconButton(RibbonIconType.Pin)
                    RibbonIconButton(RibbonIconType.Snooze, hasDropdown = true)

                    ToolbarVerticalDivider()

                    RibbonIconButton(RibbonIconType.Undo)
                    RibbonIconButton(RibbonIconType.LayoutView)
                    RibbonIconButton(RibbonIconType.MoreDots)
                }

                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronDownIcon(modifier = Modifier.size(10.dp))
                }
            }
        }
    }
}

@Composable
private fun NewMailSplitButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(29.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(OutlookColors.OutlookBlue),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RibbonVectorIcon(
                type = RibbonIconType.NewMail,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "New mail",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(17.dp)
                .background(Color.White.copy(alpha = 0.30f)),
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clickable { }
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            ChevronDownIcon(
                tint = Color.White,
                modifier = Modifier.size(9.dp),
            )
        }
    }
}

@Composable
private fun RibbonIconButton(
    type: RibbonIconType,
    hasDropdown: Boolean = false,
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable { }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RibbonVectorIcon(type = type, modifier = Modifier.size(15.dp))
        if (hasDropdown) {
            Spacer(Modifier.width(3.dp))
            ChevronDownIcon(modifier = Modifier.size(8.dp))
        }
    }
}

@Composable
private fun ToolbarVerticalDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(18.dp)
            .background(OutlookColors.ToolbarDivider),
    )
}
