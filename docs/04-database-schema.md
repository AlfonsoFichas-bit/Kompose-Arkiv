# 04 — Esquema de base de datos

## Backends soportados

- **Jet 4.0 (Access)**: archivos `.eap` y `.eapx`. Header "Standard Jet DB".
- **Firebird embebido**: archivos `.feap` (header binario Firebird).
- **Servidores SQL**: SQL Server, Oracle, MySQL, PostgreSQL vía ODBC (`ODBC32.dll`, `SSOdbcFb151.dll`).

La base de datos **es** el modelo: todas las entidades UML se persisten en tablas `t_*`.

## Tablas principales (EABase.eap)

El volcado completo está en `docs/ea_schema.txt` (864 líneas). Tablas más relevantes:

### Núcleo del modelo
- `t_package` — paquetes (jerarquía, `Parent_ID`, `ea_guid`).
- `t_object` — elementos (clases, casos de uso, actores, etc.), `Object_Type`, `Stereotype`, `Package_ID`.
- `t_connector` — relaciones entre elementos (`Connector_Type`, `Start_Object_ID`, `End_Object_ID`).
- `t_attribute` — atributos de clases.
- `t_operation` + `t_operationparams` + `t_operationtag` + `t_operationpres/posts` — operaciones.
- `t_method` — métodos (code engineering).
- `t_diagram` + `t_diagramobjects` + `t_diagramlinks` — diagramas.
- `t_taggedvalue` — valores etiquetados.
- `t_xref` + `t_xrefsystem` + `t_xrefuser` — referencias cruzadas.

### Soporte
- `t_author`, `t_client`, `t_resource`, `t_task`, `t_issue`, `t_risk`, `t_requiretypes`, `t_testplans`, `t_efforttypes`, `t_metrictypes`.
- `t_glossary`, `t_document`, `t_files`, `t_image`, `t_html`, `t_rtf`, `t_template`, `t_umlpattern`.
- `t_snapshot`, `t_version` — versionado.
- `t_phase`, `t_category`, `t_list`, `t_cardinality`.

### Seguridad
- `t_secuser`, `t_secgroup`, `t_secpermission`, `t_secgrouppermission`, `t_secusergroup`, `t_secuserpermission`, `t_seclocks`, `t_secpolicies`.

### Tipos de referencia
- `t_objecttypes` (80+ tipos de elemento: Action, Actor, Class, Component, ...).
- `t_diagramtypes` (Activity, Analysis, Collaboration, Component, CompositeStructure, Custom, Deployment, InteractionOverview, Logical, Object, Package, Sequence, Statechart, Timing, Use Case).
- `t_connectortypes` (Abstraction, Aggregation, Association, Dependency, Generalization, Realisation, ...).
- `t_complexitytypes`, `t_constrainttypes`, `t_datatypes`, `t_primitives`, `t_stereotypes`.

### Tablas de sistema (Jet)
- `usys_system`, `usysTables`, `usysQueries`, `usysOldTables`.

## Convenciones

- IDs numéricos (`ID`, `Object_ID`, `Package_ID`) son claves primarias.
- `ea_guid` es un GUID global para sincronización.
- `Parent_ID` modela jerarquía de paquetes.
- Los estereotipos se almacenan como strings en `Stereotype`.
- `Style`/`StyleEx` contienen propiedades visuales serializadas (clave=valor separadas por `;`).

## Clave de diseño para el clon

Para un clon 1:1 es suficiente implementar un esquema compatible con estas tablas (al menos el subconjunto usado). Se recomienda usar SQLite o PostgreSQL como backend, manteniendo los mismos nombres de tablas/columnas para compatibilidad de importación.

## Consulta de ejemplo (volcado de elementos de un paquete)

```sql
SELECT Object_ID, Name, Object_Type, Stereotype, Package_ID
FROM t_object
WHERE Package_ID = ?;
```

## Pseudocódigo de acceso a datos

```
class Repository {
  db: Connection
  function Connect(path):
    backend = DetectBackend(path)
    db = Open(backend, path)
  function LoadPackageTree(rootId):
    packages = db.Query("SELECT * FROM t_package WHERE Parent_ID=?", rootId)
    for p in packages: p.children = LoadPackageTree(p.Package_ID)
    return packages
  function LoadObjects(packageId):
    return db.Query("SELECT * FROM t_object WHERE Package_ID=?", packageId)
  function SaveObject(obj):
    if obj.ID == 0: INSERT INTO t_object (...) VALUES (...)
    else: UPDATE t_object SET ... WHERE Object_ID=?
}
```
