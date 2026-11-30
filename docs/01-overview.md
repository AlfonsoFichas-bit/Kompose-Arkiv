# 01 — Visión general del producto

## Identidad

- Producto: **Enterprise Architect (EA)** v15.2.0.1554 (Trial).
- Fabricante: Sparx Systems Pty Ltd (Australia).
- Descripción oficial (recurso VERSIONINFO): "Enterprise Architect - UML Development Tool" / "Application analysis, modeling, design and build".
- Plataforma: Windows (Win32/x86). Hay companion Java API y VEA profilers 32/64.

## Ediciones / capacidades observadas

Por el conjunto de DLLs y tecnologías, EA 15 incluye (al menos en Trial):

- Modelado UML 2.x (estructura, comportamiento, interacción, despliegue).
- Modelado de negocio (BPMN, ArchiMate, SysML, SoaML, etc. vía MDG).
- Ingeniería de código (forward/reverse) y minería de código (`CodeMiner151.dll`).
- Generación de documentación (`DocumentGenerator`, plantillas RTF).
- Simulación y análisis (BPSIM, VEA).
- Gestión de proyectos/requisitos (requisitos, pruebas, esfuerzo, riesgos).
- Seguridad (usuarios/grupos/permisos) y bloqueo de elementos.
- Versionado (baselines, snapshots).
- Integración con control de versiones (SVN, Git a través de adaptadores).

## Componentes principales

| Componente | Archivo | Rol |
|---|---|---|
| Aplicación principal | `EA.exe` (~90 MB) | UI + núcleo de modelado + persistencia |
| Renderizado 2D | `Cairo151.dll` | Superficies Cairo (PNG export) |
| Dibujo extendido | `DrawEx151.dll` | Primitivas de dibujo (rectángulos redondeados, paths) |
| Layout automático | `EALayout151.dll` | `CLayoutManager` |
| Publicación de modelos | `EAModelPublisher151.dll` | Publicación web/HTML |
| Minería de código | `CodeMiner151.dll` | Análisis de código fuente |
| Editor de gramática | `GrammarEditor151.dll` | Gramáticas NBNF |
| Corrector ortográfico | `Ssce151.dll`, `wthes151.dll`, `HTS151.dll` | Spell-check |
| Plantillas HTML/RTF | `TemplateResources151.dll` | Recursos de plantillas |
| Transformaciones XSL | `ter151.dll`, `Xalan-C_1_11.dll`, `xerces-c_3_2.dll` | XSLT/XML |
| BPEL | `BPEL151.dll` | Generación BPEL |
| Base de datos embebida | `SSOdbcFb151.dll`, Firebird | Firebird embebido |
| Scripting | `SScript.dll`, `SScripter.exe` | Motor de scripts |
| Visor de modelos | `EAViewer.ocx` | Control ActiveX de visualización |
| Lenguaje de scripting EA | `SSEASL151.dll` | DSL de scripting |
| Interop COM | `Interop.EA.dll` | Assembly .NET de interop |
| Java API | `Java API/eaapi.jar` | API Java sobre COM |
| Visualizador de ejecución | `VEA/` | Profilers y workbench |

## Estructura del directorio de instalación

```
EA Trial/
  EA.exe, EA.tlb, EABase.eap/eapx/feap, EAExample.eap
  *.dll (propietarias y de terceros)
  AppPatterns/, AppSamples/, BackgroundTiles/, Books/, BPSIM/
  Code Samples/, Config/, DocTemplates/, Firebird/
  InternalTechnologies/, Java API/, MDGTechnologies/
  ModelPatterns/, Scripts/, TechnologyPatterns/, TechnologyRTFTemplates/
  thesaurus/, VEA/
```

## Módulos funcionales (inferidos)

1. **Project Browser / repositorio** — árbol de paquetes/elementos.
2. **Diagramas** — canvas, toolbox, formas, conectores.
3. **Inspector de propiedades** — propiedades de elementos.
4. **Matriz / relaciones** — gestión de trazabilidad.
5. **Generador de documentación** — RTF/PDF/HTML.
6. **Ingeniería de código** — importación/exportación de código, minería.
7. **Simulación** — BPSIM, VEA.
8. **Seguridad y administración** — usuarios, grupos, bloqueos.
9. **Scripting y automatización** — scripts, add-ins.
10. **Búsqueda y consultas** — SQL, model search.
11. **Comparación y baselines** — versionado.

## Convención de nombres de DLLs propietarias

Las DLLs propietarias de Sparx llevan sufijo de versión **151** (EA 15.1). Ejemplos: `Cairo151.dll`, `ter151.dll`, `resb151.dll`. Esto permite convivencia de versiones en el PATH.
