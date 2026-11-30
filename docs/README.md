# Documentación de ingeniería inversa — Enterprise Architect 15.2 (EA Trial)

Artefacto analizado: `C:\Program Files (x86)\Sparx Systems\EA Trial\EA.exe`
Versión del producto: **Enterprise Architect 15.2.0.1554** (Trial)
Arquitectura del binario principal: **PE32 / x86 (32 bits)**, compilado con MSVC.
Compañía: Sparx Systems Pty Ltd. Copyright 1998-2020.

Este conjunto de documentos recoge los hallazgos obtenidos mediante REA (Ghidra, analizadores PE, análisis de metadatos .NET, volcado OLE/Jet) y herramientas estáticas (dumpbin, PowerShell/ADO). El objetivo es servir de base para un clon 1:1. **No se ha implementado código todavía.**

## Índice

- `01-overview.md` — Visión general del producto y componentes.
- `02-architecture.md` — Arquitectura del ejecutable y subsistemas.
- `03-modules-and-dlls.md` — Módulos, DLLs propietarias y dependencias.
- `04-database-schema.md` — Esquema de la base de datos (Jet/Access, Firebird, SQL).
- `05-com-api.md` — Superficie COM/API (Interop.EA).
- `06-file-formats.md` — Formatos de archivo y plantillas.
- `07-mdg-and-technologies.md` — MDG Technologies y tecnologías internas.
- `08-ui-and-resources.md` — Recursos PE, UI, diálogos, menús, toolbox.
- `09-scripting.md` — Motor de scripting y ejemplos.
- `10-pseudocode.md` — Pseudocódigo de los subsistemas descubiertos.
- `11-clone-plan.md` — Plan de clonación 1:1 (sin implementación).
- `12-decompiled-ealayout.md` — Decompilación real de `EALayout151.dll` (layout de diagramas).
- `13-dll-inventory.md` — Inventario y análisis sistemático de DLLs.
- `14-pe-resources.md` — Recursos PE extraídos (toolboxes, shape scripts, estilos, etc.).
- `15-config-and-mdg.md` — Configuración (skins, perspectivas, gramáticas, MDG).
- `16-database-and-strings.md` - Base de datos (datos de ejemplo) y strings del binario.
- `17-routing-shapescript-toolbox.md` - Enrutado, ShapeScript y Toolboxes.
- `18-mdg-and-example-data.md` - MDG (tecnologias) y datos de ejemplo (EAExample.eap).
- Artefactos de apoyo: `EA_imports.txt`, `ea_schema.txt`, `ea_ref_tables.txt`, `interop_ea_types.txt`, `interop_ea_types...` (listado completo).

## Resumen ejecutivo

Enterprise Architect es una herramienta de modelado UML/MDA de escritorio (Windows) con:
- Un ejecutable principal monolítico (`EA.exe`, ~90 MB) que aloja la UI (MFC/Win32) y el núcleo de modelado.
- Un conjunto de DLLs propietarias (prefijo `*151.dll`) para renderizado (Cairo), layout, publicación, minería de código, gramática, ortografía, etc.
- Persistencia en bases de datos relacionales: Jet/Access (`.eap`/`.eapx`), Firebird (`.feap`) y servidores SQL (ODBC).
- Un modelo de objetos COM expuesto vía `Interop.EA.dll` (440 tipos, 6583 métodos).
- Un sistema de tecnologías/MDG basado en XML (perfiles UML, estereotipos, toolbox, patrones).
- Un motor de scripting (JScript/VBScript/JavaScript) sobre el API COM.
- Un subsistema de generación de código/documentos y minería de código.
- Un visualizador de ejecución (VEA) y simulación BPSIM.

## Hallazgos clave

- La base de datos es el modelo: todas las entidades UML se almacenan en tablas `t_*` (ver `ea_schema.txt`).
- El ejecutable importa 1404 funciones de 35 DLLs (incluidas las propietarias).
- Los recursos PE incluyen tipos personalizados: `METAMODEL`, `MODELSEARCH`, `QUICKLINK`, `SHAPESCRIPT`, `STYLE_XML`, `TOOLBOXES`, `TECH`, `SQL`, `SCRIPT`, `RTF`, `GRAMMAR`, etc.
- La API COM define interfaces duales (`IDual*`, `I*`) para cada entidad, lo que permite automatización desde scripts.
- No se encontró PDB; la recuperación se basa en símbolos exportados, metadatos .NET y análisis estático.
