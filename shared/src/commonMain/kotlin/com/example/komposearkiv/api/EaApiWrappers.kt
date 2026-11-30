package com.example.komposearkiv.api

import com.example.komposearkiv.core.data.EaSqlQueryEngine
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaTaggedValue

/**
 * Partial EA COM API wrappers (`Repository`, `Package`, `Element`, `Connector`, `Diagram`, `Collection`, `Session`)
 * aligned with `docs/05-com-api.md` and `docs/09-scripting.md`.
 */

class EaApiSession(
    private val onOutput: (String) -> Unit = {},
) {
    private val logBuffer = mutableListOf<String>()

    val outputs: List<String> get() = logBuffer

    fun output(message: String) {
        logBuffer += message
        onOutput(message)
    }

    fun prompt(message: String, defaultValue: String = ""): String = defaultValue
}

class EaApiAttribute(
    private val repo: ModelRepository,
    internal var data: EaAttribute,
) {
    val attributeId: Int get() = data.id
    var name: String
        get() = data.name
        set(value) { data = data.copy(name = value) }
    var type: String
        get() = data.type
        set(value) { data = data.copy(type = value) }
    var visibility: String
        get() = data.scope
        set(value) { data = data.copy(scope = value) }
    var stereotype: String
        get() = data.stereotype
        set(value) { data = data.copy(stereotype = value) }
    var defaultValue: String
        get() = data.defaultValue
        set(value) { data = data.copy(defaultValue = value) }

    fun update(): Boolean {
        data = repo.saveAttribute(data)
        return true
    }
}

class EaApiMethod(
    private val repo: ModelRepository,
    internal var data: EaOperation,
) {
    val methodId: Int get() = data.operationId
    var name: String
        get() = data.name
        set(value) { data = data.copy(name = value) }
    var returnType: String
        get() = data.returnType
        set(value) { data = data.copy(returnType = value) }
    var visibility: String
        get() = data.scope
        set(value) { data = data.copy(scope = value) }
    var stereotype: String
        get() = data.stereotype
        set(value) { data = data.copy(stereotype = value) }

    val parameters: EaCollection<EaOperationParam> by lazy {
        EaCollection(
            loader = { repo.getOperations(data.objectId).firstOrNull { it.operationId == data.operationId }?.params.orEmpty() },
            creator = { paramName, paramType ->
                val p = EaOperationParam(operationId = data.operationId, name = paramName, type = paramType)
                repo.saveOperationParam(p)
            },
            deleter = { p -> repo.deleteOperationParam(data.operationId, p.name) },
        )
    }

    fun update(): Boolean {
        data = repo.saveOperation(data)
        return true
    }
}

class EaApiConnector(
    private val repo: ModelRepository,
    internal var data: EaConnector,
) {
    val connectorId: Int get() = data.connectorId
    val connectorGuid: String get() = data.eaGuid
    var name: String
        get() = data.name
        set(value) { data = data.copy(name = value) }
    var type: String
        get() = data.connectorType
        set(value) { data = data.copy(connectorType = value) }
    var stereotype: String
        get() = data.stereotype
        set(value) { data = data.copy(stereotype = value) }
    var notes: String
        get() = data.notes
        set(value) { data = data.copy(notes = value) }
    var clientId: Int
        get() = data.startObjectId
        set(value) { data = data.copy(startObjectId = value) }
    var supplierId: Int
        get() = data.endObjectId
        set(value) { data = data.copy(endObjectId = value) }

    fun update(): Boolean {
        data = repo.saveConnector(data)
        return true
    }
}

class EaApiElement(
    private val repo: ModelRepository,
    internal var data: EaElement,
) {
    val elementId: Int get() = data.objectId
    val elementGuid: String get() = data.eaGuid
    var packageId: Int
        get() = data.packageId
        set(value) { data = data.copy(packageId = value) }
    var name: String
        get() = data.name
        set(value) { data = data.copy(name = value) }
    var type: String
        get() = data.objectType
        set(value) { data = data.copy(objectType = value) }
    var stereotype: String
        get() = data.stereotype
        set(value) { data = data.copy(stereotype = value) }
    var notes: String
        get() = data.note
        set(value) { data = data.copy(note = value) }
    var alias: String
        get() = data.alias
        set(value) { data = data.copy(alias = value) }
    var status: String
        get() = data.status
        set(value) { data = data.copy(status = value) }

    val attributes: EaCollection<EaApiAttribute> by lazy {
        EaCollection(
            loader = { repo.getAttributes(data.objectId).map { EaApiAttribute(repo, it) } },
            creator = { attrName, attrType ->
                val saved = repo.saveAttribute(EaAttribute(objectId = data.objectId, name = attrName, type = attrType.ifBlank { "String" }))
                EaApiAttribute(repo, saved)
            },
            deleter = { repo.deleteAttribute(it.attributeId) },
        )
    }

    val methods: EaCollection<EaApiMethod> by lazy {
        EaCollection(
            loader = { repo.getOperations(data.objectId).map { EaApiMethod(repo, it) } },
            creator = { opName, retType ->
                val saved = repo.saveOperation(EaOperation(objectId = data.objectId, name = opName, returnType = retType.ifBlank { "void" }))
                EaApiMethod(repo, saved)
            },
            deleter = { repo.deleteOperation(it.methodId) },
        )
    }

    val connectors: EaCollection<EaApiConnector> by lazy {
        EaCollection(
            loader = { repo.getConnectorsForObject(data.objectId).map { EaApiConnector(repo, it) } },
            creator = { connName, connType ->
                val saved = repo.saveConnector(
                    EaConnector(
                        connectorType = connType.ifBlank { "Association" },
                        name = connName,
                        startObjectId = data.objectId,
                        endObjectId = data.objectId,
                    ),
                )
                EaApiConnector(repo, saved)
            },
            deleter = { repo.deleteConnector(it.connectorId) },
        )
    }

    val taggedValues: EaCollection<EaTaggedValue> by lazy {
        EaCollection(
            loader = { repo.getTaggedValues(data.objectId) },
            creator = { prop, value -> repo.saveTaggedValue(EaTaggedValue(objectId = data.objectId, property = prop, value = value)) },
            deleter = { repo.deleteTaggedValue(it.propertyId) },
        )
    }

    fun update(): Boolean {
        data = repo.saveElement(data)
        return true
    }
}

class EaApiDiagram(
    private val repo: ModelRepository,
    internal var data: EaDiagram,
) {
    val diagramId: Int get() = data.diagramId
    val diagramGuid: String get() = data.eaGuid
    var name: String
        get() = data.name
        set(value) { data = data.copy(name = value) }
    var type: String
        get() = data.diagramType
        set(value) { data = data.copy(diagramType = value) }
    var notes: String
        get() = data.notes
        set(value) { data = data.copy(notes = value) }

    val diagramObjects: EaCollection<EaDiagramObject> by lazy {
        EaCollection(
            loader = { repo.getDiagramObjects(data.diagramId) },
            creator = { objIdStr, _ ->
                val objId = objIdStr.toIntOrNull() ?: 0
                repo.saveDiagramObject(
                    EaDiagramObject(
                        diagramId = data.diagramId,
                        objectId = objId,
                        rectLeft = 100,
                        rectTop = 100,
                        rectRight = 280,
                        rectBottom = 210,
                    ),
                )
            },
            deleter = { repo.deleteDiagramObject(it.instanceId) },
        )
    }

    fun update(): Boolean {
        data = repo.saveDiagram(data)
        return true
    }
}

class EaApiPackage(
    private val repo: ModelRepository,
    internal var data: EaPackage,
) {
    val packageId: Int get() = data.packageId
    val parentId: Int get() = data.parentId
    val packageGuid: String get() = data.eaGuid
    var name: String
        get() = data.name
        set(value) { data = data.copy(name = value) }
    var notes: String
        get() = data.notes
        set(value) { data = data.copy(notes = value) }

    val elements: EaCollection<EaApiElement> by lazy {
        EaCollection(
            loader = { repo.getElementsByPackage(data.packageId).map { EaApiElement(repo, it) } },
            creator = { elName, elType ->
                val saved = repo.saveElement(
                    EaElement(
                        packageId = data.packageId,
                        objectType = elType.ifBlank { "Class" },
                        name = elName,
                    ),
                )
                EaApiElement(repo, saved)
            },
            deleter = { repo.deleteElement(it.elementId) },
        )
    }

    val packages: EaCollection<EaApiPackage> by lazy {
        EaCollection(
            loader = { repo.getChildPackages(data.packageId).map { EaApiPackage(repo, it) } },
            creator = { pkgName, _ ->
                val saved = repo.savePackage(EaPackage(parentId = data.packageId, name = pkgName))
                EaApiPackage(repo, saved)
            },
            deleter = { repo.deletePackage(it.packageId) },
        )
    }

    val diagrams: EaCollection<EaApiDiagram> by lazy {
        EaCollection(
            loader = { repo.getDiagramsByPackage(data.packageId).map { EaApiDiagram(repo, it) } },
            creator = { diagName, diagType ->
                val saved = repo.saveDiagram(
                    EaDiagram(
                        packageId = data.packageId,
                        name = diagName,
                        diagramType = diagType.ifBlank { "Logical" },
                    ),
                )
                EaApiDiagram(repo, saved)
            },
            deleter = { repo.deleteDiagram(it.diagramId) },
        )
    }

    fun update(): Boolean {
        data = repo.savePackage(data)
        return true
    }
}

class EaApiRepository(
    val underlying: ModelRepository,
    var selectedPackageId: Int = 1,
    var selectedElementIds: List<Int> = emptyList(),
) {
    private val visibleOutputPanes = mutableSetOf<String>()

    val models: EaCollection<EaApiPackage> by lazy {
        EaCollection(
            loader = { underlying.getChildPackages(0).map { EaApiPackage(underlying, it) } },
            creator = { name, _ -> EaApiPackage(underlying, underlying.savePackage(EaPackage(parentId = 0, name = name))) },
            deleter = { underlying.deletePackage(it.packageId) },
        )
    }

    fun getTreeSelectedPackage(): EaApiPackage? =
        underlying.getPackage(selectedPackageId)?.let { EaApiPackage(underlying, it) }

    fun getTreeSelectedElements(): EaCollection<EaApiElement> =
        EaCollection(
            loader = { selectedElementIds.mapNotNull { underlying.getElement(it)?.let { el -> EaApiElement(underlying, el) } } },
            creator = { name, type ->
                val saved = underlying.saveElement(EaElement(packageId = selectedPackageId, objectType = type, name = name))
                EaApiElement(underlying, saved)
            },
            deleter = { underlying.deleteElement(it.elementId) },
        )

    fun getElementById(id: Int): EaApiElement? = underlying.getElement(id)?.let { EaApiElement(underlying, it) }

    fun getPackageById(id: Int): EaApiPackage? = underlying.getPackage(id)?.let { EaApiPackage(underlying, it) }

    fun getDiagramById(id: Int): EaApiDiagram? = underlying.getDiagram(id)?.let { EaApiDiagram(underlying, it) }

    fun getConnectorById(id: Int): EaApiConnector? = underlying.getConnector(id)?.let { EaApiConnector(underlying, it) }

    fun ensureOutputVisible(paneName: String) {
        visibleOutputPanes += paneName
    }

    fun isOutputVisible(paneName: String): Boolean = paneName in visibleOutputPanes

    /**
     * Executes SQL over the model and returns EA-compatible XML `<EADATA>` (`docs/05-com-api.md`).
     */
    fun sqlQuery(sql: String): String {
        val result = EaSqlQueryEngine.execute(underlying, sql)
        if (result.error != null) return "<EADATA><Error>${escapeXml(result.error)}</Error></EADATA>"
        return buildString {
            append("<EADATA><Dataset_0><Data>")
            for (row in result.rows) {
                append("<Row>")
                result.columns.forEachIndexed { idx, col ->
                    append("<$col>${escapeXml(row[idx])}</$col>")
                }
                append("</Row>")
            }
            append("</Data></Dataset_0></EADATA>")
        }
    }

    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
