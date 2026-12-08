package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.core.data.ArkProjectSummary
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.ArkivStartHeroLogo
import com.example.komposearkiv.ui.icons.ChevronDownIcon
import com.example.komposearkiv.ui.icons.PinnedFilledIcon
import com.example.komposearkiv.ui.icons.StartCardHeaderIcon
import com.example.komposearkiv.ui.icons.StartCardIconKind

/**
 * Enterprise Architect Fluent Design Start Page matching `docs/stitch_fluent_modern_ui_redesign/`.
 * Shown as the sole initial tab on startup for creating/opening `.ark` repositories and launching
 * native UML & Software Engineering diagrams.
 */
@Composable
fun FluentStartPagePane(
    hasActiveProject: Boolean,
    activeProjectPath: String,
    activeProjectLabel: String,
    availableProjects: List<ArkProjectSummary>,
    pinnedPaths: Set<String>,
    existingDiagrams: List<EaDiagram>,
    onOpenFilePicker: () -> Unit,
    onOpenSampleReference: () -> Unit,
    onSaveProjectCopy: () -> Unit,
    onOpenProjectPath: (String) -> Unit,
    onTogglePinProject: (String) -> Unit,
    onOpenNewProjectModal: () -> Unit,
    onOpenDiagramLauncher: (initialDiagramType: String) -> Unit,
    onToggleBrowserPane: () -> Unit,
    onOpenExistingDiagram: (EaDiagram) -> Unit,
    onOpenSpecification: () -> Unit,
    onOpenMatrix: () -> Unit,
    onOpenSqlSearch: () -> Unit,
    onOpenCodeWorkbench: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    var showPortalMenu by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFEEF2F6))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 28.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWideFourCol = maxWidth >= 1040.dp

        Column(
            modifier = Modifier
                .widthIn(max = 1200.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // 1. Hero Header matching Stitch Start Page
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArkivStartHeroLogo(modifier = Modifier.size(42.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Kompose-Arkiv",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (hasActiveProject) Color(0xFFDCFCE7) else Color(0xFFE2E8F0))
                                    .padding(horizontal = 9.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = if (hasActiveProject) {
                                        str("start_active_badge", activeProjectLabel)
                                    } else {
                                        str("no_current_project")
                                    },
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasActiveProject) Color(0xFF15803D) else Color(0xFF475569),
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = str("start_hero_subtitle"),
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroActionButton(
                            label = str("start_btn_diagram_launcher"),
                            primary = false,
                            onClick = { onOpenDiagramLauncher("Logical") },
                        )
                        HeroActionButton(
                            label = str("start_btn_new_repo"),
                            primary = true,
                            onClick = onOpenNewProjectModal,
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFCBD5E1).copy(alpha = 0.7f), thickness = 1.dp)
            }

            // 2. Fluent 4-Card Matrix (Open | New | Recent | Pinned)
            val openCard: @Composable (Modifier) -> Unit = { cardMod ->
                FluentStartCard(
                    title = str("start_open_title"),
                    subtitle = str("start_open_subtitle"),
                    iconKind = StartCardIconKind.OpenFolder,
                    accentColor = ArkivColors.AccentBlue,
                    footerText = str("start_open_footer"),
                    modifier = cardMod,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StartLinkRow(
                            label = str("start_link_local_ark"),
                            trailing = "→",
                            onClick = onOpenFilePicker,
                        )
                        StartLinkRow(
                            label = str("start_link_sample_ref"),
                            trailing = "→",
                            onClick = onOpenSampleReference,
                        )
                        StartLinkRow(
                            label = str("start_link_reverse_code"),
                            trailing = "→",
                            enabled = hasActiveProject,
                            onClick = onOpenCodeWorkbench,
                        )
                        if (hasActiveProject) {
                            StartLinkRow(
                                label = str("start_link_save_copy"),
                                trailing = "→",
                                onClick = onSaveProjectCopy,
                            )
                        }
                    }
                }
            }

            val newCard: @Composable (Modifier) -> Unit = { cardMod ->
                FluentStartCard(
                    title = str("start_new_title"),
                    subtitle = str("start_new_subtitle"),
                    iconKind = StartCardIconKind.NewPlusSquare,
                    accentColor = Color(0xFF059669),
                    footerContent = {
                        Box {
                            val portalTint = if (hasActiveProject) ArkivColors.AccentBlue else Color(0xFF94A3B8)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable(enabled = hasActiveProject) { showPortalMenu = true }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = str("start_open_portal"),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = portalTint,
                                )
                                ChevronDownIcon(tint = portalTint, modifier = Modifier.size(9.dp))
                            }
                            DropdownMenu(
                                expanded = hasActiveProject && showPortalMenu,
                                onDismissRequest = { showPortalMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(str("mode_spec_manager"), fontSize = 12.sp) },
                                    onClick = {
                                        showPortalMenu = false
                                        onOpenSpecification()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(str("start_portal_matrix"), fontSize = 12.sp) },
                                    onClick = {
                                        showPortalMenu = false
                                        onOpenMatrix()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(str("mode_sql_search"), fontSize = 12.sp) },
                                    onClick = {
                                        showPortalMenu = false
                                        onOpenSqlSearch()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(str("start_portal_code_ddl"), fontSize = 12.sp) },
                                    onClick = {
                                        showPortalMenu = false
                                        onOpenCodeWorkbench()
                                    },
                                )
                            }
                        }
                    },
                    modifier = cardMod,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Highlighted primary action matching Stitch "Create a New Project +"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFFEFF6FF))
                                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(7.dp))
                                .clickable(onClick = onOpenNewProjectModal)
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = str("start_btn_create_new_proj"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0369A1),
                                modifier = Modifier.weight(1f),
                            )
                            Text("+", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ArkivColors.AccentBlue)
                        }

                        StartLinkRow(
                            label = str("start_link_new_diagram"),
                            trailing = "↗",
                            onClick = { onOpenDiagramLauncher("Logical") },
                        )
                        StartLinkRow(
                            label = str("start_link_manage_browser"),
                            trailing = "→",
                            onClick = onToggleBrowserPane,
                        )

                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = str("start_quick_launch_header"),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8),
                        )
                        val quickTypes = listOf(
                            "Logical" to UmlTerminology.diagramTypeShortBadge("Logical", lang),
                            "Chen ER" to UmlTerminology.diagramTypeShortBadge("Chen ER", lang),
                            "Data Modeling" to str("start_quick_erd"),
                            "Sequence" to UmlTerminology.diagramTypeShortBadge("Sequence", lang),
                            "Use Case" to UmlTerminology.diagramTypeShortBadge("Use Case", lang),
                            "Activity" to UmlTerminology.diagramTypeShortBadge("Activity", lang),
                        )
                        quickTypes.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                rowItems.forEach { (dType, label) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFFF8FAFC))
                                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(5.dp))
                                            .clickable { onOpenDiagramLauncher(dType) }
                                            .padding(vertical = 5.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF334155),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val recentCard: @Composable (Modifier) -> Unit = { cardMod ->
                FluentStartCard(
                    title = str("start_recent_title"),
                    subtitle = str("start_recent_subtitle"),
                    iconKind = StartCardIconKind.RecentClock,
                    accentColor = Color(0xFF4F46E5),
                    footerText = str("start_recent_footer_count", availableProjects.size),
                    modifier = cardMod,
                ) {
                    if (availableProjects.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = str("start_recent_empty"),
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            availableProjects.take(4).forEach { proj ->
                                val isCurrent = hasActiveProject && (proj.path == activeProjectPath || "${proj.name}.ark" == activeProjectLabel)
                                val isPinned = proj.path in pinnedPaths
                                RecentRepoTile(
                                    project = proj,
                                    isCurrent = isCurrent,
                                    isPinned = isPinned,
                                    onOpen = { onOpenProjectPath(proj.path) },
                                    onTogglePin = { onTogglePinProject(proj.path) },
                                )
                            }
                        }
                    }
                }
            }

            val pinnedCard: @Composable (Modifier) -> Unit = { cardMod ->
                val pinnedProjects = availableProjects.filter { it.path in pinnedPaths }
                FluentStartCard(
                    title = str("start_pinned_title"),
                    subtitle = str("start_pinned_subtitle"),
                    iconKind = StartCardIconKind.PinnedTag,
                    accentColor = Color(0xFFD97706),
                    footerText = if (hasActiveProject && existingDiagrams.isNotEmpty()) {
                        str("start_pinned_footer_diagrams", existingDiagrams.size, activeProjectLabel)
                    } else {
                        str("start_pinned_footer_ready")
                    },
                    modifier = cardMod,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pinnedProjects.isEmpty()) {
                            // Authentic Stitch Dashed Empty State
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(142.dp)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRoundRect(
                                        color = Color(0xFFCBD5E1),
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, size.height),
                                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                        style = Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f)),
                                        ),
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFF1F5F9)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PinnedFilledIcon(
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Text(
                                        text = str("start_pinned_empty_title"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF475569),
                                    )
                                    Text(
                                        text = str("start_pinned_empty_hint"),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        color = Color(0xFF94A3B8),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        } else {
                            pinnedProjects.forEach { proj ->
                                val isCurrent = hasActiveProject && proj.path == activeProjectPath
                                RecentRepoTile(
                                    project = proj,
                                    isCurrent = isCurrent,
                                    isPinned = true,
                                    onOpen = { onOpenProjectPath(proj.path) },
                                    onTogglePin = { onTogglePinProject(proj.path) },
                                )
                            }
                        }

                        // If a project is currently loaded and has diagrams, let the user open any diagram on demand
                        if (hasActiveProject && existingDiagrams.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFFF1F5F9))
                            Text(
                                text = str("start_active_diagrams_header"),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                            )
                            existingDiagrams.take(3).forEach { diag ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color(0xFFF8FAFC))
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(5.dp))
                                        .clickable { onOpenExistingDiagram(diag) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = diagramShortCode(diag.diagramType),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ArkivColors.AccentBlue,
                                    )
                                    Text(
                                        text = diag.name,
                                        fontSize = 11.sp,
                                        color = Color(0xFF1E293B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(str("start_open_arrow"), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.AccentBlue)
                                }
                            }
                        }
                    }
                }
            }

            if (isWideFourCol) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    openCard(Modifier.weight(1f).heightIn(min = 340.dp))
                    newCard(Modifier.weight(1f).heightIn(min = 340.dp))
                    recentCard(Modifier.weight(1f).heightIn(min = 340.dp))
                    pinnedCard(Modifier.weight(1f).heightIn(min = 340.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        openCard(Modifier.weight(1f).heightIn(min = 310.dp))
                        newCard(Modifier.weight(1f).heightIn(min = 310.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        recentCard(Modifier.weight(1f).heightIn(min = 290.dp))
                        pinnedCard(Modifier.weight(1f).heightIn(min = 290.dp))
                    }
                }
            }

            // 3. Bottom Quick Resources Bar matching Stitch Footer
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(color = Color(0xFFCBD5E1).copy(alpha = 0.7f), thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = str("start_footer_canvas_engine"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF475569),
                            modifier = Modifier.clickable { onOpenDiagramLauncher("Logical") },
                        )
                        Text("•", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                        Text(
                            text = str("start_footer_export"),
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                        )
                        Text("•", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                        Text(
                            text = str("start_footer_shortcuts"),
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = str("start_footer_version"),
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                    )
                }
            }
        }
    }
}

@Composable
private fun FluentStartCard(
    title: String,
    subtitle: String,
    iconKind: StartCardIconKind,
    accentColor: Color,
    footerText: String = "",
    footerContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StartCardHeaderIcon(
                        kind = iconKind,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = title,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E293B),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B),
                )
                Spacer(Modifier.height(14.dp))
                content()
            }

            Column {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                Spacer(Modifier.height(9.dp))
                if (footerContent != null) {
                    footerContent()
                } else {
                    Text(
                        text = footerText,
                        fontSize = 10.5.sp,
                        color = Color(0xFF94A3B8),
                    )
                }
            }
        }
    }
}

@Composable
private fun StartLinkRow(
    label: String,
    trailing: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) Color(0xFF334155) else Color(0xFF94A3B8),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = trailing,
            fontSize = 12.sp,
            color = if (enabled) Color(0xFF94A3B8) else Color(0xFFCBD5E1),
        )
    }
}

@Composable
private fun RecentRepoTile(
    project: ArkProjectSummary,
    isCurrent: Boolean,
    isPinned: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isCurrent) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
            .border(
                width = 1.dp,
                color = if (isCurrent) ArkivColors.AccentBlue else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isCurrent) Color(0xFFDBEAFE) else Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "ARK",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) ArkivColors.AccentBlue else Color(0xFF475569),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E293B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = project.path,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onTogglePin),
                contentAlignment = Alignment.Center,
            ) {
                PinnedFilledIcon(
                    tint = if (isPinned) Color(0xFFD97706) else Color(0xFFCBD5E1),
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) Color(0xFF10B981) else Color(0xFF94A3B8)),
                )
                Text(
                    text = if (isCurrent) str("start_repo_active") else str("start_repo_local_kb", project.sizeKb),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isCurrent) Color(0xFF047857) else Color(0xFF64748B),
                )
            }
            Text(
                text = project.modifiedLabel,
                fontSize = 10.sp,
                color = Color(0xFF94A3B8),
            )
        }
    }
}

@Composable
private fun HeroActionButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (primary) ArkivColors.AccentBlue else Color.White)
            .border(
                width = 1.dp,
                color = if (primary) ArkivColors.AccentBlue else Color(0xFFCBD5E1),
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) Color.White else Color(0xFF334155),
        )
    }
}
