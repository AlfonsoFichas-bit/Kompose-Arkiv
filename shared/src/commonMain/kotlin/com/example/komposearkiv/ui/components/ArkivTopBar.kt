package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.example.komposearkiv.core.model.EaReferenceCatalog
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramAlignmentAction
import com.example.komposearkiv.diagram.canvas.encodeElementColor
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.model.ElementStylePreset
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.RibbonTab
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ArkivAppLogo
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon
import com.example.komposearkiv.workspace.RibbonActionAvailability

data class QuickSearchHit(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val onInvoke: () -> Unit,
)

@Composable
fun ArkivTitleBar(
    projectName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchHits: List<QuickSearchHit> = emptyList(),
    searchFocusRequester: FocusRequester = remember { FocusRequester() },
    hasActiveProject: Boolean = true,
    activePerspective: EaPerspective = EaPerspective.AllPerspectives,
    onSelectPerspective: (EaPerspective) -> Unit = {},
    language: AppLanguage = LocalAppLanguage.current,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onNewProjectClick: () -> Unit = {},
    onOpenArkClick: () -> Unit = {},
    onSaveDirectArkClick: () -> Unit = {},
    onSaveArkClick: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onOpenBaselinesClick: () -> Unit = {},
    onOpenStartPageClick: () -> Unit = {},
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPerspectiveMenu by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    var highlightedIndex by remember(searchHits) { mutableStateOf(0) }
    var searchField by remember {
        mutableStateOf(TextFieldValue(searchQuery, TextRange(searchQuery.length)))
    }
    LaunchedEffect(searchQuery) {
        if (searchField.text != searchQuery) {
            searchField = TextFieldValue(searchQuery, TextRange(searchQuery.length))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(ArkivColors.MicaTitleBar)
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left App Identity
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .pointerInput(onMaximize) {
                    detectTapGestures(onDoubleTap = { onMaximize() })
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArkivAppLogo(modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(9.dp))
            Text(
                text = "$projectName — Kompose-Arkiv",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE2E8F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(24.dp))
        }

        // Centered Command Search Pill (Ctrl+Q)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(onMaximize) {
                    detectTapGestures(onDoubleTap = { onMaximize() })
                },
            contentAlignment = Alignment.Center,
        ) {
            Box {
                val visibleHits = remember(searchHits) { searchHits.take(8) }
                Row(
                    modifier = Modifier
                        .widthIn(min = 340.dp, max = 680.dp)
                        .fillMaxWidth(0.92f)
                        .height(31.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (searchFocused) Color(0xFF283548) else ArkivColors.MicaInputSurface)
                        .border(
                            width = 1.dp,
                            color = if (searchFocused) ArkivColors.FluentSkyIndicator else ArkivColors.MicaInputBorder,
                            shape = RoundedCornerShape(7.dp),
                        )
                        .clickable { runCatching { searchFocusRequester.requestFocus() } }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchMagnifierIcon(
                        tint = if (searchFocused) ArkivColors.FluentSkyIndicator else Color(0xFF94A3B8),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(9.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchField.text.isEmpty()) {
                            Text(
                                text = language.str("title_search_placeholder"),
                                fontSize = 12.5.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = searchField,
                            onValueChange = { next ->
                                searchField = next
                                if (next.text != searchQuery) {
                                    onSearchQueryChange(next.text)
                                }
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                color = Color(0xFFF8FAFC),
                            ),
                            cursorBrush = SolidColor(ArkivColors.FluentSkyIndicator),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { searchFocused = it.isFocused }
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && visibleHits.isNotEmpty()) {
                                        when (ev.key) {
                                            Key.DirectionDown -> {
                                                highlightedIndex = (highlightedIndex + 1).coerceAtMost(visibleHits.lastIndex)
                                                true
                                            }
                                            Key.DirectionUp -> {
                                                highlightedIndex = (highlightedIndex - 1).coerceAtLeast(0)
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                                .desktopTextFieldDeleteSupport(
                                    value = searchField,
                                    onValueChange = { next ->
                                        searchField = next
                                        if (next.text != searchQuery) {
                                            onSearchQueryChange(next.text)
                                        }
                                    },
                                    onEnter = {
                                        val chosen = visibleHits.getOrNull(highlightedIndex) ?: visibleHits.firstOrNull()
                                        if (chosen != null) {
                                            chosen.onInvoke()
                                            searchField = TextFieldValue("")
                                            onSearchQueryChange("")
                                        }
                                    },
                                    onEscape = {
                                        searchField = TextFieldValue("")
                                        onSearchQueryChange("")
                                    },
                                ),
                        )
                    }
                    if (searchField.text.isNotEmpty()) {
                        Text(
                            text = "✕",
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier
                                .clickable {
                                    searchField = TextFieldValue("")
                                    onSearchQueryChange("")
                                }
                                .padding(horizontal = 4.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF1E293B))
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(3.dp))
                                .clickable { runCatching { searchFocusRequester.requestFocus() } }
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text("Ctrl+Q", fontSize = 9.5.sp, color = Color(0xFF94A3B8))
                        }
                    }
                }

                DropdownMenu(
                    expanded = searchQuery.isNotBlank(),
                    onDismissRequest = {
                        searchField = TextFieldValue("")
                        onSearchQueryChange("")
                    },
                    properties = PopupProperties(focusable = false),
                    modifier = Modifier
                        .width(520.dp)
                        .background(Color.White),
                ) {
                    if (visibleHits.isEmpty()) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = language.str("title_search_no_results", searchQuery.trim()),
                                    fontSize = 11.5.sp,
                                    color = ArkivColors.TextMuted,
                                )
                            },
                            onClick = {},
                            enabled = false,
                        )
                    } else {
                        visibleHits.forEachIndexed { idx, hit ->
                            val isHighlighted = idx == highlightedIndex
                            DropdownMenuItem(
                                modifier = Modifier.background(
                                    if (isHighlighted) ArkivColors.SelectionBlueSubtle else Color.Transparent,
                                ),
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(ArkivColors.SelectionBlueSubtle)
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                        ) {
                                            Text(hit.category, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = ArkivColors.AccentBlue)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(hit.title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ArkivColors.TextPrimary)
                                            Text(hit.subtitle, fontSize = 10.5.sp, color = ArkivColors.TextMuted, maxLines = 1)
                                        }
                                    }
                                },
                                onClick = {
                                    hit.onInvoke()
                                    searchField = TextFieldValue("")
                                    onSearchQueryChange("")
                                },
                            )
                        }
                    }
                }
            }
        }

        // Quick Save (.ark, Ctrl+S) + Settings Gear (Ctrl+,) + Perspective Selector
        Row(
            modifier = Modifier
                .height(27.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (hasActiveProject) Color(0xFF243044) else Color(0xFF1B2230))
                .border(
                    width = 1.dp,
                    color = if (hasActiveProject) Color(0xFF334155) else Color(0xFF263042),
                    shape = RoundedCornerShape(4.dp),
                )
                .clickable(enabled = hasActiveProject, onClick = onSaveDirectArkClick)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FluentRibbonIcon(
                kind = FluentRibbonIconKind.FloppySave,
                tint = if (hasActiveProject) ArkivColors.FluentSkyIndicator else Color(0xFF64748B),
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = ".ark",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (hasActiveProject) Color(0xFFE2E8F0) else Color(0xFF64748B),
            )
        }

        Spacer(Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(27.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF243044))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenSettingsClick),
            contentAlignment = Alignment.Center,
        ) {
            FluentRibbonIcon(
                kind = FluentRibbonIconKind.SettingsGear,
                tint = Color(0xFFE2E8F0),
                modifier = Modifier.size(13.5.dp),
            )
        }

        Spacer(Modifier.width(6.dp))

        Box {
            Row(
                modifier = Modifier
                    .height(27.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF243044))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                    .clickable { showPerspectiveMenu = true }
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(ArkivColors.FluentSkyIndicator),
                )
                Text(
                    text = UmlTerminology.perspectiveLabel(activePerspective, language),
                    fontSize = 11.sp,
                    color = Color(0xFFE2E8F0),
                )
                ChevronDownIcon(tint = Color(0xFF94A3B8), modifier = Modifier.size(9.dp))
            }

            DropdownMenu(
                expanded = showPerspectiveMenu,
                onDismissRequest = { showPerspectiveMenu = false },
            ) {
                EaPerspective.entries.forEach { p ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = UmlTerminology.perspectiveLabel(p, language),
                                fontSize = 12.sp,
                                fontWeight = if (p == activePerspective) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (p == activePerspective) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
                            )
                        },
                        onClick = {
                            onSelectPerspective(p)
                            showPerspectiveMenu = false
                        },
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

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
    val iconColor = Color(0xFFCBD5E1)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 42.dp)
                .clickable(onClick = onMinimize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(9.dp)) {
                drawLine(iconColor, Offset(0f, size.height * 0.55f), Offset(size.width, size.height * 0.55f), strokeWidth = 1.2f)
            }
        }
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 42.dp)
                .clickable(onClick = onMaximize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(8.5.dp)) {
                drawRect(iconColor, Offset.Zero, Size(size.width, size.height), style = Stroke(width = 1.15f))
            }
        }
        Box(
            modifier = Modifier
                .size(width = 42.dp, height = 42.dp)
                .background(Color(0x22E81123))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(8.5.dp)) {
                drawLine(Color(0xFFF8FAFC), Offset.Zero, Offset(size.width, size.height), strokeWidth = 1.3f)
                drawLine(Color(0xFFF8FAFC), Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = 1.3f)
            }
        }
    }
}

@Composable
fun ArkivCommandHeader(
    selectedTab: RibbonTab,
    onSelectTab: (RibbonTab) -> Unit,
    activePerspective: EaPerspective = EaPerspective.AllPerspectives,
    onOpenStartPage: () -> Unit = {},
    onOpenArkClick: () -> Unit = {},
    onNewProjectClick: () -> Unit = {},
    onSaveDirectArkClick: () -> Unit = {},
    onSaveArkClick: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onAddPackageClick: () -> Unit = {},
    onOpenDiagramLauncher: () -> Unit = {},
    onCreateDiagramOfType: (String) -> Unit = {},
    onAddPrimaryElementClick: () -> Unit = {},
    onOpenSpecificationManager: () -> Unit = {},
    onNavigateMatrixClick: () -> Unit = {},
    onNavigateSqlClick: () -> Unit = {},
    onOpenEngineeringSubTab: (EngineeringSubTab) -> Unit = {},
    onUndoClick: () -> Unit = {},
    onRedoClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onPasteNewClick: () -> Unit = {},
    onPasteLinkClick: () -> Unit = {},
    onDuplicateClick: () -> Unit = {},
    onSelectPointerClick: () -> Unit = {},
    diagramFontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT,
    onDiagramFontSpecChange: (DiagramFontSpec) -> Unit = {},
    activeStylePreset: ElementStylePreset = ElementStylePreset.Default,
    onApplyStylePreset: (ElementStylePreset) -> Unit = {},
    onApplyFillColor: (Int) -> Unit = {},
    onApplyBorderColor: (Int) -> Unit = {},
    onApplyFontColor: (Int) -> Unit = {},
    onApplyBorderWidth: (Int) -> Unit = {},
    onAlignAction: (DiagramAlignmentAction) -> Unit = {},
    routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
    onSelectRoutingMode: (ConnectorRoutingMode) -> Unit = {},
    onAutoLayoutClick: (directionLr: Boolean) -> Unit = {},
    onExportPngClick: () -> Unit = {},
    onExportSvgClick: () -> Unit = {},
    onQuickGenerateCode: (String) -> Unit = {},
    onToggleBrowserPane: () -> Unit = {},
    onToggleToolboxPane: () -> Unit = {},
    onTogglePropertiesPane: () -> Unit = {},
    onToggleStressClick: () -> Unit = {},
    onResetZoomClick: () -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    showBrowserPane: Boolean = true,
    showToolboxPane: Boolean = true,
    showPropertiesPane: Boolean = true,
    showMinimap: Boolean = true,
    canTransformToPhysicalErd: Boolean = false,
    onToggleMinimap: () -> Unit = {},
    onTransformMdaClick: () -> Unit = {},
    onFindInDiagramsClick: () -> Unit = {},
    stressTestActive: Boolean = false,
    hasSelection: Boolean = false,
    availability: RibbonActionAvailability = RibbonActionAvailability.NO_PROJECT_OPEN,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    var showDiagramMenu by remember { mutableStateOf(false) }
    var showPresetMenu by remember { mutableStateOf(false) }
    var showFillMenu by remember { mutableStateOf(false) }
    var showBorderMenu by remember { mutableStateOf(false) }
    var showFontMenu by remember { mutableStateOf(false) }
    var showRouteMenu by remember { mutableStateOf(false) }
    var showLayoutMenu by remember { mutableStateOf(false) }

    LaunchedEffect(availability) {
        if (!availability.canCreateDiagram) showDiagramMenu = false
        if (!availability.canEditDiagramStyle) {
            showPresetMenu = false
            showFillMenu = false
            showBorderMenu = false
            showFontMenu = false
        }
        if (!availability.canChangeRoutingMode) showRouteMenu = false
        if (!availability.canAutoLayout) showLayoutMenu = false
    }

    val colorPalette = remember(lang) {
        listOf(
            lang.str("color_default") to -1,
            lang.str("color_white") to encodeElementColor(Color(0xFFFFFFFF)),
            lang.str("color_ice_blue") to encodeElementColor(Color(0xFFEFF6FF)),
            lang.str("color_fluent_sky") to encodeElementColor(Color(0xFFDBEAFE)),
            lang.str("color_mint_emerald") to encodeElementColor(Color(0xFFECFDF5)),
            lang.str("color_warm_amber") to encodeElementColor(Color(0xFFFFFBEB)),
            lang.str("color_soft_lavender") to encodeElementColor(Color(0xFFF5F3FF)),
            lang.str("color_rose_tint") to encodeElementColor(Color(0xFFFFF1F2)),
            lang.str("color_fluent_blue") to encodeElementColor(Color(0xFF0078D4)),
            lang.str("color_deep_navy") to encodeElementColor(Color(0xFF1E3A8A)),
            lang.str("color_forest_green") to encodeElementColor(Color(0xFF047857)),
            lang.str("color_slate_charcoal") to encodeElementColor(Color(0xFF1E293B)),
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // 1. Dark Mica Ribbon Tab Strip (#191D26)
        HorizontalGestureScrollStrip(
            modifier = Modifier
                .fillMaxWidth()
                .height(31.dp)
                .background(ArkivColors.MicaRibbonTabStrip),
            edgeSurfaceColor = ArkivColors.MicaRibbonTabStrip,
            chevronTint = Color(0xFFE2E8F0),
            chevronPillBackground = Color(0xFF283548),
            contentPadding = PaddingValues(horizontal = 12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            RibbonTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val tabHasActiveActions = availability.hasAnyEnabledActionInTab(tab)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(if (isSelected) Color(0xFF252D3D) else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(start = 11.dp, end = 11.dp, top = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = UmlTerminology.ribbonTabLabel(tab, lang),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isSelected -> Color.White
                            tabHasActiveActions -> Color(0xFFCBD5E1)
                            else -> Color(0xFF7C8BA1)
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(2.5.dp)
                            .background(
                                color = if (isSelected) ArkivColors.FluentSkyIndicator else Color.Transparent,
                                shape = RoundedCornerShape(2.dp),
                            ),
                    )
                }
            }
        }

        // 2. Single-Line White Fluent Action Ribbon (42.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            color = ArkivColors.SurfaceWhite,
            shadowElevation = 1.dp,
        ) {
            Column {
                HorizontalGestureScrollStrip(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    resetKey = selectedTab,
                    edgeSurfaceColor = ArkivColors.SurfaceWhite,
                    chevronTint = Color(0xFF334155),
                    chevronPillBackground = Color(0xFFE2E8F0),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    when (selectedTab) {
                        RibbonTab.Start -> {
                            RibbonPrimaryButton(
                                label = str("docbar_start_page"),
                                icon = FluentRibbonIconKind.HomeStart,
                                enabled = availability.canOpenStartPage,
                                onClick = onOpenStartPage,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_open_ark"),
                                icon = FluentRibbonIconKind.FolderOpen,
                                enabled = availability.canOpenProject,
                                onClick = onOpenArkClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_new_project"),
                                icon = FluentRibbonIconKind.NewProject,
                                enabled = availability.canCreateNewProject,
                                onClick = onNewProjectClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_new_diagram"),
                                icon = FluentRibbonIconKind.AddDiagram,
                                highlighted = availability.canCreateDiagram,
                                enabled = availability.canCreateDiagram,
                                onClick = onOpenDiagramLauncher,
                            )
                            RibbonPillButton(
                                label = str("ribbon_save_ark"),
                                icon = FluentRibbonIconKind.FloppySave,
                                highlighted = availability.canSaveProject,
                                enabled = availability.canSaveProject,
                                onClick = onSaveDirectArkClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_save_copy"),
                                icon = FluentRibbonIconKind.SaveCopy,
                                enabled = availability.canSaveProject,
                                onClick = onSaveArkClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_export_png"),
                                icon = FluentRibbonIconKind.ExportPng,
                                enabled = availability.canExportDiagram,
                                onClick = onExportPngClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_export_svg"),
                                icon = FluentRibbonIconKind.ExportSvg,
                                enabled = availability.canExportDiagram,
                                onClick = onExportSvgClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_model_search"),
                                icon = FluentRibbonIconKind.SearchModel,
                                enabled = availability.canSearchModel,
                                onClick = onNavigateSqlClick,
                            )
                            RibbonPillButton(
                                label = str("dock_browser"),
                                icon = FluentRibbonIconKind.BrowserTree,
                                highlighted = showBrowserPane,
                                enabled = availability.canToggleBrowserPane,
                                onClick = onToggleBrowserPane,
                            )
                            RibbonPillButton(
                                label = str("dock_toolbox"),
                                icon = FluentRibbonIconKind.ToolboxShapes,
                                highlighted = availability.canToggleToolboxPane && showToolboxPane,
                                enabled = availability.canToggleToolboxPane,
                                onClick = onToggleToolboxPane,
                            )
                            RibbonPillButton(
                                label = str("dock_properties"),
                                icon = FluentRibbonIconKind.PropertiesSliders,
                                highlighted = availability.canTogglePropertiesPane && showPropertiesPane,
                                enabled = availability.canTogglePropertiesPane,
                                onClick = onTogglePropertiesPane,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_settings"),
                                icon = FluentRibbonIconKind.SettingsGear,
                                enabled = availability.canOpenSettings,
                                onClick = onOpenSettingsClick,
                            )
                        }

                        RibbonTab.Design -> {
                            RibbonPillButton(
                                label = str("ribbon_search"),
                                icon = FluentRibbonIconKind.SearchModel,
                                enabled = availability.canSearchModel,
                                onClick = onNavigateSqlClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_find_in_diagrams"),
                                icon = FluentRibbonIconKind.SearchModel,
                                highlighted = availability.canFindInDiagrams && hasSelection,
                                enabled = availability.canFindInDiagrams,
                                onClick = onFindInDiagramsClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_add_package"),
                                icon = FluentRibbonIconKind.AddPackage,
                                enabled = availability.canAddPackage,
                                onClick = onAddPackageClick,
                            )
                            RibbonPrimaryButton(
                                label = str("ribbon_new_diagram"),
                                icon = FluentRibbonIconKind.AddDiagram,
                                enabled = availability.canCreateDiagram,
                                onClick = onOpenDiagramLauncher,
                            )
                            Box {
                                RibbonPillButton(
                                    label = str("ribbon_diagram_type_menu"),
                                    enabled = availability.canCreateDiagram,
                                    onClick = { showDiagramMenu = true },
                                )
                                DropdownMenu(
                                    expanded = availability.canCreateDiagram && showDiagramMenu,
                                    onDismissRequest = { showDiagramMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { FluentRibbonIcon(FluentRibbonIconKind.AddDiagram, ArkivColors.AccentBlue) },
                                        text = {
                                            Text(
                                                str("ribbon_open_visual_launcher"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ArkivColors.AccentBlue,
                                            )
                                        },
                                        onClick = {
                                            showDiagramMenu = false
                                            onOpenDiagramLauncher()
                                        },
                                    )
                                    val allowed = activePerspective.diagramTypes.toSet()
                                    EaReferenceCatalog.diagramTypes
                                        .filter { it.diagramType in allowed }
                                        .forEach { info ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(
                                                            UmlTerminology.diagramTypeTitle(info.diagramType, lang),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                        )
                                                        Text(
                                                            UmlTerminology.diagramTypeShortBadge(info.diagramType, lang),
                                                            fontSize = 10.sp,
                                                            color = ArkivColors.TextMuted,
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    showDiagramMenu = false
                                                    onCreateDiagramOfType(info.diagramType)
                                                },
                                            )
                                        }
                                }
                            }

                            RibbonPillButton(
                                label = str("ribbon_add_element"),
                                icon = FluentRibbonIconKind.AddElement,
                                enabled = availability.canAddElementToDiagram,
                                onClick = onAddPrimaryElementClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_specification"),
                                icon = FluentRibbonIconKind.SpecDoc,
                                enabled = availability.canOpenSpecificationManager,
                                onClick = onOpenSpecificationManager,
                            )
                            RibbonPillButton(
                                label = str("dock_toolbox"),
                                icon = FluentRibbonIconKind.ToolboxShapes,
                                highlighted = availability.canToggleToolboxPane && showToolboxPane,
                                enabled = availability.canToggleToolboxPane,
                                onClick = onToggleToolboxPane,
                            )
                            ToolbarVerticalDivider()
                            FluentWordFontPicker(
                                fontSpec = diagramFontSpec,
                                onFontSpecChange = onDiagramFontSpecChange,
                                compact = true,
                                enabled = availability.canEditDiagramFont,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_matrix"),
                                icon = FluentRibbonIconKind.MatrixGrid,
                                enabled = availability.canOpenRelationshipMatrix,
                                onClick = onNavigateMatrixClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_transform_mda"),
                                icon = FluentRibbonIconKind.SqlDatabase,
                                highlighted = canTransformToPhysicalErd,
                                enabled = availability.canTransformToPhysicalErd,
                                onClick = onTransformMdaClick,
                            )
                            RibbonIconButton(
                                FluentRibbonIconKind.UndoArrow,
                                enabled = availability.canUndo,
                                onClick = onUndoClick,
                            )
                            RibbonIconButton(
                                FluentRibbonIconKind.RedoArrow,
                                enabled = availability.canRedo,
                                onClick = onRedoClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_copy"),
                                icon = FluentRibbonIconKind.SaveCopy,
                                enabled = availability.canCopySelection,
                                onClick = onCopyClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_paste_new"),
                                icon = FluentRibbonIconKind.AddElement,
                                enabled = availability.canPasteClipboard,
                                onClick = onPasteNewClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_paste_link"),
                                icon = FluentRibbonIconKind.RouteOrthogonal,
                                enabled = availability.canPasteClipboard,
                                onClick = onPasteLinkClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_duplicate"),
                                icon = FluentRibbonIconKind.SaveCopy,
                                enabled = availability.canDuplicateSelection,
                                onClick = onDuplicateClick,
                            )
                            RibbonIconButton(
                                FluentRibbonIconKind.DeleteTrash,
                                tint = Color(0xFFDC2626),
                                enabled = availability.canDeleteSelection,
                                onClick = onDeleteClick,
                            )
                        }

                        RibbonTab.Layout -> {
                            RibbonIconButton(
                                FluentRibbonIconKind.UndoArrow,
                                enabled = availability.canUndo,
                                onClick = onUndoClick,
                            )
                            RibbonIconButton(
                                FluentRibbonIconKind.RedoArrow,
                                enabled = availability.canRedo,
                                onClick = onRedoClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_select"),
                                icon = FluentRibbonIconKind.SelectCursor,
                                enabled = availability.canSelectPointer,
                                onClick = onSelectPointerClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_minimap"),
                                icon = FluentRibbonIconKind.ZoomReset,
                                highlighted = availability.canToggleMinimap && showMinimap,
                                enabled = availability.canToggleMinimap,
                                onClick = onToggleMinimap,
                            )
                            ToolbarVerticalDivider()

                            // Microsoft Word-style Installed System Font & Point Size Picker
                            FluentWordFontPicker(
                                fontSpec = diagramFontSpec,
                                onFontSpecChange = onDiagramFontSpecChange,
                                compact = false,
                                enabled = availability.canEditDiagramFont,
                            )

                            ToolbarVerticalDivider()

                            // Style Preset Dropdown
                            val styleEnabled = availability.canEditDiagramStyle
                            Box {
                                Row(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(
                                            width = 1.dp,
                                            color = if (styleEnabled) ArkivColors.ControlBorder else Color(0xFFE2E8F0),
                                            shape = RoundedCornerShape(4.dp),
                                        )
                                        .background(if (styleEnabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
                                        .clickable(enabled = styleEnabled) { showPresetMenu = true }
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                if (styleEnabled) activeStylePreset.swatchColor
                                                else activeStylePreset.swatchColor.copy(alpha = 0.4f),
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (styleEnabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
                                                shape = RoundedCornerShape(2.dp),
                                            ),
                                    )
                                    Text(
                                        UmlTerminology.stylePresetLabel(activeStylePreset, lang),
                                        fontSize = 11.5.sp,
                                        color = if (styleEnabled) ArkivColors.TextPrimary else Color(0xFF94A3B8),
                                    )
                                    ChevronDownIcon(
                                        tint = if (styleEnabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
                                        modifier = Modifier.size(9.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = styleEnabled && showPresetMenu,
                                    onDismissRequest = { showPresetMenu = false },
                                ) {
                                    ElementStylePreset.entries.forEach { preset ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(preset.swatchColor)
                                                            .border(1.dp, Color(0xFF475569), RoundedCornerShape(3.dp)),
                                                    )
                                                    Text(UmlTerminology.stylePresetLabel(preset, lang), fontSize = 12.sp)
                                                }
                                            },
                                            onClick = {
                                                showPresetMenu = false
                                                onApplyStylePreset(preset)
                                            },
                                        )
                                    }
                                }
                            }

                            // Fill / Line / Font Color Pickers
                            Box {
                                RibbonColorSwatchButton(str("ribbon_fill"), Color(0xFFDBEAFE), enabled = styleEnabled) {
                                    showFillMenu = true
                                }
                                ColorDropdownMenu(styleEnabled && showFillMenu, { showFillMenu = false }, colorPalette, onApplyFillColor)
                            }
                            Box {
                                RibbonColorSwatchButton(str("ribbon_border"), Color(0xFF0078D4), enabled = styleEnabled) {
                                    showBorderMenu = true
                                }
                                DropdownMenu(expanded = styleEnabled && showBorderMenu, onDismissRequest = { showBorderMenu = false }) {
                                    listOf(
                                        1 to str("ribbon_border_px", 1),
                                        2 to str("ribbon_border_px", 2),
                                        3 to str("ribbon_border_px", 3),
                                    ).forEach { (w, lbl) ->
                                        DropdownMenuItem(
                                            text = { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                showBorderMenu = false
                                                onApplyBorderWidth(w)
                                            },
                                        )
                                    }
                                    colorPalette.forEach { (name, rgb) ->
                                        DropdownMenuItem(
                                            text = { ColorMenuRow(name, rgb) },
                                            onClick = {
                                                showBorderMenu = false
                                                onApplyBorderColor(rgb)
                                            },
                                        )
                                    }
                                }
                            }
                            Box {
                                RibbonColorSwatchButton(str("ribbon_text"), Color(0xFF1E293B), enabled = styleEnabled) {
                                    showFontMenu = true
                                }
                                ColorDropdownMenu(styleEnabled && showFontMenu, { showFontMenu = false }, colorPalette, onApplyFontColor)
                            }

                            ToolbarVerticalDivider()

                            // Alignment & Sizing Tools (matching Stitch Layout tab)
                            val alignEnabled = availability.canAlignElements
                            AlignmentGlyphButton(str("align_left"), GlyphKind.AlignLeft, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignLeft) }
                            AlignmentGlyphButton(str("align_center_h"), GlyphKind.AlignCenterH, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignCenterHorizontal) }
                            AlignmentGlyphButton(str("align_right"), GlyphKind.AlignRight, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignRight) }
                            AlignmentGlyphButton(str("align_top"), GlyphKind.AlignTop, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignTop) }
                            AlignmentGlyphButton(str("align_middle_v"), GlyphKind.AlignMiddleV, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.AlignMiddleVertical) }
                            AlignmentGlyphButton(str("align_distribute_h"), GlyphKind.DistributeH, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.DistributeHorizontally) }
                            AlignmentGlyphButton(str("align_distribute_v"), GlyphKind.DistributeV, enabled = alignEnabled) { onAlignAction(DiagramAlignmentAction.DistributeVertically) }
                            RibbonPillButton(
                                label = str("ribbon_same_size"),
                                icon = FluentRibbonIconKind.SameSizeBox,
                                enabled = alignEnabled,
                                onClick = { onAlignAction(DiagramAlignmentAction.MatchBothSizes) },
                            )

                            ToolbarVerticalDivider()

                            // Routing Dropdown
                            Box {
                                val routeLabel = UmlTerminology.routingModeLabel(routingMode, lang)
                                RibbonPillButton(
                                    label = "${str("ribbon_route_prefix")}: $routeLabel ▾",
                                    icon = FluentRibbonIconKind.RouteOrthogonal,
                                    enabled = availability.canChangeRoutingMode,
                                    onClick = { showRouteMenu = true },
                                )
                                DropdownMenu(
                                    expanded = availability.canChangeRoutingMode && showRouteMenu,
                                    onDismissRequest = { showRouteMenu = false },
                                ) {
                                    ConnectorRoutingMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text(UmlTerminology.routingModeLabel(mode, lang), fontSize = 12.sp) },
                                            onClick = {
                                                showRouteMenu = false
                                                onSelectRoutingMode(mode)
                                            },
                                        )
                                    }
                                }
                            }

                            // Auto-Layout Dropdown
                            Box {
                                RibbonPrimaryButton(
                                    label = str("ribbon_auto_layout_menu"),
                                    icon = FluentRibbonIconKind.AutoLayoutTree,
                                    enabled = availability.canAutoLayout,
                                    onClick = { showLayoutMenu = true },
                                )
                                DropdownMenu(
                                    expanded = availability.canAutoLayout && showLayoutMenu,
                                    onDismissRequest = { showLayoutMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(str("ribbon_layout_top_down"), fontSize = 12.sp) },
                                        onClick = {
                                            showLayoutMenu = false
                                            onAutoLayoutClick(false)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(str("ribbon_layout_left_right"), fontSize = 12.sp) },
                                        onClick = {
                                            showLayoutMenu = false
                                            onAutoLayoutClick(true)
                                        },
                                    )
                                }
                            }
                        }

                        RibbonTab.Develop -> {
                            val codeEnabled = availability.canOpenCodeEngineering
                            RibbonPrimaryButton(
                                label = str("ribbon_code_engineering"),
                                icon = FluentRibbonIconKind.CodeBraces,
                                enabled = codeEnabled,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.CodeEngineering) },
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton("Kotlin", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("KOTLIN") })
                            RibbonPillButton("Java", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("JAVA") })
                            RibbonPillButton("TypeScript", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("TYPESCRIPT") })
                            RibbonPillButton("Python", icon = FluentRibbonIconKind.CodeBraces, enabled = codeEnabled, onClick = { onQuickGenerateCode("PYTHON") })
                            RibbonPillButton("SQL DDL", icon = FluentRibbonIconKind.SqlDatabase, enabled = codeEnabled, onClick = { onQuickGenerateCode("SQL_DDL") })
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_reverse_engineer"),
                                icon = FluentRibbonIconKind.ReverseImport,
                                enabled = codeEnabled,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.CodeEngineering) },
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_transform_mda"),
                                icon = FluentRibbonIconKind.SqlDatabase,
                                highlighted = canTransformToPhysicalErd,
                                enabled = availability.canTransformToPhysicalErd,
                                onClick = onTransformMdaClick,
                            )
                        }

                        RibbonTab.Publish -> {
                            RibbonPrimaryButton(
                                label = str("ribbon_export_diagram_png"),
                                icon = FluentRibbonIconKind.ExportPng,
                                enabled = availability.canExportDiagram,
                                onClick = onExportPngClick,
                            )
                            RibbonPrimaryButton(
                                label = str("ribbon_export_diagram_svg"),
                                icon = FluentRibbonIconKind.ExportSvg,
                                enabled = availability.canExportDiagram,
                                onClick = onExportSvgClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_interchange_xmi"),
                                icon = FluentRibbonIconKind.CodeBraces,
                                enabled = availability.canOpenInterchange,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Interchange) },
                            )
                            RibbonPillButton(
                                label = str("ribbon_generate_report"),
                                icon = FluentRibbonIconKind.DocReport,
                                enabled = availability.canGenerateReport,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Documentation) },
                            )
                        }

                        RibbonTab.Simulate -> {
                            RibbonPrimaryButton(
                                label = str("ribbon_bpsim_simulator"),
                                icon = FluentRibbonIconKind.SimulatePlay,
                                enabled = availability.canOpenSimulation,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Simulation) },
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_new_activity_diag"),
                                icon = FluentRibbonIconKind.AddDiagram,
                                enabled = availability.canCreateDiagram,
                                onClick = { onCreateDiagramOfType("Activity") },
                            )
                            RibbonPillButton(
                                label = str("ribbon_new_state_machine"),
                                icon = FluentRibbonIconKind.AddDiagram,
                                enabled = availability.canCreateDiagram,
                                onClick = { onCreateDiagramOfType("Statechart") },
                            )
                        }

                        RibbonTab.Specialize -> {
                            RibbonPrimaryButton(
                                label = str("ribbon_mdg_technologies"),
                                icon = FluentRibbonIconKind.MdgCube,
                                enabled = availability.canOpenMdgTechnologies,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.MdgProfiles) },
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_interchange_xmi"),
                                icon = FluentRibbonIconKind.CodeBraces,
                                enabled = availability.canOpenInterchange,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Interchange) },
                            )
                            RibbonPillButton(
                                label = str("ribbon_ea_scripts"),
                                icon = FluentRibbonIconKind.ScriptTerminal,
                                enabled = availability.canOpenScripting,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Scripting) },
                            )
                        }

                        RibbonTab.Construct -> {
                            RibbonPrimaryButton(
                                label = str("ribbon_spec_manager"),
                                icon = FluentRibbonIconKind.SpecDoc,
                                enabled = availability.canOpenSpecificationManager,
                                onClick = onOpenSpecificationManager,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_req_diagram"),
                                icon = FluentRibbonIconKind.AddDiagram,
                                enabled = availability.canCreateDiagram,
                                onClick = { onCreateDiagramOfType("Requirements") },
                            )
                            RibbonPillButton(
                                label = str("ribbon_use_case_diagram"),
                                icon = FluentRibbonIconKind.AddDiagram,
                                enabled = availability.canCreateDiagram,
                                onClick = { onCreateDiagramOfType("Use Case") },
                            )
                            RibbonPillButton(
                                label = str("ribbon_rel_matrix"),
                                icon = FluentRibbonIconKind.MatrixGrid,
                                enabled = availability.canOpenRelationshipMatrix,
                                onClick = onNavigateMatrixClick,
                            )
                        }

                        RibbonTab.Execute -> {
                            RibbonPrimaryButton(
                                label = str("ribbon_script_console"),
                                icon = FluentRibbonIconKind.ScriptTerminal,
                                enabled = availability.canOpenScripting,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Scripting) },
                            )
                            RibbonPillButton(
                                label = str("ribbon_sql_query"),
                                icon = FluentRibbonIconKind.SqlDatabase,
                                enabled = availability.canSearchModel,
                                onClick = onNavigateSqlClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = if (stressTestActive) {
                                    str("ribbon_benchmark_on")
                                } else {
                                    str("ribbon_benchmark_off")
                                },
                                icon = FluentRibbonIconKind.BenchmarkGauge,
                                highlighted = availability.canRunBenchmark && stressTestActive,
                                enabled = availability.canRunBenchmark,
                                onClick = onToggleStressClick,
                            )
                        }

                        RibbonTab.Configure -> {
                            RibbonPrimaryButton(
                                label = str("ribbon_settings_full"),
                                icon = FluentRibbonIconKind.SettingsGear,
                                enabled = availability.canOpenSettings,
                                onClick = onOpenSettingsClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_save_ark"),
                                icon = FluentRibbonIconKind.FloppySave,
                                enabled = availability.canSaveProject,
                                onClick = onSaveDirectArkClick,
                            )
                            RibbonPillButton(
                                label = str("menu_save_copy_ark"),
                                icon = FluentRibbonIconKind.SaveCopy,
                                enabled = availability.canSaveProject,
                                onClick = onSaveArkClick,
                            )
                            ToolbarVerticalDivider()
                            RibbonPillButton(
                                label = str("ribbon_baselines_locks"),
                                icon = FluentRibbonIconKind.ShieldBaseline,
                                enabled = availability.canOpenBaselines,
                                onClick = { onOpenEngineeringSubTab(EngineeringSubTab.Baselines) },
                            )
                            RibbonPillButton(
                                label = str("ribbon_reset_zoom"),
                                icon = FluentRibbonIconKind.ZoomReset,
                                enabled = availability.canResetZoom,
                                onClick = onResetZoomClick,
                            )
                            RibbonPillButton(
                                label = str("ribbon_toggle_language"),
                                icon = FluentRibbonIconKind.GlobeLanguage,
                                enabled = availability.canToggleLanguage,
                                onClick = onToggleLanguage,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ArkivColors.PaneBorder),
                )
            }
        }
    }
}

@Composable
private fun ColorDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    palette: List<Pair<String, Int>>,
    onPick: (Int) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        palette.forEach { (name, rgb) ->
            DropdownMenuItem(
                text = { ColorMenuRow(name, rgb) },
                onClick = {
                    onDismiss()
                    onPick(rgb)
                },
            )
        }
    }
}

@Composable
private fun ColorMenuRow(name: String, rgb: Int) {
    val swatch = if (rgb < 0) Color.White else Color(0xFF000000 or (rgb.toLong() and 0x00FFFFFFL))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(swatch)
                .border(1.dp, Color(0xFF64748B), RoundedCornerShape(3.dp)),
        )
        Text(name, fontSize = 12.sp)
    }
}

@Composable
private fun RibbonPrimaryButton(
    label: String,
    icon: FluentRibbonIconKind? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bgColor = if (enabled) ArkivColors.AccentBlue else Color(0xFFE2E8F0)
    val fgColor = if (enabled) Color.White else Color(0xFF94A3B8)
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (!enabled) Modifier.border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                else Modifier,
            )
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            FluentRibbonIcon(kind = icon, tint = fgColor, modifier = Modifier.size(13.5.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
        )
    }
}

@Composable
private fun RibbonColorSwatchButton(
    label: String,
    swatch: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = if (enabled) ArkivColors.PaneBorder else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(4.dp),
            )
            .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (enabled) swatch else swatch.copy(alpha = 0.35f))
                .border(
                    width = 1.dp,
                    color = if (enabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
                    shape = RoundedCornerShape(2.dp),
                ),
        )
        Text(
            label,
            fontSize = 11.5.sp,
            color = if (enabled) ArkivColors.TextPrimary else Color(0xFF94A3B8),
        )
        ChevronDownIcon(
            tint = if (enabled) Color(0xFF64748B) else Color(0xFFCBD5E1),
            modifier = Modifier.size(8.dp),
        )
    }
}

private enum class GlyphKind {
    AlignLeft,
    AlignCenterH,
    AlignRight,
    AlignTop,
    AlignMiddleV,
    DistributeH,
    DistributeV,
}

@Composable
private fun AlignmentGlyphButton(
    tooltip: String,
    kind: GlyphKind,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = if (enabled) ArkivColors.PaneBorder else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(4.dp),
            )
            .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val w = size.width
                val h = size.height
                val c = if (enabled) Color(0xFF334155) else Color(0xFFCBD5E1)
                val accent = if (enabled) ArkivColors.AccentBlue else Color(0xFF94A3B8)
                when (kind) {
                    GlyphKind.AlignLeft -> {
                        drawLine(accent, Offset(1.5f, 1f), Offset(1.5f, h - 1f), 1.6f)
                        drawRect(c, Offset(3.5f, 2.5f), Size(w * 0.68f, 3.5f))
                        drawRect(c, Offset(3.5f, 8f), Size(w * 0.45f, 3.5f))
                    }
                    GlyphKind.AlignCenterH -> {
                        drawLine(accent, Offset(w * 0.5f, 1f), Offset(w * 0.5f, h - 1f), 1.4f)
                        drawRect(c, Offset(w * 0.15f, 2.5f), Size(w * 0.7f, 3.5f))
                        drawRect(c, Offset(w * 0.28f, 8f), Size(w * 0.44f, 3.5f))
                    }
                    GlyphKind.AlignRight -> {
                        drawLine(accent, Offset(w - 1.5f, 1f), Offset(w - 1.5f, h - 1f), 1.6f)
                        drawRect(c, Offset(w * 0.2f, 2.5f), Size(w * 0.65f, 3.5f))
                        drawRect(c, Offset(w * 0.42f, 8f), Size(w * 0.43f, 3.5f))
                    }
                    GlyphKind.AlignTop -> {
                        drawLine(accent, Offset(1f, 1.5f), Offset(w - 1f, 1.5f), 1.6f)
                        drawRect(c, Offset(2.5f, 3.5f), Size(3.5f, h * 0.65f))
                        drawRect(c, Offset(8f, 3.5f), Size(3.5f, h * 0.42f))
                    }
                    GlyphKind.AlignMiddleV -> {
                        drawLine(accent, Offset(1f, h * 0.5f), Offset(w - 1f, h * 0.5f), 1.4f)
                        drawRect(c, Offset(2.5f, h * 0.16f), Size(3.5f, h * 0.68f))
                        drawRect(c, Offset(8f, h * 0.28f), Size(3.5f, h * 0.44f))
                    }
                    GlyphKind.DistributeH -> {
                        drawLine(accent, Offset(1f, 1f), Offset(1f, h - 1f), 1.3f)
                        drawLine(accent, Offset(w - 1f, 1f), Offset(w - 1f, h - 1f), 1.3f)
                        drawRect(c, Offset(3.5f, 3f), Size(2.5f, h - 6f))
                        drawRect(c, Offset(w - 6f, 3f), Size(2.5f, h - 6f))
                    }
                    GlyphKind.DistributeV -> {
                        drawLine(accent, Offset(1f, 1f), Offset(w - 1f, 1f), 1.3f)
                        drawLine(accent, Offset(1f, h - 1f), Offset(w - 1f, h - 1f), 1.3f)
                        drawRect(c, Offset(3f, 3.5f), Size(w - 6f, 2.5f))
                        drawRect(c, Offset(3f, h - 6f), Size(w - 6f, 2.5f))
                    }
                }
            }
            Text(
                tooltip,
                fontSize = 10.5.sp,
                color = if (enabled) ArkivColors.TextSecondary else Color(0xFF94A3B8),
            )
        }
    }
}

@Composable
private fun RibbonIconButton(
    icon: FluentRibbonIconKind,
    tint: Color = Color(0xFF334155),
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = if (enabled) ArkivColors.PaneBorder else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(4.dp),
            )
            .background(if (enabled) ArkivColors.SurfaceSubtle else Color(0xFFF1F5F9))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FluentRibbonIcon(
            kind = icon,
            tint = if (enabled) tint else Color(0xFFCBD5E1),
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun RibbonPillButton(
    label: String,
    icon: FluentRibbonIconKind? = null,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val activeHighlight = enabled && highlighted
    val contentColor = when {
        !enabled -> Color(0xFF94A3B8)
        activeHighlight -> ArkivColors.AccentBlue
        else -> ArkivColors.TextPrimary
    }
    val iconColor = when {
        !enabled -> Color(0xFFCBD5E1)
        activeHighlight -> ArkivColors.AccentBlue
        else -> Color(0xFF334155)
    }
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = when {
                    !enabled -> Color(0xFFE2E8F0)
                    activeHighlight -> ArkivColors.AccentBlue
                    else -> ArkivColors.PaneBorder
                },
                shape = RoundedCornerShape(4.dp),
            )
            .background(
                when {
                    !enabled -> Color(0xFFF1F5F9)
                    activeHighlight -> ArkivColors.SelectionBlueSubtle
                    else -> ArkivColors.SurfaceSubtle
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            FluentRibbonIcon(kind = icon, tint = iconColor, modifier = Modifier.size(13.5.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (activeHighlight) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
        )
    }
}

@Composable
private fun ToolbarVerticalDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .width(1.dp)
            .height(18.dp)
            .background(ArkivColors.ToolbarDivider),
    )
}

