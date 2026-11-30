# 03 — Módulos y DLLs

## DLLs propietarias (prefijo de versión 151)

| DLL | Tamaño | Rol inferido |
|---|---|---|
| `Cairo151.dll` | 6.5 MB | Renderizado vectorial (Cairo). Exporta `cairo_*` (create, save, restore, stroke, fill, etc.) |
| `ter151.dll` | 2.9 MB | Transformaciones (XSL/Xerces helper) |
| `EAModelPublisher151.dll` | 2.1 MB | Publicación de modelos (4 exports) |
| `BPEL151.dll` | 2.1 MB | Generación BPEL (4 exports: CreateWebService, InvokeGeneration, ShowProperties, ShowSequenceFlowProperties) |
| `TemplateResources151.dll` | 1.8 MB | Recursos de plantillas |
| `SSEASL151.dll` | 1.4 MB | EA Scripting Language (7 exports: EASL_INIT/LOAD/EXEC/GET/SET/END/FREE) |
| `CodeMiner151.dll` | 1.3 MB | Minería de código (7 exports) |
| `dbghelp.dll` | 1.2 MB | Símbolos de depuración |
| `SciLexer151.dll` | 1.0 MB | Resaltado de sintaxis (Scintilla) |
| `resb151.dll` | 0.97 MB | Recursos binarios (string tables) |
| `resa151.dll` | 0.96 MB | Recursos binarios |
| `resc151.dll` | 0.91 MB | Recursos binarios |
| `SScript.dll` | 0.91 MB | Host de scripting (COM) |
| `SSOdbcFb151.dll` | 0.87 MB | ODBC Firebird |
| `EALayout151.dll` | 0.61 MB | Layout (`CLayoutManager`: DoLayout, AddObject, AddLink, SetDocumentSize, ...) |
| `HTS151.dll` | 0.50 MB | Help/thesaurus |
| `GrammarEditor151.dll` | 0.47 MB | Editor de gramática (delay-load) |
| `EALayout151` (cont.) | — | — |
| `Interop.EA.dll` | 0.37 MB | Assembly .NET de interop COM |
| `pdc151.dll` | 0.33 MB | (posible diagramación/PDF) |
| `ssce151.dll` | 0.31 MB | Spell checker (SSCE_*) |
| `DrawEx151.dll` | 0.22 MB | Dibujo extendido (`CDrawEx`) |
| `libmicrohttpd151.dll` | 0.20 MB | Servidor HTTP embebido (MHD_*) |
| `sszlib.dll` | 0.19 MB | zlib |
| `wthes151.dll` | 0.18 MB | Thesaurus |
| `vsdte151.dll` | 0.11 MB | Visual Studio DTE bridge |
| `ssgp151.dll` | 0.10 MB | (posible generación de código) |
| `SparxSystems.Repository.dll` | 0.01 MB | Repositorio Sparx |

## Dependencias de terceros

- `mozjs-70.dll` (SpiderMonkey) — motor JS para scripting.
- `xerces-c_3_2.dll`, `Xalan-C_1_11.dll`, `XalanMessages_1_11.dll` — XML/XSLT.
- `dbghelp.dll` — símbolos.
- `SciLexer151.dll` — Scintilla.
- `unicows.dll` — Unicode layer para Win9x.
- `Firebird/*` — fbembed, fbclient, intl.
- `dbghelp` (VEA) — depuración.

## DLLs delay-load

- `gdiplus.dll` (GDI+)
- `GrammarEditor151.dll`

## VEA (Visual Execution Analyzer)

Subdirectorio `VEA/x86` y `VEA/x64` con profilers para:
- .NET (`SSNetProfiler*.dll`), Java (`SSJavaProfiler*.dll`), C++ nativo (`SSWinProfiler*.dll`), JavaScript (`SSJsLIB*.dll`), PHP, Mono, GDB, scripts.
- Workbench (`SSWorkBench*.exe`) para análisis de rendimiento.

## Java API

- `Java API/eaapi.jar` — bindings Java sobre COM.
- `Java API/SSJavaCOM.dll` (32 bits) / `SSJavaCOM64.dll` (64 bits) — puente JNI.

## COM / ActiveX

- `EAViewer.ocx` — control ActiveX para visualizar modelos.
- `EA.tlb` — type library COM (fuente de la API).
- `SparxSystems.Repository.dll` — assembly .NET.

## Add-ins y extensiones

- `Config/Addins` (no presente como carpeta, pero `Portals*.xml` registra portales).
- `MDGTechnologies/*.xml` — tecnologías MDG.
- `InternalTechnologies/*.xml` — tecnologías internas (UML extendido, BPMN, etc.).
- `TechnologyPatterns/`, `ModelPatterns/`, `AppPatterns/` — patrones.
- `DocTemplates/`, `TechnologyRTFTemplates/` — plantillas de documentación.
- `BackgroundTiles/` — fondos de diagrama.
- `AppSamples/` — ejemplos de aplicaciones.

## Configuración

`Config/` contiene:
- Gramáticas y sintaxis (`*Syntax.properties`, `*.iml`).
- Skins (`dark/light/default.properties`).
- Perspectivas (`PerspectiveSets.xml`, `MenuPerspective.xml`).
- Portales (`Portals*.xml`).
- Sets de tecnologías (`TechnologySets.xml`).
- Proveedores de búsqueda (`searchProviders.xml`).
- Coordenadas (`CoordinateSystems.xml`, `VerticalCoordinateSystems.xml`).
- XSD/JSON (`owl.xsd`, `wsdl.xsd`, `xsd.json`, `xsl.json`).
- Intrinsics de minería (`JavaIntrinsics.bin`, `JSIntrinsics.bin`, `VBIntrinsics.bin`).
