# 13 — Inventario y análisis de DLLs

Análisis sistemático de las DLLs del directorio de instalación. Volcado completo de exports en `docs/dll_exports.txt`. Aquí se resume rol, tamaño y número de exports; para las DLLs pequeñas se incluye pseudocódigo decompilado.

## Tabla de DLLs

| DLL | Tamaño | Exports | Rol |
|---|---|---|---|
| `Cairo151.dll` | 6.5 MB | 370 | Renderizado vectorial (Cairo). Exporta `cairo_*`. |
| `ter151.dll` | 2.9 MB | 947 | Transformaciones XML/XSLT (Xalan/Xerces helper). |
| `EAModelPublisher151.dll` | 2.1 MB | 5 | Publicación de modelos (HTML). |
| `BPEL151.dll` | 2.1 MB | 4 | Generación BPEL. |
| `TemplateResources151.dll` | 1.8 MB | 0 (recursos) | Recursos de plantillas. |
| `SSEASL151.dll` | 1.4 MB | 7 | EA Scripting Language (EASL). |
| `CodeMiner151.dll` | 1.3 MB | 15 | Minería de código. |
| `dbghelp.dll` | 1.2 MB | 205 | Símbolos de depuración. |
| `SciLexer151.dll` | 1.0 MB | 1 | Scintilla (resaltado). |
| `resb151.dll` | 0.97 MB | 0 (recursos) | Recursos binarios. |
| `resa151.dll` | 0.96 MB | 0 (recursos) | Recursos binarios. |
| `resc151.dll` | 0.91 MB | 0 (recursos) | Recursos binarios. |
| `SScript.dll` | 0.91 MB | 702 | Host de scripting (COM). |
| `SSOdbcFb151.dll` | 0.87 MB | 119 | ODBC Firebird. |
| `EALayout151.dll` | 0.61 MB | 18 | Layout de diagramas (`CLayoutManager`). |
| `HTS151.dll` | 0.50 MB | 119 | Help/thesaurus. |
| `GrammarEditor151.dll` | 0.47 MB | 49 | Editor de gramática. |
| `Interop.EA.dll` | 0.37 MB | 0 (managed) | Assembly .NET de interop COM. |
| `pdc151.dll` | 0.33 MB | 25 | (posible PDF/diagramación). |
| `ssce151.dll` | 0.31 MB | 89 | Spell checker (SSCE_*). |
| `DrawEx151.dll` | 0.22 MB | 28 | Dibujo extendido (`CDrawEx`). |
| `libmicrohttpd151.dll` | 0.20 MB | 49 | Servidor HTTP embebido (MHD_*). |
| `sszlib.dll` | 0.19 MB | 0 | zlib. |
| `wthes151.dll` | 0.18 MB | 54 | Thesaurus. |
| `vsdte151.dll` | 0.11 MB | 11 | Visual Studio DTE bridge. |
| `ssgp151.dll` | 0.10 MB | 8 | (posible generación de código). |
| `SparxSystems.Repository.dll` | 0.01 MB | 0 (managed) | Repositorio Sparx. |

## DLLs de terceros

- `mozjs-70.dll` (19.9 MB) — SpiderMonkey (JS).
- `xerces-c_3_2.dll` (2.4 MB) — XML parser.
- `Xalan-C_1_11.dll` (2.1 MB) — XSLT.
- `unicows.dll` (0.23 MB) — Unicode layer Win9x.
- `dbghelp.dll` — símbolos.

## Decompilación profunda: EALayout151.dll

Ver `docs/12-decompiled-ealayout.md` (pseudocódigo real de `CLayoutManager`: Initialize, SetDocumentSize, SetLayoutAll, AddObject, AddLink, DoLayout).

## Decompilación profunda: DrawEx151.dll

Ejemplo: `CDrawEx::Rect` (RVA 0xA710):

```c
void CDrawEx::Rect(CDrawEx* this, RECT* rect, ulong color, double width,
                   LineStyle ls, ulong fill, FillStyle fs, ulong param, float radius) {
    // construye un path de 4 puntos a partir del rect (ajustando +1 en right/bottom)
    int pts[4][2] = { {rect->left, rect->top},
                      {rect->right-1, rect->top},
                      {rect->right-1, rect->bottom-1},
                      {rect->left, rect->bottom-1} };
    FUN_10016220(this->surface, pts, (int)width);
    if (radius < 0.0) radius = 0.5;
    Path(this, (POINT*)pts, 4, true, color, width, ls, fill, fs, param, radius);
}
```

`CDrawEx` es la primitiva de dibujo 2D (rectángulos, elipses, paths, bezier, arcos, fill/stroke) usada por el canvas de diagramas.

## Exports clave por DLL (extracto)

### BPEL151.dll
- `_BPELCreateWebService@12`
- `_BPELInvokeGeneration@16`
- `_BPELShowProperties@16`
- `_BPELShowSequenceFlowProperties@20`

### EAModelPublisher151.dll (5 exports)
Publicación de modelos a HTML (nombres mangled, ver `dll_exports.txt`).

### SSEASL151.dll (7 exports)
- `EASL_INIT`, `EASL_LOAD`, `EASL_EXEC`, `EASL_GET`, `EASL_SET`, `EASL_END`, `Free`.

### CodeMiner151.dll (15 exports)
Minería de código (nombres mangled).

### pdc151.dll (25 exports)
Probablemente diagramación/PDF (nombres mangled).

### ssgp151.dll (8 exports)
Probablemente generación de código (nombres mangled).

### vsdte151.dll (11 exports)
Puente Visual Studio DTE.

### EAModelPublisher151.dll
Ver `dll_exports.txt`.

## DLLs no decompiladas en profundidad

Por tamaño/tiempo, no se decompiló `Cairo151.dll` (370 exports, 6.5 MB), `ter151.dll` (947 exports), `SScript.dll` (702 exports), `HTS151.dll`, `ssce151.dll`, `GrammarEditor151.dll`, `SSOdbcFb151.dll`, `libmicrohttpd151.dll`, `wthes151.dll`. Sus exports están en `dll_exports.txt`. Se pueden decompilar bajo demanda para subsistemas específicos (renderizado, transformaciones, scripting, spell-check, BD, HTTP).

## Análisis profundo (Lote 9)

| Componente | Procedimientos | Strings | Notas |
|---|---|---|---|
| `EAViewer.ocx` | 2924 | 1034 | Control ActiveX de visualización de modelos. |
| `SSJavaCOM.dll` | 9977 | 3084 | Puente JNI 32 bits (Java API). |
| `eaapi.jar` | — | — | No se pudo extraer con REA; rol: bindings Java sobre COM. |

## Análisis profundo (Lote 8)

| Componente | Procedimientos / Tipos | Strings | Notas |
|---|---|---|---|
| `SScripter.exe` | 435 | 284 | Host de scripting (PE nativo). |
| `SSFileHandler.exe` | 12241 | 2944 | Manejador de archivos (PE nativo). |
| `AsmImporter.exe` | 3 tipos, 32 métodos | — | Assembly .NET AsmImporter 1.0.3078.18454. |
| `AsmImporter2.exe` | 3 tipos, 35 métodos | — | Assembly .NET AsmImporter2 1.0.3078.18456. |

## Análisis profundo (Lote 7)

| DLL | Procedimientos | Strings | Notas |
|---|---|---|---|
| `vsdte151.dll` | 630 | 314 | Puente Visual Studio DTE; 11 exports. |
| `ssgp151.dll` | 623 | 325 | Posible generación de código; 8 exports. |
| `ter151.dll` | 4354 | 4975 | Transformaciones XML/XSLT (Xalan/Xerces); 947 exports. |
| `resa151.dll` / `resb151.dll` / `resc151.dll` | 415 c/u | 276 c/u | Recursos binarios; sin exports. |
| `SparxSystems.Repository.dll` | (managed) | — | Assembly .NET 1.0.0.0 (2 tipos, 4 métodos). |

## Análisis profundo (Lote 6)

| DLL | Procedimientos | Strings | Notas |
|---|---|---|---|
| `SSOdbcFb151.dll` | 3802 | 1708 | ODBC Firebird; 119 exports. |
| `HTS151.dll` | 1622 | 1478 | Help/thesaurus; 119 exports. |
| `pdc151.dll` | 968 | 1046 | Posible PDF/diagramación; 25 exports. |
| `libmicrohttpd151.dll` | 792 | 704 | Servidor HTTP embebido (MHD); 49 exports. |

## Análisis profundo (Lote 5)

| DLL | Procedimientos | Strings | Notas |
|---|---|---|---|
| `SSEASL151.dll` | 7375 | 2064 | EA Scripting Language; 7 exports (`EASL_INIT/LOAD/EXEC/GET/SET/END/FREE`). |
| `EAModelPublisher151.dll` | 15828 | 2961 | Publicación de modelos a HTML; 5 exports. |
| `TemplateResources151.dll` | 415 | 272 | Recursos de plantillas; sin exports (solo recursos). |
| `SciLexer151.dll` | 3427 | 1166 | Scintilla; 1 export. |

## Análisis profundo (Lotes 1-4)

Resultados de Ghidra (procedure_count / string_count) para las DLLs analizadas en esta pasada:

| DLL | Procedimientos | Strings | Notas |
|---|---|---|---|
| `Cairo151.dll` | 5243 | 2197 | Build estándar de Cairo; 370 exports `cairo_*`. Renderizado 2D y PNG. |
| `SScript.dll` | 4126 | 1754 | Host COM de scripting (JScript/VBScript); 702 exports; strings "Repository"/"Session"/"JScript". |
| `CodeMiner151.dll` | 5224 | 1250 | Minería de código; 15 exports; strings "Java" presentes. |
| `BPEL151.dll` | 13057 | 2561 | Generación BPEL; 4 exports (`_BPELCreateWebService`, `_BPELInvokeGeneration`, `_BPELShowProperties`, `_BPELShowSequenceFlowProperties`). |
| `GrammarEditor151.dll` | 2773 | 1195 | Editor de gramática NBNF; 49 exports. |
| `ssce151.dll` | 1279 | 1122 | Corrector ortográfico SSCE; 89 exports (`SSCE_*`). |
| `wthes151.dll` | 970 | 548 | Thesaurus; 54 exports. |

Estas DLLs se analizaron con Ghidra (overview completo) sin timeout. Sus exports detallados están en `docs/dll_exports.txt`.

## Conclusión

El diagramado de EA se basa en:
- `Cairo151.dll` (renderizado vectorial + PNG).
- `DrawEx151.dll` (primitivas 2D).
- `EALayout151.dll` (layout ortogonal de nodos/enlaces).
- Recursos PE (`TOOLBOXES`, `SHAPESCRIPT`, `STYLE_XML`, `XPM/PNG`).

Para el clon, se recomienda reimplementar `CDrawEx` y `CLayoutManager` con APIs equivalentes, usando una biblioteca de renderizado moderna (Skia/Cairo) y un layouter ortogonal.
## Análisis profundo (Lote 10)

| Componente | Procedimientos / Tipos | Strings | Notas |
|---|---|---|---|
| VEA/x86/SSWorkBench32.dll | 8 tipos, 30 métodos | — | Assembly .NET SSWorkBench32 8.0.0.1. |
| VEA/x86/SSProfiler32.exe | 509 | 426 | Profiler nativo. |
| VEA/x86/SSAuditor32.dll | 207 | 469 | Auditor. |
