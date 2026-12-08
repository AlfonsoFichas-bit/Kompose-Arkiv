package com.example.komposearkiv.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import com.example.komposearkiv.core.data.DiagramModelBundle
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import kotlin.math.max
import kotlin.math.min

import androidx.compose.ui.unit.sp
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.diagram.typography.SystemFontRegistry

/**
 * Bounded LRU cache for [TextMeasurer] results to avoid per-frame text layout allocations.
 * Applies the active [DiagramFontSpec] (OS-installed font family + point scale) consistently across all diagram text.
 */
class TextMeasureCache(private val maxEntries: Int = 768) {
    var activeFontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT

    private data class Key(
        val text: String,
        val maxWidth: Int,
        val maxLines: Int,
        val fontFamilyKey: String,
        val fontSizeSp: Float,
        val bold: Boolean,
        val italic: Boolean,
        val colorArgb: Int,
    )

    private val cache = LinkedHashMap<Key, TextLayoutResult>(64, 0.75f, true)

    fun measure(
        measurer: TextMeasurer,
        text: String,
        style: TextStyle,
        maxWidthPx: Int,
        maxLines: Int = 1,
    ): TextLayoutResult {
        val spec = activeFontSpec
        val clampedWidth = max(16, maxWidthPx)
        val safeMaxLines = max(1, maxLines)
        val isBold = (style.fontWeight?.weight ?: 400) >= 600
        val isItalic = style.fontStyle == FontStyle.Italic
        val scaledFontSizeSp = (style.fontSize.value * spec.fontScale).coerceIn(7f, 42f)
        val familyKey = spec.familyName.trim().lowercase()

        val key = Key(
            text = text,
            maxWidth = clampedWidth,
            maxLines = safeMaxLines,
            fontFamilyKey = familyKey,
            fontSizeSp = scaledFontSizeSp,
            bold = isBold,
            italic = isItalic,
            colorArgb = style.color.toArgb(),
        )
        cache[key]?.let { return it }

        val resolvedFamily = if (spec.familyName.isBlank()) {
            style.fontFamily
        } else {
            SystemFontRegistry.resolveFontFamily(
                familyName = spec.familyName,
                bold = isBold,
                italic = isItalic,
            )
        }
        val effectiveStyle = style.copy(
            fontFamily = resolvedFamily,
            fontSize = scaledFontSizeSp.sp,
        )

        val measured = measurer.measure(
            text = text,
            style = effectiveStyle,
            maxLines = safeMaxLines,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = clampedWidth),
        )
        if (cache.size >= maxEntries) {
            val oldest = cache.keys.firstOrNull()
            if (oldest != null) cache.remove(oldest)
        }
        cache[key] = measured
        return measured
    }
}

data class DiagramRenderSnapshot(
    val diagramObjects: List<EaDiagramObject>,
    val elementsById: Map<Int, EaElement>,
    val attributesByObjectId: Map<Int, List<EaAttribute>>,
    val operationsByObjectId: Map<Int, List<EaOperation>>,
    val connectors: List<EaConnector>,
) {
    companion object {
        val EMPTY = DiagramRenderSnapshot(
            diagramObjects = emptyList(),
            elementsById = emptyMap(),
            attributesByObjectId = emptyMap(),
            operationsByObjectId = emptyMap(),
            connectors = emptyList(),
        )

        fun fromBundle(bundle: DiagramModelBundle): DiagramRenderSnapshot =
            DiagramRenderSnapshot(
                diagramObjects = bundle.diagramObjects,
                elementsById = bundle.elementsById,
                attributesByObjectId = bundle.attributesByObjectId,
                operationsByObjectId = bundle.operationsByObjectId,
                connectors = bundle.connectors,
            )
    }
}

fun encodeElementColor(color: Color): Int = color.toArgb() and 0x00FFFFFF

fun decodeElementColor(stored: Int, fallback: Color): Color =
    if (stored < 0) fallback else Color(0xFF000000 or (stored.toLong() and 0x00FFFFFFL))

fun applyResizeDelta(
    base: Rect,
    handle: ResizeHandle,
    delta: Offset,
    minWidth: Float = 36f,
    minHeight: Float = 16f,
): Rect {
    var l = base.left
    var t = base.top
    var r = base.right
    var b = base.bottom
    when (handle) {
        ResizeHandle.TopLeft -> {
            l = min(r - minWidth, l + delta.x)
            t = min(b - minHeight, t + delta.y)
        }
        ResizeHandle.TopRight -> {
            r = max(l + minWidth, r + delta.x)
            t = min(b - minHeight, t + delta.y)
        }
        ResizeHandle.BottomLeft -> {
            l = min(r - minWidth, l + delta.x)
            b = max(t + minHeight, b + delta.y)
        }
        ResizeHandle.BottomRight -> {
            r = max(l + minWidth, r + delta.x)
            b = max(t + minHeight, b + delta.y)
        }
    }
    return Rect(l, t, r, b)
}
