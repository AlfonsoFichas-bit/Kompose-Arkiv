package com.example.komposearkiv.core.data

import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual object ArkivProjectStorage {
    actual fun openDefaultProject(): OpenedArkProject {
        val defaultFile = File(System.getProperty("user.dir"), "projects/kompose-arkiv.ark")
        return openOrSeedFile(defaultFile)
    }

    actual fun pickAndOpenProject(): OpenedArkProject? {
        val dialog = FileDialog(null as Frame?, "Open .ark Project", FileDialog.LOAD).apply {
            file = "*.ark"
            isVisible = true
        }
        val selectedFile = dialog.file ?: return null
        val dir = dialog.directory ?: System.getProperty("user.dir")
        return openOrSeedFile(File(dir, selectedFile))
    }

    actual fun pickAndSaveProjectCopy(current: ModelRepository): String? {
        val dialog = FileDialog(null as Frame?, "Save .ark Project As", FileDialog.SAVE).apply {
            file = "project.ark"
            isVisible = true
        }
        val selectedFile = dialog.file ?: return null
        val dir = dialog.directory ?: System.getProperty("user.dir")
        val target = File(dir, if (selectedFile.endsWith(".ark", ignoreCase = true)) selectedFile else "$selectedFile.ark")
        if (target.exists()) target.delete()

        val destRepo = SqliteModelRepository(target)
        copyAll(current, destRepo)
        destRepo.close()
        return target.absolutePath
    }

    private fun openOrSeedFile(file: File): OpenedArkProject {
        val repo = SqliteModelRepository(file)
        if (repo.getAllPackages().isEmpty()) {
            val (sample, _) = SampleUmlModelFactory.createSeededRepository()
            copyAll(sample, repo)
        }
        val firstDiagramId = repo.getAllDiagrams().firstOrNull()?.diagramId ?: 1
        return OpenedArkProject(
            repository = repo,
            initialDiagramId = firstDiagramId,
            projectLabel = file.name,
        )
    }

    private fun copyAll(src: ModelRepository, dst: ModelRepository) {
        val pkgIdMap = mutableMapOf<Int, Int>()
        for (pkg in src.getAllPackages()) {
            val mappedParent = if (pkg.parentId == 0) 0 else pkgIdMap[pkg.parentId] ?: 0
            val saved = dst.savePackage(pkg.copy(packageId = 0, parentId = mappedParent))
            pkgIdMap[pkg.packageId] = saved.packageId
        }

        val objIdMap = mutableMapOf<Int, Int>()
        for (el in src.getAllElements()) {
            val mappedPkg = pkgIdMap[el.packageId] ?: 1
            val saved = dst.saveElement(el.copy(objectId = 0, packageId = mappedPkg))
            objIdMap[el.objectId] = saved.objectId

            src.getAttributes(el.objectId).forEach { attr ->
                dst.saveAttribute(attr.copy(id = 0, objectId = saved.objectId))
            }
            src.getOperations(el.objectId).forEach { op ->
                dst.saveOperation(op.copy(operationId = 0, objectId = saved.objectId))
            }
            src.getTaggedValues(el.objectId).forEach { tv ->
                dst.saveTaggedValue(tv.copy(propertyId = 0, objectId = saved.objectId))
            }
        }

        val diagIdMap = mutableMapOf<Int, Int>()
        for (diag in src.getAllDiagrams()) {
            val mappedPkg = pkgIdMap[diag.packageId] ?: 1
            val savedDiag = dst.saveDiagram(diag.copy(diagramId = 0, packageId = mappedPkg))
            diagIdMap[diag.diagramId] = savedDiag.diagramId

            src.getDiagramObjects(diag.diagramId).forEach { placement ->
                val mappedObj = objIdMap[placement.objectId] ?: return@forEach
                dst.saveDiagramObject(placement.copy(instanceId = 0, diagramId = savedDiag.diagramId, objectId = mappedObj))
            }
        }

        val connIdMap = mutableMapOf<Int, Int>()
        for (conn in src.getAllConnectors()) {
            val s = objIdMap[conn.startObjectId] ?: continue
            val e = objIdMap[conn.endObjectId] ?: continue
            val d = diagIdMap[conn.diagramId] ?: 0
            val savedConn = dst.saveConnector(conn.copy(connectorId = 0, startObjectId = s, endObjectId = e, diagramId = d))
            connIdMap[conn.connectorId] = savedConn.connectorId
        }

        for (diag in src.getAllDiagrams()) {
            val mappedDiag = diagIdMap[diag.diagramId] ?: continue
            src.getDiagramLinks(diag.diagramId).forEach { link ->
                val mappedConn = connIdMap[link.connectorId] ?: return@forEach
                dst.saveDiagramLink(link.copy(instanceId = 0, diagramId = mappedDiag, connectorId = mappedConn))
            }
        }
    }
}
