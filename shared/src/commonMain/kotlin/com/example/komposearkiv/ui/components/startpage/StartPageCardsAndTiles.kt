package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors
import com.example.komposearkiv.ui.icons.PinnedFilledIcon
import com.example.komposearkiv.ui.icons.StartCardHeaderIcon
import com.example.komposearkiv.ui.icons.StartCardIconKind

@Composable
internal fun StartPageRecentCard(
    hasActiveProject: Boolean,
    activeProjectPath: String,
    activeProjectLabel: String,
    availableProjects: List<ArkProjectSummary>,
    pinnedPaths: Set<String>,
    onOpenProjectPath: (String) -> Unit,
    onTogglePinProject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FluentStartCard(
        title = str("start_recent_title"),
        subtitle = str("start_recent_subtitle"),
        iconKind = StartCardIconKind.RecentClock,
        accentColor = Color(0xFF4F46E5),
        footerText = str("start_recent_footer_count", availableProjects.size),
        modifier = modifier,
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

@Composable
internal fun StartPagePinnedCard(
    hasActiveProject: Boolean,
    activeProjectPath: String,
    activeProjectLabel: String,
    availableProjects: List<ArkProjectSummary>,
    pinnedPaths: Set<String>,
    existingDiagrams: List<EaDiagram>,
    onOpenProjectPath: (String) -> Unit,
    onTogglePinProject: (String) -> Unit,
    onOpenExistingDiagram: (EaDiagram) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        modifier = modifier,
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

@Composable
internal fun FluentStartCard(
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
internal fun StartLinkRow(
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
internal fun RecentRepoTile(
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
internal fun HeroActionButton(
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
