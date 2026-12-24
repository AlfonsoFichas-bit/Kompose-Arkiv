package com.example.komposearkiv.diagram.theme

import androidx.compose.ui.graphics.Color
import com.example.komposearkiv.diagram.canvas.decodeElementColor
import kotlin.math.roundToInt

/**
 * Global visual theme applied uniformly across all Kompose-Arkiv diagram notations
 * (UML 2.5 Class, Use Case, Sequence, Activity, Statechart, Component, Deployment, Package,
 * Requirement, Physical Crow's Foot ERD, and Conceptual Chen ER) on both the interactive
 * Compose Canvas and Vector SVG / HiDPI PNG exports.
 *
 * Manual per-element (`backcolor >= 0`, `bordercolor >= 0`, `fontcolor >= 0`) and
 * per-connector (`lineColor >= 0`) color overrides set by the user always take precedence.
 */
enum class DiagramVisualTheme {
    /**
     * Option A — High-Contrast Technical Ink:
     * Uniform deep charcoal-ink strokes (`#1E293B`) across all nodes, diamonds, triangles,
     * tables, lifelines, and connectors over crisp white surfaces and neutral cool-slate headers.
     */
    HighContrastInk,

    /**
     * Option B — Fluent Slate-Blue:
     * Uniform Fluent slate-blue strokes (`#2B547E`) and cohesive ice-blue surface/header tints
     * across UML, Physical ERD, and Conceptual Chen ER diagrams.
     */
    FluentSlateBlue,
    ;

    val palette: DiagramThemePalette
        get() = when (this) {
            HighContrastInk -> HIGH_CONTRAST_INK_PALETTE
            FluentSlateBlue -> FLUENT_SLATE_BLUE_PALETTE
        }

    companion object {
        val DEFAULT: DiagramVisualTheme = HighContrastInk

        fun fromStorageKey(raw: String?): DiagramVisualTheme {
            val cleaned = raw?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(cleaned, ignoreCase = true) } ?: DEFAULT
        }
    }
}

/**
 * Immutable semantic color tokens shared 1:1 between Jetpack Compose `DrawScope` renderers
 * and standalone W3C SVG 1.1 exporters so canvas rendering and exported vector diagrams
 * never diverge in stroke, fill, or typography contrast.
 */
data class DiagramThemePalette(
    val canvasBackground: Color,
    val gridMinor: Color,
    val gridMajor: Color,
    val borderStroke: Color,
    val connectorStroke: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val nodeFill: Color,
    val headerFill: Color,
    val secondarySurfaceFill: Color,
    val containerFill: Color,
    val noteFill: Color,
    val chenEntityFill: Color,
    val chenRelationshipFill: Color,
    val chenAttributeHollowFill: Color,
    val chenRatioAccent: Color,
    val chenRoleAccent: Color,
    val minimapSurface: Color,
    val minimapNodeFill: Color,
    val minimapContainerFill: Color,
) {
    // Precomputed `#RRGGBB` hex tokens for 100% deterministic SVG parity
    val borderStrokeHex: String = borderStroke.toRgbHex()
    val connectorStrokeHex: String = connectorStroke.toRgbHex()
    val primaryTextHex: String = primaryText.toRgbHex()
    val secondaryTextHex: String = secondaryText.toRgbHex()
    val mutedTextHex: String = mutedText.toRgbHex()
    val nodeFillHex: String = nodeFill.toRgbHex()
    val headerFillHex: String = headerFill.toRgbHex()
    val secondarySurfaceFillHex: String = secondarySurfaceFill.toRgbHex()
    val containerFillHex: String = containerFill.toRgbHex()
    val noteFillHex: String = noteFill.toRgbHex()
    val chenEntityFillHex: String = chenEntityFill.toRgbHex()
    val chenRelationshipFillHex: String = chenRelationshipFill.toRgbHex()
    val chenAttributeHollowFillHex: String = chenAttributeHollowFill.toRgbHex()
    val chenRatioAccentHex: String = chenRatioAccent.toRgbHex()
    val chenRoleAccentHex: String = chenRoleAccent.toRgbHex()

    /**
     * Resolves default node body fill by UML/ERD element type before applying any manual user override.
     */
    fun defaultFillForObjectType(objectType: String): Color = when (objectType) {
        "Note", "Comment", "Constraint" -> noteFill
        "Package", "Boundary", "Swimlane", "Fragment" -> containerFill
        "State", "Action", "Activity" -> containerFill
        "Lifeline" -> headerFill
        "ChenEntity" -> chenEntityFill
        "ChenRelationship", "ChenSpecialization" -> chenRelationshipFill
        "ChenAttribute" -> chenAttributeHollowFill
        else -> nodeFill
    }

    fun resolveNodeFill(objectType: String, backcolor: Int): Color =
        decodeElementColor(backcolor, defaultFillForObjectType(objectType))

    fun resolveBorderColor(bordercolor: Int): Color =
        decodeElementColor(bordercolor, borderStroke)

    fun resolveTextColor(fontcolor: Int): Color =
        decodeElementColor(fontcolor, primaryText)

    fun resolveConnectorColor(lineColor: Int): Color =
        decodeElementColor(lineColor, connectorStroke)

    fun resolveNodeFillHex(objectType: String, backcolor: Int): String =
        rgbIntToHex(backcolor, defaultFillForObjectType(objectType).toRgbHex())

    fun resolveHeaderFillHex(backcolor: Int): String =
        rgbIntToHex(backcolor, headerFillHex)

    fun resolveBorderHex(bordercolor: Int): String =
        rgbIntToHex(bordercolor, borderStrokeHex)

    fun resolveTextHex(fontcolor: Int): String =
        rgbIntToHex(fontcolor, primaryTextHex)

    fun resolveConnectorHex(lineColor: Int): String =
        rgbIntToHex(lineColor, connectorStrokeHex)
}

fun Color.toRgbHex(): String {
    val r = (red * 255f).roundToInt().coerceIn(0, 255)
    val g = (green * 255f).roundToInt().coerceIn(0, 255)
    val b = (blue * 255f).roundToInt().coerceIn(0, 255)
    val rgb = (r shl 16) or (g shl 8) or b
    return "#" + rgb.toString(16).uppercase().padStart(6, '0')
}

internal fun rgbIntToHex(rgb: Int, fallbackHex: String): String {
    if (rgb < 0) return fallbackHex
    val hex = (rgb and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
    return "#$hex"
}

private val HIGH_CONTRAST_INK_PALETTE = DiagramThemePalette(
    canvasBackground = Color(0xFFF4F6F9),
    gridMinor = Color(0xFFE7ECF2),
    gridMajor = Color(0xFFD5DDE7),
    borderStroke = Color(0xFF1E293B),
    connectorStroke = Color(0xFF1E293B),
    primaryText = Color(0xFF0F172A),
    secondaryText = Color(0xFF334155),
    mutedText = Color(0xFF475569),
    nodeFill = Color(0xFFFFFFFF),
    headerFill = Color(0xFFF1F5F9),
    secondarySurfaceFill = Color(0xFFE2E8F0),
    containerFill = Color(0xFFF8FAFC),
    noteFill = Color(0xFFFFFBEB),
    chenEntityFill = Color(0xFFF1F5F9),
    chenRelationshipFill = Color(0xFFF8FAFC),
    chenAttributeHollowFill = Color(0xFFFFFFFF),
    chenRatioAccent = Color(0xFFB91C1C),
    chenRoleAccent = Color(0xFF0F766E),
    minimapSurface = Color(0xFFF8FAFC),
    minimapNodeFill = Color(0xFFCBD5E1),
    minimapContainerFill = Color(0xFFE2E8F0),
)

private val FLUENT_SLATE_BLUE_PALETTE = DiagramThemePalette(
    canvasBackground = Color(0xFFF3F7FC),
    gridMinor = Color(0xFFE5EEF9),
    gridMajor = Color(0xFFCFE0F4),
    borderStroke = Color(0xFF2B547E),
    connectorStroke = Color(0xFF2B547E),
    primaryText = Color(0xFF0F172A),
    secondaryText = Color(0xFF244366),
    mutedText = Color(0xFF4A6785),
    nodeFill = Color(0xFFFFFFFF),
    headerFill = Color(0xFFE6F0FC),
    secondarySurfaceFill = Color(0xFFD5E6FA),
    containerFill = Color(0xFFF4F9FF),
    noteFill = Color(0xFFFEFCE8),
    chenEntityFill = Color(0xFFE6F0FC),
    chenRelationshipFill = Color(0xFFF4F9FF),
    chenAttributeHollowFill = Color(0xFFFFFFFF),
    chenRatioAccent = Color(0xFF1D4ED8),
    chenRoleAccent = Color(0xFF1E40AF),
    minimapSurface = Color(0xFFF4F9FF),
    minimapNodeFill = Color(0xFFBFDBFE),
    minimapContainerFill = Color(0xFFDBEAFE),
)
