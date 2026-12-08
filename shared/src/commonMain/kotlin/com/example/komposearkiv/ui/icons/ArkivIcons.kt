package com.example.komposearkiv.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.komposearkiv.model.AvatarAppearance
import com.example.komposearkiv.model.FolderKind
import com.example.komposearkiv.model.NavRailDestination
import com.example.komposearkiv.theme.ArkivColors

/**
 * Draws the Stitch Fluent Design 3-node connected UML emblem (`enterprise_architect_fluent_design_*_tab/code.html`):
 * Royal-blue `#2563EB` -> `#1D4ED8` rounded badge with `ring-1 ring-white/20` inner highlight and
 * `<rect x="3" y="3" width="7" height="7"/>`, `<rect x="14" y="3" width="7" height="7"/>`,
 * `<rect x="14" y="14" width="7" height="7"/>`, `<path d="M7 10v4a3 3 0 0 0 3 3h4"/>`.
 */
fun DrawScope.drawStitchAppLogo() {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(w * 0.22f, h * 0.22f)

    // Royal-Fluent blue badge (#2563EB -> #1D4ED8)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF3B82F6), Color(0xFF2563EB), Color(0xFF1D4ED8)),
            start = Offset.Zero,
            end = Offset(w, h),
        ),
        topLeft = Offset.Zero,
        size = Size(w, h),
        cornerRadius = corner,
    )
    // Subtle inner highlight ring (ring-1 ring-white/20)
    val ringStroke = (w * 0.045f).coerceAtLeast(0.9f)
    drawRoundRect(
        color = Color.White.copy(alpha = 0.24f),
        topLeft = Offset(ringStroke * 0.5f, ringStroke * 0.5f),
        size = Size((w - ringStroke).coerceAtLeast(2f), (h - ringStroke).coerceAtLeast(2f)),
        cornerRadius = corner,
        style = Stroke(width = ringStroke),
    )

    // Map Stitch 24x24 SVG viewBox into central 70% area (matching w-3.5 h-3.5 inside w-5 h-5)
    val padX = w * 0.15f
    val padY = h * 0.15f
    val sx = (w - padX * 2f) / 24f
    val sy = (h - padY * 2f) / 24f
    fun vx(x: Float) = padX + x * sx
    fun vy(y: Float) = padY + y * sy

    val glyphStroke = (2.2f * minOf(sx, sy)).coerceAtLeast(1.25f)
    val nodeRadius = CornerRadius(1.2f * sx, 1.2f * sy)
    val nodeStroke = Stroke(width = glyphStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // <rect x="3" y="3" width="7" height="7" />
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(vx(3f), vy(3f)),
        size = Size(7f * sx, 7f * sy),
        cornerRadius = nodeRadius,
        style = nodeStroke,
    )
    // <rect x="14" y="3" width="7" height="7" />
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(vx(14f), vy(3f)),
        size = Size(7f * sx, 7f * sy),
        cornerRadius = nodeRadius,
        style = nodeStroke,
    )
    // <rect x="14" y="14" width="7" height="7" />
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(vx(14f), vy(14f)),
        size = Size(7f * sx, 7f * sy),
        cornerRadius = nodeRadius,
        style = nodeStroke,
    )
    // <path d="M7 10v4a3 3 0 0 0 3 3h4" />
    val connectorPath = Path().apply {
        moveTo(vx(6.5f), vy(10f))
        lineTo(vx(6.5f), vy(14.5f))
        quadraticTo(vx(6.5f), vy(17.5f), vx(9.5f), vy(17.5f))
        lineTo(vx(14f), vy(17.5f))
    }
    drawPath(
        path = connectorPath,
        color = Color.White,
        style = nodeStroke,
    )
}

@Composable
fun ArkivAppLogo(modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        drawStitchAppLogo()
    }
}

@Composable
fun rememberArkivWindowIconPainter(): androidx.compose.ui.graphics.painter.Painter =
    androidx.compose.runtime.remember {
        object : androidx.compose.ui.graphics.painter.Painter() {
            override val intrinsicSize: Size = Size(64f, 64f)
            override fun DrawScope.onDraw() {
                drawStitchAppLogo()
            }
        }
    }

/**
 * Stitch Start Page Hero Emblem (`w-10 h-10 rounded-xl bg-gradient-to-tr from-blue-600 to-indigo-500`
 * with crisp wireframe modeling globe + UML node accents).
 */
@Composable
fun ArkivStartHeroLogo(modifier: Modifier = Modifier.size(42.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(w * 0.26f, h * 0.26f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF2563EB), Color(0xFF4F46E5), Color(0xFF6366F1)),
                start = Offset(0f, h),
                end = Offset(w, 0f),
            ),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(1f, 1f),
            size = Size((w - 2f).coerceAtLeast(2f), (h - 2f).coerceAtLeast(2f)),
            cornerRadius = corner,
            style = Stroke(width = 1.1f),
        )

        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = minOf(w, h) * 0.28f
        val stroke = (minOf(w, h) * 0.045f).coerceAtLeast(1.4f)

        // Outer sphere (<circle cx="12" cy="12" r="10"/>)
        drawCircle(
            color = Color.White,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        // Equator (<line x1="2" y1="12" x2="22" y2="12"/>)
        drawLine(
            color = Color.White.copy(alpha = 0.92f),
            start = Offset(cx - r, cy),
            end = Offset(cx + r, cy),
            strokeWidth = stroke * 0.88f,
        )
        // Meridians (<path d="M12 2a15.3 15.3 0 0 1 4 10 ..."/>)
        drawOval(
            color = Color.White.copy(alpha = 0.92f),
            topLeft = Offset(cx - r * 0.44f, cy - r),
            size = Size(r * 0.88f, r * 2f),
            style = Stroke(width = stroke * 0.88f),
        )
    }
}

enum class StartCardIconKind {
    OpenFolder,
    NewPlusSquare,
    RecentClock,
    PinnedTag,
}

@Composable
fun StartCardHeaderIcon(
    kind: StartCardIconKind,
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.095f).coerceAtLeast(1.35f)
        when (kind) {
            StartCardIconKind.OpenFolder -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.26f)
                    lineTo(w * 0.40f, h * 0.26f)
                    lineTo(w * 0.49f, h * 0.36f)
                    lineTo(w * 0.88f, h * 0.36f)
                    lineTo(w * 0.88f, h * 0.78f)
                    lineTo(w * 0.12f, h * 0.78f)
                    close()
                }
                drawPath(p, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }
            StartCardIconKind.NewPlusSquare -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.14f, h * 0.14f),
                    style = Stroke(width = stroke),
                )
                drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            StartCardIconKind.RecentClock -> {
                drawCircle(tint, radius = w * 0.37f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(width = stroke))
                drawLine(tint, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.51f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.51f), Offset(w * 0.65f, h * 0.60f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            StartCardIconKind.PinnedTag -> {
                drawPinIcon(tint, stroke)
            }
        }
    }
}

@Composable
fun CopilotLogo(modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left-top cyan/blue ribbon
        val topLeftRibbon = Path().apply {
            moveTo(w * 0.14f, h * 0.54f)
            cubicTo(w * 0.14f, h * 0.20f, w * 0.36f, h * 0.12f, w * 0.56f, h * 0.18f)
            cubicTo(w * 0.44f, h * 0.30f, w * 0.38f, h * 0.46f, w * 0.36f, h * 0.68f)
            cubicTo(w * 0.22f, h * 0.68f, w * 0.14f, h * 0.62f, w * 0.14f, h * 0.54f)
            close()
        }
        drawPath(
            topLeftRibbon,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF3AD0FF), Color(0xFF1F7AE0)),
                start = Offset(0f, 0f),
                end = Offset(w * 0.5f, h * 0.7f),
            ),
        )

        // Bottom-left green/yellow ribbon
        val bottomLeftRibbon = Path().apply {
            moveTo(w * 0.16f, h * 0.60f)
            cubicTo(w * 0.18f, h * 0.82f, w * 0.38f, h * 0.90f, w * 0.60f, h * 0.84f)
            lineTo(w * 0.48f, h * 0.58f)
            cubicTo(w * 0.32f, h * 0.56f, w * 0.22f, h * 0.58f, w * 0.16f, h * 0.60f)
            close()
        }
        drawPath(
            bottomLeftRibbon,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF4ADE80), Color(0xFFFACC15)),
                start = Offset(w * 0.15f, h * 0.6f),
                end = Offset(w * 0.6f, h * 0.9f),
            ),
        )

        // Top-right warm orange/coral/magenta ribbon
        val rightRibbon = Path().apply {
            moveTo(w * 0.46f, h * 0.18f)
            cubicTo(w * 0.72f, h * 0.12f, w * 0.88f, h * 0.30f, w * 0.86f, h * 0.56f)
            cubicTo(w * 0.84f, h * 0.78f, w * 0.64f, h * 0.88f, w * 0.48f, h * 0.82f)
            cubicTo(w * 0.60f, h * 0.66f, w * 0.66f, h * 0.46f, w * 0.46f, h * 0.18f)
            close()
        }
        drawPath(
            rightRibbon,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFB923C), Color(0xFFEC4899), Color(0xFF8B5CF6)),
                start = Offset(w * 0.5f, h * 0.15f),
                end = Offset(w * 0.85f, h * 0.85f),
            ),
        )

        // Center bright highlight
        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.40f, h * 0.36f),
            size = Size(w * 0.20f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        )
    }
}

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

enum class RibbonIconType {
    NewMail,
    Delete,
    Archive,
    ShieldAlert,
    Sweep,
    MoveTo,
    Reply,
    ReplyAll,
    Forward,
    QuickSteps,
    ReadUnread,
    Categorize,
    Flag,
    Pin,
    Snooze,
    Undo,
    LayoutView,
    MoreDots,
}

@Composable
fun RibbonVectorIcon(
    type: RibbonIconType,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.085f
        val neutral = Color(0xFF4B5260)

        when (type) {
            RibbonIconType.NewMail -> {
                drawEnvelopeOutline(Color.White, stroke)
            }

            RibbonIconType.Delete -> drawTrashIcon(neutral, stroke)

            RibbonIconType.Archive -> drawArchiveIcon(ArkivColors.GreenArchive, stroke)

            RibbonIconType.ShieldAlert -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.82f, h * 0.26f)
                    lineTo(w * 0.80f, h * 0.54f)
                    cubicTo(w * 0.76f, h * 0.74f, w * 0.50f, h * 0.88f, w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.50f, h * 0.88f, w * 0.24f, h * 0.74f, w * 0.20f, h * 0.54f)
                    lineTo(w * 0.18f, h * 0.26f)
                    close()
                }
                drawPath(shield, color = neutral, style = Stroke(width = stroke, join = StrokeJoin.Round))
                drawLine(neutral, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.50f, h * 0.56f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(neutral, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.68f))
            }

            RibbonIconType.Sweep -> {
                drawLine(neutral, Offset(w * 0.66f, h * 0.16f), Offset(w * 0.44f, h * 0.54f), strokeWidth = stroke, cap = StrokeCap.Round)
                val broom = Path().apply {
                    moveTo(w * 0.32f, h * 0.48f)
                    lineTo(w * 0.58f, h * 0.60f)
                    lineTo(w * 0.44f, h * 0.86f)
                    lineTo(w * 0.18f, h * 0.74f)
                    close()
                }
                drawPath(broom, color = neutral, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            RibbonIconType.MoveTo -> {
                val folder = Path().apply {
                    moveTo(w * 0.12f, h * 0.26f)
                    lineTo(w * 0.40f, h * 0.26f)
                    lineTo(w * 0.48f, h * 0.34f)
                    lineTo(w * 0.84f, h * 0.34f)
                    lineTo(w * 0.84f, h * 0.76f)
                    lineTo(w * 0.12f, h * 0.76f)
                    close()
                }
                drawPath(folder, color = neutral, style = Stroke(width = stroke, join = StrokeJoin.Round))
                // Blue right arrow
                drawLine(ArkivColors.AccentBlue, Offset(w * 0.38f, h * 0.56f), Offset(w * 0.74f, h * 0.56f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
                val tip = Path().apply {
                    moveTo(w * 0.62f, h * 0.45f)
                    lineTo(w * 0.75f, h * 0.56f)
                    lineTo(w * 0.62f, h * 0.67f)
                }
                drawPath(tip, color = ArkivColors.AccentBlue, style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            RibbonIconType.Reply -> {
                drawReplyArrow(ArkivColors.PurpleAccent, stroke, double = false)
            }

            RibbonIconType.ReplyAll -> {
                drawReplyArrow(ArkivColors.PurpleAccent, stroke, double = true)
            }

            RibbonIconType.Forward -> {
                val arrow = Path().apply {
                    moveTo(w * 0.64f, h * 0.26f)
                    lineTo(w * 0.86f, h * 0.46f)
                    lineTo(w * 0.64f, h * 0.66f)
                }
                drawPath(arrow, color = ArkivColors.AccentBlue, style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val tail = Path().apply {
                    moveTo(w * 0.84f, h * 0.46f)
                    lineTo(w * 0.42f, h * 0.46f)
                    cubicTo(w * 0.22f, h * 0.46f, w * 0.18f, h * 0.62f, w * 0.18f, h * 0.76f)
                }
                drawPath(tail, color = ArkivColors.AccentBlue, style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round))
            }

            RibbonIconType.QuickSteps -> {
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.12f)
                    lineTo(w * 0.26f, h * 0.54f)
                    lineTo(w * 0.48f, h * 0.54f)
                    lineTo(w * 0.40f, h * 0.88f)
                    lineTo(w * 0.74f, h * 0.44f)
                    lineTo(w * 0.52f, h * 0.44f)
                    close()
                }
                drawPath(bolt, color = ArkivColors.AmberBolt, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            RibbonIconType.ReadUnread -> {
                // Open envelope
                val env = Path().apply {
                    moveTo(w * 0.14f, h * 0.36f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.36f)
                    lineTo(w * 0.86f, h * 0.80f)
                    lineTo(w * 0.14f, h * 0.80f)
                    close()
                }
                drawPath(env, color = neutral, style = Stroke(width = stroke, join = StrokeJoin.Round))
                val flap = Path().apply {
                    moveTo(w * 0.14f, h * 0.36f)
                    lineTo(w * 0.50f, h * 0.58f)
                    lineTo(w * 0.86f, h * 0.36f)
                }
                drawPath(flap, color = neutral, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            RibbonIconType.Categorize -> {
                val tag = Path().apply {
                    moveTo(w * 0.18f, h * 0.18f)
                    lineTo(w * 0.52f, h * 0.18f)
                    lineTo(w * 0.86f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.86f)
                    lineTo(w * 0.18f, h * 0.52f)
                    close()
                }
                drawPath(tag, color = neutral, style = Stroke(width = stroke, join = StrokeJoin.Round))
                drawCircle(neutral, radius = w * 0.055f, center = Offset(w * 0.36f, h * 0.36f))
            }

            RibbonIconType.Flag -> {
                drawLine(ArkivColors.RedFlag, Offset(w * 0.24f, h * 0.18f), Offset(w * 0.24f, h * 0.84f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
                val flag = Path().apply {
                    moveTo(w * 0.24f, h * 0.20f)
                    lineTo(w * 0.80f, h * 0.20f)
                    lineTo(w * 0.68f, h * 0.38f)
                    lineTo(w * 0.80f, h * 0.56f)
                    lineTo(w * 0.24f, h * 0.56f)
                    close()
                }
                drawPath(flag, color = ArkivColors.RedFlag, style = Stroke(width = stroke, join = StrokeJoin.Round))
            }

            RibbonIconType.Pin -> {
                drawPinIcon(ArkivColors.AccentBlue, stroke)
            }

            RibbonIconType.Snooze -> {
                drawCircle(neutral, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.52f), style = Stroke(stroke))
                drawLine(neutral, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.54f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(neutral, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.64f, h * 0.60f), strokeWidth = stroke, cap = StrokeCap.Round)
            }

            RibbonIconType.Undo -> {
                val tip = Path().apply {
                    moveTo(w * 0.34f, h * 0.22f)
                    lineTo(w * 0.16f, h * 0.40f)
                    lineTo(w * 0.34f, h * 0.58f)
                }
                drawPath(tip, color = neutral, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val arc = Path().apply {
                    moveTo(w * 0.18f, h * 0.40f)
                    lineTo(w * 0.62f, h * 0.40f)
                    cubicTo(w * 0.84f, h * 0.40f, w * 0.84f, h * 0.76f, w * 0.58f, h * 0.76f)
                    lineTo(w * 0.36f, h * 0.76f)
                }
                drawPath(arc, color = neutral, style = Stroke(width = stroke, cap = StrokeCap.Round))
            }

            RibbonIconType.LayoutView -> {
                drawRoundRect(
                    color = ArkivColors.AccentBlue,
                    topLeft = Offset(w * 0.14f, h * 0.20f),
                    size = Size(w * 0.72f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = Stroke(stroke),
                )
                drawRect(
                    color = ArkivColors.SelectionBlue,
                    topLeft = Offset(w * 0.18f, h * 0.24f),
                    size = Size(w * 0.24f, h * 0.52f),
                )
                drawLine(ArkivColors.AccentBlue, Offset(w * 0.42f, h * 0.20f), Offset(w * 0.42f, h * 0.80f), strokeWidth = stroke)
            }

            RibbonIconType.MoreDots -> {
                listOf(0.24f, 0.50f, 0.76f).forEach { x ->
                    drawCircle(neutral, radius = w * 0.065f, center = Offset(w * x, h * 0.50f))
                }
            }
        }
    }
}

@Composable
fun PinnedFilledIcon(
    tint: Color = ArkivColors.AccentBlue,
    modifier: Modifier = Modifier.size(13.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pinBody = Path().apply {
            moveTo(w * 0.46f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.54f)
            lineTo(w * 0.72f, h * 0.64f)
            lineTo(w * 0.56f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.66f)
            lineTo(w * 0.24f, h * 0.50f)
            lineTo(w * 0.42f, h * 0.34f)
            lineTo(w * 0.34f, h * 0.22f)
            close()
        }
        drawPath(pinBody, color = tint)
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.66f),
            end = Offset(w * 0.14f, h * 0.86f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun AddAccountPersonIcon(
    tint: Color = ArkivColors.AccentBlue,
    modifier: Modifier = Modifier.size(15.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.40f, h * 0.32f), style = Stroke(stroke))
        val body = Path().apply {
            moveTo(w * 0.14f, h * 0.80f)
            cubicTo(w * 0.14f, h * 0.56f, w * 0.66f, h * 0.56f, w * 0.66f, h * 0.80f)
        }
        drawPath(body, color = tint, style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(tint, Offset(w * 0.78f, h * 0.56f), Offset(w * 0.78f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.64f, h * 0.70f), Offset(w * 0.92f, h * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun CalendarReminderIcon(
    tint: Color = ArkivColors.TextSecondary,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.085f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.72f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Stroke(stroke),
        )
        drawLine(tint, Offset(w * 0.14f, h * 0.40f), Offset(w * 0.86f, h * 0.40f), strokeWidth = stroke)
        drawLine(tint, Offset(w * 0.34f, h * 0.12f), Offset(w * 0.34f, h * 0.26f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.26f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.62f))
    }
}

@Composable
fun SelectCheckSquareIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(15.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.10f),
            style = Stroke(stroke),
        )
        val check = Path().apply {
            moveTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.66f)
            lineTo(w * 0.72f, h * 0.34f)
        }
        drawPath(check, color = tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun FilterLinesIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(15.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.095f
        drawLine(tint, Offset(w * 0.14f, h * 0.28f), Offset(w * 0.86f, h * 0.28f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.26f, h * 0.50f), Offset(w * 0.74f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.72f), Offset(w * 0.62f, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun PaperclipIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.68f, h * 0.30f)
            lineTo(w * 0.34f, h * 0.64f)
            cubicTo(w * 0.24f, h * 0.74f, w * 0.38f, h * 0.88f, w * 0.48f, h * 0.78f)
            lineTo(w * 0.80f, h * 0.46f)
            cubicTo(w * 0.92f, h * 0.34f, w * 0.74f, h * 0.16f, w * 0.62f, h * 0.28f)
            lineTo(w * 0.24f, h * 0.66f)
        }
        drawPath(path, color = tint, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

@Composable
fun PromptOptionsFrameIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.16f),
            style = Stroke(stroke),
        )
        drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.50f))
        drawCircle(tint, radius = w * 0.05f, center = Offset(w * 0.72f, h * 0.28f))
    }
}

@Composable
fun MicrophoneIcon(
    tint: Color = ArkivColors.TextMuted,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.14f),
            size = Size(w * 0.28f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.14f),
            style = Stroke(stroke),
        )
        val cradle = Path().apply {
            moveTo(w * 0.24f, h * 0.46f)
            cubicTo(w * 0.24f, h * 0.72f, w * 0.76f, h * 0.72f, w * 0.76f, h * 0.46f)
        }
        drawPath(cradle, color = tint, style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(tint, Offset(w * 0.50f, h * 0.68f), Offset(w * 0.50f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.36f, h * 0.86f), Offset(w * 0.64f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun SendPaperPlaneIcon(
    tint: Color = ArkivColors.TextSecondary,
    modifier: Modifier = Modifier.size(16.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        val plane = Path().apply {
            moveTo(w * 0.14f, h * 0.18f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.14f, h * 0.82f)
            lineTo(w * 0.28f, h * 0.50f)
            close()
        }
        drawPath(plane, color = tint, style = Stroke(stroke, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.28f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), strokeWidth = stroke)
    }
}

@Composable
fun AvatarPortrait(
    appearance: AvatarAppearance,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(appearance.backgroundColor),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height

            // Back long hair behind shoulders if applicable
            if (appearance.longHair) {
                drawCircle(
                    color = appearance.hairColor,
                    radius = w * 0.26f,
                    center = Offset(w * 0.50f, h * 0.44f),
                )
                drawRoundRect(
                    color = appearance.hairColor,
                    topLeft = Offset(w * 0.25f, h * 0.40f),
                    size = Size(w * 0.50f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.16f),
                )
            }

            // Shoulders / shirt
            val shoulders = Path().apply {
                moveTo(w * 0.16f, h * 1.02f)
                cubicTo(w * 0.18f, h * 0.68f, w * 0.82f, h * 0.68f, w * 0.84f, h * 1.02f)
                close()
            }
            drawPath(shoulders, color = appearance.shirtColor)

            // Neck
            drawRect(
                color = appearance.skinColor,
                topLeft = Offset(w * 0.42f, h * 0.56f),
                size = Size(w * 0.16f, h * 0.16f),
            )

            // Head
            drawCircle(
                color = appearance.skinColor,
                radius = w * 0.19f,
                center = Offset(w * 0.50f, h * 0.42f),
            )

            // Hair cap
            val hairCap = Path().apply {
                moveTo(w * 0.30f, h * 0.42f)
                cubicTo(w * 0.30f, h * 0.20f, w * 0.70f, h * 0.20f, w * 0.70f, h * 0.42f)
                cubicTo(w * 0.64f, h * 0.30f, w * 0.36f, h * 0.30f, w * 0.30f, h * 0.42f)
                close()
            }
            drawPath(hairCap, color = appearance.hairColor)

            // Beard if applicable
            if (appearance.hasBeard) {
                drawArc(
                    color = appearance.hairColor.copy(alpha = 0.88f),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.33f, h * 0.32f),
                    size = Size(w * 0.34f, h * 0.28f),
                    style = Stroke(width = w * 0.075f, cap = StrokeCap.Round),
                )
            }

            // Glasses if applicable
            if (appearance.hasGlasses) {
                val frame = Color(0xFF333740)
                drawCircle(frame, radius = w * 0.065f, center = Offset(w * 0.41f, h * 0.42f), style = Stroke(w * 0.025f))
                drawCircle(frame, radius = w * 0.065f, center = Offset(w * 0.59f, h * 0.42f), style = Stroke(w * 0.025f))
                drawLine(frame, Offset(w * 0.475f, h * 0.42f), Offset(w * 0.525f, h * 0.42f), strokeWidth = w * 0.025f)
            }
        }
    }
}

private fun DrawScope.drawEnvelopeOutline(color: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.12f, h * 0.22f),
        size = Size(w * 0.76f, h * 0.56f),
        cornerRadius = CornerRadius(w * 0.08f),
        style = Stroke(width = stroke),
    )
    val flap = Path().apply {
        moveTo(w * 0.14f, h * 0.26f)
        lineTo(w * 0.50f, h * 0.53f)
        lineTo(w * 0.86f, h * 0.26f)
    }
    drawPath(flap, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawTrashIcon(color: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawLine(color, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), strokeWidth = stroke, cap = StrokeCap.Round)
    val body = Path().apply {
        moveTo(w * 0.26f, h * 0.26f)
        lineTo(w * 0.30f, h * 0.82f)
        lineTo(w * 0.70f, h * 0.82f)
        lineTo(w * 0.74f, h * 0.26f)
    }
    drawPath(body, color = color, style = Stroke(width = stroke, join = StrokeJoin.Round))
    drawLine(color, Offset(w * 0.42f, h * 0.40f), Offset(w * 0.42f, h * 0.68f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.58f, h * 0.40f), Offset(w * 0.58f, h * 0.68f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
}

private fun DrawScope.drawArchiveIcon(color: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.14f, h * 0.20f),
        size = Size(w * 0.72f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.04f),
        style = Stroke(stroke),
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.20f, h * 0.36f),
        size = Size(w * 0.60f, h * 0.46f),
        cornerRadius = CornerRadius(w * 0.05f),
        style = Stroke(stroke),
    )
    drawLine(color, Offset(w * 0.40f, h * 0.52f), Offset(w * 0.60f, h * 0.52f), strokeWidth = stroke, cap = StrokeCap.Round)
}

private fun DrawScope.drawReplyArrow(color: Color, stroke: Float, double: Boolean) {
    val w = size.width
    val h = size.height
    val offset = if (double) w * 0.14f else 0f
    val tip1 = Path().apply {
        moveTo(w * 0.36f, h * 0.26f)
        lineTo(w * 0.14f, h * 0.46f)
        lineTo(w * 0.36f, h * 0.66f)
    }
    drawPath(tip1, color = color, style = Stroke(width = stroke * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (double) {
        val tip2 = Path().apply {
            moveTo(w * 0.50f, h * 0.26f)
            lineTo(w * 0.28f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.66f)
        }
        drawPath(tip2, color = color, style = Stroke(width = stroke * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    val tail = Path().apply {
        moveTo(w * 0.16f + offset, h * 0.46f)
        lineTo(w * 0.58f, h * 0.46f)
        cubicTo(w * 0.78f, h * 0.46f, w * 0.84f, h * 0.62f, w * 0.84f, h * 0.76f)
    }
    drawPath(tail, color = color, style = Stroke(width = stroke * 1.05f, cap = StrokeCap.Round))
}

private fun DrawScope.drawPinIcon(color: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val body = Path().apply {
        moveTo(w * 0.46f, h * 0.16f)
        lineTo(w * 0.84f, h * 0.54f)
        lineTo(w * 0.70f, h * 0.64f)
        lineTo(w * 0.54f, h * 0.52f)
        lineTo(w * 0.42f, h * 0.66f)
        lineTo(w * 0.26f, h * 0.50f)
        lineTo(w * 0.42f, h * 0.34f)
        lineTo(w * 0.34f, h * 0.24f)
        close()
    }
    drawPath(body, color = color, style = Stroke(stroke, join = StrokeJoin.Round))
    drawLine(color, Offset(w * 0.34f, h * 0.64f), Offset(w * 0.16f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
}
