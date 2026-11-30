# 08 — UI y recursos

## Recursos PE (EA.exe)

Tipos de recurso de alto nivel detectados en `.rsrc`:

| Tipo | Significado |
|---|---|
| `AFX_DIALOG_LAYOUT` | Layouts de diálogos MFC |
| `BSTRING` | Strings binarios |
| `GRAMMAR` | Gramáticas embebidas |
| `HTM` / `HTM2` | Páginas HTML embebidas |
| `METAMODEL` | Metamodelo embebido |
| `MODELSEARCH` | Definiciones de model search |
| `PNG` | Imágenes PNG |
| `QUICKLINK` | Quicklinks (accesos rápidos) |
| `RTF` | Plantillas RTF |
| `SCRIPT` | Scripts embebidos |
| `SHAPESCRIPT` | Shape scripts (renderizado de formas) |
| `SQL` | Consultas SQL embebidas |
| `SRC` | Código fuente embebido |
| `STYLE_XML` | Estilos XML |
| `TECH` | Tecnologías embebidas |
| `TOOLBOXES` | Definiciones de toolbox |
| `XML` | XML embebido |
| `XPM` | Imágenes XPM |
| `1` (CURSOR), `2` (BITMAP), `3` (ICON), `4` (MENU), `5` (DIALOG), `6` (STRINGTABLE), `9` (ACCELERATOR), `12` (GROUP_CURSOR), `14` (GROUP_ICON), `16` (VERSIONINFO), `24` (MANIFEST), `240/241` | Recursos estándar Win32 |

## Skins

- `Config/dark.properties`, `light.properties`, `default.properties`, `consoleDefault.properties`, `editorDefault.properties`.
- Propiedades de color/fuente para la UI.

## Perspectivas

- `Config/PerspectiveSets.xml` — conjuntos de perspectivas.
- `Config/MenuPerspective.xml` — menús por perspectiva.
- `Config/Portals*.xml` — portales (Help, Windows, Workspaces, Extensions, Verify, Execute, Recent).
- `Config/RibbonSets.xml` — ribbon.

## Shape scripts

- `SHAPESCRIPT` (recurso PE) + `Config/shapescript.iml`.
- Permiten definir la apariencia de elementos en diagramas.

## Toolbox

- `TOOLBOXES` (recurso PE) define las paletas de herramientas por tipo de diagrama.

## Implicaciones para el clon

- El clon debe soportar temas claro/oscuro.
- Debe cargar toolboxes dinámicamente (desde recursos o MDG).
- Debe soportar shape scripts para renderizado personalizado.
- Los diálogos MFC deben recrearse (MFC/Win32). Para un clon moderno se puede usar Qt/WPF/Avalonia, pero manteniendo la semántica.

## Pseudocódigo del gestor de recursos

```
function LoadResources():
  for each resource type in PE:
    entries = EnumResources(type)
    for e in entries:
      data = LoadResource(e)
      RegisterResource(type, e.id, data)
  LoadSkins(Config/*.properties)
  LoadPerspectives(Config/PerspectiveSets.xml)
  LoadToolboxes(TOOLBOXES resource)
```
