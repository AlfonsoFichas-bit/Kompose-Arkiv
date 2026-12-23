package com.example.komposearkiv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon

/**
 * Document Address & Tab Bar matching `docs/stitch_fluent_modern_ui_redesign/`.
 */
@Composable
fun FluentDocumentTabBar(
    workspaceMode: WorkspaceViewMode,
    openDiagrams: List<EaDiagram>,
    selectedDiagramId: Int,
    canNavigateBack: Boolean,
    canNavigateForward: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateForward: () -> Unit,
    onSelectStartPage: () -> Unit,
    onSelectDiagramTab: (Int) -> Unit,
    onCloseDiagramTab: (Int) -> Unit,
    onCloseToolView: () -> Unit,
    packageFilterQuery: String,
    onPackageFilterChange: (String) -> Unit,
    packageFilterHits: List<QuickSearchHit> = emptyList(),
    packageFilterFocusRequester: FocusRequester = remember { FocusRequester() },
    showGrid: Boolean,
    onToggleGrid: () -> Unit,
    hasActiveProject: Boolean = true,
    hasActiveDiagram: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var filterFocused by remember { mutableStateOf(false) }
    var highlightedHitIndex by remember(packageFilterHits) { mutableStateOf(0) }
    var filterField by remember {
        mutableStateOf(TextFieldValue(packageFilterQuery, TextRange(packageFilterQuery.length)))
    }
    LaunchedEffect(packageFilterQuery) {
        if (filterField.text != packageFilterQuery) {
            filterField = TextFieldValue(packageFilterQuery, TextRange(packageFilterQuery.length))
        }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(33.dp)
                .background(Color(0xFFEBEFF5))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // Back / Forward navigation buttons
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                NavHistoryButton("←", enabled = canNavigateBack, onClick = onNavigateBack)
                NavHistoryButton("→", enabled = canNavigateForward, onClick = onNavigateForward)
            }

            // Tab Strip
            HorizontalGestureScrollStrip(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                edgeSurfaceColor = Color(0xFFEBEFF5),
                chevronTint = Color(0xFF334155),
                chevronPillBackground = Color(0xFFDCE3EE),
                contentPadding = PaddingValues(horizontal = 0.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                // Pinned Start Page Tab
                val lang = LocalAppLanguage.current
                FluentDocTabItem(
                    label = str("docbar_start_page"),
                    badge = "⌂",
                    active = workspaceMode == WorkspaceViewMode.StartPage,
                    closable = false,
                    onClick = onSelectStartPage,
                )

                // Open Diagram Tabs
                openDiagrams.forEach { diag ->
                    val isSelected = workspaceMode == WorkspaceViewMode.DiagramEditor && diag.diagramId == selectedDiagramId
                    FluentDocTabItem(
                        label = diag.name,
                        badge = diagramShortCode(diag.diagramType),
                        active = isSelected,
                        closable = true,
                        onClick = { onSelectDiagramTab(diag.diagramId) },
                        onClose = { onCloseDiagramTab(diag.diagramId) },
                    )
                }

                // Special Tool Tab if open (Specification, Matrix, SQL, Workbench)
                if (workspaceMode != WorkspaceViewMode.StartPage && workspaceMode != WorkspaceViewMode.DiagramEditor) {
                    FluentDocTabItem(
                        label = UmlTerminology.workspaceModeTitle(workspaceMode, lang),
                        badge = "⚙",
                        active = true,
                        closable = true,
                        onClick = {},
                        onClose = onCloseToolView,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Right: Find Package... repository tree filter (Ctrl+F) + Grid toggle
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box {
                    val visibleHits = remember(packageFilterHits) { packageFilterHits.take(7) }
                    Row(
                        modifier = Modifier
                            .width(196.dp)
                            .height(23.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (hasActiveProject) Color.White else Color(0xFFF1F5F9))
                            .border(
                                width = 1.dp,
                                color = when {
                                    !hasActiveProject -> Color(0xFFE2E8F0)
                                    filterFocused || packageFilterQuery.isNotEmpty() -> ArkivColors.AccentBlue
                                    else -> ArkivColors.ControlBorder
                                },
                                shape = RoundedCornerShape(4.dp),
                            )
                            .clickable(enabled = hasActiveProject) {
                                runCatching { packageFilterFocusRequester.requestFocus() }
                            }
                            .padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchMagnifierIcon(
                            tint = when {
                                !hasActiveProject -> Color(0xFFCBD5E1)
                                filterFocused -> ArkivColors.AccentBlue
                                else -> ArkivColors.TextMuted
                            },
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (filterField.text.isEmpty()) {
                                Text(
                                    str("docbar_find_package"),
                                    fontSize = 10.5.sp,
                                    color = if (hasActiveProject) ArkivColors.TextSubtle else Color(0xFF94A3B8),
                                    maxLines = 1,
                                )
                            }
                            BasicTextField(
                                value = filterField,
                                onValueChange = { next ->
                                    filterField = next
                                    if (next.text != packageFilterQuery) {
                                        onPackageFilterChange(next.text)
                                    }
                                },
                                enabled = hasActiveProject,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 11.sp,
                                    color = if (hasActiveProject) ArkivColors.TextPrimary else Color(0xFF94A3B8),
                                ),
                                cursorBrush = SolidColor(ArkivColors.AccentBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(packageFilterFocusRequester)
                                    .onFocusChanged { filterFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown && visibleHits.isNotEmpty()) {
                                            when (ev.key) {
                                                Key.DirectionDown -> {
                                                    highlightedHitIndex = (highlightedHitIndex + 1).coerceAtMost(visibleHits.lastIndex)
                                                    true
                                                }
                                                Key.DirectionUp -> {
                                                    highlightedHitIndex = (highlightedHitIndex - 1).coerceAtLeast(0)
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    .desktopTextFieldDeleteSupport(
                                        value = filterField,
                                        onValueChange = { next ->
                                            filterField = next
                                            if (next.text != packageFilterQuery) {
                                                onPackageFilterChange(next.text)
                                            }
                                        },
                                        onEnter = {
                                            val hit = visibleHits.getOrNull(highlightedHitIndex) ?: visibleHits.firstOrNull()
                                            hit?.onInvoke()
                                        },
                                        onEscape = {
                                            filterField = TextFieldValue("")
                                            onPackageFilterChange("")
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
                                    onPackageFilterChange("")
                                },
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = filterFocused && packageFilterQuery.isNotBlank() && visibleHits.isNotEmpty(),
                        onDismissRequest = { filterFocused = false },
                        properties = PopupProperties(focusable = false),
                        modifier = Modifier
                            .width(290.dp)
                            .background(Color.White),
                    ) {
                        visibleHits.forEachIndexed { idx, hit ->
                            DropdownMenuItem(
                                modifier = Modifier.background(
                                    if (idx == highlightedHitIndex) ArkivColors.SelectionBlueSubtle else Color.Transparent,
                                ),
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(ArkivColors.SelectionBlueSubtle)
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                        ) {
                                            Text(hit.category, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ArkivColors.AccentBlue)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(hit.title, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = ArkivColors.TextPrimary, maxLines = 1)
                                            Text(hit.subtitle, fontSize = 10.sp, color = ArkivColors.TextMuted, maxLines = 1)
                                        }
                                    }
                                },
                                onClick = { hit.onInvoke() },
                            )
                        }
                    }
                }

                val gridActiveAndEnabled = hasActiveDiagram && showGrid
                Box(
                    modifier = Modifier
                        .height(23.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when {
                                !hasActiveDiagram -> Color(0xFFF1F5F9)
                                gridActiveAndEnabled -> ArkivColors.SelectionBlueSubtle
                                else -> Color.White
                            },
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                !hasActiveDiagram -> Color(0xFFE2E8F0)
                                gridActiveAndEnabled -> ArkivColors.AccentBlue
                                else -> ArkivColors.ControlBorder
                            },
                            shape = RoundedCornerShape(4.dp),
                        )
                        .clickable(enabled = hasActiveDiagram, onClick = onToggleGrid)
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (showGrid) str("docbar_grid_on") else str("docbar_grid_off"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = when {
                            !hasActiveDiagram -> Color(0xFF94A3B8)
                            gridActiveAndEnabled -> ArkivColors.AccentBlue
                            else -> ArkivColors.TextMuted
                        },
                    )
                }
            }
        }
        HorizontalDivider(color = ArkivColors.PaneBorder, thickness = 1.dp)
    }
}

@Composable
private fun NavHistoryButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) ArkivColors.TextSecondary else ArkivColors.TextDisabled,
        )
    }
}

@Composable
private fun FluentDocTabItem(
    label: String,
    badge: String,
    active: Boolean,
    closable: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .height(29.dp)
            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
            .background(if (active) Color.White else Color(0xFFE2E8F0).copy(alpha = 0.65f))
            .border(
                width = 1.dp,
                color = if (active) ArkivColors.PaneBorder else Color.Transparent,
                shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
            )
            .clickable(onClick = onClick),
    ) {
        // Active 2dp Fluent top accent indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (active) ArkivColors.AccentBlue else Color.Transparent),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 9.dp, end = if (closable) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (active) ArkivColors.SelectionBlueSubtle else Color(0xFFD8E0EC))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = badge,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) ArkivColors.AccentBlue else ArkivColors.TextMuted,
                )
            }
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) ArkivColors.TextPrimary else ArkivColors.TextSecondary,
                maxLines = 1,
            )
            if (closable) {
                Text(
                    text = "✕",
                    fontSize = 10.sp,
                    color = ArkivColors.TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }
        }
    }
}

fun diagramShortCode(diagramType: String): String = when (diagramType) {
    "Logical" -> "CLS"
    "Use Case" -> "UC"
    "Sequence" -> "SEQ"
    "Data Modeling" -> "ERD"
    "Chen ER" -> "CHN"
    "Activity" -> "ACT"
    "Statechart" -> "STM"
    "Component" -> "CMP"
    "Deployment" -> "DEP"
    "Architecture" -> "C4"
    "Requirements" -> "REQ"
    "Package" -> "PKG"
    else -> "UML"
}
