package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.model.ConnectorTypeInfo
import com.example.komposearkiv.core.model.DiagramTypeInfo
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaConnector
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.core.model.EaDiagramLink
import com.example.komposearkiv.core.model.EaDiagramObject
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaOperationParam
import com.example.komposearkiv.core.model.EaPackage
import com.example.komposearkiv.core.model.EaReferenceCatalog
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.core.model.EaXRef
import com.example.komposearkiv.core.model.ObjectTypeInfo
import com.example.komposearkiv.core.model.PackageTreeNode

/**
 * Thread-safe-oriented, deterministic in-memory implementation of [ModelRepository].
 * Suitable for `commonMain`, unit tests, and as a fast local cache before SQLite persistence.
 */
class InMemoryModelRepository : ModelRepository {
    private var nextPackageId = 1
    private var nextObjectId = 1
    private var nextAttributeId = 1
    private var nextOperationId = 1
    private var nextConnectorId = 1
    private var nextDiagramId = 1
    private var nextDiagramObjectInstanceId = 1
    private var nextDiagramLinkInstanceId = 1
    private var nextPropertyId = 1
    private var guidCounter = 1

    private val packages = linkedMapOf<Int, EaPackage>()
    private val elements = linkedMapOf<Int, EaElement>()
    private val attributes = linkedMapOf<Int, EaAttribute>()
    private val operations = linkedMapOf<Int, EaOperation>()
    private val operationParams = linkedMapOf<Pair<Int, String>, EaOperationParam>()
    private val connectors = linkedMapOf<Int, EaConnector>()
    private val diagrams = linkedMapOf<Int, EaDiagram>()
    private val diagramObjects = linkedMapOf<Int, EaDiagramObject>()
    private val diagramLinks = linkedMapOf<Int, EaDiagramLink>()
    private val taggedValues = linkedMapOf<Int, EaTaggedValue>()
    private val xrefs = linkedMapOf<String, EaXRef>()

    override fun getObjectTypes(): List<ObjectTypeInfo> = EaReferenceCatalog.objectTypes
    override fun getDiagramTypes(): List<DiagramTypeInfo> = EaReferenceCatalog.diagramTypes
    override fun getConnectorTypes(): List<ConnectorTypeInfo> = EaReferenceCatalog.connectorTypes

    override fun getPackage(packageId: Int): EaPackage? = packages[packageId]

    override fun getChildPackages(parentId: Int): List<EaPackage> =
        packages.values
            .filter { it.parentId == parentId }
            .sortedWith(compareBy<EaPackage> { it.tpos }.thenBy { it.packageId })

    override fun savePackage(pkg: EaPackage): EaPackage {
        val id = if (pkg.packageId > 0) pkg.packageId else nextPackageId++
        if (id >= nextPackageId) nextPackageId = id + 1
        val saved = pkg.copy(
            packageId = id,
            eaGuid = pkg.eaGuid.ifBlank { generateGuid() },
        )
        packages[id] = saved
        return saved
    }

    override fun deletePackage(packageId: Int): Boolean {
        if (packageId !in packages) return false
        getChildPackages(packageId).forEach { deletePackage(it.packageId) }
        getElementsByPackage(packageId).forEach { deleteElement(it.objectId) }
        getDiagramsByPackage(packageId).forEach { deleteDiagram(it.diagramId) }
        packages.remove(packageId)
        return true
    }

    override fun loadPackageTree(rootParentId: Int): List<PackageTreeNode> =
        getChildPackages(rootParentId).map { pkg ->
            PackageTreeNode(
                pkg = pkg,
                children = loadPackageTree(pkg.packageId),
                elements = getElementsByPackage(pkg.packageId),
                diagrams = getDiagramsByPackage(pkg.packageId),
            )
        }

    override fun getElement(objectId: Int): EaElement? = elements[objectId]

    override fun getElementsByPackage(packageId: Int): List<EaElement> =
        elements.values
            .filter { it.packageId == packageId }
            .sortedWith(compareBy<EaElement> { it.tpos }.thenBy { it.objectId })

    override fun searchElements(query: String): List<EaElement> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return elements.values.toList()
        return elements.values.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.alias.contains(trimmed, ignoreCase = true) ||
                it.stereotype.contains(trimmed, ignoreCase = true) ||
                it.note.contains(trimmed, ignoreCase = true)
        }
    }

    override fun saveElement(element: EaElement): EaElement {
        val id = if (element.objectId > 0) element.objectId else nextObjectId++
        if (id >= nextObjectId) nextObjectId = id + 1
        val saved = element.copy(
            objectId = id,
            eaGuid = element.eaGuid.ifBlank { generateGuid() },
        )
        elements[id] = saved
        return saved
    }

    override fun deleteElement(objectId: Int): Boolean {
        val removed = elements.remove(objectId) ?: return false
        attributes.values.filter { it.objectId == objectId }.map { it.id }.forEach { attributes.remove(it) }
        operations.values.filter { it.objectId == objectId }.map { it.operationId }.forEach { deleteOperation(it) }
        connectors.values
            .filter { it.startObjectId == objectId || it.endObjectId == objectId }
            .map { it.connectorId }
            .forEach { deleteConnector(it) }
        diagramObjects.values
            .filter { it.objectId == objectId }
            .map { it.instanceId }
            .forEach { diagramObjects.remove(it) }
        taggedValues.values
            .filter { it.objectId == objectId }
            .map { it.propertyId }
            .forEach { taggedValues.remove(it) }
        if (removed.eaGuid.isNotBlank()) {
            xrefs.values.filter { it.client == removed.eaGuid }.map { it.xrefId }.forEach { xrefs.remove(it) }
        }
        return true
    }

    override fun getAttributes(objectId: Int): List<EaAttribute> =
        attributes.values
            .filter { it.objectId == objectId }
            .sortedWith(compareBy<EaAttribute> { it.pos }.thenBy { it.id })

    override fun saveAttribute(attribute: EaAttribute): EaAttribute {
        val id = if (attribute.id > 0) attribute.id else nextAttributeId++
        if (id >= nextAttributeId) nextAttributeId = id + 1
        val saved = attribute.copy(
            id = id,
            eaGuid = attribute.eaGuid.ifBlank { generateGuid() },
        )
        attributes[id] = saved
        return saved
    }

    override fun deleteAttribute(attributeId: Int): Boolean = attributes.remove(attributeId) != null

    override fun getOperations(objectId: Int): List<EaOperation> =
        operations.values
            .filter { it.objectId == objectId }
            .sortedWith(compareBy<EaOperation> { it.pos }.thenBy { it.operationId })
            .map { op ->
                op.copy(
                    params = operationParams.values
                        .filter { it.operationId == op.operationId }
                        .sortedBy { it.pos },
                )
            }

    override fun saveOperation(operation: EaOperation): EaOperation {
        val id = if (operation.operationId > 0) operation.operationId else nextOperationId++
        if (id >= nextOperationId) nextOperationId = id + 1
        val saved = operation.copy(
            operationId = id,
            eaGuid = operation.eaGuid.ifBlank { generateGuid() },
        )
        operations[id] = saved.copy(params = emptyList())
        saved.params.forEach { param ->
            saveOperationParam(param.copy(operationId = id))
        }
        return getOperations(saved.objectId).first { it.operationId == id }
    }

    override fun deleteOperation(operationId: Int): Boolean {
        if (operations.remove(operationId) == null) return false
        operationParams.keys.filter { it.first == operationId }.forEach { operationParams.remove(it) }
        return true
    }

    override fun saveOperationParam(param: EaOperationParam): EaOperationParam {
        val saved = param.copy(eaGuid = param.eaGuid.ifBlank { generateGuid() })
        operationParams[saved.operationId to saved.name] = saved
        return saved
    }

    override fun deleteOperationParam(operationId: Int, name: String): Boolean =
        operationParams.remove(operationId to name) != null

    override fun getConnector(connectorId: Int): EaConnector? = connectors[connectorId]

    override fun getConnectorsForObject(objectId: Int): List<EaConnector> =
        connectors.values.filter { it.startObjectId == objectId || it.endObjectId == objectId }

    override fun saveConnector(connector: EaConnector): EaConnector {
        val id = if (connector.connectorId > 0) connector.connectorId else nextConnectorId++
        if (id >= nextConnectorId) nextConnectorId = id + 1
        val saved = connector.copy(
            connectorId = id,
            eaGuid = connector.eaGuid.ifBlank { generateGuid() },
        )
        connectors[id] = saved
        return saved
    }

    override fun deleteConnector(connectorId: Int): Boolean {
        if (connectors.remove(connectorId) == null) return false
        diagramLinks.values
            .filter { it.connectorId == connectorId }
            .map { it.instanceId }
            .forEach { diagramLinks.remove(it) }
        return true
    }

    override fun getDiagram(diagramId: Int): EaDiagram? = diagrams[diagramId]

    override fun getDiagramsByPackage(packageId: Int): List<EaDiagram> =
        diagrams.values
            .filter { it.packageId == packageId }
            .sortedWith(compareBy<EaDiagram> { it.tpos }.thenBy { it.diagramId })

    override fun saveDiagram(diagram: EaDiagram): EaDiagram {
        val id = if (diagram.diagramId > 0) diagram.diagramId else nextDiagramId++
        if (id >= nextDiagramId) nextDiagramId = id + 1
        val saved = diagram.copy(
            diagramId = id,
            eaGuid = diagram.eaGuid.ifBlank { generateGuid() },
        )
        diagrams[id] = saved
        return saved
    }

    override fun deleteDiagram(diagramId: Int): Boolean {
        if (diagrams.remove(diagramId) == null) return false
        diagramObjects.values
            .filter { it.diagramId == diagramId }
            .map { it.instanceId }
            .forEach { diagramObjects.remove(it) }
        diagramLinks.values
            .filter { it.diagramId == diagramId }
            .map { it.instanceId }
            .forEach { diagramLinks.remove(it) }
        return true
    }

    override fun getDiagramObjects(diagramId: Int): List<EaDiagramObject> =
        diagramObjects.values
            .filter { it.diagramId == diagramId }
            .sortedWith(compareBy<EaDiagramObject> { it.sequence }.thenBy { it.instanceId })

    override fun saveDiagramObject(diagramObject: EaDiagramObject): EaDiagramObject {
        val id = if (diagramObject.instanceId > 0) diagramObject.instanceId else nextDiagramObjectInstanceId++
        if (id >= nextDiagramObjectInstanceId) nextDiagramObjectInstanceId = id + 1
        val saved = diagramObject.copy(instanceId = id)
        diagramObjects[id] = saved
        return saved
    }

    override fun deleteDiagramObject(instanceId: Int): Boolean = diagramObjects.remove(instanceId) != null

    override fun getDiagramLinks(diagramId: Int): List<EaDiagramLink> =
        diagramLinks.values
            .filter { it.diagramId == diagramId }
            .sortedBy { it.instanceId }

    override fun saveDiagramLink(diagramLink: EaDiagramLink): EaDiagramLink {
        val id = if (diagramLink.instanceId > 0) diagramLink.instanceId else nextDiagramLinkInstanceId++
        if (id >= nextDiagramLinkInstanceId) nextDiagramLinkInstanceId = id + 1
        val saved = diagramLink.copy(instanceId = id)
        diagramLinks[id] = saved
        return saved
    }

    override fun deleteDiagramLink(instanceId: Int): Boolean = diagramLinks.remove(instanceId) != null

    override fun getTaggedValues(objectId: Int): List<EaTaggedValue> =
        taggedValues.values.filter { it.objectId == objectId }

    override fun saveTaggedValue(taggedValue: EaTaggedValue): EaTaggedValue {
        val id = if (taggedValue.propertyId > 0) taggedValue.propertyId else nextPropertyId++
        if (id >= nextPropertyId) nextPropertyId = id + 1
        val saved = taggedValue.copy(
            propertyId = id,
            eaGuid = taggedValue.eaGuid.ifBlank { generateGuid() },
        )
        taggedValues[id] = saved
        return saved
    }

    override fun deleteTaggedValue(propertyId: Int): Boolean = taggedValues.remove(propertyId) != null

    override fun getXRefsForClient(clientGuid: String): List<EaXRef> =
        xrefs.values.filter { it.client == clientGuid }

    override fun saveXRef(xref: EaXRef): EaXRef {
        val id = xref.xrefId.ifBlank { generateGuid() }
        val saved = xref.copy(xrefId = id)
        xrefs[id] = saved
        return saved
    }

    override fun deleteXRef(xrefId: String): Boolean = xrefs.remove(xrefId) != null

    override fun getAllPackages(): List<EaPackage> = packages.values.toList()
    override fun getAllElements(): List<EaElement> = elements.values.toList()
    override fun getAllAttributes(): List<EaAttribute> = attributes.values.toList()
    override fun getAllOperations(): List<EaOperation> =
        operations.values.map { op ->
            op.copy(
                params = operationParams.values
                    .filter { it.operationId == op.operationId }
                    .sortedBy { it.pos },
            )
        }
    override fun getAllConnectors(): List<EaConnector> = connectors.values.toList()
    override fun getAllDiagrams(): List<EaDiagram> = diagrams.values.toList()
    override fun getAllTaggedValues(): List<EaTaggedValue> = taggedValues.values.toList()
    override fun getAllXRefs(): List<EaXRef> = xrefs.values.toList()

    private fun generateGuid(): String {
        val seq = guidCounter++
        val hex = seq.toString(16).padStart(12, '0').uppercase()
        return "{ARKIV-0000-0000-0000-$hex}"
    }
}
