# Progreso de análisis de DLLs / componentes

Leyenda: [ ] pendiente, [x] analizado en profundidad.

## Lote 1
- [x] Cairo151.dll (renderizado vectorial) — 5243 procedimientos, 2197 strings. Build estándar de Cairo (370 exports). Rol: renderizado 2D y exportación PNG.
- [ ] Extracción de recursos PE (SHAPESCRIPT, STYLE_XML, TOOLBOXES, METAMODEL, MODELSEARCH, SQL, SCRIPT, RTF, HTM/HTM2)

## Lote 2
- [x] SScript.dll (host de scripting) — 4126 procedimientos, 1754 strings. Host COM de JScript/VBScript (702 exports).
- [ ] SScripter.exe

## Lote 3
- [x] CodeMiner151.dll (minería de código) — 5224 procedimientos, 1250 strings. Minería de código (15 exports).
- [x] BPEL151.dll (generación BPEL) — 13057 procedimientos, 2561 strings. Generación BPEL (4 exports).

## Lote 4
- [x] GrammarEditor151.dll (gramática) — 2773 procedimientos, 1195 strings. Editor de gramática NBNF (49 exports).
- [x] ssce151.dll (spell-check) — 1279 procedimientos, 1122 strings. Corrector ortográfico SSCE (89 exports).
- [x] wthes151.dll (thesaurus) — 970 procedimientos, 548 strings. Thesaurus (54 exports).

## Lote 5 (recién completado)
- [x] SSEASL151.dll — 7375 procedimientos, 2064 strings. EA Scripting Language (7 exports).
- [x] EAModelPublisher151.dll — 15828 procedimientos, 2961 strings. Publicación de modelos a HTML (5 exports).
- [x] TemplateResources151.dll — 415 procedimientos, 272 strings. Recursos de plantillas (0 exports; solo recursos).
- [x] SciLexer151.dll — 3427 procedimientos, 1166 strings. Scintilla (1 export).

## Lote 6 (recién completado)
- [x] SSOdbcFb151.dll — 3802 procedimientos, 1708 strings. ODBC Firebird (119 exports).
- [x] HTS151.dll — 1622 procedimientos, 1478 strings. Help/thesaurus (119 exports).
- [x] pdc151.dll — 968 procedimientos, 1046 strings. Posible PDF/diagramación (25 exports).
- [x] libmicrohttpd151.dll — 792 procedimientos, 704 strings. Servidor HTTP embebido MHD (49 exports).

## Lote 7 (recién completado)
- [x] vsdte151.dll — 630 procedimientos, 314 strings. Puente Visual Studio DTE (11 exports).
- [x] ssgp151.dll — 623 procedimientos, 325 strings. Posible generación de código (8 exports).
- [x] ter151.dll — 4354 procedimientos, 4975 strings. Transformaciones XML/XSLT (947 exports).
- [x] resa151.dll / resb151.dll / resc151.dll — 415 procedimientos, 276 strings cada una. Recursos binarios (sin exports).
- [x] SparxSystems.Repository.dll — assembly .NET 1.0.0.0 (2 tipos, 4 métodos).

## Lote 8 (recién completado)
- [x] SScripter.exe — 435 procedimientos, 284 strings. Host de scripting (PE nativo).
- [x] SSFileHandler.exe — 12241 procedimientos, 2944 strings. Manejador de archivos (PE nativo).
- [x] AsmImporter.exe — assembly .NET AsmImporter 1.0.3078.18454 (3 tipos, 32 métodos).
- [x] AsmImporter2.exe — assembly .NET AsmImporter2 1.0.3078.18456 (3 tipos, 35 métodos).

## Lote 9 (recién completado)
- [x] EAViewer.ocx — 2924 procedimientos, 1034 strings. Control ActiveX de visualización.
- [x] SSJavaCOM.dll — 9977 procedimientos, 3084 strings. Puente JNI 32 bits.
- [ ] eaapi.jar — no se pudo extraer/inspeccionar con REA (zip); rol documentado por readme.

## Pendientes posteriores
- [ ] Java API (eaapi.jar) — pendiente extracción manual
- [ ] VEA (profilers/workbench)
- [ ] EA.exe (núcleo, pendiente por timeout de Ghidra)
- [ ] Extracción individual de recursos PE (TOOLBOXES, SHAPESCRIPT, STYLE_XML, METAMODEL, MODELSEARCH, SQL, SCRIPT, RTF, HTM/HTM2, diálogos, menús)
- [ ] Gramáticas (Config/*.iml, *Syntax.properties), skins, perspectivas
- [ ] MDG: ~40 tecnologías + ~68 internas (solo 1 ejemplo analizado)
- [ ] Base de datos: datos de ejemplo, consultas embebidas
- [ ] Strings del binario principal no minados
- [ ] VEA (profilers/workbench)
- [ ] EA.exe (núcleo, pendiente por timeout de Ghidra)
- [ ] Extracción individual de recursos PE (TOOLBOXES, SHAPESCRIPT, STYLE_XML, METAMODEL, MODELSEARCH, SQL, SCRIPT, RTF, HTM/HTM2, diálogos, menús)
- [ ] Gramáticas (Config/*.iml, *Syntax.properties), skins, perspectivas
- [ ] MDG: ~40 tecnologías + ~68 internas (solo 1 ejemplo analizado)
- [ ] Base de datos: datos de ejemplo, consultas embebidas
- [ ] Strings del binario principal no minados
- [ ] EAViewer.ocx
- [ ] Java API (eaapi.jar, SSJavaCOM*.dll)
- [ ] VEA (profilers/workbench)
- [ ] EA.exe (núcleo, pendiente por timeout de Ghidra)
- [ ] Extracción individual de recursos PE (TOOLBOXES, SHAPESCRIPT, STYLE_XML, METAMODEL, MODELSEARCH, SQL, SCRIPT, RTF, HTM/HTM2, diálogos, menús)
- [ ] Gramáticas (Config/*.iml, *Syntax.properties), skins, perspectivas
- [ ] MDG: ~40 MDG + ~68 tecnologías internas (solo 1 ejemplo analizado)
- [ ] Base de datos: datos de ejemplo, consultas embebidas
- [ ] Strings del binario principal no minados
- [ ] SSOdbcFb151.dll
- [ ] HTS151.dll
- [ ] pdc151.dll
- [ ] libmicrohttpd151.dll
- [ ] vsdte151.dll
- [ ] ssgp151.dll
- [ ] ter151.dll
- [ ] resa151.dll / resb151.dll / resc151.dll
- [ ] SparxSystems.Repository.dll
- [ ] AsmImporter.exe / AsmImporter2.exe
- [ ] SSFileHandler.exe
- [ ] EAViewer.ocx
- [ ] Java API (eaapi.jar, SSJavaCOM*.dll)
- [ ] VEA (profilers/workbench)
- [ ] EA.exe (núcleo, pendiente por timeout de Ghidra)
## Lote 10 (recién completado)
- [x] VEA/x86/SSWorkBench32.dll — assembly .NET SSWorkBench32 8.0.0.1 (8 tipos, 30 métodos).
- [x] VEA/x86/SSProfiler32.exe — 509 procedimientos, 426 strings (profiler nativo).
- [x] VEA/x86/SSAuditor32.dll — 207 procedimientos, 469 strings (auditor).
## Lote 11 (recién completado)
- [x] Extracción de recursos PE: 566 archivos en docs/resources/ (TOOLBOXES, SHAPESCRIPT, STYLE_XML, QUICKLINK, SCRIPT, MODELSEARCH, SQL, SRC, GRAMMAR, TECH, XML, HTM/HTM2, RTF, BSTRING, AFX_DIALOG_LAYOUT, XPM). PNG (1562) no extraídos por volumen.
## Lote 12 (recién completado)
- [x] Config/ (187 archivos): skins, perspectivas, portales, gramáticas, intellisense, intrínsecos.
- [x] MDGTechnologies/ (40 archivos) e InternalTechnologies/ (68 archivos): inventariados y documentados.
## Lote 13 (recién completado)
- [x] Base de datos: datos de ejemplo (EABase.eap vacío, 1 paquete raíz). Consultas SQL embebidas (136) y MODELSEARCH (4) extraídos.
- [x] Strings del binario principal: conteo de palabras clave (Diagram 744, Toolbox 103, MDG 31, Script 76, etc.).
## Lote 14 (recién completado)
- [x] MDG: 40 archivos parseados (2077 estereotipos, ~200 templates). Tecnologías internas: 68 binarios cifrados.
- [x] EAExample.eap: 10154 objetos, 4694 conectores, 1067 diagramas, 1583 atributos, 1099 operaciones, 11709 xrefs.
