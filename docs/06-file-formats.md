# 06 — Formatos de archivo

## Proyectos

| Extensión | Backend | Notas |
|---|---|---|
| `.eap` | Jet 4.0 (Access) | Formato clásico. Header "Standard Jet DB". |
| `.eapx` | Jet 4.0 (Access) | Igual header; variante de proyecto. |
| `.feap` | Firebird embebido | Header binario Firebird (`01 00 39 30 ...`). |
| (sin extensión / ODBC) | SQL Server, Oracle, MySQL, PostgreSQL | Conexión vía DSN/ODBC. |

## Plantillas de modelo

- `EABase.eap` / `EABase.eapx` / `EABase.feap` — plantillas base (esquema vacío).
- `EAExample.eap` — proyecto de ejemplo completo.
- `ModelPatterns/` (1701 archivos) — patrones de modelo reutilizables (XMI/XML).
- `AppPatterns/` — patrones de aplicación.
- `TechnologyPatterns/` (451 archivos) — patrones de tecnología.

## Tecnologías (MDG)

- `MDGTechnologies/*.xml` — tecnologías MDG (XML, ~40 archivos).
- `InternalTechnologies/*.xml` — tecnologías internas (~68 archivos).
- Formato: `<MDG.Technology version="1.0">` con `<Documentation>`, `<DiagramProfile>`, `<UMLProfile>`, `<ModelTemplates>`, `<Toolbox>`, etc.

## Documentación

- `DocTemplates/` — plantillas RTF de documentación.
- `TechnologyRTFTemplates/` — plantillas RTF por tecnología.
- `EAOverview.rtf` — overview.
- Recursos PE: `RTF`, `HTM`, `HTM2`, `XML`, `SQL` (consultas embebidas).

## Diagramas y formas

- `BackgroundTiles/` — imágenes de fondo (123 archivos).
- `UserImages.bmp` — imágenes de usuario.
- Recursos PE: `XPM`, `PNG`, `QUICKLINK`, `SHAPESCRIPT`, `STYLE_XML`, `TOOLBOXES`.

## Gramáticas

- `Config/*.iml` — modelos de lenguaje (ADA, ASN1, BPEL, C/C++, C#, CSS, DDL, DMN, IDL, Java, JS, Lua, Modelica, NBNF, Pascal, PHP, Python, SQL, VB, Verilog, VHDL, XML/XSD/XSL).
- `Config/*Syntax.properties` — resaltado de sintaxis.
- `Config/*.nbnf`, `*.json` — gramáticas NBNF.

## Minado de código

- `Config/*Intrinsics.bin` — tablas de intrínsecos (Java, JS, VB).
- `CodeMiner151.dll`.

## Scripts

- `Scripts/JavaScript/`, `Scripts/JScript/`, `Scripts/VBScript/` — scripts de ejemplo.
- Constantes: `EAConstants-JScript.js`, `EAConstants-VBScript.vbs`.

## Otros

- `accent.tlx`, `correct.tlx`, `sparxdic.tlx`, `ssceam.tlx`, etc. — diccionarios de spell-check.
- `key.dat` — licencia.
- `thesaurus/` — thesaurus.
- `Books/` — libros del Learning Center.
- `BPSIM/` — simulación (jar + libs).
- `VEA/` — profilers.
- `Firebird/` — runtime Firebird embebido.
- `Java API/` — API Java + puente JNI.

## Exportación

- XMI: `EnumXMIType` en API.
- HTML: `EAModelPublisher151.dll`.
- RTF/PDF: vía generador de documentos.
- PNG: Cairo (`cairo_surface_write_to_png`).
- BPEL: `BPEL151.dll`.
- Código: ingeniería de código (forward/reverse).
