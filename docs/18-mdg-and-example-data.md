# 18 — MDG (tecnologías) y datos de ejemplo

## MDG Technologies (40 archivos, plain XML)

Parseo realizado con Python (`xml.etree`). Total de estereotipos: **2077**. Templates de modelo: ~200. Toolboxes: 0 (los toolboxes son recursos PE separados, ver `docs/14-pe-resources.md`).

### Distribución por tecnología (estereotipos / templates)

| Tecnología | Estereotipos | Templates |
|---|---|---|
| SOMF | 322 | 5 |
| Spem | 142 | 1 |
| strategic | 122 | 9 |
| BPMN 2.0 | 110 | 12 |
| umm2 | 108 | 3 |
| ArchiMate3 | 106 | 26 |
| Archimate2 | 86 | 0 |
| IFML | 68 | 11 |
| NIEM 3&4 | 66 | 8 |
| UPCC2/3 | 71/63 | 1/1 |
| ODM | 53 | 2 |
| NIEM | 42 | 3 |
| LieberLieber Autosar | 41 | 0 |
| Project Management | 39 | 12 |
| BPMN 1.1 | 43 | 1 |
| ErikssonPenker | 37 | 1 |
| AML | 35 | 0 |
| Whiteboard | 63 | 2 |
| Wireframing | 144 | 7 |
| SysML/UPDM/VDML/etc. | (varios) | (varios) |
| SimpleDiagram | 1 | 9 |
| Checklists | 0 | 5 |
| Executable State Machines | 0 | 8 |
| Enterprise Information Models | 0 | 4 |
| GoF | 26 | 23 |
| DynChart | 3 | 30 |
| (resto) | (varios) | (varios) |

### Tecnologías internas (68 archivos)

Son **binarios cifrados/comprimidos** (no XML plano). No se pudieron parsear con XML. Contienen las tecnologías UML extendidas (UML_Class, UML_Sequence, etc.), SysML, MARTE, BPMN, etc. Su contenido está protegido.

## Datos de ejemplo (EAExample.eap)

Base de datos de ejemplo con un modelo completo:

| Tabla | Filas |
|---|---|
| `t_package` | 914 |
| `t_object` | 10154 |
| `t_connector` | 4694 |
| `t_attribute` | 1583 |
| `t_operation` | 1099 |
| `t_diagram` | 1067 |
| `t_taggedvalue` | 18 |
| `t_xref` | 11709 |

### Muestra de datos (t_object)

- Object_ID=3, Object_Type=Text, Name="$diagram://{...}", Package_ID=7, Stereotype=NULL, Status=Proposed.
- Object_ID=4, Object_Type=Text, Package_ID=510, Status=Proposed.

### Muestra de datos (t_connector)

- Connector_ID=1, Connector_Type=NoteLink, Start_Object_ID=1189, End_Object_ID=893.
- Connector_ID=2, Connector_Type=NoteLink, Start_Object_ID=892, End_Object_ID=1212.

### Muestra de datos (t_attribute)

- Object_ID=2373, Name=costPrice, Scope=Private, Type=number.
- Object_ID=2373, Name=listPrice, Scope=Private, Type=number.

### Muestra de datos (t_operation)

- OperationID=1, Object_ID=20, Name=loadAccountHistory, Scope=Public, Type=void.
- OperationID=2, Object_ID=20, Name=loadOpenOrders, Scope=Public, Type=void.

### Muestra de datos (t_diagram)

- Diagram_ID=1, Package_ID=15, Diagram_Type=Package, Name="State Machine Diagrams", cx=998, cy=655.

## Implicaciones para el clon

- Los MDG son extensiones del metamodelo; el clon debe soportar carga de MDG (XML plano) para tecnologías externas.
- Las tecnologías internas están cifradas; el clon puede omitirlas o implementarlas como módulos nativos.
- `EAExample.eap` es un corpus de datos real para probar carga/persistencia (10K+ objetos, 4K+ conectores, 1K+ diagramas).
- El model search y las consultas SQL embebidas se basan en estas tablas.

## Artefactos

- `docs/ea_example_rows.txt` — filas de ejemplo.
- `docs/resources/MDGTechnologies/` (no copiados, referenciados por ruta).
- `docs/resources/InternalTechnologies/` (binarios cifrados).
