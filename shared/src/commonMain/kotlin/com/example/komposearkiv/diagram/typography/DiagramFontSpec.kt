package com.example.komposearkiv.diagram.typography

import androidx.compose.ui.text.font.FontFamily

/**
 * Typography configuration for a diagram (`EaDiagram.styleEx` persisted via `DiagramFont` & `DiagramFontPt`).
 * Allows Microsoft Word-style font family & point size customization per diagram or across the workspace.
 */
data class DiagramFontSpec(
    val familyName: String = "",
    val fontSizePt: Int = DEFAULT_FONT_SIZE_PT,
) {
    val normalizedSizePt: Int
        get() = fontSizePt.coerceIn(MIN_FONT_SIZE_PT, MAX_FONT_SIZE_PT)

    val fontScale: Float
        get() = normalizedSizePt.toFloat() / DEFAULT_FONT_SIZE_PT.toFloat()

    val displayLabel: String
        get() = familyName.ifBlank { DEFAULT_FONT_DISPLAY_LABEL }

    val svgFontFamilyCss: String
        get() {
            val escaped = familyName.trim().replace("'", "").replace("\"", "")
            return if (escaped.isEmpty()) {
                "Segoe UI, Inter, -apple-system, sans-serif"
            } else {
                "'$escaped', Segoe UI, Inter, sans-serif"
            }
        }

    fun stepSize(deltaPt: Int): DiagramFontSpec {
        val idx = WORD_FONT_SIZES_PT.indexOfFirst { it >= normalizedSizePt }
        val nextSize = if (deltaPt > 0) {
            when {
                idx < 0 -> MAX_FONT_SIZE_PT
                WORD_FONT_SIZES_PT[idx] > normalizedSizePt -> WORD_FONT_SIZES_PT[idx]
                idx < WORD_FONT_SIZES_PT.lastIndex -> WORD_FONT_SIZES_PT[idx + 1]
                else -> MAX_FONT_SIZE_PT
            }
        } else {
            val prevIdx = WORD_FONT_SIZES_PT.indexOfLast { it < normalizedSizePt }
            if (prevIdx >= 0) WORD_FONT_SIZES_PT[prevIdx] else MIN_FONT_SIZE_PT
        }
        return copy(fontSizePt = nextSize)
    }

    /**
     * Serializes `DiagramFont` and `DiagramFontPt` into EA's semicolon-delimited `StyleEx` string
     * while preserving any existing unrelated keys.
     */
    fun mergeIntoStyleEx(existingStyleEx: String): String {
        val entries = LinkedHashMap<String, String>()
        existingStyleEx.split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() && "=" in it }
            .forEach { pair ->
                val eq = pair.indexOf('=')
                val k = pair.substring(0, eq).trim()
                val v = pair.substring(eq + 1).trim()
                if (k.isNotEmpty()) {
                    entries[k] = v
                }
            }
        val cleanFamily = familyName.trim().replace(";", "").replace("=", "")
        if (cleanFamily.isEmpty()) {
            entries.remove(KEY_FONT_FAMILY)
        } else {
            entries[KEY_FONT_FAMILY] = cleanFamily
        }
        if (normalizedSizePt == DEFAULT_FONT_SIZE_PT && cleanFamily.isEmpty()) {
            entries.remove(KEY_FONT_SIZE_PT)
        } else {
            entries[KEY_FONT_SIZE_PT] = normalizedSizePt.toString()
        }
        if (entries.isEmpty()) return ""
        return entries.entries.joinToString(";", postfix = ";") { "${it.key}=${it.value}" }
    }

    companion object {
        const val KEY_FONT_FAMILY = "DiagramFont"
        const val KEY_FONT_SIZE_PT = "DiagramFontPt"
        const val DEFAULT_FONT_DISPLAY_LABEL = "Segoe UI (Default)"
        const val DEFAULT_FONT_SIZE_PT = 12
        const val MIN_FONT_SIZE_PT = 8
        const val MAX_FONT_SIZE_PT = 28

        val WORD_FONT_SIZES_PT: List<Int> = listOf(8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 28)

        val DEFAULT = DiagramFontSpec()

        fun fromStyleEx(
            styleEx: String,
            fallback: DiagramFontSpec = DEFAULT,
        ): DiagramFontSpec {
            if (styleEx.isBlank()) return fallback
            var foundFamily: String? = null
            var foundSize: Int? = null
            styleEx.split(";")
                .map { it.trim() }
                .filter { it.isNotEmpty() && "=" in it }
                .forEach { pair ->
                    val eq = pair.indexOf('=')
                    val k = pair.substring(0, eq).trim()
                    val v = pair.substring(eq + 1).trim()
                    when (k) {
                        KEY_FONT_FAMILY -> foundFamily = v
                        KEY_FONT_SIZE_PT -> foundSize = v.toIntOrNull()
                    }
                }
            if (foundFamily == null && foundSize == null) return fallback
            return DiagramFontSpec(
                familyName = foundFamily ?: fallback.familyName,
                fontSizePt = (foundSize ?: fallback.fontSizePt).coerceIn(MIN_FONT_SIZE_PT, MAX_FONT_SIZE_PT),
            )
        }
    }
}

/**
 * Platform bridge discovering fonts installed on the host operating system
 * and resolving them into cached Compose [FontFamily] instances.
 */
expect object SystemFontRegistry {
    fun availableFontFamilies(): List<String>

    fun resolveFontFamily(
        familyName: String,
        bold: Boolean = false,
        italic: Boolean = false,
    ): FontFamily
}
