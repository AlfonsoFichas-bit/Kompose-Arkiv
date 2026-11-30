# 11 — Plan de clonación 1:1 (sin implementación)

## Objetivo

Recrear Enterprise Architect 15.2 con paridad funcional (1:1) a nivel de:
- Modelo de datos y esquema.
- UI y diagramación.
- API COM/scripting.
- Importación/exportación de formatos.
- MDG/tecnologías.

## Fases sugeridas

### Fase 0 — Fundamentos
- Definir stack tecnológico (recomendado: C# / .NET 8 + Avalonia o WPF para UI; SQLite/PostgreSQL para persistencia).
- Crear esquema de BD compatible (`t_*`) a partir de `docs/ea_schema.txt`.
- Implementar capa de acceso a datos (CRUD sobre t_object, t_package, t_connector, t_attribute, t_operation, t_diagram, t_taggedvalue, t_xref).

### Fase 1 — Modelo core
- Implementar entidades: Package, Element, Connector, Attribute, Operation, Parameter, Diagram, DiagramObject, DiagramLink, TaggedValue.
- Árbol de paquetes y carga/persistencia.
- Tipos de elemento/diagrama/conector (desde t_objecttypes, t_diagramtypes, t_connectortypes).

### Fase 2 — Diagramación
- Canvas con zoom/pan.
- Renderizado de formas (clase, caso de uso, actor, componente, nodo, estado, actividad, etc.).
- Conectores con routing.
- Toolbox por tipo de diagrama.
- Shape scripts.
- Exportación PNG (Cairo o equivalente).

### Fase 3 — Inspectores y propiedades
- Panel de propiedades (nombre, estereotipo, notas, tagged values).
- Matriz de trazabilidad.
- Búsqueda SQL.

### Fase 4 — API COM y scripting
- Exponer `Repository`, `Package`, `Element`, `Connector`, `Diagram`, `Collection`, `Session`.
- Host de scripts (JScript/VBScript/JS).
- Constantes de enumeración.

### Fase 5 — Documentación y código
- Generador de documentos (RTF/PDF/HTML) con plantillas.
- Ingeniería de código (forward/reverse) y minería.
- Transformaciones XSL.

### Fase 6 — MDG y tecnologías
- Cargador de MDG XML.
- Perfiles UML, estereotipos, tagged values.
- Toolbox dinámico.

### Fase 7 — Seguridad y versionado
- Usuarios/grupos/permisos.
- Baselines/snapshots.
- Bloqueos.

### Fase 8 — Integraciones
- Firebird/SQL backends.
- Control de versiones (SVN/Git).
- BPSIM/VEA (opcional).

## Riesgos

- Tamaño del binario (90 MB) y ausencia de PDB dificultan recuperación exacta.
- Dependencias propietarias (Cairo custom, CodeMiner) requieren reimplementación.
- Compatibilidad de scripts COM exige interfaces estables.
- El esquema Jet es grande (80+ tablas); se necesita compatibilidad para importar proyectos existentes.

## Criterios de aceptación

- Abrir un `.eap` existente y mostrar el modelo sin pérdida.
- Crear/editar/guardar elementos, diagramas y conectores.
- Ejecutar un script de ejemplo (JScript) sin cambios.
- Exportar un diagrama a PNG.
- Cargar una tecnología MDG y usar su toolbox.

## Nota

Este documento es un plan. No se ha escrito código de implementación.
