package com.example.komposearkiv.diagram.typography

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Typeface
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import java.awt.GraphicsEnvironment
import java.util.concurrent.ConcurrentHashMap

actual object SystemFontRegistry {
    private val logicalFallbacks = listOf(
        "SansSerif",
        "Serif",
        "Monospaced",
    )

    private val awtInternalAliases = setOf("dialog", "dialoginput")

    private val cachedFamilies: List<String> by lazy {
        val discovered = LinkedHashMap<String, String>()
        runCatching {
            val fontMgr = FontMgr.default
            val count = fontMgr.familiesCount
            for (i in 0 until count) {
                val name = fontMgr.getFamilyName(i).trim()
                if (name.isNotEmpty() && !name.startsWith(".") && name.lowercase() !in awtInternalAliases) {
                    val probe = fontMgr.matchFamilyStyle(name, FontStyle.NORMAL)
                    if (probe != null) {
                        discovered.putIfAbsent(name.lowercase(), name)
                    }
                }
            }
        }
        logicalFallbacks.forEach { fb ->
            discovered.putIfAbsent(fb.lowercase(), fb)
        }
        discovered.values.sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    private val typefaceCache = ConcurrentHashMap<String, FontFamily>()

    actual fun availableFontFamilies(): List<String> = cachedFamilies

    actual fun resolveFontFamily(
        familyName: String,
        bold: Boolean,
        italic: Boolean,
    ): FontFamily {
        val clean = familyName.trim()
        if (clean.isEmpty()) return FontFamily.Default

        when (clean.lowercase()) {
            "sans-serif", "sansserif", "default", "system", "dialog" -> return FontFamily.SansSerif
            "serif" -> return FontFamily.Serif
            "monospace", "monospaced", "dialoginput" -> return FontFamily.Monospace
            "cursive" -> return FontFamily.Cursive
        }

        val cacheKey = "${clean.lowercase()}|$bold|$italic"
        typefaceCache[cacheKey]?.let { return it }

        val resolved = runCatching {
            val skiaStyle = when {
                bold && italic -> FontStyle.BOLD_ITALIC
                bold -> FontStyle.BOLD
                italic -> FontStyle.ITALIC
                else -> FontStyle.NORMAL
            }
            val skiaTypeface = FontMgr.default.matchFamilyStyle(clean, skiaStyle)
            if (skiaTypeface != null) {
                FontFamily(Typeface(skiaTypeface))
            } else {
                FontFamily.Default
            }
        }.getOrDefault(FontFamily.Default)

        typefaceCache[cacheKey] = resolved
        return resolved
    }
}
