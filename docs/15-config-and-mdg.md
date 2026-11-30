# 15 — Configuración y MDG (tecnologías)

## Config/ (187 archivos)

| Tipo | Cantidad | Rol |
|---|---|---|
| `.properties` | 42 | Skins (dark/light/default/console/editor) y sintaxis por lenguaje (`*Syntax.properties`). |
| `.xml` | 23 | Perspectivas (`PerspectiveSets.xml`, `MenuPerspective.xml`), portales (`Portals*.xml`), ribbon (`RibbonSets.xml`), búsqueda (`searchProviders.xml`), tecnologías (`TechnologySets.xml`), coordenadas, proceso de guía. |
| `.iml` | 10 | Modelos de intellisense por lenguaje (ASN1, DMN, eacgt, easql, mBNF, modelica, NBNF, shapescript, sql). |
| (sin extensión) | 7 | Archivos de configuración diversos. |
| `.bin` | 3 | Intrínsecos de minería (`JavaIntrinsics.bin`, `JSIntrinsics.bin`, `VBIntrinsics.bin`). |
| `.xsd` | 3 | Esquemas XML (owl, wsdl, UML). |
| `.json` | 2 | `xsd.json`, `xsl.json`. |
| `.nbnf` | 1 | Gramática NBNF. |

### Skins
- `dark.properties`, `light.properties`, `default.properties`, `consoleDefault.properties`, `editorDefault.properties`.
- Definen colores/fuentes para la UI (barras, captions, tooltips, gradientes).

### Perspectivas y portales
- `PerspectiveSets.xml`: conjuntos de perspectivas.
- `MenuPerspective.xml`: menús por perspectiva.
- `Portals*.xml`: portales (Help, Windows, Workspaces, Extensions, Verify, Execute, Recent).
- `RibbonSets.xml`: ribbon.

### Gramáticas e intellisense
- `*.iml`: bases de datos de intellisense (ej. `shapescript.iml` con atributos como `h_align`, `dockable`, `editableField`).
- `*Syntax.properties`: resaltado de sintaxis por lenguaje (C++, Java, Python, etc.).

### Minería de código
- `*Intrinsics.bin`: tablas de intrínsecos para Java, JS, VB.

### Coordenadas y otros
- `CoordinateSystems.xml`, `VerticalCoordinateSystems.xml`.
- `ProcessGuidanceSet.xml`, `searchProviders.xml`, `translateProviders.xml`.
- `xmi.xsd`, `owl.xsd`, `wsdl.xsd`.

## MDG Technologies (40 archivos en MDGTechnologies/)

AML, ArchiMate, ArchiMate2, ArchiMate3, BPMN 1.0/1.1/2.0, Checklists, CyberSecurityModeling, DFD, DynChart, EAScriptLib, Enterprise Information Models, ErikssonPenker, Executable State Machines, GoF, GRA-UML, ICONIX, IFML, Kanban, LieberLieber Autosar, MindMapping, NIEM 3&4, NIEM, ODM, Project Management, RiskTaxonomy, SimpleDiagram, SimpleUI, SOMF, Spem, Strategic, Teradata Types, UBL2.1, UPCC2/3, WebProfile, Whiteboard, Wireframing.

## Tecnologías internas (68 archivos en InternalTechnologies/)

UML extendido (`Ex_*`), BPMN, ArchiMate, SysML, SoaML, MARTE, NIEM, UBL, BMM, BRM, CMMN, DMN, IFML, DFD, ERD, Database Engineering, Code Engineering, Data Modeling, Documentación, Glossary, GML, Google, AWS, Azure, ARCGIS, etc.

## Formato MDG (recordatorio)

Ver `docs/07-mdg-and-technologies.md`. Estructura: `<MDG.Technology>` con `<Documentation>`, `<DiagramProfile>`, `<UMLProfile>`, `<ModelTemplates>`, `<Toolbox>`.

## Implicaciones para el clon

- El clon debe cargar skins desde `Config/*.properties` (o equivalentes).
- Las perspectivas/portales se cargan desde `Config/*.xml`.
- El intellisense se carga desde `Config/*.iml`.
- La minería de código usa `Config/*Intrinsics.bin`.
- Las tecnologías MDG se cargan desde `MDGTechnologies/*.xml` e `InternalTechnologies/*.xml`.
- Los perfiles UML (estereotipos, tagged values, toolbox) se definen en MDG.

## Artefactos

Config e InternalTechnologies/MDGTechnologies están en el directorio de instalación; no se copiaron a docs/ por tamaño, pero se referencian por ruta.
