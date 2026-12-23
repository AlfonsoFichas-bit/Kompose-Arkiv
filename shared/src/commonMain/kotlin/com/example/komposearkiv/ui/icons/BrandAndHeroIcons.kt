package com.example.komposearkiv.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.dp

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
