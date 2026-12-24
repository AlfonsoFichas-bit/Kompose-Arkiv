package com.example.komposearkiv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIcon
import com.example.komposearkiv.ui.icons.FluentRibbonIconKind
import com.example.komposearkiv.ui.icons.SearchMagnifierIcon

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
            .testTag("arkiv_title_bar")
            .fillMaxWidth()
            .height(42.dp)
            .background(ArkivColors.MicaTitleBar)
            .passiveTitleBarDoubleClick(onDoubleClick = onMaximize)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Project & App Title (unobstructed so WindowDraggableArea drags smoothly from here too)
        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$projectName — Kompose-Arkiv",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFE2E8F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(16.dp))
        }

        // Centered Command Search Pill (Ctrl+Q) — surrounding space drags the window, input box itself blocks drag
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Box {
                val visibleHits = remember(searchHits) { searchHits.take(8) }
                Row(
                    modifier = Modifier
                        .testTag("titlebar_command_search_input")
                        .widthIn(min = 260.dp, max = 440.dp)
                        .fillMaxWidth(0.62f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (searchFocused) Color(0xFF283548) else ArkivColors.MicaInputSurface)
                        .border(
                            width = 1.dp,
                            color = if (searchFocused) ArkivColors.FluentSkyIndicator else ArkivColors.MicaInputBorder,
                            shape = RoundedCornerShape(7.dp),
                        )
                        .blockWindowDragAndFocusOnTap(searchFocusRequester)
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

/**
 * Prevents [androidx.compose.foundation.window.WindowDraggableArea] from moving the window when pressing or
 * dragging anywhere inside the Command Search input pill, while allowing child [BasicTextField] and clear button
 * interactions to run normally first on [PointerEventPass.Main].
 */
private fun Modifier.blockWindowDragAndFocusOnTap(
    searchFocusRequester: FocusRequester,
): Modifier = pointerInput(searchFocusRequester) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
        if (!down.isConsumed) {
            down.consume()
            runCatching { searchFocusRequester.requestFocus() }
        }
        do {
            val event = awaitPointerEvent(PointerEventPass.Main)
            event.changes.forEach { change ->
                if (!change.isConsumed) {
                    change.consume()
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

/**
 * Passively detects double-clicks on unobstructed title bar regions to maximize/restore the window
 * WITHOUT ever calling `consume()`, leaving every press event 100% available to `WindowDraggableArea`.
 */
private fun Modifier.passiveTitleBarDoubleClick(
    onDoubleClick: () -> Unit,
): Modifier = pointerInput(onDoubleClick) {
    var lastTapUpUptimeMs = 0L
    var lastTapDownPos = Offset.Zero
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
        val downPos = down.position
        val downUptimeMs = down.uptimeMillis
        var cancelled = false
        var upUptimeMs = downUptimeMs

        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (change.isConsumed || (change.position - downPos).getDistance() > 8f) {
                cancelled = true
            }
            if (!change.pressed) {
                upUptimeMs = change.uptimeMillis
                break
            }
        }

        val pressDurationMs = upUptimeMs - downUptimeMs
        if (!cancelled && pressDurationMs in 0L..220L) {
            val sincePrevTapMs = upUptimeMs - lastTapUpUptimeMs
            if (sincePrevTapMs in 25L..330L && (downPos - lastTapDownPos).getDistance() <= 14f) {
                lastTapUpUptimeMs = 0L
                onDoubleClick()
            } else {
                lastTapUpUptimeMs = upUptimeMs
                lastTapDownPos = downPos
            }
        } else {
            lastTapUpUptimeMs = 0L
        }
    }
}
