package com.example.komposearkiv.diagram

import androidx.compose.ui.graphics.Color
import com.example.komposearkiv.core.data.InMemoryModelRepository
import com.example.komposearkiv.core.data.OpenedArkProject
import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.chen.ChenErGeometry
import com.example.komposearkiv.diagram.export.DiagramSvgExporter
import com.example.komposearkiv.diagram.theme.DiagramVisualTheme
import com.example.komposearkiv.i18n.AppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.XmlStringCatalog
import com.example.komposearkiv.settings.AppSettings
import com.example.komposearkiv.workspace.RibbonActionAvailability
import com.example.komposearkiv.workspace.WorkspaceStateHolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DiagramThemeTest {

    @Test
    fun diagramThemePersistenceAndWorkspaceSelectionRoundTrip() {
        assertEquals(DiagramVisualTheme.HighContrastInk, DiagramVisualTheme.DEFAULT)
        assertEquals(DiagramVisualTheme.HighContrastInk, AppSettings().diagramTheme)
        assertEquals(DiagramVisualTheme.HighContrastInk, DiagramVisualTheme.fromStorageKey(null))
        assertEquals(DiagramVisualTheme.HighContrastInk, DiagramVisualTheme.fromStorageKey(""))
        assertEquals(DiagramVisualTheme.HighContrastInk, DiagramVisualTheme.fromStorageKey("UnknownLegacyTheme"))
        assertEquals(DiagramVisualTheme.FluentSlateBlue, DiagramVisualTheme.fromStorageKey("FluentSlateBlue"))
        assertEquals(DiagramVisualTheme.FluentSlateBlue, DiagramVisualTheme.fromStorageKey("  fluentslateblue "))

        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
        try {
            assertEquals(DiagramVisualTheme.HighContrastInk, holder.diagramTheme)

            holder.selectDiagramTheme(DiagramVisualTheme.FluentSlateBlue)
            assertEquals(DiagramVisualTheme.FluentSlateBlue, holder.diagramTheme)
            assertEquals(DiagramVisualTheme.FluentSlateBlue, holder.appSettings.diagramTheme)
            assertTrue(holder.statusMessage.orEmpty().contains("Fluent Azul-Pizarra"))

            val serialized = holder.snapshotCurrentSettings().toPropertyMap(timestampEpochMs = 1766000000000L)
            assertEquals("FluentSlateBlue", serialized[AppSettings.KEY_DIAGRAM_THEME])
            assertTrue(AppSettings.ALL_PROPERTY_KEYS.contains(AppSettings.KEY_DIAGRAM_THEME))

            val restored = AppSettings.fromPropertyMap(serialized)
            assertEquals(DiagramVisualTheme.FluentSlateBlue, restored.diagramTheme)

            val rehydrated = WorkspaceStateHolder(
                initialLanguage = restored.language,
                initialSettings = restored,
                persistSettings = false,
            )
            try {
                assertEquals(DiagramVisualTheme.FluentSlateBlue, rehydrated.diagramTheme)
            } finally {
                rehydrated.dispose()
            }
        } finally {
            holder.dispose()
        }
    }

    @Test
    fun allDiagramNotationsShareCohesiveStrokesAndFillsUnderBothThemes() {
        val (repo, initialDiagId) = SampleUmlModelFactory.createSeededRepository()

        // Add a comprehensive Conceptual Chen ER diagram to the same repository
        val rootPkgId = repo.getAllPackages().first().packageId
        val chenDiagram = repo.saveDiagram(
            EaDiagram(
                packageId = rootPkgId,
                name = "Conceptual Chen Schema",
                diagramType = "Chen ER",
            ),
        )
        val strongEntity = repo.saveElement(
            EaElement(packageId = rootPkgId, name = "CLIENTE", objectType = ChenErGeometry.OBJ_CHEN_ENTITY),
        )
        val weakEntity = repo.saveElement(
            EaElement(packageId = rootPkgId, name = "PEDIDO", objectType = ChenErGeometry.OBJ_CHEN_ENTITY, stereotype = "weak"),
        )
        val relationship = repo.saveElement(
            EaElement(packageId = rootPkgId, name = "realiza", objectType = ChenErGeometry.OBJ_CHEN_RELATIONSHIP, stereotype = "1:N"),
        )
        val specialization = repo.saveElement(
            EaElement(
                packageId = rootPkgId,
                name = "TipoCliente",
                objectType = ChenErGeometry.OBJ_CHEN_SPECIALIZATION,
                stereotype = "disjoint,total",
            ),
        )
        val pkAttr = repo.saveElement(
            EaElement(packageId = rootPkgId, name = "IdCliente", objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE, stereotype = "PK"),
        )
        val commonAttr = repo.saveElement(
            EaElement(packageId = rootPkgId, name = "Nombre", objectType = ChenErGeometry.OBJ_CHEN_ATTRIBUTE),
        )

        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiagram.diagramId, objectId = strongEntity.objectId, rectLeft = 80, rectTop = 100, rectRight = 220, rectBottom = -156))
        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiagram.diagramId, objectId = relationship.objectId, rectLeft = 300, rectTop = 92, rectRight = 430, rectBottom = -164))
        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiagram.diagramId, objectId = weakEntity.objectId, rectLeft = 510, rectTop = 100, rectRight = 650, rectBottom = -156))
        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiagram.diagramId, objectId = specialization.objectId, rectLeft = 110, rectTop = 240, rectRight = 190, rectBottom = -296))
        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiagram.diagramId, objectId = pkAttr.objectId, rectLeft = 40, rectTop = 40, rectRight = 68, rectBottom = -68))
        repo.saveDiagramObject(EaDiagramObject(diagramId = chenDiagram.diagramId, objectId = commonAttr.objectId, rectLeft = 220, rectTop = 40, rectRight = 248, rectBottom = -68))

        repo.saveConnector(EaConnector(connectorType = "ChenLink", startObjectId = strongEntity.objectId, endObjectId = relationship.objectId, diagramId = chenDiagram.diagramId, destCard = "(1,n)", name = "emite"))
        repo.saveConnector(EaConnector(connectorType = "ChenLink", startObjectId = relationship.objectId, endObjectId = weakEntity.objectId, diagramId = chenDiagram.diagramId, destCard = "(1,1)"))
        repo.saveConnector(EaConnector(connectorType = "ChenAttrLink", startObjectId = strongEntity.objectId, endObjectId = pkAttr.objectId, diagramId = chenDiagram.diagramId))
        repo.saveConnector(EaConnector(connectorType = "ChenAttrLink", startObjectId = strongEntity.objectId, endObjectId = commonAttr.objectId, diagramId = chenDiagram.diagramId))
        repo.saveConnector(EaConnector(connectorType = "ChenSpecLink", startObjectId = strongEntity.objectId, endObjectId = specialization.objectId, diagramId = chenDiagram.diagramId))

        val holder = WorkspaceStateHolder(initialLanguage = AppLanguage.ES, persistSettings = false)
        try {
            holder.switchProject(
                OpenedArkProject(
                    projectLabel = "theme-consistency.ark",
                    projectPath = "/tmp/theme-consistency.ark",
                    repository = repo,
                    initialDiagramId = initialDiagId,
                ),
            )

            val allDiagrams = repo.getAllDiagrams()
            assertTrue(allDiagrams.size >= 6, "Expected Logical, Use Case, Sequence, Data Modeling, Architecture, and Chen ER diagrams")

            // Legacy mismatched border/connector stroke hexes that previously caused inconsistent black/blue/green/amber outlines
            val forbiddenDiscordantStrokeHexes = listOf(
                "#12102E",
                "#4B6280",
                "#0078D4",
                "#047857",
                "#059669",
                "#CA8A04",
                "#B45309",
                "#1D4ED8",
            )

            for (diag in allDiagrams) {
                holder.openDiagramInEditor(diag)
                val snapshot = holder.loadActiveDiagramSnapshot()
                assertTrue(snapshot.diagramObjects.isNotEmpty(), "Diagram ${diag.name} should have objects")

                val inkSvg = DiagramSvgExporter.exportToSvg(
                    snapshot = snapshot,
                    diagramName = diag.name,
                    theme = DiagramVisualTheme.HighContrastInk,
                )
                val fluentSvg = DiagramSvgExporter.exportToSvg(
                    snapshot = snapshot,
                    diagramName = diag.name,
                    theme = DiagramVisualTheme.FluentSlateBlue,
                )

                assertNotEquals(inkSvg, fluentSvg, "Switching themes must update SVG output for ${diag.diagramType}")

                // HighContrastInk: uniform #1E293B strokes across every notation
                assertTrue(
                    inkSvg.contains("stroke=\"#1E293B\""),
                    "HighContrastInk must emit #1E293B stroke in ${diag.diagramType} (${diag.name})",
                )
                assertFalse(
                    inkSvg.contains("stroke=\"#2B547E\""),
                    "HighContrastInk must not emit FluentSlateBlue stroke in ${diag.diagramType}",
                )

                // FluentSlateBlue: uniform #2B547E strokes across every notation
                assertTrue(
                    fluentSvg.contains("stroke=\"#2B547E\""),
                    "FluentSlateBlue must emit #2B547E stroke in ${diag.diagramType} (${diag.name})",
                )
                assertFalse(
                    fluentSvg.contains("stroke=\"#1E293B\""),
                    "FluentSlateBlue must not emit HighContrastInk stroke in ${diag.diagramType}",
                )

                for (legacyHex in forbiddenDiscordantStrokeHexes) {
                    assertFalse(
                        inkSvg.contains("stroke=\"$legacyHex\"", ignoreCase = true),
                        "HighContrastInk SVG for ${diag.diagramType} still contains legacy discordant stroke $legacyHex",
                    )
                    assertFalse(
                        fluentSvg.contains("stroke=\"$legacyHex\"", ignoreCase = true),
                        "FluentSlateBlue SVG for ${diag.diagramType} still contains legacy discordant stroke $legacyHex",
                    )
                }

                if (diag.diagramType == "Data Modeling") {
                    // Semantic PK / FK column pill badges inside Physical ERD rows must remain preserved
                    assertTrue(inkSvg.contains(">PK<") && fluentSvg.contains(">PK<"))
                }
            }
        } finally {
            holder.dispose()
        }
    }

    @Test
    fun manualPerElementAndPerConnectorColorOverridesTakePrecedenceOverTheme() {
        val customFillRgb = 0xFDF2F8
        val customBorderRgb = 0xBE123C
        val customTextRgb = 0x881337
        val customLineRgb = 0x7C3AED

        val customClass = EaElement(
            objectId = 1,
            packageId = 1,
            name = "CustomStyledEntity",
            objectType = "Class",
            backcolor = customFillRgb,
            bordercolor = customBorderRgb,
            fontcolor = customTextRgb,
        )
        val themedTable = EaElement(
            objectId = 2,
            packageId = 1,
            name = "DefaultThemedTable",
            objectType = "Table",
            backcolor = -1,
            bordercolor = -1,
            fontcolor = -1,
        )
        val obj1 = EaDiagramObject(instanceId = 1, diagramId = 1, objectId = 1, rectLeft = 40, rectTop = 40, rectRight = 220, rectBottom = -130)
        val obj2 = EaDiagramObject(instanceId = 2, diagramId = 1, objectId = 2, rectLeft = 300, rectTop = 40, rectRight = 480, rectBottom = -130)
        val customConn = EaConnector(
            connectorId = 10,
            connectorType = "Association",
            startObjectId = 1,
            endObjectId = 2,
            diagramId = 1,
            lineColor = customLineRgb,
        )

        val snapshot = DiagramRenderSnapshot(
            diagramObjects = listOf(obj1, obj2),
            elementsById = mapOf(1 to customClass, 2 to themedTable),
            connectors = listOf(customConn),
            attributesByObjectId = emptyMap(),
            operationsByObjectId = emptyMap(),
        )

        for (theme in DiagramVisualTheme.entries) {
            val palette = theme.palette
            assertEquals(Color(0xFFFDF2F8), palette.resolveNodeFill("Class", customFillRgb))
            assertEquals(Color(0xFFBE123C), palette.resolveBorderColor(customBorderRgb))
            assertEquals(Color(0xFF881337), palette.resolveTextColor(customTextRgb))
            assertEquals(Color(0xFF7C3AED), palette.resolveConnectorColor(customLineRgb))

            val svg = DiagramSvgExporter.exportToSvg(
                snapshot = snapshot,
                diagramName = "OverridesCheck",
                theme = theme,
            )
            // Custom element & connector overrides remain intact regardless of theme
            assertTrue(svg.contains("#FDF2F8"))
            assertTrue(svg.contains("#BE123C"))
            assertTrue(svg.contains("#881337"))
            assertTrue(svg.contains("#7C3AED"))
            // Default-styled sibling table adopts the active theme's border and header
            assertTrue(svg.contains(palette.borderStrokeHex))
            assertTrue(svg.contains(palette.headerFillHex))
        }
    }

    @Test
    fun bilingualLocalizationAndRibbonAvailabilityForDiagramThemes() {
        assertTrue(RibbonActionAvailability.NO_PROJECT_OPEN.canChangeDiagramTheme)

        val requiredKeys = listOf(
            "ribbon_theme_prefix",
            "diag_theme_high_contrast_ink",
            "diag_theme_high_contrast_ink_desc",
            "diag_theme_fluent_slate_blue",
            "diag_theme_fluent_slate_blue_desc",
            "app_status_diagram_theme",
            "ws_cmd_theme_high_contrast",
            "ws_cmd_theme_fluent_blue",
            "menu_quick_save_ark",
            "menu_quick_settings",
            "menu_exit_app",
        )
        for (lang in AppLanguage.entries) {
            for (key in requiredKeys) {
                val resolved = XmlStringCatalog.get(lang, key)
                assertTrue(resolved.isNotBlank() && resolved != key, "Missing $lang translation for key '$key'")
            }
            for (theme in DiagramVisualTheme.entries) {
                val label = UmlTerminology.diagramThemeLabel(theme, lang)
                val desc = UmlTerminology.diagramThemeDescription(theme, lang)
                assertTrue(label.isNotBlank())
                assertTrue(desc.isNotBlank())
            }
        }
    }
}
