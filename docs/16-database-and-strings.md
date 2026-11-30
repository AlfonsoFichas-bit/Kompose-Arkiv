# 16 — Base de datos (datos de ejemplo) y strings del binario

## Base de datos (EABase.eap)

La plantilla base (`EABase.eap`) está prácticamente vacía: contiene el esquema completo y un único paquete raíz (`Package_ID=1`, `Name="Model"`, `Parent_ID=0`). No hay objetos, conectores, atributos, operaciones, diagramas, tagged values ni xrefs en la base. Esto confirma que `EABase.eap` es una plantilla de esquema.

Volcado de las primeras filas de tablas clave en `docs/ea_sample_rows.txt`. Las tablas tienen la siguiente estructura (resumen):

- `t_package`: Package_ID, Name, Parent_ID, CreatedDate, ModifiedDate, Notes, ea_guid, ... (jerarquía de paquetes).
- `t_object`: Object_ID, Object_Type, Diagram_ID, Name, Alias, Author, Version, Note, Package_ID, Stereotype, ... (elementos UML).
- `t_connector`: Connector_ID, Name, Direction, Connector_Type, SubType, Start_Object_ID, End_Object_ID, ... (relaciones).
- `t_attribute`: Object_ID, Name, Scope, Stereotype, Containment, IsStatic, ... (atributos de clases).
- `t_operation`: OperationID, Object_ID, Name, Scope, Type, ... (operaciones).
- `t_diagram`: Diagram_ID, Package_ID, ParentID, Diagram_Type, Name, Version, Author, ... (diagramas).
- `t_taggedvalue`: PropertyID, ElementID, BaseClass, TagValue, Notes (tagged values).
- `t_xref`: XrefID, Name, Type, Visibility, Namespace, Client, Supplier, Link (referencias cruzadas).

## Consultas embebidas (recursos SQL)

136 recursos `SQL` en `docs/resources/SQL/` contienen consultas predefinidas (ej. realizaciones de interfaces, dependencias, etc.). Son consultas Jet SQL sobre las tablas `t_*`.

## Model search

4 recursos `MODELSEARCH` en `docs/resources/MODELSEARCH/` contienen detalles de tablas (`t_object`, `t_attribute`, etc.) usados por la búsqueda de modelo.

## Strings del binario principal (EA.exe)

Búsqueda de palabras clave (ocurrencias ASCII, case-sensitive) en `EA.exe` (94 MB):

| Palabra clave | Ocurrencias |
|---|---|
| Repository | 8 |
| Diagram | 744 |
| Toolbox | 103 |
| MDG | 31 |
| ShapeScript | 1 |
| StyleEx | 8 |
| CLayoutManager | 14 |
| Cairo | 1 |
| QuickLink | 1 |
| ModelSearch | 2 |
| Metamodel | 11 |
| Script | 76 |
| Baseline | 6 |
| Snapshot | 2 |
| Security | 7 |
| Permission | 8 |

Esto confirma la presencia de los subsistemas en el binario principal (diagramado, toolbox, MDG, shape scripts, layout, scripting, baselines, seguridad).

## Implicaciones para el clon

- La base de datos es el modelo; el clon debe mantener compatibilidad con las tablas `t_*`.
- Las consultas SQL embebidas (`docs/resources/SQL/`) pueden reutilizarse directamente.
- El model search se basa en `MODELSEARCH` (detalles de tablas).
- Los strings confirman la centralidad del diagramado, toolbox y MDG en el producto.

## Artefactos

- `docs/ea_sample_rows.txt` — filas de ejemplo.
- `docs/resources/SQL/` — 136 consultas SQL.
- `docs/resources/MODELSEARCH/` — 4 archivos de detalles de tablas.
- `docs/resources/QUICKLINK/` — 2 archivos de quick links.
