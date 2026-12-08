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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Crisp, semantically matched Fluent Design vector icons for Ribbon actions,
 * menus, and the Title Bar language selector.
 */
enum class FluentRibbonIconKind {
    HomeStart,
    FolderOpen,
    NewProject,
    AddDiagram,
    FloppySave,
    ExportPng,
    ExportSvg,
    SearchModel,
    BrowserTree,
    ToolboxShapes,
    PropertiesSliders,
    AddPackage,
    AddElement,
    SpecDoc,
    MatrixGrid,
    UndoArrow,
    RedoArrow,
    DeleteTrash,
    SelectCursor,
    SameSizeBox,
    RouteOrthogonal,
    AutoLayoutTree,
    CodeBraces,
    ReverseImport,
    DocReport,
    SimulatePlay,
    MdgCube,
    ScriptTerminal,
    SqlDatabase,
    BenchmarkGauge,
    ShieldBaseline,
    ZoomReset,
    GlobeLanguage,
    SettingsGear,
    SaveCopy,
    EditRename,
    TypographyFont,
    NoteSticky,
}

@Composable
fun FluentRibbonIcon(
    kind: FluentRibbonIconKind,
    tint: Color,
    modifier: Modifier = Modifier.size(14.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.11f).coerceIn(1.25f, 2.2f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (kind) {
            FluentRibbonIconKind.HomeStart -> {
                val roof = Path().apply {
                    moveTo(w * 0.12f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.48f)
                }
                drawPath(roof, tint, style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    lineTo(w * 0.22f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.44f)
                }
                drawPath(body, tint, style = stroke)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.41f, h * 0.58f),
                    size = Size(w * 0.18f, h * 0.28f),
                    cornerRadius = CornerRadius(sw * 0.6f),
                    style = stroke,
                )
            }

            FluentRibbonIconKind.FolderOpen -> {
                val back = Path().apply {
                    moveTo(w * 0.10f, h * 0.78f)
                    lineTo(w * 0.10f, h * 0.24f)
                    lineTo(w * 0.38f, h * 0.24f)
                    lineTo(w * 0.48f, h * 0.35f)
                    lineTo(w * 0.84f, h * 0.35f)
                    lineTo(w * 0.84f, h * 0.46f)
                }
                drawPath(back, tint, style = stroke)
                val flap = Path().apply {
                    moveTo(w * 0.10f, h * 0.78f)
                    lineTo(w * 0.24f, h * 0.48f)
                    lineTo(w * 0.92f, h * 0.48f)
                    lineTo(w * 0.78f, h * 0.78f)
                    close()
                }
                drawPath(flap, tint.copy(alpha = 0.14f))
                drawPath(flap, tint, style = stroke)
            }

            FluentRibbonIconKind.NewProject -> {
                val folder = Path().apply {
                    moveTo(w * 0.10f, h * 0.24f)
                    lineTo(w * 0.38f, h * 0.24f)
                    lineTo(w * 0.48f, h * 0.35f)
                    lineTo(w * 0.86f, h * 0.35f)
                    lineTo(w * 0.86f, h * 0.80f)
                    lineTo(w * 0.10f, h * 0.80f)
                    close()
                }
                drawPath(folder, tint, style = stroke)
                drawPlusCross(Offset(w * 0.50f, h * 0.58f), w * 0.14f, tint, sw)
            }

            FluentRibbonIconKind.AddDiagram -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.14f),
                    size = Size(w * 0.34f, h * 0.26f),
                    cornerRadius = CornerRadius(sw),
                    style = stroke,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.60f),
                    size = Size(w * 0.34f, h * 0.26f),
                    cornerRadius = CornerRadius(sw),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.27f, h * 0.40f), Offset(w * 0.27f, h * 0.60f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.44f, h * 0.27f), Offset(w * 0.62f, h * 0.27f), strokeWidth = sw)
                drawPlusCross(Offset(w * 0.74f, h * 0.68f), w * 0.16f, tint, sw)
            }

            FluentRibbonIconKind.FloppySave -> {
                val disk = Path().apply {
                    moveTo(w * 0.14f, h * 0.14f)
                    lineTo(w * 0.72f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.28f)
                    lineTo(w * 0.86f, h * 0.86f)
                    lineTo(w * 0.14f, h * 0.86f)
                    close()
                }
                drawPath(disk, tint, style = stroke)
                drawRect(
                    color = tint,
                    topLeft = Offset(w * 0.30f, h * 0.14f),
                    size = Size(w * 0.34f, h * 0.24f),
                    style = stroke,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.26f, h * 0.54f),
                    size = Size(w * 0.48f, h * 0.32f),
                    cornerRadius = CornerRadius(sw * 0.5f),
                    style = stroke,
                )
            }

            FluentRibbonIconKind.ExportPng -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.76f, h * 0.68f),
                    cornerRadius = CornerRadius(sw * 1.1f),
                    style = stroke,
                )
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.33f, h * 0.36f))
                val hills = Path().apply {
                    moveTo(w * 0.16f, h * 0.76f)
                    lineTo(w * 0.42f, h * 0.50f)
                    lineTo(w * 0.58f, h * 0.66f)
                    lineTo(w * 0.70f, h * 0.54f)
                    lineTo(w * 0.84f, h * 0.76f)
                }
                drawPath(hills, tint, style = stroke)
            }

            FluentRibbonIconKind.ExportSvg -> {
                val curve = Path().apply {
                    moveTo(w * 0.18f, h * 0.78f)
                    cubicTo(w * 0.18f, h * 0.32f, w * 0.82f, h * 0.68f, w * 0.82f, h * 0.22f)
                }
                drawPath(curve, tint, style = stroke)
                drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.18f, h * 0.78f), Offset(w * 0.18f, h * 0.32f), strokeWidth = sw * 0.8f)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.18f, h * 0.30f), style = stroke)
                drawRect(tint, topLeft = Offset(w * 0.11f, h * 0.71f), size = Size(w * 0.14f, h * 0.14f))
                drawRect(tint, topLeft = Offset(w * 0.75f, h * 0.15f), size = Size(w * 0.14f, h * 0.14f))
            }

            FluentRibbonIconKind.SearchModel -> {
                drawCircle(tint, radius = w * 0.27f, center = Offset(w * 0.42f, h * 0.42f), style = stroke)
                drawLine(tint, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.86f, h * 0.86f), strokeWidth = sw * 1.15f, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.BrowserTree -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.12f), Size(w * 0.32f, h * 0.22f), CornerRadius(sw * 0.6f), style = stroke)
                drawLine(tint, Offset(w * 0.26f, h * 0.34f), Offset(w * 0.26f, h * 0.78f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.26f, h * 0.52f), Offset(w * 0.52f, h * 0.52f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.26f, h * 0.78f), Offset(w * 0.52f, h * 0.78f), strokeWidth = sw)
                drawRoundRect(tint, Offset(w * 0.52f, h * 0.42f), Size(w * 0.34f, h * 0.20f), CornerRadius(sw * 0.6f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.52f, h * 0.68f), Size(w * 0.34f, h * 0.20f), CornerRadius(sw * 0.6f), style = stroke)
            }

            FluentRibbonIconKind.ToolboxShapes -> {
                drawRect(tint, Offset(w * 0.14f, h * 0.16f), Size(w * 0.30f, h * 0.30f), style = stroke)
                drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.72f, h * 0.31f), style = stroke)
                val diamond = Path().apply {
                    moveTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.74f, h * 0.72f)
                    lineTo(w * 0.50f, h * 0.90f)
                    lineTo(w * 0.26f, h * 0.72f)
                    close()
                }
                drawPath(diamond, tint, style = stroke)
            }

            FluentRibbonIconKind.PropertiesSliders -> {
                val ys = listOf(0.26f, 0.50f, 0.74f)
                val knobs = listOf(0.36f, 0.66f, 0.44f)
                ys.forEachIndexed { idx, yf ->
                    drawLine(tint, Offset(w * 0.14f, h * yf), Offset(w * 0.86f, h * yf), strokeWidth = sw, cap = StrokeCap.Round)
                    drawCircle(tint, radius = w * 0.09f, center = Offset(w * knobs[idx], h * yf))
                }
            }

            FluentRibbonIconKind.AddPackage -> {
                val tab = Path().apply {
                    moveTo(w * 0.12f, h * 0.30f)
                    lineTo(w * 0.12f, h * 0.18f)
                    lineTo(w * 0.42f, h * 0.18f)
                    lineTo(w * 0.48f, h * 0.30f)
                }
                drawPath(tab, tint, style = stroke)
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.30f), Size(w * 0.76f, h * 0.54f), CornerRadius(sw * 0.7f), style = stroke)
                drawPlusCross(Offset(w * 0.50f, h * 0.57f), w * 0.14f, tint, sw)
            }

            FluentRibbonIconKind.AddElement -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.14f), Size(w * 0.58f, h * 0.66f), CornerRadius(sw * 0.8f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.36f), Offset(w * 0.70f, h * 0.36f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.22f, h * 0.52f), Offset(w * 0.54f, h * 0.52f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                drawPlusCross(Offset(w * 0.78f, h * 0.72f), w * 0.14f, tint, sw)
            }

            FluentRibbonIconKind.SpecDoc -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.12f), Size(w * 0.64f, h * 0.76f), CornerRadius(sw * 0.9f), style = stroke)
                drawLine(tint, Offset(w * 0.30f, h * 0.32f), Offset(w * 0.70f, h * 0.32f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.30f, h * 0.50f), Offset(w * 0.70f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.30f, h * 0.68f), Offset(w * 0.56f, h * 0.68f), strokeWidth = sw, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.MatrixGrid -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), CornerRadius(sw * 0.8f), style = stroke)
                drawLine(tint, Offset(w * 0.38f, h * 0.14f), Offset(w * 0.38f, h * 0.86f), strokeWidth = sw * 0.9f)
                drawLine(tint, Offset(w * 0.62f, h * 0.14f), Offset(w * 0.62f, h * 0.86f), strokeWidth = sw * 0.9f)
                drawLine(tint, Offset(w * 0.14f, h * 0.38f), Offset(w * 0.86f, h * 0.38f), strokeWidth = sw * 0.9f)
                drawLine(tint, Offset(w * 0.14f, h * 0.62f), Offset(w * 0.86f, h * 0.62f), strokeWidth = sw * 0.9f)
            }

            FluentRibbonIconKind.UndoArrow -> {
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.22f)
                    lineTo(w * 0.16f, h * 0.42f)
                    lineTo(w * 0.38f, h * 0.62f)
                }
                drawPath(p, tint, style = stroke)
                val arc = Path().apply {
                    moveTo(w * 0.18f, h * 0.42f)
                    lineTo(w * 0.58f, h * 0.42f)
                    cubicTo(w * 0.78f, h * 0.42f, w * 0.86f, h * 0.56f, w * 0.84f, h * 0.74f)
                    cubicTo(w * 0.82f, h * 0.84f, w * 0.70f, h * 0.86f, w * 0.54f, h * 0.86f)
                }
                drawPath(arc, tint, style = stroke)
            }

            FluentRibbonIconKind.RedoArrow -> {
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.42f)
                    lineTo(w * 0.62f, h * 0.62f)
                }
                drawPath(p, tint, style = stroke)
                val arc = Path().apply {
                    moveTo(w * 0.82f, h * 0.42f)
                    lineTo(w * 0.42f, h * 0.42f)
                    cubicTo(w * 0.22f, h * 0.42f, w * 0.14f, h * 0.56f, w * 0.16f, h * 0.74f)
                    cubicTo(w * 0.18f, h * 0.84f, w * 0.30f, h * 0.86f, w * 0.46f, h * 0.86f)
                }
                drawPath(arc, tint, style = stroke)
            }

            FluentRibbonIconKind.DeleteTrash -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
                val bin = Path().apply {
                    moveTo(w * 0.26f, h * 0.26f)
                    lineTo(w * 0.30f, h * 0.86f)
                    lineTo(w * 0.70f, h * 0.86f)
                    lineTo(w * 0.74f, h * 0.26f)
                }
                drawPath(bin, tint, style = stroke)
                drawLine(tint, Offset(w * 0.43f, h * 0.40f), Offset(w * 0.43f, h * 0.72f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.57f, h * 0.40f), Offset(w * 0.57f, h * 0.72f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.SelectCursor -> {
                val cursor = Path().apply {
                    moveTo(w * 0.24f, h * 0.14f)
                    lineTo(w * 0.24f, h * 0.80f)
                    lineTo(w * 0.44f, h * 0.63f)
                    lineTo(w * 0.58f, h * 0.88f)
                    lineTo(w * 0.69f, h * 0.82f)
                    lineTo(w * 0.55f, h * 0.58f)
                    lineTo(w * 0.78f, h * 0.56f)
                    close()
                }
                drawPath(cursor, tint.copy(alpha = 0.16f))
                drawPath(cursor, tint, style = stroke)
            }

            FluentRibbonIconKind.SameSizeBox -> {
                drawRoundRect(tint, Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), CornerRadius(sw * 0.8f), style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.RouteOrthogonal -> {
                drawRect(tint, Offset(w * 0.10f, h * 0.14f), Size(w * 0.24f, h * 0.24f), style = stroke)
                drawRect(tint, Offset(w * 0.66f, h * 0.62f), Size(w * 0.24f, h * 0.24f), style = stroke)
                val elbow = Path().apply {
                    moveTo(w * 0.34f, h * 0.26f)
                    lineTo(w * 0.50f, h * 0.26f)
                    lineTo(w * 0.50f, h * 0.74f)
                    lineTo(w * 0.66f, h * 0.74f)
                }
                drawPath(elbow, tint, style = stroke)
            }

            FluentRibbonIconKind.AutoLayoutTree -> {
                drawRoundRect(tint, Offset(w * 0.34f, h * 0.12f), Size(w * 0.32f, h * 0.22f), CornerRadius(sw * 0.6f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.10f, h * 0.64f), Size(w * 0.32f, h * 0.22f), CornerRadius(sw * 0.6f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.58f, h * 0.64f), Size(w * 0.32f, h * 0.22f), CornerRadius(sw * 0.6f), style = stroke)
                val branches = Path().apply {
                    moveTo(w * 0.50f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.49f)
                    moveTo(w * 0.26f, h * 0.49f)
                    lineTo(w * 0.74f, h * 0.49f)
                    moveTo(w * 0.26f, h * 0.49f)
                    lineTo(w * 0.26f, h * 0.64f)
                    moveTo(w * 0.74f, h * 0.49f)
                    lineTo(w * 0.74f, h * 0.64f)
                }
                drawPath(branches, tint, style = stroke)
            }

            FluentRibbonIconKind.CodeBraces -> {
                val left = Path().apply {
                    moveTo(w * 0.34f, h * 0.28f)
                    lineTo(w * 0.14f, h * 0.50f)
                    lineTo(w * 0.34f, h * 0.72f)
                }
                val right = Path().apply {
                    moveTo(w * 0.66f, h * 0.28f)
                    lineTo(w * 0.86f, h * 0.50f)
                    lineTo(w * 0.66f, h * 0.72f)
                }
                drawPath(left, tint, style = stroke)
                drawPath(right, tint, style = stroke)
                drawLine(tint, Offset(w * 0.56f, h * 0.22f), Offset(w * 0.44f, h * 0.78f), strokeWidth = sw * 0.95f, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.ReverseImport -> {
                drawRoundRect(tint, Offset(w * 0.32f, h * 0.14f), Size(w * 0.54f, h * 0.72f), CornerRadius(sw * 0.8f), style = stroke)
                drawLine(tint, Offset(w * 0.10f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.48f, h * 0.36f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.48f, h * 0.64f)
                }
                drawPath(head, tint, style = stroke)
            }

            FluentRibbonIconKind.DocReport -> {
                val page = Path().apply {
                    moveTo(w * 0.20f, h * 0.12f)
                    lineTo(w * 0.64f, h * 0.12f)
                    lineTo(w * 0.82f, h * 0.30f)
                    lineTo(w * 0.82f, h * 0.88f)
                    lineTo(w * 0.20f, h * 0.88f)
                    close()
                }
                drawPath(page, tint, style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.46f), Offset(w * 0.70f, h * 0.46f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.62f), Offset(w * 0.70f, h * 0.62f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.76f), Offset(w * 0.54f, h * 0.76f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.SimulatePlay -> {
                drawCircle(tint, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                val tri = Path().apply {
                    moveTo(w * 0.42f, h * 0.33f)
                    lineTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.67f)
                    close()
                }
                drawPath(tri, tint)
            }

            FluentRibbonIconKind.MdgCube -> {
                val hex = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.31f)
                    lineTo(w * 0.84f, h * 0.69f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.16f, h * 0.69f)
                    lineTo(w * 0.16f, h * 0.31f)
                    close()
                }
                drawPath(hex, tint, style = stroke)
                drawLine(tint, Offset(w * 0.16f, h * 0.31f), Offset(w * 0.50f, h * 0.50f), strokeWidth = sw * 0.9f)
                drawLine(tint, Offset(w * 0.84f, h * 0.31f), Offset(w * 0.50f, h * 0.50f), strokeWidth = sw * 0.9f)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.88f), strokeWidth = sw * 0.9f)
            }

            FluentRibbonIconKind.ScriptTerminal -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.16f), Size(w * 0.76f, h * 0.68f), CornerRadius(sw), style = stroke)
                val prompt = Path().apply {
                    moveTo(w * 0.26f, h * 0.38f)
                    lineTo(w * 0.42f, h * 0.50f)
                    lineTo(w * 0.26f, h * 0.62f)
                }
                drawPath(prompt, tint, style = stroke)
                drawLine(tint, Offset(w * 0.48f, h * 0.62f), Offset(w * 0.68f, h * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.SqlDatabase -> {
                drawOval(tint, topLeft = Offset(w * 0.18f, h * 0.14f), size = Size(w * 0.64f, h * 0.22f), style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.25f), Offset(w * 0.18f, h * 0.75f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.82f, h * 0.25f), Offset(w * 0.82f, h * 0.75f), strokeWidth = sw)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.18f, h * 0.40f), Size(w * 0.64f, h * 0.20f), style = stroke)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.18f, h * 0.64f), Size(w * 0.64f, h * 0.22f), style = stroke)
            }

            FluentRibbonIconKind.BenchmarkGauge -> {
                drawArc(tint, 150f, 240f, false, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.72f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.72f, h * 0.34f), strokeWidth = sw * 1.1f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.56f))
            }

            FluentRibbonIconKind.ShieldBaseline -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.82f, h * 0.24f)
                    lineTo(w * 0.82f, h * 0.52f)
                    cubicTo(w * 0.82f, h * 0.72f, w * 0.66f, h * 0.84f, w * 0.50f, h * 0.90f)
                    cubicTo(w * 0.34f, h * 0.84f, w * 0.18f, h * 0.72f, w * 0.18f, h * 0.52f)
                    lineTo(w * 0.18f, h * 0.24f)
                    close()
                }
                drawPath(shield, tint, style = stroke)
                val check = Path().apply {
                    moveTo(w * 0.36f, h * 0.52f)
                    lineTo(w * 0.46f, h * 0.62f)
                    lineTo(w * 0.66f, h * 0.40f)
                }
                drawPath(check, tint, style = stroke)
            }

            FluentRibbonIconKind.ZoomReset -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.42f, h * 0.42f), style = stroke)
                drawLine(tint, Offset(w * 0.42f, h * 0.28f), Offset(w * 0.42f, h * 0.56f), strokeWidth = sw * 0.95f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.86f, h * 0.86f), strokeWidth = sw * 1.1f, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.GlobeLanguage -> {
                val r = w * 0.38f
                val c = Offset(w * 0.50f, h * 0.50f)
                drawCircle(tint, radius = r, center = c, style = stroke)
                drawOval(tint, topLeft = Offset(c.x - r * 0.48f, c.y - r), size = Size(r * 0.96f, r * 2f), style = stroke)
                drawLine(tint, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = sw * 0.85f)
            }

            FluentRibbonIconKind.SettingsGear -> {
                val c = Offset(w * 0.50f, h * 0.50f)
                val innerR = w * 0.16f
                val outerR = w * 0.32f
                drawCircle(tint, radius = innerR, center = c, style = stroke)
                drawCircle(tint, radius = outerR, center = c, style = stroke)
                val teeth = listOf(
                    Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f),
                    Offset(0.707f, -0.707f), Offset(-0.707f, 0.707f),
                    Offset(-0.707f, -0.707f), Offset(0.707f, 0.707f),
                )
                teeth.forEach { dir ->
                    drawLine(
                        color = tint,
                        start = Offset(c.x + dir.x * (outerR - sw * 0.1f), c.y + dir.y * (outerR - sw * 0.1f)),
                        end = Offset(c.x + dir.x * (w * 0.44f), c.y + dir.y * (h * 0.44f)),
                        strokeWidth = sw * 1.05f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            FluentRibbonIconKind.SaveCopy -> {
                // Back sheet + front floppy sheet
                val backSheet = Path().apply {
                    moveTo(w * 0.28f, h * 0.24f)
                    lineTo(w * 0.28f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.70f)
                    lineTo(w * 0.74f, h * 0.70f)
                }
                drawPath(backSheet, tint, style = stroke)
                val front = Path().apply {
                    moveTo(w * 0.14f, h * 0.26f)
                    lineTo(w * 0.62f, h * 0.26f)
                    lineTo(w * 0.74f, h * 0.38f)
                    lineTo(w * 0.74f, h * 0.88f)
                    lineTo(w * 0.14f, h * 0.88f)
                    close()
                }
                drawPath(front, tint, style = stroke)
                drawRect(tint, Offset(w * 0.28f, h * 0.60f), Size(w * 0.32f, h * 0.28f), style = stroke)
            }

            FluentRibbonIconKind.EditRename -> {
                val pencil = Path().apply {
                    moveTo(w * 0.20f, h * 0.82f)
                    lineTo(w * 0.26f, h * 0.60f)
                    lineTo(w * 0.68f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.32f)
                    lineTo(w * 0.40f, h * 0.74f)
                    close()
                }
                drawPath(pencil, tint, style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.88f), Offset(w * 0.84f, h * 0.88f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.TypographyFont -> {
                // Crisp 'A' glyph with serif baseline
                val letterA = Path().apply {
                    moveTo(w * 0.20f, h * 0.82f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.80f, h * 0.82f)
                }
                drawPath(letterA, tint, style = stroke)
                drawLine(tint, Offset(w * 0.31f, h * 0.58f), Offset(w * 0.69f, h * 0.58f), strokeWidth = sw)
                drawLine(tint, Offset(w * 0.13f, h * 0.82f), Offset(w * 0.28f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.82f), Offset(w * 0.87f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Round)
            }

            FluentRibbonIconKind.NoteSticky -> {
                val note = Path().apply {
                    moveTo(w * 0.16f, h * 0.14f)
                    lineTo(w * 0.84f, h * 0.14f)
                    lineTo(w * 0.84f, h * 0.64f)
                    lineTo(w * 0.62f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.86f)
                    close()
                }
                drawPath(note, tint, style = stroke)
                val fold = Path().apply {
                    moveTo(w * 0.62f, h * 0.86f)
                    lineTo(w * 0.62f, h * 0.64f)
                    lineTo(w * 0.84f, h * 0.64f)
                }
                drawPath(fold, tint, style = stroke)
                drawLine(tint, Offset(w * 0.30f, h * 0.36f), Offset(w * 0.70f, h * 0.36f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.30f, h * 0.52f), Offset(w * 0.56f, h * 0.52f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawPlusCross(center: Offset, arm: Float, color: Color, strokeWidth: Float) {
    drawLine(color, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), strokeWidth = strokeWidth, cap = StrokeCap.Round)
}
