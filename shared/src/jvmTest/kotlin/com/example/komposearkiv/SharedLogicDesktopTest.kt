package com.example.komposearkiv

import com.example.komposearkiv.core.data.SampleUmlModelFactory
import com.example.komposearkiv.diagram.canvas.DiagramRenderSnapshot
import com.example.komposearkiv.diagram.export.DiagramSvgExporter
import com.example.komposearkiv.diagram.export.PngFileWriter
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedLogicDesktopTest {

    @Test
    fun pngAndSvgWritersPersistValidFilesOnJvm() {
        val (repo, diagId) = SampleUmlModelFactory.createSeededRepository()
        val placements = repo.getDiagramObjects(diagId)
        val elements = placements.mapNotNull { repo.getElement(it.objectId) }.associateBy { it.objectId }
        val snapshot = DiagramRenderSnapshot(
            diagramObjects = placements,
            elementsById = elements,
            attributesByObjectId = elements.keys.associateWith { repo.getAttributes(it) },
            operationsByObjectId = elements.keys.associateWith { repo.getOperations(it) },
            connectors = repo.getAllConnectors().filter { it.startObjectId in elements && it.endObjectId in elements },
        )

        val svgContent = DiagramSvgExporter.exportToSvg(snapshot, "Test_Export_SVG")
        val svgPath = PngFileWriter.writeTextExport("Test_Export_SVG", "svg", svgContent)
        val svgFile = File(svgPath)
        assertTrue(svgFile.exists())
        assertTrue(svgFile.readText().contains("<svg"))
        svgFile.delete()

        // Minimal valid 1x1 PNG header signature check via writePng
        val samplePngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val pngPath = PngFileWriter.writePng("Test_Export_PNG", samplePngHeader)
        val pngFile = File(pngPath)
        assertTrue(pngFile.exists())
        assertEquals(8, pngFile.readBytes().size)
        pngFile.delete()
    }

    @Test
    fun systemFontRegistryEnumeratesAndResolvesInstalledFontsOnJvm() {
        val families = com.example.komposearkiv.diagram.typography.SystemFontRegistry.availableFontFamilies()
        assertTrue(families.isNotEmpty(), "Expected OS/JDK installed font families to be non-empty")
        assertTrue(families.none { it.equals("dialog", ignoreCase = true) })
        val firstFamily = families.first()
        val resolvedRegular = com.example.komposearkiv.diagram.typography.SystemFontRegistry.resolveFontFamily(firstFamily, bold = false)
        val resolvedBold = com.example.komposearkiv.diagram.typography.SystemFontRegistry.resolveFontFamily(firstFamily, bold = true)
        assertTrue(resolvedRegular != androidx.compose.ui.text.font.FontFamily.Default)
        assertTrue(resolvedBold != androidx.compose.ui.text.font.FontFamily.Default)
        assertEquals(
            androidx.compose.ui.text.font.FontFamily.Monospace,
            com.example.komposearkiv.diagram.typography.SystemFontRegistry.resolveFontFamily("Monospaced"),
        )
        // Ensure no temporary unit test .ark remains in projects/
        File("projects/test-chen-unit.ark").takeIf { it.exists() }?.delete()
    }

    @Test
    fun sqlitePersistsConnectorWaypointsRolesAndCompositeDiagramParentId() {
        val tempArk = File.createTempFile("arkiv-ea-features-", ".ark")
        try {
            val sqliteRepo = com.example.komposearkiv.core.data.SqliteModelRepository(tempArk)
            val pkg = sqliteRepo.savePackage(com.example.komposearkiv.core.model.EaPackage(name = "Core", parentId = 0))
            val compA = sqliteRepo.saveElement(com.example.komposearkiv.core.model.EaElement(packageId = pkg.packageId, objectType = "Component", name = "AuthService"))
            val compB = sqliteRepo.saveElement(com.example.komposearkiv.core.model.EaElement(packageId = pkg.packageId, objectType = "Component", name = "TokenStore"))
            val childDiag = com.example.komposearkiv.core.data.ModelNavigationService.createCompositeChildDiagram(sqliteRepo, compA)
            val styleWithBends = com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec.encodeWaypoints(
                "",
                listOf(androidx.compose.ui.geometry.Offset(220f, 145f), androidx.compose.ui.geometry.Offset(310f, 260f)),
            )
            val savedConn = sqliteRepo.saveConnector(
                com.example.komposearkiv.core.model.EaConnector(
                    connectorType = "Dependency",
                    startObjectId = compA.objectId,
                    endObjectId = compB.objectId,
                    sourceRole = "caller",
                    destRole = "provider",
                    styleEx = styleWithBends,
                    diagramId = childDiag.diagramId,
                ),
            )
            sqliteRepo.close()

            val reopened = com.example.komposearkiv.core.data.SqliteModelRepository(tempArk)
            val loadedChild = com.example.komposearkiv.core.data.ModelNavigationService.findCompositeChildDiagram(reopened, compA.objectId)
            kotlin.test.assertNotNull(loadedChild)
            assertEquals(compA.objectId, loadedChild.parentId)

            val loadedConn = reopened.getConnector(savedConn.connectorId)
            kotlin.test.assertNotNull(loadedConn)
            assertEquals("caller", loadedConn.sourceRole)
            assertEquals("provider", loadedConn.destRole)
            val bends = com.example.komposearkiv.diagram.canvas.ConnectorWaypointCodec.decodeWaypoints(loadedConn.styleEx)
            assertEquals(2, bends.size)
            assertEquals(220f, bends[0].x, 0.05f)
            assertEquals(260f, bends[1].y, 0.05f)
            reopened.close()
        } finally {
            tempArk.delete()
            File("${tempArk.absolutePath}-wal").delete()
            File("${tempArk.absolutePath}-shm").delete()
        }
    }

    @Test
    fun slf4jProviderIsBoundCleanlyWithoutMissingProviderWarning() {
        val originalErr = System.err
        val capturedErr = java.io.ByteArrayOutputStream()
        val loggerName = try {
            System.setErr(java.io.PrintStream(capturedErr, true, Charsets.UTF_8))
            org.slf4j.LoggerFactory.getILoggerFactory()::class.java.simpleName
        } finally {
            System.setErr(originalErr)
        }
        val errOutput = capturedErr.toString(Charsets.UTF_8)
        kotlin.test.assertFalse(
            errOutput.contains("No SLF4J providers were found"),
            "Expected slf4j-nop provider to suppress SLF4J warning, got: $errOutput",
        )
        assertTrue(loggerName.isNotBlank())
    }
}