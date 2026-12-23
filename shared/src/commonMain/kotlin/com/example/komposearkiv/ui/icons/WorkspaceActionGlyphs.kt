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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.komposearkiv.model.AvatarAppearance
import com.example.komposearkiv.theme.ArkivColors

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

internal fun DrawScope.drawEnvelopeOutline(color: Color, stroke: Float) {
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

internal fun DrawScope.drawTrashIcon(color: Color, stroke: Float) {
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

internal fun DrawScope.drawArchiveIcon(color: Color, stroke: Float) {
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

internal fun DrawScope.drawReplyArrow(color: Color, stroke: Float, double: Boolean) {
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

internal fun DrawScope.drawPinIcon(color: Color, stroke: Float) {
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
