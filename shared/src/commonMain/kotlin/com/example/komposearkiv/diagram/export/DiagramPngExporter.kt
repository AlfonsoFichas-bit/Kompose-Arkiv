package com.example.komposearkiv.diagram.export

import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.typography.DiagramFontSpec

/**
 * Exports a diagram snapshot to PNG bytes (mirrors Cairo/DrawEx `RenderDiagram` in `docs/10-pseudocode.md`).
 */
expect object DiagramPngExporter {
    fun exportToPngBytes(
        snapshot: DiagramRenderSnapshot,
        textMeasurer: TextMeasurer,
        routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
        paddingPx: Int = 48,
        fontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT,
        compositeObjectIds: Set<Int> = emptySet(),
        theme: DiagramVisualTheme = DiagramVisualTheme.DEFAULT,
    ): ByteArray
}
