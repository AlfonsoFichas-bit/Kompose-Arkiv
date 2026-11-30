# 05 — API COM (Interop.EA)

## Fuente

- `EA.tlb` (type library COM).
- `Interop.EA.dll` (assembly .NET de interop, v2.10.238.1, MVID `ba1e88e5-...`).

## Estadísticas del assembly

- 440 tipos (TypeDef).
- 6583 métodos (MethodDef).
- 354 campos.
- 259 PropertyMaps, 2576 propiedades.
- 310 InterfaceImpl.
- 13 MemberRefs.
- Metadata completa (ECMA-335 v4.0.30319).

## Patrón de tipos

Para cada entidad existe:
- Una interfaz COM `I<Entity>` (ej. `IElement`, `IPackage`).
- Una clase dual `IDual<Entity>` (automatización, dispinterface).
- Una clase cocreatable `<Entity>Class` / `<Entity>`.

Ejemplo: `Element`, `IElement`, `IDualElement`, `ElementClass`.

## Entidades principales (extracto)

Ver listado completo en `docs/interop_ea_types.txt` (440 tipos). Incluye:

- **Modelo**: `Package`, `Element`, `Connector`, `Attribute`, `Method`, `Parameter`, `Operation`, `Diagram`, `DiagramObject`, `DiagramLink`, `TaggedValue`, `Constraint`, `Stereotype`, `Author`, `Client`, `Resource`, `Risk`, `Issue`, `Task`, `Requirement`, `Term`, `Scenario`, `ScenarioStep`, `ScenarioExtension`, `Effort`, `Metric`, `CustomProperty`.
- **Repositorio**: `Repository`, `Collection`, `Project`, `ProjectIssues`, `ProjectResource`, `ProjectRole`, `EAContext`, `EASelection`, `SearchWindow`.
- **Diagramación**: `DiagramEditor`, `Chart`, `ChartSeries`, `ChartAxis`, etc.
- **Documentación**: `DocumentGenerator`.
- **Datos/MDA**: `Datatype`, `ModelType`, `SchemaComposer`, `SchemaNamespace`, `SchemaProfile`, `SchemaProperty`, `SchemaType`.
- **Minería/Code**: `CodeObject`.
- **Data Miner**: `DataMiner`, `DataMinerManager`, `DataSet`, `DMAction`, `DMArray`, `DMConnection`, `DMScript`.
- **Ejecución**: `Simulation`, `ModelWatcher`, `Partition`, `Swimlane*`, `Transition`.
- **Tipos de enumeración**: `ChartType`, `ObjectType`, `ModelTypeEnum`, `EnumXMIType`, etc.

## Convención de uso (scripts)

```javascript
// JScript
var thePackage as EA.Package;
thePackage = Repository.GetTreeSelectedPackage();
var elements as EA.Collection;
elements = thePackage.Elements;
var e as EA.Element;
e = elements.AddNew("Login", "UseCase");
e.Update();
```

## Pseudocódigo del API (wrapper)

```
interface IRepository {
  GetTreeSelectedPackage(): Package
  GetTreeSelectedElements(): Collection
  GetElementByID(id): Element
  GetPackageByID(id): Package
  GetDiagramByID(id): Diagram
  SQLQuery(sql): string (XML)
  EnsureOutputVisible(pane)
  ...
}
```

## Implicaciones para el clon

- El clon debe exponer un API COM equivalente (o al menos un objeto `Repository` con los métodos usados por scripts existentes) para ser compatible con add-ins/scripts de EA.
- Se recomienda implementar primero los objetos core: `Repository`, `Package`, `Element`, `Connector`, `Diagram`, `Attribute`, `Method`, `Collection`.
- Las interfaces duales (`IDual*`) son necesarias para automatización OLE.
