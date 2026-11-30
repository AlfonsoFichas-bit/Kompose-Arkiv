package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.CalendarReminderIcon
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.HamburgerMenuIcon
import com.example.komposearkiv.ui.icons.ArkivAppLogo
import com.example.komposearkiv.ui.icons.RibbonIconType
import com.example.komposearkiv.ui.icons.RibbonVectorIcon
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon

@Composable
fun ArkivTitleBar(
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
            .background(ArkivColors.ShellHeaderBackground)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .pointerInput(onMaximize) {
                    detectTapGestures(onDoubleTap = { onMaximize() })
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArkivAppLogo(modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Text(
                text = "Kompose-Arkiv",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = ArkivColors.TitleBlue,
            )
            Spacer(Modifier.width(48.dp))
        }

        // Global Search Bar inside full remaining-width container so caption buttons stay pinned right
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(onMaximize) {
                    detectTapGestures(onDoubleTap = { onMaximize() })
                }
                .padding(end = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .height(27.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ArkivColors.SurfaceWhite)
                    .border(1.dp, ArkivColors.PaneBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SearchMagnifierIcon(
                        tint = ArkivColors.TextMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                fontSize = 12.sp,
                                color = ArkivColors.TextSubtle,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 12.sp,
                                color = ArkivColors.TextPrimary,
                            ),
                            cursorBrush = SolidColor(ArkivColors.AccentBlue),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Windows 11-style subtle caption buttons pinned to top-right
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
                    color = ArkivColors.TextMuted,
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
                    color = ArkivColors.TextMuted,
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
                    color = ArkivColors.TextMuted,
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.2f,
                )
                drawLine(
                    color = ArkivColors.TextMuted,
                    start = Offset(size.width, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 1.2f,
                )
            }
        }
    }
}

@Composable
fun ArkivCommandHeader(
    selectedTab: RibbonTab,
    onSelectTab: (RibbonTab) -> Unit,
    onToggleFolderPane: () -> Unit,
    onNewClassClick: () -> Unit,
    onNewClassDiagramClick: () -> Unit = {},
    onNewUseCaseDiagramClick: () -> Unit = {},
    onUndoClick: () -> Unit = {},
    onRedoClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onAutoLayoutClick: () -> Unit = {},
    onToggleRoutingClick: () -> Unit = {},
    onExportPngClick: () -> Unit = {},
    onOpenArkClick: () -> Unit = {},
    onSaveArkClick: () -> Unit = {},
    onTogglePropertiesClick: () -> Unit = {},
    onToggleStressClick: () -> Unit = {},
    onResetZoomClick: () -> Unit = {},
    onNavigateMatrixClick: () -> Unit = {},
    onNavigateSqlClick: () -> Unit = {},
    onNavigateToolsClick: () -> Unit = {},
    isOrthogonalRouting: Boolean = true,
    showPropertiesPane: Boolean = true,
    stressTestActive: Boolean = false,
    activeDiagramName: String = "Diagram",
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
                            color = if (isSelected) ArkivColors.TextPrimary else ArkivColors.TextSecondary,
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.5.dp)
                                .background(
                                    color = if (isSelected) ArkivColors.AccentBlue else Color.Transparent,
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
                    tint = ArkivColors.TextSecondary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy((-1).dp)) {
                    Text(
                        text = activeDiagramName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArkivColors.TextPrimary,
                        lineHeight = 13.sp,
                    )
                    Text(
                        text = "EA Core Model • UML 2.5",
                        fontSize = 10.5.sp,
                        color = ArkivColors.TextMuted,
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
            color = ArkivColors.SurfaceWhite,
            shadowElevation = 1.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, ArkivColors.PaneBorder),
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    when (selectedTab) {
                        RibbonTab.Start -> {
                            NewMailSplitButton(onClick = onNewClassClick)
                            ToolbarVerticalDivider()
                            RibbonPillButton("Open .ark", onClick = onOpenArkClick)
                            RibbonPillButton("Save .ark", onClick = onSaveArkClick)
                            RibbonPillButton("Export PNG", icon = RibbonIconType.Forward, onClick = onExportPngClick)
                            ToolbarVerticalDivider()
                            RibbonIconButton(RibbonIconType.Undo, onClick = onUndoClick)
                            RibbonPillButton("Redo", onClick = onRedoClick)
                            RibbonIconButton(RibbonIconType.Delete, onClick = onDeleteClick)
                        }

                        RibbonTab.Design -> {
                            NewMailSplitButton(onClick = onNewClassClick)
                            ToolbarVerticalDivider()
                            RibbonPillButton("+ Class Diagram", onClick = onNewClassDiagramClick)
                            RibbonPillButton("+ Use Case Diagram", onClick = onNewUseCaseDiagramClick)
                            ToolbarVerticalDivider()
                            RibbonIconButton(RibbonIconType.Undo, onClick = onUndoClick)
                            RibbonIconButton(RibbonIconType.Delete, onClick = onDeleteClick)
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = if (showPropertiesPane) "Properties: ON" else "Properties: OFF",
                                highlighted = showPropertiesPane,
                                onClick = onTogglePropertiesClick,
                            )
                        }

                        RibbonTab.Layout -> {
                            RibbonPillButton("Auto-Layout", icon = RibbonIconType.LayoutView, onClick = onAutoLayoutClick)
                            RibbonPillButton(
                                label = if (isOrthogonalRouting) "Route: Orthogonal" else "Route: Direct",
                                onClick = onToggleRoutingClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton("Zoom 100%", onClick = onResetZoomClick)
                            RibbonPillButton(
                                label = if (stressTestActive) "Stress 1000: ON" else "Stress 1000",
                                highlighted = stressTestActive,
                                onClick = onToggleStressClick,
                            )
                        }

                        RibbonTab.View -> {
                            RibbonPillButton("Project Browser", onClick = onToggleFolderPane)
                            RibbonPillButton(
                                label = if (showPropertiesPane) "Properties: ON" else "Properties: OFF",
                                highlighted = showPropertiesPane,
                                onClick = onTogglePropertiesClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton("Relationship Matrix", onClick = onNavigateMatrixClick)
                            RibbonPillButton("SQL Model Search", onClick = onNavigateSqlClick)
                            RibbonPillButton("Scripts & Docs", onClick = onNavigateToolsClick)
                        }
                    }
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
            .background(ArkivColors.AccentBlue),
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
                text = "New Class",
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
    onClick: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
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
private fun RibbonPillButton(
    label: String,
    icon: RibbonIconType? = null,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = if (highlighted) ArkivColors.AccentBlue else ArkivColors.PaneBorder,
                shape = RoundedCornerShape(4.dp),
            )
            .background(if (highlighted) ArkivColors.SelectionBlueSubtle else ArkivColors.SurfaceSubtle)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            RibbonVectorIcon(icon, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlighted) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
        )
    }
}

@Composable
private fun ToolbarVerticalDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(18.dp)
            .background(ArkivColors.ToolbarDivider),
    )
}
