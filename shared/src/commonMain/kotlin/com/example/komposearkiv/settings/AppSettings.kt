package com.example.komposearkiv.settings

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.model.ElementStylePreset

/**
 * Immutable user preferences for Kompose-Arkiv (Language, Program Interface Font,
 * UI Font Scale, Default Diagram Typography, Default Project Directory, Active Perspective,
 * Canvas Grid & Routing, Visual Preset, Dock Panels, and Pinned Repositories).
 */
data class AppSettings(
    val language: AppLanguage = AppLanguage.ES,
    val uiFontFamilyName: String = "",
    val uiFontScalePercent: Int = DEFAULT_UI_FONT_SCALE_PERCENT,
    val defaultDiagramFontSpec: DiagramFontSpec = DiagramFontSpec.DEFAULT,
    val autoCheckpointOnEdit: Boolean = true,
    val defaultProjectDirectory: String = "",
    val activePerspective: EaPerspective = EaPerspective.AllPerspectives,
    val showGrid: Boolean = true,
    val routingMode: ConnectorRoutingMode = ConnectorRoutingMode.Orthogonal,
    val activeStylePreset: ElementStylePreset = ElementStylePreset.Default,
    val diagramTheme: DiagramVisualTheme = DiagramVisualTheme.DEFAULT,
    val showBrowserPane: Boolean = false,
    val showToolboxPane: Boolean = false,
    val showPropertiesPane: Boolean = false,
    val activeRightTab: String = "Properties",
    val pinnedProjectPaths: Set<String> = emptySet(),
    val savedAtEpochMs: Long = 0L,
) {
    val normalizedScalePercent: Int
        get() = uiFontScalePercent.coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT)

    fun effectiveProjectDirectory(fallbackDirectory: String): String =
        defaultProjectDirectory.trim().ifBlank { fallbackDirectory }

    fun uiFontDisplayLabel(lang: AppLanguage = language): String =
        if (uiFontFamilyName.isBlank()) {
            com.example.komposearkiv.i18n.XmlStringCatalog.get(lang, "settings_font_system_default_full")
        } else {
            uiFontFamilyName
        }

    fun toPropertyMap(timestampEpochMs: Long = savedAtEpochMs): Map<String, String> = buildMap {
        put(KEY_LANGUAGE, language.code)
        put(KEY_UI_FONT_FAMILY, uiFontFamilyName.trim())
        put(KEY_UI_FONT_SCALE, normalizedScalePercent.toString())
        put(KEY_DIAG_FONT_FAMILY, defaultDiagramFontSpec.familyName.trim())
        put(KEY_DIAG_FONT_PT, defaultDiagramFontSpec.normalizedSizePt.toString())
        put(KEY_AUTO_CHECKPOINT, autoCheckpointOnEdit.toString())
        put(KEY_DEFAULT_PROJECT_DIR, defaultProjectDirectory.trim())
        put(KEY_ACTIVE_PERSPECTIVE, activePerspective.name)
        put(KEY_SHOW_GRID, showGrid.toString())
        put(KEY_ROUTING_MODE, routingMode.name)
        put(KEY_STYLE_PRESET, activeStylePreset.name)
        put(KEY_DIAGRAM_THEME, diagramTheme.name)
        put(KEY_SHOW_BROWSER_PANE, showBrowserPane.toString())
        put(KEY_SHOW_TOOLBOX_PANE, showToolboxPane.toString())
        put(KEY_SHOW_PROPERTIES_PANE, showPropertiesPane.toString())
        put(KEY_ACTIVE_RIGHT_TAB, activeRightTab.ifBlank { "Properties" })
        put(
            KEY_PINNED_PROJECT_PATHS,
            pinnedProjectPaths
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(PINNED_PATHS_DELIMITER),
        )
        put(KEY_SAVED_AT_EPOCH_MS, timestampEpochMs.toString())
    }

    companion object {
        const val DEFAULT_UI_FONT_SCALE_PERCENT = 100
        const val MIN_UI_FONT_SCALE_PERCENT = 85
        const val MAX_UI_FONT_SCALE_PERCENT = 125
        val UI_FONT_SCALE_PRESETS: List<Int> = listOf(90, 95, 100, 105, 110, 115)

        const val KEY_LANGUAGE = "app.language"
        const val KEY_UI_FONT_FAMILY = "app.uiFontFamily"
        const val KEY_UI_FONT_SCALE = "app.uiFontScalePercent"
        const val KEY_DIAG_FONT_FAMILY = "app.defaultDiagramFontFamily"
        const val KEY_DIAG_FONT_PT = "app.defaultDiagramFontPt"
        const val KEY_AUTO_CHECKPOINT = "app.autoCheckpointOnEdit"
        const val KEY_DEFAULT_PROJECT_DIR = "app.defaultProjectDirectory"
        const val KEY_ACTIVE_PERSPECTIVE = "app.activePerspective"
        const val KEY_SHOW_GRID = "app.showGrid"
        const val KEY_ROUTING_MODE = "app.routingMode"
        const val KEY_STYLE_PRESET = "app.activeStylePreset"
        const val KEY_DIAGRAM_THEME = "app.diagramTheme"
        const val KEY_SHOW_BROWSER_PANE = "app.showBrowserPane"
        const val KEY_SHOW_TOOLBOX_PANE = "app.showToolboxPane"
        const val KEY_SHOW_PROPERTIES_PANE = "app.showPropertiesPane"
        const val KEY_ACTIVE_RIGHT_TAB = "app.activeRightTab"
        const val KEY_PINNED_PROJECT_PATHS = "app.pinnedProjectPaths"
        const val KEY_SAVED_AT_EPOCH_MS = "app.savedAtEpochMs"

        private const val PINNED_PATHS_DELIMITER = "\n"

        val ALL_PROPERTY_KEYS: List<String> = listOf(
            KEY_LANGUAGE,
            KEY_UI_FONT_FAMILY,
            KEY_UI_FONT_SCALE,
            KEY_DIAG_FONT_FAMILY,
            KEY_DIAG_FONT_PT,
            KEY_AUTO_CHECKPOINT,
            KEY_DEFAULT_PROJECT_DIR,
            KEY_ACTIVE_PERSPECTIVE,
            KEY_SHOW_GRID,
            KEY_ROUTING_MODE,
            KEY_STYLE_PRESET,
            KEY_DIAGRAM_THEME,
            KEY_SHOW_BROWSER_PANE,
            KEY_SHOW_TOOLBOX_PANE,
            KEY_SHOW_PROPERTIES_PANE,
            KEY_ACTIVE_RIGHT_TAB,
            KEY_PINNED_PROJECT_PATHS,
            KEY_SAVED_AT_EPOCH_MS,
        )

        fun fromPropertyMap(entries: Map<String, String>): AppSettings {
            val langCode = entries[KEY_LANGUAGE]?.trim()?.lowercase().orEmpty()
            val language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.ES

            val uiFont = entries[KEY_UI_FONT_FAMILY]?.trim().orEmpty()
            val uiScale = entries[KEY_UI_FONT_SCALE]?.trim()?.toIntOrNull()
                ?.coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT)
                ?: DEFAULT_UI_FONT_SCALE_PERCENT

            val diagFamily = entries[KEY_DIAG_FONT_FAMILY]?.trim().orEmpty()
            val diagPt = entries[KEY_DIAG_FONT_PT]?.trim()?.toIntOrNull()
                ?.coerceIn(DiagramFontSpec.MIN_FONT_SIZE_PT, DiagramFontSpec.MAX_FONT_SIZE_PT)
                ?: DiagramFontSpec.DEFAULT_FONT_SIZE_PT

            val autoCheckpoint = entries[KEY_AUTO_CHECKPOINT]?.trim()?.toBooleanStrictOrNull() ?: true
            val defaultProjDir = entries[KEY_DEFAULT_PROJECT_DIR]?.trim().orEmpty()

            val perspectiveName = entries[KEY_ACTIVE_PERSPECTIVE]?.trim().orEmpty()
            val perspective = EaPerspective.entries.firstOrNull { it.name == perspectiveName }
                ?: EaPerspective.AllPerspectives

            val showGrid = entries[KEY_SHOW_GRID]?.trim()?.toBooleanStrictOrNull() ?: true

            val routingName = entries[KEY_ROUTING_MODE]?.trim().orEmpty()
            val routingMode = ConnectorRoutingMode.entries.firstOrNull { it.name == routingName }
                ?: ConnectorRoutingMode.Orthogonal

            val presetName = entries[KEY_STYLE_PRESET]?.trim().orEmpty()
            val stylePreset = ElementStylePreset.entries.firstOrNull { it.name == presetName }
                ?: ElementStylePreset.Default

            val diagramTheme = DiagramVisualTheme.fromStorageKey(entries[KEY_DIAGRAM_THEME])

            val showBrowser = entries[KEY_SHOW_BROWSER_PANE]?.trim()?.toBooleanStrictOrNull() ?: false
            val showToolbox = entries[KEY_SHOW_TOOLBOX_PANE]?.trim()?.toBooleanStrictOrNull() ?: false
            val showProps = entries[KEY_SHOW_PROPERTIES_PANE]?.trim()?.toBooleanStrictOrNull() ?: false
            val rightTabRaw = entries[KEY_ACTIVE_RIGHT_TAB]?.trim().orEmpty()
            val rightTab = if (rightTabRaw == "Notes") "Notes" else "Properties"

            val pinnedRaw = entries[KEY_PINNED_PROJECT_PATHS].orEmpty()
            val pinnedPaths = pinnedRaw
                .split(PINNED_PATHS_DELIMITER, "|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()

            val savedAt = entries[KEY_SAVED_AT_EPOCH_MS]?.trim()?.toLongOrNull() ?: 0L

            return AppSettings(
                language = language,
                uiFontFamilyName = uiFont,
                uiFontScalePercent = uiScale,
                defaultDiagramFontSpec = DiagramFontSpec(familyName = diagFamily, fontSizePt = diagPt),
                autoCheckpointOnEdit = autoCheckpoint,
                defaultProjectDirectory = defaultProjDir,
                activePerspective = perspective,
                showGrid = showGrid,
                routingMode = routingMode,
                activeStylePreset = stylePreset,
                diagramTheme = diagramTheme,
                showBrowserPane = showBrowser,
                showToolboxPane = showToolbox,
                showPropertiesPane = showProps,
                activeRightTab = rightTab,
                pinnedProjectPaths = pinnedPaths,
                savedAtEpochMs = savedAt,
            )
        }
    }
}

val LocalAppUiFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }

/**
 * Platform persistence bridge for [AppSettings].
 */
expect object AppSettingsStorage {
    fun load(): AppSettings
    fun save(settings: AppSettings)
    fun storageDisplayPath(): String
}
