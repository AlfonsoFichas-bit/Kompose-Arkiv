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
import com.example.komposearkiv.theme.ArkivColors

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
