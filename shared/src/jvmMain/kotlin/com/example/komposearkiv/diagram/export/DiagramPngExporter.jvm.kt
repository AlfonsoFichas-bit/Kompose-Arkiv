package com.example.komposearkiv.diagram.export

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.canvas.TextMeasureCache
import com.example.komposearkiv.diagram.canvas.UmlDiagramRenderer
import com.example.komposearkiv.diagram.canvas.ViewportState
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import kotlin.math.max
import kotlin.math.min

actual object DiagramPngExporter {
    actual fun exportToPngBytes(
        snapshot: DiagramRenderSnapshot,
        textMeasurer: TextMeasurer,
        routingMode: ConnectorRoutingMode,
        paddingPx: Int,
    ): ByteArray {
        val objects = snapshot.diagramObjects
        var minX = 0
        var minY = 0
        var maxX = 800
        var maxY = 500
        if (objects.isNotEmpty()) {
            minX = objects.minOf { min(it.rectLeft, it.rectRight) }
            minY = objects.minOf { min(it.rectTop, it.rectBottom) }
            maxX = objects.maxOf { max(it.rectLeft, it.rectRight) }
            maxY = objects.maxOf { max(it.rectTop, it.rectBottom) }
        }

        val width = max(320, (maxX - minX) + paddingPx * 2)
        val height = max(240, (maxY - minY) + paddingPx * 2)

        val surface = Surface.makeRasterN32Premul(width, height)
        val composeCanvas = surface.canvas.asComposeCanvas()
        val drawScope = CanvasDrawScope()
        val textCache = TextMeasureCache()
        val viewport = ViewportState(
            panX = (paddingPx - minX).toFloat(),
            panY = (paddingPx - minY).toFloat(),
            zoom = 1f,
        )

        drawScope.draw(
            density = Density(1f, 1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = composeCanvas,
            size = Size(width.toFloat(), height.toFloat()),
        ) {
            drawRect(Color.White, Offset.Zero, size)
            UmlDiagramRenderer.renderDiagram(
                drawScope = this,
                snapshot = snapshot,
                visibleObjects = objects,
                viewport = viewport,
                textMeasurer = textMeasurer,
                textCache = textCache,
                routingMode = routingMode,
            )
        }

        val image = surface.makeImageSnapshot()
        val data = image.encodeToData(EncodedImageFormat.PNG)
            ?: error("Failed to encode diagram snapshot as PNG")
        return data.bytes
    }
}
