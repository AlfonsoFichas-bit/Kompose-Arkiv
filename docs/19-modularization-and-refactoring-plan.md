# Plan Maestro de Modularización y Desfragmentación Arquitectónica — Kompose-Arkiv

## 1. Propósito y Contexto

A medida que **Kompose-Arkiv** evolucionó para cubrir capacidades avanzadas de modelado UML/MDA, diagramación Chen ER, ingeniería de código, intercambio XMI/PlantUML/Mermaid, persistencia SQLite `.ark` e interfaz Fluent Design, varios archivos fuente concentraron múltiples responsabilidades hasta superar las **800–2,300 líneas de código**.

Este documento define la **hoja de ruta técnica detallada por fases** para desfragmentar el código fuente aplicando principios de arquitectura limpia, **Principio de Responsabilidad Única (SRP)**, alta cohesión y bajo acoplamiento, **sin alterar el comportamiento funcional ni romper la suite de pruebas existente**.

---

## 2. Principios Rectores y Reglas de Oro

1. **Cero Regresiones Funcionales:** Ninguna fase cambia reglas de negocio, atajos de teclado, formato de archivos `.ark`, ni contratos observables por la UI o los tests existentes (`commonTest` y `jvmTest`).
2. **Tamaño Objetivo por Archivo:**
   - **Ideal:** `150 – 400` líneas por archivo.
   - **Límite máximo recomendado:** `500` líneas (salvo tablas declarativas puras o catálogos estáticos justificados).
3. **Separación Estricta de Capas (UDF — Unidirectional Data Flow):**
   - **UI (`ui/`):** Solo renderizado declarativo `@Composable` y estado visual estrictamente local. Prohibido ejecutar lógica de repositorio o mutaciones complejas dentro de Composables.
   - **Coordinación de Workspace (`workspace/`):** Orquestación de casos de uso de sesión, historial, pestañas, selección, portapapeles y comandos Undo/Redo.
   - **Dominio y Renderizado (`diagram/`, `codegen/`, `interchange/`, `docsgen/`):** Algoritmos puros, geometría, layout, serialización y dibujo en `DrawScope`.
   - **Datos (`core/data/`, `settings/`):** Persistencia SQLite/InMemory, mapeo relacional y almacenamiento de preferencias.
4. **Compatibilidad Multiplataforma (`commonMain` vs `jvmMain`):** Mantener intacta la frontera `expect`/`actual` de Kotlin Multiplatform; ninguna extracción en `commonMain` puede introducir dependencias exclusivas de JVM/AWT/JDBC.
5. **Refactorización Incremental Verificable:** Cada fase (e incluso cada sub-paso de archivo) debe compilar limpiamente y pasar `./gradlew :shared:jvmTest` y `./gradlew assembleDebug` antes de avanzar a la siguiente.

---

## 3. Diagnóstico e Inventario Actual de Archivos Monolíticos

| Prioridad | Archivo Actual | Líneas | Diagnóstico de Responsabilidades Mezcladas |
| :---: | :--- | :---: | :--- |
| **P0** | `workspace/WorkspaceStateHolder.kt` | **2,303** | "God Object": ajustes persistentes, ciclo de vida de proyectos `.ark`, navegación e historial de pestañas, CRUD de paquetes/diagramas, comandos de edición Undo/Redo, Quicklink, atributos Chen ER, portapapeles, auto-layout, exportación PNG/SVG/código y motor de búsqueda rápida. |
| **P0** | `ui/components/ArkivTopBar.kt` | **1,649** | Barra de título de ventana personalizada (`ArkivTitleBar`), buscador global con resultados desplegables, cabecera Ribbon (`ArkivCommandHeader`), contenido completo de las 7 pestañas del Ribbon, paletas de colores/estilos y componentes primitivos de botón/menú. |
| **P0** | `ui/components/UmlCanvasPane.kt` | **1,381** | Estado interactivo a 60+ FPS (pan/zoom, drag, resize, waypoints, marquesina, Quicklink), bucle complejo de eventos de puntero/teclado, editor de texto inline (F2/doble clic), menús contextuales y barra flotante del lienzo. |
| **P1** | `ui/icons/ArkivIcons.kt` | **1,284** | Logotipos de marca, iconos de la pantalla de inicio, iconos del árbol de paquetes, iconos vectoriales del Ribbon y utilidades de dibujo `DrawScope` en un único archivo. |
| **P1** | `App.kt` | **1,099** | Inicialización de sesión, cálculos derivados del modelo, manejador global de atajos de teclado (`Ctrl+S`, `Ctrl+N`, `Ctrl+F`, etc.), estructura de docking de 3 columnas, enrutador central de vistas y todos los diálogos modales. |
| **P1** | `diagram/canvas/UmlDiagramRenderer.kt` | **984** | Cuadrícula de fondo, despacho de figuras UML, dibujadores específicos de clasificadores/casos de uso/componentes/nodos/paquetes, y overlays de selección (handles, cadena compuesta, guías inteligentes, waypoints). |
| **P2** | `ui/components/FluentSettingsDialog.kt` | **939** | Shell modal del diálogo de ajustes + panel de Idioma + panel de Tipografía/Escala UI + panel de Repositorio/WAL y referencia de atajos. |
| **P2** | `jvmMain/.../SqliteModelRepository.kt` | **908** | Inicialización/migración JDBC + checkpoint WAL + CRUD completo de paquetes, elementos, atributos, operaciones/parámetros, conectores, diagramas, objetos/enlaces de diagrama, etiquetas, restricciones, matrices y búsqueda SQL. |
| **P2** | `diagram/toolbox/ConnectorRelationshipPresets.kt` | **854** | Catálogo completo de presets semánticos UML, Chen ER y cardinalidades junto con su lógica de aplicación y resolución. |
| **P2** | `interchange/XmiInterchangeCodec.kt` | **848** | Exportador XML/XMI 2.1 + parser/importador DOM/pull + resolución de referencias cruzadas e IDs en un solo archivo. |
| **P2** | `ui/components/InspectorWidgetsAndNotes.kt` | **841** | Editor completo de propiedades de conectores (roles, multiplicidades, estereotipos, estilo, Chen) + widgets reutilizables del inspector + panel de notas y restricciones. |
| **P3** | `ui/components/FluentStartPagePane.kt` | **817** | Hero banner, tarjetas de inicio rápido, grilla de repositorios `.ark` recientes/fijados y tarjetas de herramientas/perspectivas. |
| **P3** | `ui/components/UmlExplorerAndToolboxPanes.kt` | **798** | Explorador jerárquico de paquetes (`UmlPackageBrowserPane`), buscador/filtro del navegador, renderizado recursivo de nodos (`PackageTreeNodeView`) y chips de acción rápida. |
| **P3** | `ui/components/FluentWorkspaceChrome.kt` | **788** | Barra de pestañas de documentos (`FluentDocumentTabBar`), barra lateral vertical de acoplamiento (`FluentVerticalDockStrip`) y barra de estado inferior (`FluentGlobalStatusBar`). |
| **P3** | `codegen/MdaModelTransformer.kt` + Codecs (`PlantUml` / `Mermaid`) | **659–785** | Transformadores PIM→PSM/ERD y serializadores/parsers bidireccionales de texto a modelo. |

---

## 4. Fases Detalladas de Ejecución

---

### Fase 1: Desfragmentación del Coordinador de Workspace (`WorkspaceStateHolder.kt`)

**Objetivo:** Reducir `WorkspaceStateHolder.kt` de **~2,303 líneas a ~350–450 líneas**, convirtiéndolo en una fachada limpia que conserva su API pública para no romper `App.kt` ni los tests unitarios existentes, delegando cada dominio funcional en colaboradores cohesivos dentro del paquete `com.example.komposearkiv.workspace`.

#### Estructura de archivos destino en `workspace/`

1. **`WorkspaceSettingsController.kt` (~240 líneas)**
   - **Responsabilidad:** Estado y mutación de `AppSettings`, idioma activo (`AppLanguage`), tipografía UI, escala porcentual, fuente predeterminada de diagramas, modo WAL (`autoCheckpointOnEdit`), directorio por defecto de proyectos y proyectos fijados (`pinnedProjectPaths`).
   - **Métodos extraídos:** `setLanguage`, `setUiFontFamily`, `setUiFontScalePercent`, `setDefaultDiagramFontFromSettings`, `setAutoCheckpointOnEdit`, `setDefaultProjectDirectory`, `resetSettingsToDefaults`, `snapshotCurrentSettings`, `saveSettingsExplicitly`, `togglePinProject`.

2. **`WorkspaceProjectController.kt` (~260 líneas)**
   - **Responsabilidad:** Ciclo de vida de proyectos `.ark` (`OpenedArkProject`), creación de proyectos nuevos, apertura con selector nativo FileKit, guardado directo (`saveProject`), guardado de copia (`saveProjectCopy`) y sincronización de `projectListRevision`.
   - **Métodos extraídos:** `createNewProjectInDirectory`, `switchProject`, `promptOpenProject`, `saveProject`, `saveProjectCopy`, `preferredSaveDirectoryPath`, `effectiveProjectDirectory`.

3. **`WorkspaceNavigationController.kt` (~280 líneas)**
   - **Responsabilidad:** Gestión de `workspaceMode`, pestañas abiertas con límite LRU (`openDiagramIds`, `MAX_OPEN_DIAGRAM_TABS`), caché de cámara por diagrama (`viewportByDiagramId`), historial atrás/adelante (`NavHistoryEntry`, `navigateBack`, `navigateForward`), paneles laterales visibles y diálogo "Buscar en diagramas" (`openFindInDiagramsDialog`, `focusElementInDiagram`).
   - **Métodos extraídos:** `cachedViewportFor`, `updateViewport`, `resetZoom`, `pushHistory`, `navigateBack`, `navigateForward`, `openDiagramInEditor`, `selectDiagramTab`, `closeDiagramTab`, `closeToolView`, `setBrowserPaneVisible`, `toggleBrowserPane`, `toggleToolboxPane`, `togglePropertiesPane`, `selectRightInspectorTab`, `toggleRightDockTab`.

4. **`PackageBrowserActions.kt` (~260 líneas)**
   - **Responsabilidad:** Operaciones CRUD y de árbol sobre el navegador de paquetes y creación de diagramas desde plantillas.
   - **Métodos extraídos:** `openDiagramLauncherForType`, `openDiagramLauncherForPackage`, `createDiagramDirectly`, `resolvePrincipalRootPackage`, `addSubPackage`, `addSubPackageUnderPrincipalRoot`, `renamePackage`, `renameDiagram`, `expandAllPackages`, `collapseSubpackages`, `deleteDiagram`, `deletePackage`.

5. **`DiagramEditingCoordinator.kt` (~450 líneas)**
   - **Responsabilidad:** Todas las mutaciones transaccionales sobre el diagrama activo respaldadas por `DiagramCommandManager` (Undo/Redo), colocación de nodos desde Toolbox o Drag & Drop, conectores, Quicklink, atributos antena Chen ER, movimiento, redimensionado, Z-order, waypoints, estilos, alineación y diagramas compuestos.
   - **Métodos extraídos:** `addPrimaryElementToActiveDiagram`, `placeExistingElementOnDiagram`, `placeToolboxNodeAt`, `createToolboxConnector`, `quicklinkConnect`, `quicklinkCreateAndConnect`, `addChenAntennaAttribute`, `deleteChenAntennaAttribute`, `commitMove`, `commitResize`, `renameElement`, `renameConnector`, `runUndo`, `runRedo`, `runDelete`, `bringSelectionToFront`, `sendSelectionToBack`, `updateConnectorWaypoints`, `resetConnectorWaypoints`, `reverseConnector`, `applyStyleMutation`, `runAlignment`, `openOrCreateCompositeDiagram`, `unlinkCompositeDiagram`, `completeCanvasDrag`.

6. **`DiagramClipboardAndLayoutService.kt` (~240 líneas)**
   - **Responsabilidad:** Copiar, pegar como nuevo o como enlace (`PasteMode`), duplicar selección, auto-layout jerárquico TB/LR (`CLayoutManager`) y transformación MDA a ERD físico (`runMdaTransformToPhysicalErd`).
   - **Métodos extraídos:** `copySelectionToClipboard`, `pasteFromClipboard`, `duplicateSelection`, `runAutoLayout`, `runMdaTransformToPhysicalErd`.

7. **`WorkspaceExportAndSearchService.kt` (~280 líneas)**
   - **Responsabilidad:** Exportación asíncrona a PNG/SVG mediante FileKit, generación rápida de código (`quickGenerateCode`) y construcción de índices de búsqueda rápida en barra superior y filtro de paquetes (`buildQuickSearchHits`, `buildPackageFinderHits`).

8. **`WorkspaceStateHolder.kt` (~350 líneas — Fachada Coordinadora)**
   - Mantiene las propiedades observables principales y delega las operaciones a los controladores anteriores, preservando el 100 % de las firmas públicas actuales.

---

### Fase 2: Modularización de la Barra Superior, Cinta Fluent (Ribbon) y Chrome del Workspace

**Objetivo:** Descomponer `ArkivTopBar.kt` (**1,649 líneas**) y `FluentWorkspaceChrome.kt` (**788 líneas**) en componentes especializados por región visual, evitando archivos con más de una responsabilidad de interfaz.

#### Estructura de archivos destino en `ui/components/ribbon/` y `ui/components/chrome/`

1. **`ui/components/chrome/ArkivTitleBar.kt` (~380 líneas)**
   - Contiene exclusivamente `QuickSearchHit`, `ArkivTitleBar`, el cuadro de búsqueda global con popup de resultados y los botones de control de ventana (minimizar, maximizar, cerrar).
2. **`ui/components/ribbon/ArkivCommandHeader.kt` (~260 líneas)**
   - Contiene la franja oscura Mica de pestañas (`RibbonTab`), el contenedor de la cinta blanca de una línea y el despachador `when (selectedTab)` hacia cada pestaña.
3. **`ui/components/ribbon/RibbonTabPages.kt` (~420 líneas)** (o dividido en `RibbonAuthoringTabs.kt` y `RibbonEngineeringAndViewTabs.kt` si supera 450 líneas)
   - Implementa de forma aislada el contenido de cada pestaña:
     - `StartRibbonContent`, `DesignRibbonContent`, `LayoutRibbonContent`
     - `DevelopRibbonContent`, `SimulateRibbonContent`, `ConstructRibbonContent`, `SpecializeRibbonContent`, `SettingsRibbonContent`
4. **`ui/components/ribbon/RibbonStyleAndLayoutMenus.kt` (~260 líneas)**
   - Menús desplegables de creación rápida de diagrama, presets de estilo, paleta de colores (relleno, borde, fuente), modo de enrutamiento y dirección de auto-layout.
5. **`ui/components/ribbon/RibbonPrimitives.kt` (~280 líneas)**
   - Controles atómicos reutilizables del Ribbon: botones de acción con icono/etiqueta, divisores verticales, selectores desplegables compactos y codificador de colores (`encodeElementColor`).
6. **División de `FluentWorkspaceChrome.kt` (788 líneas) en 3 archivos limpios en `ui/components/chrome/`:**
   - `FluentDocumentTabBar.kt` (~340 líneas): Pestañas de diagramas abiertos + botones de historial Atrás/Adelante.
   - `FluentVerticalDockStrip.kt` (~190 líneas): Barra vertical acoplable (`DockStripTab`, etiquetas rotadas).
   - `FluentGlobalStatusBar.kt` (~230 líneas): Barra de estado inferior, indicadores de zoom, coordenadas/selección y `diagramShortCode`.

---

### Fase 3: Desacoplamiento del Lienzo UML (`UmlCanvasPane.kt`) y Motor de Renderizado (`UmlDiagramRenderer.kt`)

**Objetivo:** Separar el manejo de estado interactivo de alta frecuencia, los gestos de puntero/teclado, los overlays Compose y las rutinas de dibujo vectorial en `DrawScope`.

#### A. Descomposición de `UmlCanvasPane.kt` (1,381 líneas → 4 archivos)

1. **`ui/components/canvas/CanvasInteractionState.kt` (~240 líneas)**
   - Clase de estado recordada (`rememberCanvasInteractionState`) que encapsula:
     - Cámara local a 60 FPS (`localViewport`, `panningCamera`, `spaceHeldForPan`).
     - Arrastre de nodos y guías inteligentes (`draggingObjects`, `dragDeltaWorld`, `activeAlignmentGuides`).
     - Redimensionado (`resizingObject`, `activeResizeHandle`, `resizeDeltaWorld`).
     - Waypoints manuales de conectores (`draggingWaypointConnId`, `draggingWaypointsList`, `activeWaypointIdx`).
     - Rubber-band de conectores/Quicklink, marquesina de selección, menú contextual y estado de renombrado inline.
2. **`ui/components/canvas/CanvasGestureAndKeyController.kt` (~420 líneas)**
   - Modificadores y funciones dedicadas para:
     - Rueda de ratón / zoom centrado en cursor y pan con botón central o `Espacio + Arrastrar`.
     - `awaitEachGesture` de selección, drag, resize, creación de conectores, waypoints y clic secundario.
     - Teclas locales del lienzo (`F2`, `Supr/Backspace`, `Escape`, flechas de desplazamiento fino).
3. **`ui/components/canvas/CanvasOverlays.kt` (~320 líneas)**
   - `CanvasInlineRenameOverlay`: Editor `BasicTextField` posicionado en coordenadas de pantalla sobre elementos o conectores.
   - `CanvasFloatingActionPills` / HUD superior-inferior del lienzo (controles rápidos de zoom, grilla, minimapa, MDA, vista previa de drop desde el navegador/toolbox).
4. **`ui/components/UmlCanvasPane.kt` (~320 líneas)**
   - Composable ensamblador limpio que coordina el `Canvas` principal, `CanvasInteractionState`, `CanvasMinimapOverlay`, `QuicklinkPopupMenu`, `CanvasContextMenu` y `CanvasOverlays`.

#### B. Descomposición de `UmlDiagramRenderer.kt` (984 líneas → 4 archivos en `diagram/canvas/`)

1. **`UmlDiagramRenderer.kt` (~280 líneas)**
   - Orquestador principal de `render(...)`, dibujo de cuadrícula (`drawGrid`), transformaciones cámara/mundo y despacho de elementos/conectores.
2. **`UmlClassifierAndBehaviorDrawers.kt` (~320 líneas)**
   - Dibujo detallado de Clases/Interfaces/Tablas ERD (compartimentos de atributos, PK/FK, operaciones, estereotipos), Actores y Casos de Uso.
3. **`UmlStructuralNodeDrawers.kt` (~240 líneas)**
   - Dibujo de Componentes, Nodos de despliegue 3D, Paquetes UML, Notas con esquina doblada y Rombos de decisión.
4. **`CanvasSelectionOverlayDrawer.kt` (~180 líneas)**
   - Dibujo de `drawSelectionHandles`, `drawQuicklinkHandle`, `drawCompositeChainGlyph`, `drawConnectorWaypointHandles` y `drawSmartAlignmentGuides`.

---

### Fase 4: Adelgazamiento de `App.kt` y Paneles/Diálogos de Gran Tamaño

**Objetivo:** Dejar `App.kt` (**1,099 líneas**) como un punto de entrada declarativo de **~220–280 líneas**, y dividir los diálogos e inspectores que superan las 750 líneas.

#### A. Descomposición de `App.kt` (1,099 líneas → 4 archivos en `ui/workspace/`)

1. **`WorkspaceKeyboardShortcuts.kt` (~180 líneas)**
   - Lógica centralizada de `onPreviewKeyEvent` (`Ctrl+S`, `Ctrl+Shift+S`, `Ctrl+Shift+P`, `Ctrl+N`, `Ctrl+F`, `Ctrl+Q`, `Ctrl+U`, `Ctrl+,`, `Undo/Redo`, `Copy/Paste/Duplicate`, `Escape`).
2. **`WorkspaceCenterViewport.kt` (~300 líneas)**
   - Enrutador del área central según `WorkspaceViewMode`: `FluentStartPagePane`, `UmlCanvasPane`, `SpecificationManagerPane`, `TraceabilityMatrixPane`, `SqlModelSearchPane` y `ScriptingAndToolsPane`.
3. **`WorkspaceSidePanesAndDialogs.kt` (~340 líneas)**
   - Paneles acoplables izquierdo (`UmlPackageBrowserPane` + `UmlToolboxPane`) y derecho (`PropertiesInspectorPane` + `FluentVerticalDockStrip`), junto con el host de diálogos modales (`FluentNewProjectDialog`, `FluentDiagramLauncherDialog`, `FluentSettingsDialog`, `ElementUsageDialog` y overlay Drag & Drop).
4. **`App.kt` (~240 líneas)**
   - Inicialización de `WorkspaceStateHolder`, `ArkivTheme`, derivaciones `remember(...)` de alto nivel y composición limpia de `ArkivTitleBar` + `ArkivCommandHeader` + `WorkspaceSidePanesAndDialogs` + `FluentGlobalStatusBar`.

#### B. División de Diálogos e Inspectores Grandes

1. **`FluentSettingsDialog.kt` (939 líneas → carpeta `ui/components/settings/`)**
   - `FluentSettingsDialog.kt` (~280 líneas): Estructura modal, navegación lateral y pie de acciones.
   - `LanguageSettingsPanel.kt` (~180 líneas): Tarjetas de selección de idioma EN/ES.
   - `TypographySettingsPanel.kt` (~270 líneas): Selector de fuente UI, escala tipográfica y fuente por defecto de diagramas.
   - `RepositoryAndShortcutsPanel.kt` (~220 líneas): Carpeta predeterminada `.ark`, modo WAL y tabla de atajos.
2. **`InspectorWidgetsAndNotes.kt` (841 líneas → carpeta `ui/components/inspector/`)**
   - `ConnectorPropertiesEditor.kt` (~430 líneas): Inspector especializado de conectores UML y relaciones Chen ER.
   - `ElementNotesAndConstraintsSection.kt` (~220 líneas): Pestañas/secciones de notas documentales, restricciones OCL y valores etiquetados.
   - `InspectorFormWidgets.kt` (~200 líneas): Campos de texto compactos, chips, cabeceras colapsables y selectores del inspector.
3. **`FluentStartPagePane.kt` (817 líneas) y `UmlExplorerAndToolboxPanes.kt` (798 líneas)**
   - Extraer `StartPageCardsAndTiles.kt` (~280 líneas) desde `FluentStartPagePane.kt`.
   - Extraer `PackageTreeNodeView.kt` (~350 líneas) desde `UmlExplorerAndToolboxPanes.kt`.

---

### Fase 5: Modularización de Persistencia SQLite, Intercambio de Modelos y Catálogos

**Objetivo:** Evitar clases de infraestructura monolíticas en `jvmMain` y en los motores de transformación/intercambio.

1. **`SqliteModelRepository.kt` (908 líneas → carpeta `jvmMain/.../core/data/sqlite/`)**
   - `JdbcSessionHelper.kt` (~140 líneas): Gestión de conexión SQLite, `queryOne`, `queryList`, `execUpdate`, `readGeneratedId`, `newGuid`, migración de columnas heredadas y `flushToDisk` (checkpoint WAL).
   - `SqlitePackageAndDiagramDao.kt` (~280 líneas): Consultas y mutaciones sobre `t_package`, `t_diagram`, `t_diagramobjects` y `t_diagramlinks`.
   - `SqliteElementAndFeatureDao.kt` (~290 líneas): Consultas y mutaciones sobre `t_object`, `t_attribute`, `t_operation`, `t_operationparams`, `t_objectproperties` y `t_objectconstraint`.
   - `SqliteConnectorDao.kt` (~160 líneas): Consultas y mutaciones sobre `t_connector`.
   - `SqliteModelRepository.kt` (~160 líneas): Implementación limpia de `ModelRepository` que coordina los DAOs internos sobre la misma conexión JDBC.
2. **Codecs de Intercambio (`XmiInterchangeCodec.kt` — 848 líneas, `PlantUmlInterchangeCodec.kt` — 779 líneas, `MermaidInterchangeCodec.kt` — 659 líneas)**
   - Separar cada codec complejo en **Exportador (Writer)** e **Importador (Parser)** dentro de `interchange/xmi/`, `interchange/plantuml/` e `interchange/mermaid/`:
     - `XmiExporter.kt` + `XmiImporter.kt` (`XmiInterchangeCodec` queda como fachada de 40 líneas).
     - `PlantUmlExporter.kt` + `PlantUmlImporter.kt`.
3. **Transformación MDA y Presets (`MdaModelTransformer.kt` — 785 líneas, `ConnectorRelationshipPresets.kt` — 854 líneas)**
   - Dividir `MdaModelTransformer.kt` en reglas de mapeo de tipos/columnas (`MdaSqlTypeMapper.kt`), generador de tablas/claves foráneas (`MdaErdBuilder.kt`) y layout del diagrama generado.
   - Dividir `ConnectorRelationshipPresets.kt` en `UmlConnectorPresets.kt`, `ChenRelationshipPresets.kt` y `ConnectorPresetApplicator.kt`.

---

### Fase 6: Organización del Sistema de Iconografía Vectorial (`ui/icons/`)

**Objetivo:** Reemplazar el archivo único `ArkivIcons.kt` (**1,284 líneas**) por módulos temáticos fáciles de mantener y previsualizar:

1. **`BrandAndHeroIcons.kt` (~250 líneas):** `ArkivAppLogo`, `rememberArkivWindowIconPainter`, `ArkivStartHeroLogo`, `StartCardHeaderIcon`.
2. **`NavigationAndBrowserIcons.kt` (~320 líneas):** `SearchMagnifierIcon`, `ChevronDownIcon`, `ChevronRightIcon`, `HamburgerMenuIcon`, `NavRailVectorIcon`, `FolderKindIcon`.
3. **`RibbonCoreVectorIcons.kt` (~340 líneas):** `RibbonIconType`, `RibbonVectorIcon` y trazados asociados a comandos de cinta.
4. **`WorkspaceActionGlyphs.kt` (~350 líneas):** Iconos utilitarios (`PinnedFilledIcon`, `FilterLinesIcon`, `SelectCheckSquareIcon`, helpers `DrawScope`).

*(Nota: Al mantener el mismo `package com.example.komposearkiv.ui.icons`, todas las funciones top-level siguen resolviéndose automáticamente en todo el proyecto sin necesidad de cambiar un solo `import`.)*

---

## 5. Estrategia Técnica para Minimizar Riesgo Durante la Refactorización

1. **Preservación de Paquetes e Imports cuando sea ventajoso:**
   - En Kotlin, extraer funciones `@Composable` o iconos top-level a nuevos archivos dentro del mismo paquete no rompe ningún `import` existente.
   - Cuando se introduzcan subpaquetes nuevos (`ui/components/ribbon`, `core/data/sqlite`, etc.), las fachadas públicas principales (`WorkspaceStateHolder`, `ArkivTitleBar`, `ArkivCommandHeader`, `UmlCanvasPane`, `SqliteModelRepository`, `XmiInterchangeCodec`) conservarán su paquete y firma pública original.
2. **Prohibición de Dependencias Circulares:**
   - Los subcontroladores de `workspace/` reciben un contexto o interfaz estrecha de acceso al repositorio/estado base, nunca referencias cruzadas descontroladas entre vistas y servicios.
   - `diagram/`, `core/`, `interchange/` y `codegen/` jamás importan clases de `ui/` ni de `workspace/`.
3. **Protocolo de Validación Obligatorio al Cerrar Cada Fase:**
   - Ejecutar compilación completa de artefactos JVM Desktop:
     ```bash
     ./gradlew assembleDebug
     ```
   - Ejecutar la batería completa de pruebas multiplataforma y SQLite JVM:
     ```bash
     ./gradlew :shared:jvmTest
     ```
   - Verificar conteo de líneas de los archivos intervenidos (`< 500` líneas por unidad modularizada).

---

## 6. Resumen del Orden de Ejecución Recomendado

| Orden | Fase | Archivos Principales Impactados | Impacto Arquitectónico |
| :---: | :--- | :--- | :--- |
| **1.º** | **Fase 1** | `WorkspaceStateHolder.kt` | Elimina el mayor cuello de botella de lógica de negocio y estado (2,303 líneas). |
| **2.º** | **Fase 2** | `ArkivTopBar.kt`, `FluentWorkspaceChrome.kt` | Desacopla toda la navegación Ribbon, barra de título y barras acoplables. |
| **3.º** | **Fase 3** | `UmlCanvasPane.kt`, `UmlDiagramRenderer.kt` | Aísla gestos de alta frecuencia, overlays del lienzo y motores de dibujo UML. |
| **4.º** | **Fase 4** | `App.kt`, `FluentSettingsDialog.kt`, `InspectorWidgetsAndNotes.kt`, `FluentStartPagePane.kt`, `UmlExplorerAndToolboxPanes.kt` | Simplifica la raíz de la aplicación y modulariza paneles/diálogos complejos. |
| **5.º** | **Fase 5** | `SqliteModelRepository.kt`, `XmiInterchangeCodec.kt`, `PlantUmlInterchangeCodec.kt`, `MdaModelTransformer.kt`, `ConnectorRelationshipPresets.kt` | Modulariza persistencia JDBC, importación/exportación y transformación MDA. |
| **6.º** | **Fase 6** | `ArkivIcons.kt` | Ordena los recursos gráficos vectoriales por dominio visual sin tocar imports. |
