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
import com.example.komposearkiv.core.model.EaTaggedValue
import com.example.komposearkiv.core.model.EaXRef
import com.example.komposearkiv.core.model.ObjectTypeInfo
import com.example.komposearkiv.core.model.PackageTreeNode

/**
 * Core data-access contract for the EA-compatible UML model repository (Fase 0 & Fase 1).
 */
interface ModelRepository {
    // Reference catalogs
    fun getObjectTypes(): List<ObjectTypeInfo>
    fun getDiagramTypes(): List<DiagramTypeInfo>
    fun getConnectorTypes(): List<ConnectorTypeInfo>

    // Packages (t_package)
    fun getPackage(packageId: Int): EaPackage?
    fun getChildPackages(parentId: Int): List<EaPackage>
    fun savePackage(pkg: EaPackage): EaPackage
    fun deletePackage(packageId: Int): Boolean
    fun loadPackageTree(rootParentId: Int = 0): List<PackageTreeNode>

    // Elements (t_object)
    fun getElement(objectId: Int): EaElement?
    fun getElementsByPackage(packageId: Int): List<EaElement>
    fun searchElements(query: String): List<EaElement>
    fun saveElement(element: EaElement): EaElement
    fun deleteElement(objectId: Int): Boolean

    // Attributes (t_attribute)
    fun getAttributes(objectId: Int): List<EaAttribute>
    fun saveAttribute(attribute: EaAttribute): EaAttribute
    fun deleteAttribute(attributeId: Int): Boolean

    // Operations & Parameters (t_operation, t_operationparams)
    fun getOperations(objectId: Int): List<EaOperation>
    fun saveOperation(operation: EaOperation): EaOperation
    fun deleteOperation(operationId: Int): Boolean
    fun saveOperationParam(param: EaOperationParam): EaOperationParam
    fun deleteOperationParam(operationId: Int, name: String): Boolean

    // Connectors (t_connector)
    fun getConnector(connectorId: Int): EaConnector?
    fun getConnectorsForObject(objectId: Int): List<EaConnector>
    fun saveConnector(connector: EaConnector): EaConnector
    fun deleteConnector(connectorId: Int): Boolean

    // Diagrams & Placements (t_diagram, t_diagramobjects, t_diagramlinks)
    fun getDiagram(diagramId: Int): EaDiagram?
    fun getDiagramsByPackage(packageId: Int): List<EaDiagram>
    fun saveDiagram(diagram: EaDiagram): EaDiagram
    fun deleteDiagram(diagramId: Int): Boolean

    fun getDiagramObjects(diagramId: Int): List<EaDiagramObject>
    fun saveDiagramObject(diagramObject: EaDiagramObject): EaDiagramObject
    fun deleteDiagramObject(instanceId: Int): Boolean

    fun getDiagramLinks(diagramId: Int): List<EaDiagramLink>
    fun saveDiagramLink(diagramLink: EaDiagramLink): EaDiagramLink
    fun deleteDiagramLink(instanceId: Int): Boolean

    // Tagged Values & XRefs (t_objectproperties, t_xref)
    fun getTaggedValues(objectId: Int): List<EaTaggedValue>
    fun saveTaggedValue(taggedValue: EaTaggedValue): EaTaggedValue
    fun deleteTaggedValue(propertyId: Int): Boolean

    fun getXRefsForClient(clientGuid: String): List<EaXRef>
    fun saveXRef(xref: EaXRef): EaXRef
    fun deleteXRef(xrefId: String): Boolean

    // Bulk table scans (used by Traceability Matrix & SQL Query Engine)
    fun getAllPackages(): List<EaPackage>
    fun getAllElements(): List<EaElement>
    fun getAllAttributes(): List<EaAttribute>
    fun getAllOperations(): List<EaOperation>
    fun getAllConnectors(): List<EaConnector>
    fun getAllDiagrams(): List<EaDiagram>
    fun getAllTaggedValues(): List<EaTaggedValue>
    fun getAllXRefs(): List<EaXRef>
}
