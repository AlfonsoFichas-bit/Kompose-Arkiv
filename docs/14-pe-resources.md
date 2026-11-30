# 14 — Recursos PE (EA.exe)

Extracción realizada con REA (`inspect_pe_resources`) y volcado de payloads a `docs/resources/<tipo>/`. Total: 5305 recursos; se extrajeron 566 (todos los de tipo con nombre, excepto PNG).

## Inventario por tipo

| Tipo | Cantidad | Descripción |
|---|---|---|
| `PNG` | 1562 | Imágenes (no extraídas, por volumen). |
| `ID:5` (DIALOG) | 1078 | Diálogos MFC. |
| `ID:6` (STRINGTABLE) | 1023 | Tablas de strings. |
| `ID:3` (ICON) | 226 | Iconos. |
| `ID:2` (BITMAP) | 192 | Bitmaps. |
| `ID:241` | 145 | (recurso personalizado). |
| `SQL` | 136 | Consultas SQL predefinidas. |
| `ID:4` (MENU) | 128 | Menús. |
| `ID:240` | 125 | (recurso personalizado). |
| `ID:14` (GROUP_ICON) | 111 | Grupos de iconos. |
| `HTM2` | 90 | Páginas HTML embebidas (variante 2). |
| `HTM` | 81 | Páginas HTML embebidas. |
| `RTF` | 77 | Plantillas RTF. |
| `ID:1` (CURSOR) | 71 | Cursores. |
| `ID:12` (GROUP_CURSOR) | 60 | Grupos de cursores. |
| `GRAMMAR` | 47 | Gramáticas (binarias). |
| `XPM` | 41 | Imágenes XPM. |
| `TOOLBOXES` | 29 | Definiciones de toolbox (UML profiles). |
| `SRC` | 19 | Plantillas de código (VB). |
| `ID:9` (ACCELERATOR) | 16 | Aceleradores de teclado. |
| `ID:12` | 60 | (ver arriba). |
| `BSTRING` | 13 | Strings binarios. |
| `STYLE_XML` | 8 | Skins/estilos (XML). |
| `SHAPESCRIPT` | 5 | Scripts de forma (lenguaje propio). |
| `AFX_DIALOG_LAYOUT` | 4 | Layouts de diálogos MFC. |
| `MODELSEARCH` | 4 | Detalles de tablas para model search (XML). |
| `TECH` | 4 | Tecnologías embebidas (binarias). |
| `XML` | 3 | XML embebido. |
| `QUICKLINK` | 2 | Definiciones de quick links (CSV). |
| `SCRIPT` | 2 | Scripts embebidos (VBScript). |
| `METAMODEL` | 1 | Metamodelo (zip). |
| `ID:16` (VERSIONINFO) | 1 | Información de versión. |
| `ID:24` (MANIFEST) | 1 | Manifest. |

## Muestras

### TOOLBOXES
Definen toolbox pages como perfiles UML (estereotipos, tagged values, paletas). Ejemplo: `ProfileElements`, `ProfileHelpers`, `ProfileRelationships` con tags como `UML::Profile`, `UML::Stereotype`, `UML::Metaclass`.

### SHAPESCRIPT
Lenguaje de scripting para formas en diagramas. Ejemplo: `shape leftbottomLabel { ... PrintLn(...) }` con condiciones `HasProperty(...)`.

### STYLE_XML
Skins de UI (ej. "Aqua") con colores de barras, captions, tooltips, gradientes.

### QUICKLINK
CSV que define auto-creación de elementos/conectores a partir de un elemento fuente (ej. MergeNode → Activity/Action con ControlFlow/ObjectFlow).

### SCRIPT
Clases VBScript embebidas (ej. `Class WorkflowUserType` con `Username`, `Firstname`, `Groups()`, `IsMemberOf`).

### MODELSEARCH
XML con detalles de tablas (`t_object`, `t_attribute`, etc.) usadas por el model search.

### SQL
Consultas SQL predefinidas (ej. realizaciones de interfaces).

### SRC
Plantillas de clases VB (`VERSION 1.0 CLASS`, `Attribute VB_Name = "#CLASS#"`).

### GRAMMAR
Gramáticas binarias (NBNF compiladas).

### HTM / HTM2 / RTF
Plantillas de documentación/exportación HTML y RTF.

### TECH
Tecnologías embebidas (binarias, 4 archivos).

### METAMODEL
Un archivo zip con el metamodelo.

## Implicaciones para el clon

- Los toolboxes se generan dinámicamente a partir de `TOOLBOXES` (perfiles UML).
- Las formas personalizadas se definen con `SHAPESCRIPT`.
- Los estilos de UI se cargan desde `STYLE_XML`.
- Las consultas predefinidas (`SQL`, `MODELSEARCH`) deben replicarse.
- Los scripts embebidos (`SCRIPT`) y plantillas (`SRC`) deben soportarse.
- Los diálogos (`ID:5`) y menús (`ID:4`) son MFC; para el clon moderno se recrean con el framework elegido.

## Artefactos

Todos los payloads extraídos están en `docs/resources/<tipo>/`. Los PNG (1562) no se extrajeron por volumen, pero sus metadatos están en el bundle.
