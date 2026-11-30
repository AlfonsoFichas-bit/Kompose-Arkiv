# 17 — Enrutado de conectores, ShapeScript y Toolboxes

## 1. Enrutado de conectores (EALayout151.dll)

La decompilación de `CLayoutManager::DoLayout` (`docs/12-decompiled-ealayout.md`) muestra un **enrutador ortogonal simple**:

```
Para cada enlace (src, dst):
  srcCx, srcCy = centro del rectángulo origen
  dstCx, dstCy = centro del rectángulo destino
  midY = (srcCy + dstCy) / 2
  waypoints = [
    (srcCx, srcCy),
    (srcCx, midY),
    (dstCx, midY),
    (dstCx, dstCy),
  ]
```

- No se encontraron strings de modos de enrutado ("Route", "orthogonal", "direct") en `EALayout151.dll`.
- Los modos de enrutado (directo, ortogonal, etc.) probablemente se manejan en `EA.exe` / canvas, no en la DLL de layout.
- La DLL solo calcula waypoints ortogonales basados en centros y punto medio.

**Implicación para el clon:** el enrutado ortogonal actual (midpoint) es una aproximación válida; para paridad 1:1 se pueden añadir modos (directo, polyline) en el canvas.

## 2. ShapeScript (lenguaje de formas)

Recurso `SHAPESCRIPT` (5 archivos en `docs/resources/SHAPESCRIPT/`) y `Config/shapescript.iml` (intellisense).

### Construcciones observadas

- `shape <name> { ... }` — define una forma nombrada.
- Atributos: `width`, `height`, `noshadow`, `h_align`, `v_align`, `dockable`, `editableField`, `fixedAspectRatio`, `endpointX/Y`.
- Funciones: `ShowLabel(...)`, `PrintLn(...)`, `HasProperty(prop, value)`.
- Condicionales: `if (...) ... else ...`.
- Formas reservadas: `source`, `target`, `main`.
- Etiquetas: `leftbottomLabel`, `rightbottomLabel`, `middletoplabel`, `middlebottomlabel`, `SouthEastLabel`.
- Iconos: `InfoViewIcon`, `TableIcon`, `ArtifactIcon`, `Circle`, `RequirementText`, `ParameterConstraint`, `RelatedElement`, `ChildElement`.

### Formas encontradas por archivo

| Archivo | Shapes |
|---|---|
| 1883 | leftbottomLabel, rightbottomLabel, middletoplabel, middlebottomlabel, source, target |
| 1884 | leftbottomLabel, rightbottomLabel, source, target |
| 1885 | main, target, source |
| 1886 | ParameterConstraint, SouthEastLabel, RelatedElement, ChildElement |
| 1887 | InfoViewIcon, TableIcon, instead, RequirementText, Circle, ArtifactIcon |

### Intellisense (`Config/shapescript.iml`)

Define ~40+ atributos con documentación (mouseOverText), incluyendo:
- `bottomAnchorOffset`, `dockable`, `editableField`, `endpointX/Y`, `fixedAspectRatio`, `h_align`, `v_align`, `noshadow`, `width`, `height`, `layoutType`, `has`, etc.

**Implicación para el clon:** ShapeScript es un DSL propio. Para paridad 1:1 se necesita un intérprete de este lenguaje. Los 5 scripts extraídos sirven como corpus de prueba.

## 3. Toolboxes (definiciones)

Recurso `TOOLBOXES` (29 archivos XML en `docs/resources/TOOLBOXES/`). Cada archivo es un perfil UML (`<UMLProfile profiletype="uml2">`) que define un toolbox page con estereotipos y tagged values.

### Organización por dominio (29 toolboxes)

| Toolbox | Estereotipos |
|---|---|
| Profile | ProfileElements, ProfileHelpers, ProfileRelationships, Metamodel |
| Analysis | AnalysisElements, AnalysisRelationships |
| Use Case | UseCaseElements, UseCaseRelationships |
| Class | ClassElements, ClassRelationships, CompositeParts |
| Composite | CompositeElements, CompositeRelationships |
| Communication | CommunicationElements, CommunicationRelationships |
| Interaction | InteractionElements, InteractionRelationships, AdditionalElements |
| Timing | TimingElements, TimingRelationships |
| State | StateElements, StateRelationships, AdditionalElements |
| Component | ComponentElements, ComponentRelationships |
| Activity | ActivityElements, ActivityObjects, ControlNodes, Patterns, ActivityRelationships |
| Deployment | DeploymentElements, DeploymentRelationships |
| Custom | CustomElements, CustomRelationships |
| Metamodel | MetamodelElements, MetamodelRelationships |
| XML Schema | XMLSchemaElements, XMLSchemaRelationships |
| WSDL | WSDLElements |
| Requirements | RequirementsElements, ExtendedRequirementsElements, RequirementsRelationships, RequirementsPatterns |
| Maintenance | MaintenanceElements, MaintenanceRelationships |
| UI | UIElements, UIRelationships |
| Common | Common, CommonRelationships, ReportViewDefault, Artifacts |
| Data Modeling | DataModeling |
| Object | ObjectElements, ObjectRelationships |
| Package | PackageElements, PackageRelationships |
| Construction | ConstructionElements, ConstructionRelationships |
| Business Modeling | BusinessModelingElements |
| Pie/Bar Charts, Series, View, Dashboard | (5 estereotipos) |
| XML Transformation | XML Transformation |

- Total de estereotipos únicos: **64**.
- 2 archivos no contienen estereotipos (probablemente toolbox pages vacías o de ayuda).

### Estructura de un toolbox

```xml
<UMLProfile profiletype="uml2">
  <Documentation id="..." name="..." version="7.0" notes="Alias=..."/>
  <Content>
    <Stereotypes>
      <Stereotype name="..." alias="..." notes="">
        <AppliesTo><Apply type="ToolboxPage"/></AppliesTo>
        <TaggedValues>
          <Tag name="..." type="" ... default="..."/>
        </TaggedValues>
      </Stereotype>
    </Stereotypes>
  </Content>
</UMLProfile>
```

**Implicación para el clon:** los toolboxes se cargan dinámicamente desde estos XML. El clon debe parsearlos y generar las paletas de herramientas por tipo de diagrama.

## Resumen

- **Enrutado**: ortogonal simple (midpoint). Modos adicionales probablemente en `EA.exe`.
- **ShapeScript**: DSL documentado con 5 scripts de ejemplo + intellisense.
- **Toolboxes**: 29 definiciones XML con 64 estereotipos, organizados por dominio.

Artefactos: `docs/resources/TOOLBOXES/`, `docs/resources/SHAPESCRIPT/`, `Config/shapescript.iml`.
