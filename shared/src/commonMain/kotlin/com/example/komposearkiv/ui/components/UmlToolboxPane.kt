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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.toolbox.ToolboxCategory
import com.example.komposearkiv.diagram.toolbox.ToolboxEntry
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.theme.ArkivColors

@Composable
fun UmlToolboxPane(
    diagramType: String,
    categories: List<ToolboxCategory>,
    activeTool: ToolboxEntry?,
    marqueeSelectMode: Boolean = false,
    onSelectTool: (ToolboxEntry?) -> Unit,
    onToggleMarqueeMode: (Boolean) -> Unit = {},
    onStartNodeDrag: (ToolboxEntry.NodeTool, Offset) -> Unit = { _, _ -> },
    onUpdateDrag: (Offset) -> Unit = {},
    onEndDrag: (Offset) -> Unit = {},
    onCancelDrag: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    Surface(
        modifier = modifier
            .width(232.dp)
            .fillMaxHeight(),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = str("toolbox_pane_title"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(ArkivColors.SelectionBlueSubtle)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = UmlTerminology.diagramTypeShortBadge(diagramType, lang),
                        fontSize = 10.sp,
                        color = ArkivColors.AccentBlue,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            HorizontalDivider(color = ArkivColors.PaneBorder, thickness = 1.dp)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                item(key = "tool_pointer") {
                    val isPointer = activeTool == null && !marqueeSelectMode
                    ToolboxRowItem(
                        title = str("toolbox_pointer_title"),
                        subtitle = str("toolbox_pointer_subtitle"),
                        iconKind = ToolboxIconKind.Pointer,
                        selected = isPointer,
                        onClick = {
                            onToggleMarqueeMode(false)
                            onSelectTool(null)
                        },
                    )
                }

                item(key = "tool_marquee") {
                    ToolboxRowItem(
                        title = str("toolbox_marquee_title"),
                        subtitle = str("toolbox_marquee_subtitle"),
                        iconKind = ToolboxIconKind.MarqueeBox,
                        selected = marqueeSelectMode,
                        onClick = {
                            onSelectTool(null)
                            onToggleMarqueeMode(!marqueeSelectMode)
                        },
                    )
                }

                categories.forEach { category ->
                    item(key = "cat_${category.title}") {
                        Text(
                            text = category.title.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArkivColors.TextSubtle,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(category.items, key = { it.id }) { entry ->
                        val selected = activeTool?.id == entry.id
                        val nodeEntry = entry as? ToolboxEntry.NodeTool
                        ToolboxRowItem(
                            title = entry.label,
                            subtitle = if (nodeEntry != null) {
                                "${lang.str("toolbox_drag_or_click")} • ${entry.description}"
                            } else {
                                entry.description
                            },
                            iconKind = resolveToolboxIconKind(entry),
                            selected = selected,
                            draggableNode = nodeEntry,
                            onClick = {
                                onToggleMarqueeMode(false)
                                onSelectTool(if (selected) null else entry)
                            },
                            onStartNodeDrag = { tool, winPos ->
                                onToggleMarqueeMode(false)
                                onStartNodeDrag(tool, winPos)
                            },
                            onUpdateDrag = onUpdateDrag,
                            onEndDrag = onEndDrag,
                            onCancelDrag = onCancelDrag,
                        )
                    }
                }
            }
        }
    }
}

private enum class ToolboxIconKind {
    Pointer,
    MarqueeBox,
    Boundary,
    Actor,
    UseCase,
    ClassBox,
    InterfaceBox,
    Lifeline,
    Fragment,
    Table,
    Database,
    Component,
    Lollipop,
    Port,
    NodeCube,
    Artifact,
    Swimlane,
    InitialDot,
    FinalBullseye,
    ActionState,
    DecisionDiamond,
    ForkBar,
    Signal,
    Requirement,
    PackageFolder,
    NoteSheet,
    LinkSolid,
    LinkDashed,
    LinkInherit,
    LinkDiamond,
    LinkCrowsFoot,
    ChenEntityBox,
    ChenDiamond,
    ChenSpecialization,
    ChenAttrHollow,
    ChenAttrFilled,
    ChenAttrStem,
    ChenSpecBranch,
    ChenParticipationLink,
}

private fun resolveToolboxIconKind(entry: ToolboxEntry): ToolboxIconKind =
    when (entry) {
        is ToolboxEntry.NodeTool -> when (entry.objectType) {
            "ChenEntity" -> ToolboxIconKind.ChenEntityBox
            "ChenRelationship" -> ToolboxIconKind.ChenDiamond
            "ChenSpecialization" -> ToolboxIconKind.ChenSpecialization
            "ChenAttribute" -> if (entry.stereotype.equals("FK", ignoreCase = true)) {
                ToolboxIconKind.ChenAttrFilled
            } else {
                ToolboxIconKind.ChenAttrHollow
            }
            "Boundary" -> ToolboxIconKind.Boundary
            "Actor" -> ToolboxIconKind.Actor
            "UseCase" -> ToolboxIconKind.UseCase
            "Interface" -> ToolboxIconKind.InterfaceBox
            "Lifeline" -> ToolboxIconKind.Lifeline
            "Fragment" -> ToolboxIconKind.Fragment
            "Table" -> ToolboxIconKind.Table
            "Database" -> ToolboxIconKind.Database
            "Component" -> ToolboxIconKind.Component
            "ProvidedInterface", "RequiredInterface" -> ToolboxIconKind.Lollipop
            "Port" -> ToolboxIconKind.Port
            "Node", "Device" -> ToolboxIconKind.NodeCube
            "Artifact" -> ToolboxIconKind.Artifact
            "Swimlane" -> ToolboxIconKind.Swimlane
            "InitialState", "StateNode" -> ToolboxIconKind.InitialDot
            "FinalState", "FlowFinal" -> ToolboxIconKind.FinalBullseye
            "Action", "Activity", "State" -> ToolboxIconKind.ActionState
            "Decision" -> ToolboxIconKind.DecisionDiamond
            "ForkJoin" -> ToolboxIconKind.ForkBar
            "SignalSend", "SignalReceive" -> ToolboxIconKind.Signal
            "Requirement" -> ToolboxIconKind.Requirement
            "Package" -> ToolboxIconKind.PackageFolder
            "Note" -> ToolboxIconKind.NoteSheet
            else -> ToolboxIconKind.ClassBox
        }

        is ToolboxEntry.ConnectorTool -> when (entry.connectorType) {
            "Include", "Extend", "Dependency", "ReturnMessage", "Abstraction", "Deployment", "NoteLink" ->
                ToolboxIconKind.LinkDashed
            "Generalization", "Realisation" -> ToolboxIconKind.LinkInherit
            "Aggregation", "Composition" -> ToolboxIconKind.LinkDiamond
            "EROneToMany", "EROneToOne", "ERManyToMany" -> ToolboxIconKind.LinkCrowsFoot
            "ChenLink" -> ToolboxIconKind.ChenParticipationLink
            "ChenAttrLink" -> ToolboxIconKind.ChenAttrStem
            "ChenSpecLink" -> ToolboxIconKind.ChenSpecBranch
            else -> ToolboxIconKind.LinkSolid
        }
    }

@Composable
private fun ToolboxRowItem(
    title: String,
    subtitle: String,
    iconKind: ToolboxIconKind,
    selected: Boolean,
    draggableNode: ToolboxEntry.NodeTool? = null,
    onClick: () -> Unit,
    onStartNodeDrag: (ToolboxEntry.NodeTool, Offset) -> Unit = { _, _ -> },
    onUpdateDrag: (Offset) -> Unit = {},
    onEndDrag: (Offset) -> Unit = {},
    onCancelDrag: () -> Unit = {},
) {
    val interactionModifier = if (draggableNode != null) {
        Modifier.draggableToCanvas(
            key = draggableNode.id,
            payloadProvider = { CanvasDragPayload.ToolboxNode(draggableNode) },
            onClick = onClick,
            onStartDrag = { _, winPos -> onStartNodeDrag(draggableNode, winPos) },
            onUpdateDrag = onUpdateDrag,
            onEndDrag = onEndDrag,
            onCancelDrag = onCancelDrag,
        )
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) ArkivColors.SelectionBlueSubtle else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) ArkivColors.AccentBlue else Color.Transparent,
                shape = RoundedCornerShape(5.dp),
            )
            .then(interactionModifier)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (selected) ArkivColors.AccentBlue else Color(0xFFEFF4FA)),
            contentAlignment = Alignment.Center,
        ) {
            ToolboxEntryGlyph(
                kind = iconKind,
                tint = if (selected) Color.White else ArkivColors.TitleBlue,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = ArkivColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = ArkivColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (draggableNode != null) {
            Text(
                text = "⋮⋮",
                fontSize = 10.sp,
                color = if (selected) ArkivColors.AccentBlue else ArkivColors.TextSubtle,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun ToolboxEntryGlyph(
    kind: ToolboxIconKind,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        val dash = Stroke(width = sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.16f, w * 0.12f), 0f))

        when (kind) {
            ToolboxIconKind.Pointer -> {
                val p = Path().apply {
                    moveTo(w * 0.25f, h * 0.12f)
                    lineTo(w * 0.25f, h * 0.80f)
                    lineTo(w * 0.46f, h * 0.62f)
                    lineTo(w * 0.62f, h * 0.88f)
                    lineTo(w * 0.74f, h * 0.82f)
                    lineTo(w * 0.58f, h * 0.56f)
                    lineTo(w * 0.82f, h * 0.56f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            ToolboxIconKind.MarqueeBox -> {
                drawRect(tint, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.64f), style = dash)
            }

            ToolboxIconKind.Boundary -> {
                drawRect(tint, Offset(w * 0.10f, h * 0.14f), Size(w * 0.80f, h * 0.72f), style = stroke)
                drawLine(tint, Offset(w * 0.10f, h * 0.34f), Offset(w * 0.90f, h * 0.34f), strokeWidth = sw * 0.85f)
            }

            ToolboxIconKind.Actor -> {
                drawCircle(tint, radius = w * 0.15f, center = Offset(w * 0.5f, h * 0.24f), style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.39f), Offset(w * 0.5f, h * 0.68f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.24f, h * 0.48f), Offset(w * 0.76f, h * 0.48f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.28f, h * 0.90f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.72f, h * 0.90f), strokeWidth = sw)
            }

            ToolboxIconKind.UseCase -> {
                drawOval(tint, Offset(w * 0.08f, h * 0.24f), Size(w * 0.84f, h * 0.52f), style = stroke)
            }

            ToolboxIconKind.ClassBox -> {
                drawRect(tint, Offset(w * 0.12f, h * 0.14f), Size(w * 0.76f, h * 0.72f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.38f), Offset(w * 0.88f, h * 0.38f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.12f, h * 0.62f), Offset(w * 0.88f, h * 0.62f), strokeWidth = sw * 0.8f)
            }

            ToolboxIconKind.InterfaceBox -> {
                drawRect(tint, Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.64f), style = stroke)
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.36f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.54f), Offset(w * 0.88f, h * 0.54f), strokeWidth = sw * 0.85f)
            }

            ToolboxIconKind.Lifeline -> {
                drawRect(tint, Offset(w * 0.18f, h * 0.10f), Size(w * 0.64f, h * 0.26f), style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.92f), strokeWidth = sw, pathEffect = dash.pathEffect)
            }

            ToolboxIconKind.Fragment -> {
                drawRect(tint, Offset(w * 0.10f, h * 0.16f), Size(w * 0.80f, h * 0.68f), style = stroke)
                drawLine(tint, Offset(w * 0.10f, h * 0.38f), Offset(w * 0.42f, h * 0.38f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.42f, h * 0.38f), Offset(w * 0.50f, h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.16f), strokeWidth = sw)
            }

            ToolboxIconKind.Table -> {
                drawRect(tint, Offset(w * 0.10f, h * 0.14f), Size(w * 0.80f, h * 0.72f), style = stroke)
                drawLine(tint, Offset(w * 0.10f, h * 0.36f), Offset(w * 0.90f, h * 0.36f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.38f, h * 0.36f), Offset(w * 0.38f, h * 0.86f), strokeWidth = sw * 0.8f)
            }

            ToolboxIconKind.Database -> {
                drawOval(tint, Offset(w * 0.16f, h * 0.12f), Size(w * 0.68f, h * 0.22f), style = stroke)
                drawLine(tint, Offset(w * 0.16f, h * 0.23f), Offset(w * 0.16f, h * 0.75f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.84f, h * 0.23f), Offset(w * 0.84f, h * 0.75f), strokeWidth = sw)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.16f, h * 0.64f), Size(w * 0.68f, h * 0.22f), style = stroke)
            }

            ToolboxIconKind.Component -> {
                drawRect(tint, Offset(w * 0.20f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = stroke)
                drawRect(tint, Offset(w * 0.10f, h * 0.30f), Size(w * 0.20f, h * 0.14f), style = stroke)
                drawRect(tint, Offset(w * 0.10f, h * 0.54f), Size(w * 0.20f, h * 0.14f), style = stroke)
            }

            ToolboxIconKind.Lollipop -> {
                drawLine(tint, Offset(w * 0.12f, h * 0.5f), Offset(w * 0.52f, h * 0.5f), strokeWidth = sw)
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.70f, h * 0.5f), style = stroke)
            }

            ToolboxIconKind.Port -> {
                drawRect(tint, Offset(w * 0.26f, h * 0.26f), Size(w * 0.48f, h * 0.48f), style = stroke)
            }

            ToolboxIconKind.NodeCube -> {
                drawRect(tint, Offset(w * 0.12f, h * 0.30f), Size(w * 0.62f, h * 0.56f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.30f), Offset(w * 0.28f, h * 0.14f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.28f, h * 0.14f), Offset(w * 0.88f, h * 0.14f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.88f, h * 0.14f), Offset(w * 0.88f, h * 0.70f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.74f, h * 0.30f), Offset(w * 0.88f, h * 0.14f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.74f, h * 0.86f), Offset(w * 0.88f, h * 0.70f), strokeWidth = sw)
            }

            ToolboxIconKind.Artifact -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.12f)
                    lineTo(w * 0.64f, h * 0.12f)
                    lineTo(w * 0.82f, h * 0.30f)
                    lineTo(w * 0.82f, h * 0.88f)
                    lineTo(w * 0.20f, h * 0.88f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            ToolboxIconKind.Swimlane -> {
                drawRect(tint, Offset(w * 0.12f, h * 0.10f), Size(w * 0.76f, h * 0.80f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.28f), Offset(w * 0.88f, h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.90f), strokeWidth = sw * 0.85f)
            }

            ToolboxIconKind.InitialDot -> {
                drawCircle(tint, radius = w * 0.26f, center = Offset(w * 0.5f, h * 0.5f))
            }

            ToolboxIconKind.FinalBullseye -> {
                drawCircle(tint, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.5f))
            }

            ToolboxIconKind.ActionState -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.24f),
                    size = Size(w * 0.80f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                    style = stroke,
                )
            }

            ToolboxIconKind.DecisionDiamond -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.88f)
                    lineTo(w * 0.14f, h * 0.5f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            ToolboxIconKind.ForkBar -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.40f),
                    size = Size(w * 0.80f, h * 0.20f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }

            ToolboxIconKind.Signal -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.24f)
                    lineTo(w * 0.68f, h * 0.24f)
                    lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.68f, h * 0.76f)
                    lineTo(w * 0.12f, h * 0.76f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            ToolboxIconKind.Requirement -> {
                drawRect(tint, Offset(w * 0.10f, h * 0.18f), Size(w * 0.80f, h * 0.64f), style = stroke)
                drawLine(tint, Offset(w * 0.24f, h * 0.18f), Offset(w * 0.24f, h * 0.82f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.36f, h * 0.42f), Offset(w * 0.76f, h * 0.42f), strokeWidth = sw * 0.8f)
                drawLine(tint, Offset(w * 0.36f, h * 0.62f), Offset(w * 0.68f, h * 0.62f), strokeWidth = sw * 0.8f)
            }

            ToolboxIconKind.PackageFolder -> {
                drawRect(tint, Offset(w * 0.12f, h * 0.14f), Size(w * 0.34f, h * 0.16f), style = stroke)
                drawRect(tint, Offset(w * 0.12f, h * 0.30f), Size(w * 0.76f, h * 0.54f), style = stroke)
            }

            ToolboxIconKind.NoteSheet -> {
                val p = Path().apply {
                    moveTo(w * 0.16f, h * 0.14f)
                    lineTo(w * 0.66f, h * 0.14f)
                    lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.84f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.86f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            ToolboxIconKind.LinkSolid -> {
                drawLine(tint, Offset(w * 0.12f, h * 0.76f), Offset(w * 0.86f, h * 0.24f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.86f, h * 0.24f), Offset(w * 0.60f, h * 0.24f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.86f, h * 0.24f), Offset(w * 0.82f, h * 0.50f), strokeWidth = sw)
            }

            ToolboxIconKind.LinkDashed -> {
                drawLine(tint, Offset(w * 0.12f, h * 0.76f), Offset(w * 0.86f, h * 0.24f), strokeWidth = sw, pathEffect = dash.pathEffect)
                drawLine(tint, Offset(w * 0.86f, h * 0.24f), Offset(w * 0.60f, h * 0.24f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.86f, h * 0.24f), Offset(w * 0.82f, h * 0.50f), strokeWidth = sw)
            }

            ToolboxIconKind.LinkInherit -> {
                drawLine(tint, Offset(w * 0.12f, h * 0.78f), Offset(w * 0.64f, h * 0.40f), strokeWidth = sw)
                val tri = Path().apply {
                    moveTo(w * 0.88f, h * 0.22f)
                    lineTo(w * 0.56f, h * 0.26f)
                    lineTo(w * 0.74f, h * 0.52f)
                    close()
                }
                drawPath(tri, tint, style = stroke)
            }

            ToolboxIconKind.LinkDiamond -> {
                val d = Path().apply {
                    moveTo(w * 0.12f, h * 0.72f)
                    lineTo(w * 0.26f, h * 0.56f)
                    lineTo(w * 0.40f, h * 0.72f)
                    lineTo(w * 0.26f, h * 0.86f)
                    close()
                }
                drawPath(d, tint, style = stroke)
                drawLine(tint, Offset(w * 0.36f, h * 0.60f), Offset(w * 0.86f, h * 0.22f), strokeWidth = sw)
            }

            ToolboxIconKind.LinkCrowsFoot -> {
                drawLine(tint, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.66f, h * 0.50f), Offset(w * 0.88f, h * 0.28f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.66f, h * 0.50f), Offset(w * 0.88f, h * 0.72f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.24f, h * 0.34f), Offset(w * 0.24f, h * 0.66f), strokeWidth = sw)
            }

            ToolboxIconKind.ChenEntityBox -> {
                drawRect(tint, Offset(w * 0.10f, h * 0.24f), Size(w * 0.80f, h * 0.52f), style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.50f), Offset(w * 0.72f, h * 0.50f), strokeWidth = sw * 0.85f)
            }

            ToolboxIconKind.ChenDiamond -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.90f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.10f, h * 0.50f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            ToolboxIconKind.ChenAttrHollow -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.52f, h * 0.48f), strokeWidth = sw)
                drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.66f, h * 0.34f), style = stroke)
            }

            ToolboxIconKind.ChenAttrFilled -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.52f, h * 0.48f), strokeWidth = sw)
                drawCircle(tint, radius = w * 0.19f, center = Offset(w * 0.66f, h * 0.34f))
            }

            ToolboxIconKind.ChenAttrStem -> {
                drawLine(tint, Offset(w * 0.14f, h * 0.78f), Offset(w * 0.58f, h * 0.40f), strokeWidth = sw)
                drawCircle(tint, radius = w * 0.15f, center = Offset(w * 0.72f, h * 0.28f), style = stroke)
            }

            ToolboxIconKind.ChenSpecialization -> {
                val tri = Path().apply {
                    moveTo(w * 0.10f, h * 0.22f)
                    lineTo(w * 0.66f, h * 0.22f)
                    lineTo(w * 0.38f, h * 0.64f)
                    close()
                }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, Offset(w * 0.56f, h * 0.37f), Offset(w * 0.75f, h * 0.37f), strokeWidth = sw * 0.9f)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.86f, h * 0.37f), style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.50f), Offset(w * 0.12f, h * 0.88f), strokeWidth = sw * 0.85f)
                drawLine(tint, Offset(w * 0.48f, h * 0.50f), Offset(w * 0.64f, h * 0.88f), strokeWidth = sw * 0.85f)
                drawArc(
                    color = tint,
                    startAngle = 25f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.42f),
                    size = Size(w * 0.44f, h * 0.36f),
                    style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round),
                )
            }

            ToolboxIconKind.ChenSpecBranch -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.44f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.18f, h * 0.86f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.82f, h * 0.86f), strokeWidth = sw)
                drawArc(
                    color = tint,
                    startAngle = 28f,
                    sweepAngle = 124f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.34f),
                    size = Size(w * 0.52f, h * 0.40f),
                    style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round),
                )
            }

            ToolboxIconKind.ChenParticipationLink -> {
                val d = Path().apply {
                    moveTo(w * 0.22f, h * 0.32f)
                    lineTo(w * 0.38f, h * 0.50f)
                    lineTo(w * 0.22f, h * 0.68f)
                    lineTo(w * 0.06f, h * 0.50f)
                    close()
                }
                drawPath(d, tint, style = stroke)
                drawLine(tint, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.72f, h * 0.50f), strokeWidth = sw)
                drawRect(tint, Offset(w * 0.72f, h * 0.32f), Size(w * 0.22f, h * 0.36f), style = stroke)
            }
        }
    }
}
