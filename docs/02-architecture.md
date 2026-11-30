# 02 — Arquitectura

## Arquitectura general

EA es una aplicación de escritorio **monolítica** construida sobre Win32/MFC con un núcleo C++ nativo. Toda la persistencia pasa por una capa de acceso a datos (DAO/ODBC) sobre bases relacionales. La UI y el modelo comparten el mismo proceso.

```
┌─────────────────────────────────────────────────────┐
│  EA.exe (MFC/Win32 UI + núcleo de modelado)         │
│  ├─ Project Browser / Diagram canvas / Inspectors   │
│  ├─ Modelo en memoria (árboles de paquetes)         │
│  ├─ Persistencia: DAO/ODBC → Jet/Firebird/SQL       │
│  ├─ Renderizado: Cairo/DrawEx/GDI                   │
│  ├─ Layout: EALayout151                             │
│  ├─ Documentación: RTF/HTML/XSLT                    │
│  ├─ Ingeniería de código: CodeMiner                 │
│  ├─ Scripting: SScript (COM automation)            │
│  └─ COM API: expuesto vía EA.tlb/Interop.EA.dll     │
└─────────────────────────────────────────────────────┘
```

## Capas

### 1. Presentación (UI)
- Ventanas MFC (ribbon, dockables, project browser).
- Recursos en `.rsrc`: diálogos (`AFX_DIALOG_LAYOUT`), menús (tipo 4), aceleradores (tipo 9), iconos/cursors (tipos 1/2/3/12/14), bitmaps (tipo 2), manifest (tipo 24).
- Skins: `Config/dark.properties`, `light.properties`, `default.properties`.
- Perspectivas: `Config/PerspectiveSets.xml`, `MenuPerspective.xml`, `Portals*.xml`.

### 2. Dominio / modelo
- Entidades UML: Package, Element, Connector, Diagram, Attribute, Operation, Parameter, etc.
- Almacenadas en tablas `t_*` (ver `04-database-schema.md`).
- Cada entidad tiene un `ea_guid` (GUID global) y un ID numérico.

### 3. Persistencia
- Capa DAO sobre Jet 4.0 (Access) por defecto (`.eap`).
- Soporte Firebird embebido (`.feap`) vía `SSOdbcFb151.dll` / `fbembed.dll`.
- Soporte SQL Server/Oracle/MySQL/PostgreSQL vía ODBC (`ODBC32.dll`).
- Transacciones y bloqueos (`t_seclocks`).

### 4. Renderizado
- `Cairo151.dll`: renderizado vectorial (exportación PNG, superficies).
- `DrawEx151.dll`: primitivas (rectángulos redondeados, paths, bezier).
- GDI/GDI+ para UI nativa.

### 5. Layout
- `EALayout151.dll`: `CLayoutManager` con `DoLayout`, `AddObject`, `AddLink`, `SetDocumentSize`.

### 6. Automatización / scripting
- `SScript.dll` + `SScripter.exe`: host de scripts (JScript, VBScript).
- `SSEASL151.dll`: DSL "EA Scripting Language" (7 exports).
- API COM documentada en `EA.tlb` e `Interop.EA.dll`.

### 7. Ingeniería de código
- `CodeMiner151.dll`: minería de código fuente (Java/JS intrinsics en `Config/*Intrinsics.bin`).
- Gramáticas: `Config/*.iml`, `NBNF`, `shapescript.iml`.
- Transformaciones: Xalan/Xerces.

### 8. Documentación
- Generador de documentos (`DocumentGenerator` COM).
- Plantillas RTF (`DocTemplates/`, `TechnologyRTFTemplates/`).
- Exportación HTML.

### 9. Seguridad
- Tablas `t_secuser`, `t_secgroup`, `t_secpermission`, `t_secgrouppermission`, `t_secusergroup`, `t_secuserpermission`, `t_seclocks`, `t_secpolicies`.

### 10. Búsqueda
- SQL directo sobre el modelo (`t_object`, etc.).
- Model search (Attributes/Operations) vía scripts de ejemplo.
- Proveedores de búsqueda: `Config/searchProviders.xml`.

## Flujo de carga de un proyecto

Pseudocódigo (ver `10-pseudocode.md`):

```
function OpenProject(path):
    db = Connect(path)          // detecta backend por extensión/header
    LoadPackages(rootPackageID) // árbol recursivo t_package
    LoadDiagrams()
    LoadElements()
    LoadConnectors()
    LoadTaggedValues()
    LoadAttributes/Operations()
    RefreshUI()
```

## Detección de backend

- `.eap` / `.eapx`: Jet 4.0 (Access) — header "Standard Jet DB".
- `.feap`: Firebird embebido.
- Otros: ODBC (SQL Server, Oracle, MySQL, PostgreSQL) según connection string.

## Secciones PE (EA.exe)

| Sección | Tamaño virtual | Rol |
|---|---|---|
| `.text` | 0x3B7EA47 | Código ejecutable |
| `.rdata` | 0x987716 | Datos de solo lectura (imports, strings) |
| `.data` | 0xAA2400 | Datos globales |
| `.tls` | 0x10A9 | Thread-local storage |
| `.rsrc` | 0x1194AA6 | Recursos (diálogos, iconos, XML embebido) |
| `.reloc` | 0x2DE768 | Relocaciones |

## Dependencias (imports)

35 DLLs importadas (1404 funciones). Incluyen Win32 estándar (kernel32, user32, gdi32, ole32, shell32, comctl32, advapi32, wininet, ws2_32, crypt32, odbc32) y las propietarias (Cairo151, DrawEx151, EALayout151, EAModelPublisher151, BPEL151, CodeMiner151, HTS151, libmicrohttpd151, PDC151, Ssce151, Ter151, wthes151). Delay-load: `gdiplus.dll`, `GrammarEditor151.dll`.
