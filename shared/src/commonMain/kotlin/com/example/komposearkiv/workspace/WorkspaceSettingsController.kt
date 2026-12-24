package com.example.komposearkiv.workspace

import com.example.komposearkiv.core.data.ArkivProjectStorage
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.canvas.ConnectorRoutingMode
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.diagram.typography.DiagramFontSpec
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.activeRuntimeLanguage
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EaPerspective
import com.example.komposearkiv.model.ElementStylePreset
import com.example.komposearkiv.settings.AppSettings
import com.example.komposearkiv.settings.AppSettingsStorage
import com.example.komposearkiv.ui.components.SettingsCategoryTab

/**
 * Manages user preferences, UI/diagram typography, language switching, workspace pane visibility,
 * routing/style defaults, and settings persistence on behalf of [WorkspaceStateHolder].
 */
internal class WorkspaceSettingsController(
    private val state: WorkspaceStateHolder,
) {
    fun updateAndSaveSettings(next: AppSettings) {
        state.appSettings = next
        state.appLanguage = next.language
        activeRuntimeLanguage = next.language
        state.defaultDiagramFontSpec = next.defaultDiagramFontSpec
        state.activePerspective = next.activePerspective
        state.activeStylePreset = next.activeStylePreset
        state.diagramTheme = next.diagramTheme
        state.showBrowserPane = next.showBrowserPane
        state.showToolboxPane = next.showToolboxPane
        state.showPropertiesPane = next.showPropertiesPane
        state.activeRightTab = next.activeRightTab
        state.showGrid = next.showGrid
        state.routingMode = next.routingMode
        state.pinnedProjectPaths = next.pinnedProjectPaths
        if (state.persistSettings) {
            AppSettingsStorage.save(next)
        }
    }

    fun setLanguage(language: AppLanguage) {
        if (state.appLanguage == language) return
        updateAndSaveSettings(state.appSettings.copy(language = language))
        state.statusMessage = language.str("status_language_switched")
    }

    fun setUiFontFamily(familyName: String) {
        val cleaned = familyName.trim()
        updateAndSaveSettings(state.appSettings.copy(uiFontFamilyName = cleaned))
        val label = state.appSettings.uiFontDisplayLabel(state.appLanguage)
        state.statusMessage = state.appLanguage.str("ws_status_ui_font", label)
    }

    fun setUiFontScalePercent(scalePercent: Int) {
        val clamped = scalePercent.coerceIn(
            AppSettings.MIN_UI_FONT_SCALE_PERCENT,
            AppSettings.MAX_UI_FONT_SCALE_PERCENT,
        )
        updateAndSaveSettings(state.appSettings.copy(uiFontScalePercent = clamped))
        state.statusMessage = state.appLanguage.str("ws_status_ui_font_scale", clamped)
    }

    fun setDefaultDiagramFontFromSettings(spec: DiagramFontSpec) {
        val normalized = spec.copy(fontSizePt = spec.normalizedSizePt)
        updateAndSaveSettings(state.appSettings.copy(defaultDiagramFontSpec = normalized))
        state.statusMessage = state.appLanguage.str(
            "ws_status_default_diag_font",
            normalized.displayLabel,
            normalized.normalizedSizePt,
        )
    }

    fun setAutoCheckpointOnEdit(enabled: Boolean) {
        updateAndSaveSettings(state.appSettings.copy(autoCheckpointOnEdit = enabled))
        state.statusMessage = if (enabled) {
            state.appLanguage.str("ws_status_wal_enabled")
        } else {
            state.appLanguage.str("ws_status_manual_save_enabled")
        }
    }

    fun setDefaultProjectDirectory(directoryPath: String) {
        val cleaned = directoryPath.trim()
        val canonicalDefault = ArkivProjectStorage.defaultProjectsDirectoryPath()
        val stored = if (cleaned == canonicalDefault) "" else cleaned
        updateAndSaveSettings(state.appSettings.copy(defaultProjectDirectory = stored))
        state.projectListRevision++
        state.statusMessage = state.appLanguage.str("ws_status_default_proj_dir", state.effectiveProjectDirectory)
    }

    fun resetSettingsToDefaults() {
        val defaults = AppSettings(
            language = state.appLanguage,
            pinnedProjectPaths = state.pinnedProjectPaths,
        )
        updateAndSaveSettings(defaults)
        state.statusMessage = state.appLanguage.str("ws_status_settings_restored")
    }

    fun snapshotCurrentSettings(): AppSettings = state.appSettings.copy(
        language = state.appLanguage,
        defaultDiagramFontSpec = state.defaultDiagramFontSpec,
        activePerspective = state.activePerspective,
        showGrid = state.showGrid,
        routingMode = state.routingMode,
        activeStylePreset = state.activeStylePreset,
        diagramTheme = state.diagramTheme,
        showBrowserPane = state.showBrowserPane,
        showToolboxPane = state.showToolboxPane,
        showPropertiesPane = state.showPropertiesPane,
        activeRightTab = state.activeRightTab,
        pinnedProjectPaths = state.pinnedProjectPaths,
    )

    fun saveSettingsExplicitly() {
        val current = snapshotCurrentSettings()
        updateAndSaveSettings(current)
        state.statusMessage = state.appLanguage.str("ws_status_settings_saved")
    }

    fun activeDiagramFontSpec(activeDiagram: EaDiagram?): DiagramFontSpec =
        if (activeDiagram != null) {
            DiagramFontSpec.fromStyleEx(activeDiagram.styleEx, state.defaultDiagramFontSpec)
        } else {
            state.defaultDiagramFontSpec
        }

    fun updateDiagramFontSpec(activeDiagram: EaDiagram?, spec: DiagramFontSpec) {
        val normalized = spec.copy(fontSizePt = spec.normalizedSizePt)
        updateAndSaveSettings(snapshotCurrentSettings().copy(defaultDiagramFontSpec = normalized))
        if (activeDiagram != null && state.hasActiveProject) {
            state.repo.saveDiagram(
                activeDiagram.copy(
                    styleEx = normalized.mergeIntoStyleEx(activeDiagram.styleEx),
                ),
            )
            state.modelRevision++
        }
        state.statusMessage = state.appLanguage.str(
            "ws_status_diag_font",
            normalized.displayLabel,
            normalized.normalizedSizePt,
        )
    }

    fun toggleMinimap() {
        state.showMinimap = !state.showMinimap
    }

    fun openSettingsDialog(category: SettingsCategoryTab) {
        state.settingsInitialCategory = category
        state.showSettingsDialog = true
    }

    fun selectPerspective(perspective: EaPerspective) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(activePerspective = perspective))
        state.statusMessage = state.appLanguage.str(
            "app_status_perspective",
            UmlTerminology.perspectiveLabel(perspective, state.appLanguage),
        )
    }

    fun selectStylePreset(preset: ElementStylePreset) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(activeStylePreset = preset))
    }

    fun selectDiagramTheme(theme: DiagramVisualTheme) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(diagramTheme = theme))
        state.statusMessage = state.appLanguage.str(
            "app_status_diagram_theme",
            UmlTerminology.diagramThemeLabel(theme, state.appLanguage),
        )
    }

    fun selectRoutingMode(mode: ConnectorRoutingMode) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(routingMode = mode))
        state.statusMessage = state.appLanguage.str(
            "app_status_routing",
            UmlTerminology.routingModeLabel(mode, state.appLanguage),
        )
    }

    fun cycleRoutingMode() {
        val next = when (state.routingMode) {
            ConnectorRoutingMode.Orthogonal -> ConnectorRoutingMode.Tree
            ConnectorRoutingMode.Tree -> ConnectorRoutingMode.Direct
            ConnectorRoutingMode.Direct -> ConnectorRoutingMode.Orthogonal
        }
        selectRoutingMode(next)
    }

    fun toggleGrid() {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showGrid = !state.showGrid))
    }

    fun setBrowserPaneVisible(visible: Boolean) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showBrowserPane = visible))
    }

    fun toggleBrowserPane() {
        setBrowserPaneVisible(!state.showBrowserPane)
    }

    fun setToolboxPaneVisible(visible: Boolean) {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showToolboxPane = visible))
    }

    fun toggleToolboxPane() {
        setToolboxPaneVisible(!state.showToolboxPane)
    }

    fun togglePropertiesPane() {
        updateAndSaveSettings(snapshotCurrentSettings().copy(showPropertiesPane = !state.showPropertiesPane))
    }

    fun selectRightInspectorTab(tab: String) {
        val normalizedTab = if (tab == "Notes") "Notes" else "Properties"
        updateAndSaveSettings(snapshotCurrentSettings().copy(activeRightTab = normalizedTab))
    }

    fun toggleRightDockTab(tab: String) {
        val normalizedTab = if (tab == "Notes") "Notes" else "Properties"
        if (state.showPropertiesPane && state.activeRightTab == normalizedTab) {
            updateAndSaveSettings(snapshotCurrentSettings().copy(showPropertiesPane = false))
        } else {
            updateAndSaveSettings(
                snapshotCurrentSettings().copy(
                    showPropertiesPane = true,
                    activeRightTab = normalizedTab,
                ),
            )
        }
    }

    fun togglePinProject(path: String) {
        val cleaned = path.trim()
        if (cleaned.isEmpty()) return
        val nextPinned = if (cleaned in state.pinnedProjectPaths) {
            state.pinnedProjectPaths - cleaned
        } else {
            state.pinnedProjectPaths + cleaned
        }
        updateAndSaveSettings(snapshotCurrentSettings().copy(pinnedProjectPaths = nextPinned))
    }
}
