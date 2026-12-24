package com.example.komposearkiv.workspace

import androidx.compose.ui.text.TextMeasurer
import com.example.komposearkiv.codegen.CodeEngineering
import com.example.komposearkiv.codegen.CodeLanguage
import com.example.komposearkiv.core.data.ModelNavigationService
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.clipboard.PasteMode
import com.example.komposearkiv.diagram.export.DiagramPngExporter
import com.example.komposearkiv.diagram.export.DiagramSvgExporter
import com.example.komposearkiv.diagram.export.PngFileWriter
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.model.WorkspaceViewMode
import com.example.komposearkiv.ui.components.QuickSearchHit
import com.example.komposearkiv.ui.components.SettingsCategoryTab
import kotlinx.coroutines.launch

/**
 * Handles native PNG/SVG diagram exporting, quick package source code generation,
 * Ctrl+Q command/model omnibox search indexing, and Project Browser package finder matching.
 */
internal class WorkspaceExportAndSearchService(
    private val state: WorkspaceStateHolder,
) {
    fun runExportPng(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot, textMeasurer: TextMeasurer) {
        if (activeDiagram == null && !state.stressTestActive) {
            state.statusMessage = state.appLanguage.str("ws_status_open_diag_for_png")
        } else {
            val diagramName = activeDiagram?.name ?: "stress_diagram"
            val compositeIds = if (state.hasActiveProject && !state.stressTestActive) {
                ModelNavigationService.computeCompositeElementIds(state.repo.getAllDiagrams())
            } else {
                emptySet()
            }
            val bytes = DiagramPngExporter.exportToPngBytes(
                snapshot = activeSnapshot,
                textMeasurer = textMeasurer,
                routingMode = state.routingMode,
                fontSpec = state.activeDiagramFontSpec(activeDiagram),
                theme = state.diagramTheme,
                compositeObjectIds = compositeIds,
            )
            val startDir = state.preferredSaveDirectoryPath
            val scope = state.uiCoroutineScope
            if (scope != null) {
                scope.launch {
                    val savedPath = PngFileWriter.savePngWithDialogAsync(diagramName, bytes, startDir)
                    state.statusMessage = if (savedPath != null) {
                        state.appLanguage.str("ws_status_saved_png", savedPath)
                    } else {
                        state.appLanguage.str("ws_status_png_cancelled")
                    }
                }
            } else {
                val savedPath = PngFileWriter.writePng(diagramName, bytes)
                state.statusMessage = state.appLanguage.str("ws_status_saved_png", savedPath)
            }
        }
    }

    fun runExportSvg(activeDiagram: EaDiagram?, activeSnapshot: DiagramRenderSnapshot) {
        if (activeDiagram == null && !state.stressTestActive) {
            state.statusMessage = state.appLanguage.str("ws_status_open_diag_for_svg")
        } else {
            val diagramName = activeDiagram?.name ?: "stress_diagram"
            val compositeIds = if (state.hasActiveProject && !state.stressTestActive) {
                ModelNavigationService.computeCompositeElementIds(state.repo.getAllDiagrams())
            } else {
                emptySet()
            }
            val svg = DiagramSvgExporter.exportToSvg(
                snapshot = activeSnapshot,
                diagramName = diagramName,
                routingMode = state.routingMode,
                fontSpec = state.activeDiagramFontSpec(activeDiagram),
                theme = state.diagramTheme,
                compositeObjectIds = compositeIds,
            )
            val startDir = state.preferredSaveDirectoryPath
            val scope = state.uiCoroutineScope
            if (scope != null) {
                scope.launch {
                    val savedPath = PngFileWriter.saveSvgWithDialogAsync(diagramName, svg, startDir)
                    state.statusMessage = if (savedPath != null) {
                        state.appLanguage.str("ws_status_saved_svg", savedPath)
                    } else {
                        state.appLanguage.str("ws_status_svg_cancelled")
                    }
                }
            } else {
                val savedPath = PngFileWriter.writeTextExport(diagramName, "svg", svg)
                state.statusMessage = state.appLanguage.str("ws_status_saved_svg", savedPath)
            }
        }
    }

    fun quickGenerateCode(activeDiagram: EaDiagram?, langKey: String) {
        val lang = when (langKey) {
            "JAVA" -> CodeLanguage.JAVA
            "TYPESCRIPT" -> CodeLanguage.TYPESCRIPT
            "PYTHON" -> CodeLanguage.PYTHON
            "SQL_DDL" -> CodeLanguage.SQL_DDL
            else -> CodeLanguage.KOTLIN
        }
        val pkgId = activeDiagram?.packageId ?: state.selectedPackageId
        val code = CodeEngineering.generatePackageSource(state.repo, pkgId, lang)
        val pkgName = state.repo.getPackage(pkgId)?.name ?: "model"
        state.pendingGeneratedCodePreview = lang to code
        state.activeEngineeringSubTab = EngineeringSubTab.CodeEngineering
        state.pushHistory(WorkspaceViewMode.EngineeringTools, state.selectedDiagramId)

        val startDir = state.preferredSaveDirectoryPath
        val scope = state.uiCoroutineScope
        if (scope != null) {
            scope.launch {
                val outPath = PngFileWriter.saveTextWithDialogAsync(
                    defaultFileName = pkgName,
                    extension = lang.extension,
                    content = code,
                    dialogTitle = state.appLanguage.str("filedlg_save_code", lang.label),
                    initialDirectoryPath = startDir,
                )
                state.statusMessage = if (outPath != null) {
                    state.appLanguage.str("ws_status_generated_code", lang.label, outPath)
                } else {
                    state.appLanguage.str("wb_status_generated_pkg", lang.label, pkgId)
                }
            }
        } else {
            val outPath = PngFileWriter.writeTextExport(pkgName, lang.extension, code)
            state.statusMessage = state.appLanguage.str("ws_status_generated_code", lang.label, outPath)
        }
    }

    fun buildQuickSearchHits(
        allDiagrams: List<EaDiagram>,
        activeDiagram: EaDiagram?,
        activeSnapshot: DiagramRenderSnapshot,
        exportTextMeasurer: TextMeasurer,
    ): List<QuickSearchHit> {
        val q = state.searchQuery.trim()
        if (q.isEmpty()) return emptyList()
        val hits = mutableListOf<QuickSearchHit>()
        val lang = state.appLanguage
        val availability = state.resolveRibbonAvailability(activeDiagram, activeSnapshot)
        val commands = buildList<Triple<String, String, () -> Unit>> {
            add(Triple(lang.str("ws_cmd_open_ark"), lang.str("ws_cmd_sub_repo"), { state.promptOpenProject() }))
            add(Triple(lang.str("ws_cmd_new_project"), lang.str("ws_cmd_sub_repo"), { state.showNewProjectDialog = true }))
            add(Triple(lang.str("ws_cmd_open_settings"), lang.str("ws_cmd_sub_prefs"), { state.openSettingsDialog(SettingsCategoryTab.Language) }))
            add(Triple(lang.str("ws_cmd_change_ui_font"), lang.str("ws_cmd_sub_typo"), { state.openSettingsDialog(SettingsCategoryTab.Typography) }))
            add(Triple(lang.str("ws_cmd_theme_high_contrast"), lang.str("ws_cmd_sub_layout"), { state.selectDiagramTheme(DiagramVisualTheme.HighContrastInk) }))
            add(Triple(lang.str("ws_cmd_theme_fluent_blue"), lang.str("ws_cmd_sub_layout"), { state.selectDiagramTheme(DiagramVisualTheme.FluentSlateBlue) }))
            if (availability.canSaveProject) {
                add(Triple(lang.str("ws_cmd_save_ark"), lang.str("ws_cmd_sub_repo")) { state.saveProject() })
                add(Triple(lang.str("ws_cmd_save_copy"), lang.str("ws_cmd_sub_repo")) { state.saveProjectCopy() })
            }
            if (availability.canCloseProject) {
                add(Triple(lang.str("ws_cmd_close_project"), lang.str("ws_cmd_sub_repo")) { state.closeActiveProject() })
            }
            if (availability.canCreateDiagram) {
                add(Triple(lang.str("ws_cmd_open_launcher"), lang.str("ws_cmd_sub_new_diag"), { state.openDiagramLauncherForType("Logical") }))
                add(Triple(lang.str("ws_cmd_new_class_diag"), lang.str("ws_cmd_sub_design"), { state.openDiagramLauncherForType("Logical") }))
                add(Triple(lang.str("ws_cmd_new_seq_diag"), lang.str("ws_cmd_sub_design"), { state.openDiagramLauncherForType("Sequence") }))
                add(Triple(lang.str("ws_cmd_new_er_crowsfoot"), lang.str("ws_cmd_sub_data"), { state.openDiagramLauncherForType("Data Modeling") }))
                add(Triple(lang.str("ws_cmd_new_chen_er"), lang.str("ws_cmd_sub_data"), { state.openDiagramLauncherForType("Chen ER") }))
                add(Triple(lang.str("ws_cmd_new_usecase_diag"), lang.str("ws_cmd_sub_design"), { state.openDiagramLauncherForType("Use Case") }))
                add(Triple(lang.str("ws_cmd_new_activity_diag"), lang.str("ws_cmd_sub_design"), { state.openDiagramLauncherForType("Activity") }))
                add(Triple(lang.str("ws_cmd_new_c4_diag"), lang.str("ws_cmd_sub_arch"), { state.openDiagramLauncherForType("Architecture") }))
            }
            if (availability.canOpenSpecificationManager) {
                add(Triple(lang.str("ws_cmd_open_spec"), lang.str("ws_cmd_sub_portal_design"), { state.pushHistory(WorkspaceViewMode.SpecificationManager, state.selectedDiagramId) }))
            }
            if (availability.canOpenRelationshipMatrix) {
                add(Triple(lang.str("ws_cmd_open_matrix"), lang.str("ws_cmd_sub_portal_trace"), { state.pushHistory(WorkspaceViewMode.RelationshipMatrix, state.selectedDiagramId) }))
            }
            if (availability.canSearchModel) {
                add(Triple(lang.str("ws_cmd_open_sql"), lang.str("ws_cmd_sub_portal_query"), { state.pushHistory(WorkspaceViewMode.SqlModelSearch, state.selectedDiagramId) }))
            }
            if (availability.canOpenCodeEngineering) {
                add(Triple(lang.str("ws_cmd_open_codegen"), lang.str("ws_cmd_sub_wb_dev"), {
                    state.activeEngineeringSubTab = EngineeringSubTab.CodeEngineering
                    state.pushHistory(WorkspaceViewMode.EngineeringTools, state.selectedDiagramId)
                }))
            }
            if (availability.canOpenInterchange) {
                add(Triple(lang.str("ws_cmd_interchange"), lang.str("ws_cmd_sub_publish"), {
                    state.activeEngineeringSubTab = EngineeringSubTab.Interchange
                    state.pushHistory(WorkspaceViewMode.EngineeringTools, state.selectedDiagramId)
                }))
            }
            if (availability.canCopySelection) {
                add(Triple(lang.str("ws_cmd_copy_selection"), lang.str("ws_cmd_sub_design")) { state.copySelectionToClipboard(activeDiagram, activeSnapshot) })
                add(Triple(lang.str("ws_cmd_duplicate_selection"), lang.str("ws_cmd_sub_design")) { state.duplicateSelection(activeDiagram, activeSnapshot) })
            }
            if (availability.canPasteClipboard) {
                add(Triple(lang.str("ws_cmd_paste_new"), lang.str("ws_cmd_sub_design")) { state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsNew) })
                add(Triple(lang.str("ws_cmd_paste_link"), lang.str("ws_cmd_sub_design")) { state.pasteFromClipboard(activeDiagram, activeSnapshot, PasteMode.AsLink) })
            }
            if (availability.canAutoLayout) {
                add(Triple(lang.str("ws_cmd_autolayout"), lang.str("ws_cmd_sub_layout"), { state.runAutoLayout(activeDiagram, activeSnapshot, false) }))
            }
            if (availability.canTransformToPhysicalErd) {
                add(Triple(lang.str("ws_cmd_transform_mda"), lang.str("ws_cmd_sub_data"), { state.runMdaTransformToPhysicalErd(activeDiagram) }))
            }
            if (availability.canFindInDiagrams) {
                add(Triple(lang.str("ws_cmd_find_in_diagrams"), lang.str("ws_cmd_sub_portal_trace"), { state.openFindInDiagramsDialog() }))
            }
            if (availability.canExportDiagram) {
                add(Triple(lang.str("ws_cmd_export_svg"), lang.str("ws_cmd_sub_publish"), { runExportSvg(activeDiagram, activeSnapshot) }))
                add(Triple(lang.str("ws_cmd_export_png"), lang.str("ws_cmd_sub_publish"), { runExportPng(activeDiagram, activeSnapshot, exportTextMeasurer) }))
            }
        }
        commands.filter { it.first.contains(q, ignoreCase = true) || it.second.contains(q, ignoreCase = true) }
            .take(6)
            .forEachIndexed { i, (title, sub, action) ->
                hits += QuickSearchHit("cmd_$i", lang.str("ws_hit_cat_cmd"), title, sub, action)
            }

        if (!availability.hasActiveProject) {
            return hits
        }

        allDiagrams.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.diagramType.contains(q, ignoreCase = true) ||
                UmlTerminology.diagramTypeTitle(it.diagramType, lang).contains(q, ignoreCase = true)
        }
            .take(5)
            .forEach { d ->
                hits += QuickSearchHit(
                    id = "diag_${d.diagramId}",
                    category = lang.str("ws_hit_cat_diag"),
                    title = d.name,
                    subtitle = UmlTerminology.diagramTypeTitle(d.diagramType, lang),
                    onInvoke = { state.openDiagramInEditor(d) },
                )
            }

        state.repo.searchElements(q).take(6).forEach { el ->
            val typeLabel = UmlTerminology.objectTypeLabel(el.objectType, lang)
            val qualBadge = UmlTerminology.elementQualifierBadge(el.objectType, el.stereotype, el.multiplicity, lang)
            hits += QuickSearchHit(
                id = "el_${el.objectId}",
                category = el.objectType.take(4).uppercase(),
                title = el.name,
                subtitle = "$typeLabel $qualBadge".trim(),
                onInvoke = {
                    state.browserSelectedElementId = el.objectId
                    state.selectedObjectIds = setOf(el.objectId)
                    val hostDiag = allDiagrams.firstOrNull { d ->
                        state.repo.getDiagramObjects(d.diagramId).any { it.objectId == el.objectId }
                    }
                    if (hostDiag != null) {
                        state.openDiagramInEditor(hostDiag)
                        state.selectedObjectIds = setOf(el.objectId)
                    }
                },
            )
        }
        return hits
    }

    /**
     * Builds structural repository matches exclusively for the Document Bar `Find Package...` input
     * (Packages, Package Diagrams, and Repository Elements — keeping it distinct from the Ctrl+Q Command Omnibox).
     */
    fun buildPackageFinderHits(
        allPackages: List<EaPackage>,
        allDiagrams: List<EaDiagram>,
    ): List<QuickSearchHit> {
        if (!state.hasActiveProject) return emptyList()
        val q = state.packageFilterQuery.trim()
        if (q.isEmpty()) return emptyList()

        val lang = state.appLanguage
        val pkgById = allPackages.associateBy { it.packageId }
        val hits = mutableListOf<QuickSearchHit>()

        allPackages
            .filter { it.name.contains(q, ignoreCase = true) }
            .take(5)
            .forEach { pkg ->
                val parentName = pkgById[pkg.parentId]?.name
                hits += QuickSearchHit(
                    id = "pkg_${pkg.packageId}",
                    category = lang.str("ws_hit_cat_pkg"),
                    title = pkg.name,
                    subtitle = if (parentName != null) {
                        lang.str("ws_pkg_in_parent", parentName)
                    } else {
                        lang.str("ws_pkg_root")
                    },
                    onInvoke = {
                        val chain = mutableSetOf(pkg.packageId)
                        var cursor = pkg.parentId
                        while (cursor > 0) {
                            chain += cursor
                            cursor = pkgById[cursor]?.parentId ?: 0
                        }
                        state.expandedPackageIds = state.expandedPackageIds + chain
                        state.selectedPackageId = pkg.packageId
                        state.showBrowserPane = true
                        state.statusMessage = lang.str("ws_status_selected_pkg", pkg.name)
                    },
                )
            }

        allDiagrams
            .filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.diagramType.contains(q, ignoreCase = true) ||
                    UmlTerminology.diagramTypeTitle(it.diagramType, lang).contains(q, ignoreCase = true)
            }
            .take(4)
            .forEach { diag ->
                val hostPkg = pkgById[diag.packageId]?.name ?: lang.str("ws_default_root_model")
                val diagTitle = UmlTerminology.diagramTypeTitle(diag.diagramType, lang)
                hits += QuickSearchHit(
                    id = "pdiag_${diag.diagramId}",
                    category = lang.str("ws_hit_cat_diag"),
                    title = diag.name,
                    subtitle = "$diagTitle • $hostPkg",
                    onInvoke = { state.openDiagramInEditor(diag) },
                )
            }

        state.repo.searchElements(q).take(4).forEach { el ->
            val hostPkg = pkgById[el.packageId]?.name ?: lang.str("ws_default_root_model")
            val typeLabel = UmlTerminology.objectTypeLabel(el.objectType, lang)
            val qualBadge = UmlTerminology.elementQualifierBadge(el.objectType, el.stereotype, el.multiplicity, lang)
            val fullType = "$typeLabel $qualBadge".trim()
            hits += QuickSearchHit(
                id = "pel_${el.objectId}",
                category = el.objectType.take(4).uppercase(),
                title = el.name,
                subtitle = lang.str("ws_el_in_pkg", fullType, hostPkg),
                onInvoke = {
                    state.showBrowserPane = true
                    state.expandedPackageIds = state.expandedPackageIds + el.packageId
                    state.selectedPackageId = el.packageId
                    state.browserSelectedElementId = el.objectId
                    state.showPropertiesPane = true
                    val hostDiag = allDiagrams.firstOrNull { d ->
                        state.repo.getDiagramObjects(d.diagramId).any { it.objectId == el.objectId }
                    }
                    if (hostDiag != null) {
                        state.openDiagramInEditor(hostDiag)
                        state.selectedObjectIds = setOf(el.objectId)
                    }
                },
            )
        }

        return hits
    }
}
