package com.example.komposearkiv.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.komposearkiv.model.FolderKind
import com.example.komposearkiv.model.NavRailDestination
import com.example.komposearkiv.theme.ArkivColors

@Composable
fun SearchMagnifierIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(14.dp),
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.11f
        val r = size.minDimension * 0.29f
        val c = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = stroke))
        drawLine(
            color = tint,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ChevronDownIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(10.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.66f)
            lineTo(w * 0.82f, h * 0.34f)
        }
        drawPath(
            path,
            color = tint,
            style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun ChevronRightIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(10.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.34f, h * 0.18f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.34f, h * 0.82f)
        }
        drawPath(
            path,
            color = tint,
            style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun HamburgerMenuIcon(
    tint: Color = ArkivColors.TextSecondary,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val stroke = size.height * 0.09f
        val left = size.width * 0.12f
        val right = size.width * 0.88f
        listOf(0.28f, 0.50f, 0.72f).forEach { y ->
            drawLine(
                color = tint,
                start = Offset(left, size.height * y),
                end = Offset(right, size.height * y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun NavRailVectorIcon(
    destination: NavRailDestination,
    selected: Boolean,
    modifier: Modifier = Modifier.size(18.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.085f
        val baseTint = if (selected) ArkivColors.AccentBlue else Color(0xFF525866)

        when (destination) {
            NavRailDestination.Mail -> {
                if (selected) {
                    drawRoundRect(
                        color = ArkivColors.AccentBlue,
                        topLeft = Offset(w * 0.10f, h * 0.20f),
                        size = Size(w * 0.80f, h * 0.60f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    )
                    val flap = Path().apply {
                        moveTo(w * 0.14f, h * 0.26f)
                        lineTo(w * 0.50f, h * 0.53f)
                        lineTo(w * 0.86f, h * 0.26f)
                    }
                    drawPath(
                        flap,
                        color = Color.White,
                        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                } else {
                    drawEnvelopeOutline(baseTint, stroke)
                }
            }

            NavRailDestination.Calendar -> {
                drawRoundRect(
                    color = Color(0xFF6B85A6),
                    topLeft = Offset(w * 0.14f, h * 0.20f),
                    size = Size(w * 0.72f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                    style = Stroke(width = stroke),
                )
                drawLine(
                    color = ArkivColors.AccentBlue,
                    start = Offset(w * 0.14f, h * 0.36f),
                    end = Offset(w * 0.86f, h * 0.36f),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = ArkivColors.AccentBlue,
                    start = Offset(w * 0.34f, h * 0.12f),
                    end = Offset(w * 0.34f, h * 0.24f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = ArkivColors.AccentBlue,
                    start = Offset(w * 0.66f, h * 0.12f),
                    end = Offset(w * 0.66f, h * 0.24f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                // Mini grid dots
                listOf(0.32f, 0.50f, 0.68f).forEach { x ->
                    listOf(0.52f, 0.68f).forEach { y ->
                        drawCircle(Color(0xFF4778B7), radius = w * 0.045f, center = Offset(w * x, h * y))
                    }
                }
            }

            NavRailDestination.Contacts -> {
                drawCircle(
                    color = baseTint,
                    radius = w * 0.15f,
                    center = Offset(w * 0.42f, h * 0.34f),
                    style = Stroke(width = stroke),
                )
                val arc = Path().apply {
                    moveTo(w * 0.16f, h * 0.80f)
                    cubicTo(w * 0.16f, h * 0.56f, w * 0.68f, h * 0.56f, w * 0.68f, h * 0.80f)
                }
                drawPath(arc, color = baseTint, style = Stroke(width = stroke, cap = StrokeCap.Round))
                drawCircle(
                    color = baseTint,
                    radius = w * 0.11f,
                    center = Offset(w * 0.72f, h * 0.39f),
                    style = Stroke(width = stroke * 0.9f),
                )
                val arc2 = Path().apply {
                    moveTo(w * 0.65f, h * 0.58f)
                    cubicTo(w * 0.80f, h * 0.58f, w * 0.86f, h * 0.68f, w * 0.86f, h * 0.78f)
                }
                drawPath(arc2, color = baseTint, style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round))
            }

            NavRailDestination.ToDo -> {
                val check = Path().apply {
                    moveTo(w * 0.16f, h * 0.54f)
                    lineTo(w * 0.40f, h * 0.76f)
                    lineTo(w * 0.84f, h * 0.24f)
                }
                drawPath(
                    check,
                    color = ArkivColors.AccentBlue,
                    style = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            NavRailDestination.OrgChart -> {
                val color = Color(0xFF1967B2)
                drawRoundRect(color, Offset(w * 0.36f, h * 0.14f), Size(w * 0.28f, h * 0.20f), CornerRadius(w * 0.04f))
                drawRoundRect(color, Offset(w * 0.12f, h * 0.64f), Size(w * 0.26f, h * 0.20f), CornerRadius(w * 0.04f))
                drawRoundRect(color, Offset(w * 0.62f, h * 0.64f), Size(w * 0.26f, h * 0.20f), CornerRadius(w * 0.04f))
                drawLine(color, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.50f), strokeWidth = stroke)
                drawLine(color, Offset(w * 0.25f, h * 0.50f), Offset(w * 0.75f, h * 0.50f), strokeWidth = stroke)
                drawLine(color, Offset(w * 0.25f, h * 0.50f), Offset(w * 0.25f, h * 0.64f), strokeWidth = stroke)
                drawLine(color, Offset(w * 0.75f, h * 0.50f), Offset(w * 0.75f, h * 0.64f), strokeWidth = stroke)
            }

            NavRailDestination.Feed -> {
                drawRoundRect(
                    color = Color(0xFF1D62AD),
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                )
                listOf(0.36f, 0.52f, 0.68f).forEach { y ->
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.30f, h * y),
                        end = Offset(w * 0.70f, h * y),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }

            NavRailDestination.Viva -> {
                drawRoundRect(
                    color = ArkivColors.PurpleBadge,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                )
                // White stylized P
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.40f, h * 0.32f),
                    end = Offset(w * 0.40f, h * 0.70f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round,
                )
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.32f, h * 0.32f),
                    size = Size(w * 0.32f, h * 0.22f),
                    style = Stroke(width = w * 0.10f, cap = StrokeCap.Round),
                )
            }

            NavRailDestination.OneDrive -> {
                val cloud = Path().apply {
                    moveTo(w * 0.28f, h * 0.72f)
                    lineTo(w * 0.74f, h * 0.72f)
                    cubicTo(w * 0.88f, h * 0.72f, w * 0.90f, h * 0.52f, w * 0.76f, h * 0.48f)
                    cubicTo(w * 0.74f, h * 0.30f, w * 0.48f, h * 0.26f, w * 0.40f, h * 0.42f)
                    cubicTo(w * 0.26f, h * 0.40f, w * 0.14f, h * 0.52f, w * 0.16f, h * 0.62f)
                    cubicTo(w * 0.18f, h * 0.69f, w * 0.22f, h * 0.72f, w * 0.28f, h * 0.72f)
                    close()
                }
                drawPath(cloud, color = Color(0xFF0078D4))
            }

            NavRailDestination.MoreApps -> {
                val c = Color(0xFF525866)
                val s = w * 0.26f
                drawRoundRect(c, Offset(w * 0.18f, h * 0.18f), Size(s, s), CornerRadius(w * 0.04f), style = Stroke(stroke))
                drawRoundRect(c, Offset(w * 0.56f, h * 0.18f), Size(s, s), CornerRadius(w * 0.04f), style = Stroke(stroke))
                drawRoundRect(c, Offset(w * 0.18f, h * 0.56f), Size(s, s), CornerRadius(w * 0.04f), style = Stroke(stroke))
                drawRoundRect(c, Offset(w * 0.56f, h * 0.56f), Size(s, s), CornerRadius(w * 0.04f), style = Stroke(stroke))
            }
        }
    }
}

@Composable
fun FolderKindIcon(
    kind: FolderKind,
    selected: Boolean = false,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.085f
        val tint = if (selected) ArkivColors.AccentBlue else Color(0xFF5E6573)

        when (kind) {
            FolderKind.Inbox -> {
                val tray = Path().apply {
                    moveTo(w * 0.16f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.22f)
                    lineTo(w * 0.88f, h * 0.58f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.58f)
                    close()
                }
                drawPath(tray, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
                val inner = Path().apply {
                    moveTo(w * 0.12f, h * 0.56f)
                    lineTo(w * 0.34f, h * 0.56f)
                    lineTo(w * 0.40f, h * 0.66f)
                    lineTo(w * 0.60f, h * 0.66f)
                    lineTo(w * 0.66f, h * 0.56f)
                    lineTo(w * 0.88f, h * 0.56f)
                }
                drawPath(inner, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            FolderKind.Folder -> {
                val folder = Path().apply {
                    moveTo(w * 0.12f, h * 0.24f)
                    lineTo(w * 0.42f, h * 0.24f)
                    lineTo(w * 0.50f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.78f)
                    lineTo(w * 0.12f, h * 0.78f)
                    close()
                }
                drawPath(folder, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            FolderKind.Drafts -> {
                // Pencil / edit note
                drawLine(
                    color = tint,
                    start = Offset(w * 0.24f, h * 0.76f),
                    end = Offset(w * 0.74f, h * 0.24f),
                    strokeWidth = stroke * 1.4f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.20f, h * 0.80f),
                    end = Offset(w * 0.34f, h * 0.76f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.52f, h * 0.78f),
                    end = Offset(w * 0.84f, h * 0.78f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }

            FolderKind.Sent -> {
                val plane = Path().apply {
                    moveTo(w * 0.14f, h * 0.20f)
                    lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.14f, h * 0.80f)
                    lineTo(w * 0.28f, h * 0.52f)
                    close()
                }
                drawPath(plane, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.28f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), strokeWidth = stroke)
            }

            FolderKind.Deleted -> {
                drawTrashIcon(tint, stroke)
            }

            FolderKind.Junk -> {
                drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(stroke))
                drawLine(tint, Offset(w * 0.28f, h * 0.72f), Offset(w * 0.72f, h * 0.28f), strokeWidth = stroke)
            }

            FolderKind.Archive -> {
                drawArchiveIcon(tint, stroke)
            }
        }
    }
}
