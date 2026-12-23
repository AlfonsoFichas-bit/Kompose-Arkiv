package com.example.komposearkiv.core.data

import com.example.komposearkiv.core.data.sqlite.JdbcSessionHelper
import com.example.komposearkiv.core.data.sqlite.SqliteConnectorDao
import com.example.komposearkiv.core.data.sqlite.SqliteElementAndFeatureDao
import com.example.komposearkiv.core.data.sqlite.SqlitePackageAndDiagramDao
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
import java.io.Closeable
import java.io.File

/**
 * SQLite-backed [ModelRepository] storing UML projects in `.ark` files with batch JOIN queries
 * and re-entrant transaction support for responsive performance on large diagrams.
 *
 * Delegates low-level JDBC operations to cohesive DAOs sharing a single [JdbcSessionHelper]:
 * - [SqlitePackageAndDiagramDao]: `t_package`, `t_diagram`, `t_diagramobjects`, `t_diagramlinks`, batch tree/bundle loads
 * - [SqliteElementAndFeatureDao]: `t_object`, `t_attribute`, `t_operation`, `t_operationparams`, `t_objectproperties`, `t_xref`
 * - [SqliteConnectorDao]: `t_connector`
 */
class SqliteModelRepository(val databaseFile: File) : ModelRepository, Closeable {
    private val session = JdbcSessionHelper(databaseFile)
    private val packageAndDiagramDao = SqlitePackageAndDiagramDao(session)
    private val elementAndFeatureDao = SqliteElementAndFeatureDao(session)
    private val connectorDao = SqliteConnectorDao(session)

    override fun close() = session.close()

    /**
     * Checkpoints SQLite WAL frames directly into the `.ark` file on disk so Ctrl+S / Save .ark
     * guarantees the single `.ark` file is completely up to date and refreshes its modified timestamp.
     */
    fun flushToDisk(): Boolean = session.flushToDisk()

    override fun <T> runInTransaction(block: () -> T): T = session.runInTransaction(block)

    fun resetAllModelData() = session.resetAllModelData()

    override fun getObjectTypes(): List<ObjectTypeInfo> = EaReferenceCatalog.objectTypes
    override fun getDiagramTypes(): List<DiagramTypeInfo> = EaReferenceCatalog.diagramTypes
    override fun getConnectorTypes(): List<ConnectorTypeInfo> = EaReferenceCatalog.connectorTypes

    // Packages
    override fun getPackage(packageId: Int): EaPackage? = packageAndDiagramDao.getPackage(packageId)
    override fun getChildPackages(parentId: Int): List<EaPackage> = packageAndDiagramDao.getChildPackages(parentId)
    override fun getAllPackages(): List<EaPackage> = packageAndDiagramDao.getAllPackages()
    override fun savePackage(pkg: EaPackage): EaPackage = packageAndDiagramDao.savePackage(pkg)
    override fun deletePackage(packageId: Int): Boolean =
        packageAndDiagramDao.deletePackage(packageId, ::getElementsByPackage, ::deleteElement)
    override fun loadPackageTree(rootParentId: Int): List<PackageTreeNode> =
        packageAndDiagramDao.loadPackageTree(rootParentId)
    override fun loadDiagramBundle(diagramId: Int): DiagramModelBundle =
        packageAndDiagramDao.loadDiagramBundle(diagramId)

    // Elements
    override fun getElement(objectId: Int): EaElement? = elementAndFeatureDao.getElement(objectId)
    override fun getElementsByPackage(packageId: Int): List<EaElement> = elementAndFeatureDao.getElementsByPackage(packageId)
    override fun getAllElements(): List<EaElement> = elementAndFeatureDao.getAllElements()
    override fun searchElements(query: String): List<EaElement> = elementAndFeatureDao.searchElements(query)
    override fun saveElement(element: EaElement): EaElement = elementAndFeatureDao.saveElement(element)
    override fun deleteElement(objectId: Int): Boolean =
        elementAndFeatureDao.deleteElement(objectId) { id ->
            connectorDao.getConnectorsForObject(id).forEach { connectorDao.deleteConnector(it.connectorId) }
        }

    // Attributes
    override fun getAttributes(objectId: Int): List<EaAttribute> = elementAndFeatureDao.getAttributes(objectId)
    override fun getAllAttributes(): List<EaAttribute> = elementAndFeatureDao.getAllAttributes()
    override fun saveAttribute(attribute: EaAttribute): EaAttribute = elementAndFeatureDao.saveAttribute(attribute)
    override fun deleteAttribute(attributeId: Int): Boolean = elementAndFeatureDao.deleteAttribute(attributeId)

    // Operations & Params
    override fun getOperations(objectId: Int): List<EaOperation> = elementAndFeatureDao.getOperations(objectId)
    override fun getAllOperations(): List<EaOperation> = elementAndFeatureDao.getAllOperations()
    override fun saveOperation(operation: EaOperation): EaOperation = elementAndFeatureDao.saveOperation(operation)
    override fun deleteOperation(operationId: Int): Boolean = elementAndFeatureDao.deleteOperation(operationId)
    override fun saveOperationParam(param: EaOperationParam): EaOperationParam = elementAndFeatureDao.saveOperationParam(param)
    override fun deleteOperationParam(operationId: Int, name: String): Boolean =
        elementAndFeatureDao.deleteOperationParam(operationId, name)

    // Connectors
    override fun getConnector(connectorId: Int): EaConnector? = connectorDao.getConnector(connectorId)
    override fun getConnectorsForObject(objectId: Int): List<EaConnector> = connectorDao.getConnectorsForObject(objectId)
    override fun getAllConnectors(): List<EaConnector> = connectorDao.getAllConnectors()
    override fun saveConnector(connector: EaConnector): EaConnector = connectorDao.saveConnector(connector)
    override fun deleteConnector(connectorId: Int): Boolean = connectorDao.deleteConnector(connectorId)

    // Diagrams & Placements
    override fun getDiagram(diagramId: Int): EaDiagram? = packageAndDiagramDao.getDiagram(diagramId)
    override fun getDiagramsByPackage(packageId: Int): List<EaDiagram> = packageAndDiagramDao.getDiagramsByPackage(packageId)
    override fun getAllDiagrams(): List<EaDiagram> = packageAndDiagramDao.getAllDiagrams()
    override fun saveDiagram(diagram: EaDiagram): EaDiagram = packageAndDiagramDao.saveDiagram(diagram)
    override fun deleteDiagram(diagramId: Int): Boolean = packageAndDiagramDao.deleteDiagram(diagramId)
    override fun getDiagramObjects(diagramId: Int): List<EaDiagramObject> = packageAndDiagramDao.getDiagramObjects(diagramId)
    override fun saveDiagramObject(diagramObject: EaDiagramObject): EaDiagramObject =
        packageAndDiagramDao.saveDiagramObject(diagramObject)
    override fun deleteDiagramObject(instanceId: Int): Boolean = packageAndDiagramDao.deleteDiagramObject(instanceId)
    override fun getDiagramLinks(diagramId: Int): List<EaDiagramLink> = packageAndDiagramDao.getDiagramLinks(diagramId)
    override fun saveDiagramLink(diagramLink: EaDiagramLink): EaDiagramLink =
        packageAndDiagramDao.saveDiagramLink(diagramLink)
    override fun deleteDiagramLink(instanceId: Int): Boolean = packageAndDiagramDao.deleteDiagramLink(instanceId)

    // Tagged Values & XRefs
    override fun getTaggedValues(objectId: Int): List<EaTaggedValue> = elementAndFeatureDao.getTaggedValues(objectId)
    override fun getAllTaggedValues(): List<EaTaggedValue> = elementAndFeatureDao.getAllTaggedValues()
    override fun saveTaggedValue(taggedValue: EaTaggedValue): EaTaggedValue = elementAndFeatureDao.saveTaggedValue(taggedValue)
    override fun deleteTaggedValue(propertyId: Int): Boolean = elementAndFeatureDao.deleteTaggedValue(propertyId)
    override fun getXRefsForClient(clientGuid: String): List<EaXRef> = elementAndFeatureDao.getXRefsForClient(clientGuid)
    override fun getAllXRefs(): List<EaXRef> = elementAndFeatureDao.getAllXRefs()
    override fun saveXRef(xref: EaXRef): EaXRef = elementAndFeatureDao.saveXRef(xref)
    override fun deleteXRef(xrefId: String): Boolean = elementAndFeatureDao.deleteXRef(xrefId)
}
