# 10 — Pseudocódigo de subsistemas

> Nota: El binario no incluye PDB. El pseudocódigo siguiente es **inferido** a partir del análisis estático (imports, exports, esquema de BD, API COM, recursos) y de la documentación pública de Sparx. No representa el código fuente exacto.

## 1. Carga del proyecto

```
function OpenProject(path):
    backend = DetectBackend(path)   // por extensión/header
    conn = OpenConnection(backend, path)
    repository.Connection = conn
    rootPkg = LoadPackage(0)       // root
    repository.RootPackage = rootPkg
    LoadDiagrams(conn)
    LoadElements(conn)
    LoadConnectors(conn)
    LoadAttributesAndOperations(conn)
    LoadTaggedValues(conn)
    RefreshProjectBrowser()
    RefreshOpenDiagrams()
```

## 2. Detección de backend

```
function DetectBackend(path):
    ext = Lower(Extension(path))
    if ext in (".eap", ".eapx"):
        return JET
    if ext == ".feap":
        return FIREBIRD
    // ODBC: connection string provisto por el usuario
    return ODBC(connectionString)
```

## 3. Carga recursiva de paquetes

```
function LoadPackage(parentId):
    pkg = new Package()
    rows = db.Query("SELECT * FROM t_package WHERE Parent_ID=?", parentId)
    for row in rows:
        child = MapPackage(row)
        child.Elements = LoadObjects(child.PackageID)
        child.Packages = LoadPackage(child.PackageID)
        pkg.Children.Add(child)
    return pkg
```

## 4. Carga de elementos

```
function LoadObjects(packageId):
    rows = db.Query("SELECT * FROM t_object WHERE Package_ID=?", packageId)
    list = []
    for row in rows:
        obj = MapObject(row)        // Object_Type -> clase concreta
        obj.Attributes = LoadAttributes(obj.ObjectID)
        obj.Methods = LoadMethods(obj.ObjectID)
        obj.TaggedValues = LoadTaggedValues(obj.ObjectID)
        list.Add(obj)
    return list
```

## 5. Carga de conectores

```
function LoadConnectors():
    rows = db.Query("SELECT * FROM t_connector")
    for row in rows:
        c = MapConnector(row)
        c.Client = FindObject(row.Start_Object_ID)
        c.Supplier = FindObject(row.End_Object_ID)
        c.Client.Connectors.Add(c)
```

## 6. Renderizado de diagrama

```
function RenderDiagram(diagram, surface):
    surface = cairo_create(target)
    for obj in diagram.DiagramObjects (sorted by z-order):
        shape = ResolveShape(obj.Object)
        DrawShape(surface, shape, obj.Rect, obj.Style)
        DrawLabel(surface, obj.Object.Name, obj.Rect)
    for link in diagram.DiagramLinks:
        DrawConnector(surface, link.Connector, link.Path)
    if exportPNG:
        cairo_surface_write_to_png(surface, path)
    cairo_destroy(surface)
```

## 7. Layout automático

```
function AutoLayout(diagram, algorithm):
    lm = new CLayoutManager()
    lm.Initialize()
    lm.SetDocumentSize(diagram.Width, diagram.Height)
    for obj in diagram.Objects:
        lm.AddObject(obj.ID, obj.Rect, isNode=true, ...)
    for link in diagram.Connectors:
        lm.AddLink(link.ID, link.SourceID, link.TargetID, ...)
    lm.DoLayout(algorithm)   // "Hierarchical", "Tree", etc.
    for obj in diagram.Objects:
        obj.Rect = lm.GetObjectRect(obj.ID)
    diagram.IsDirty = true
```

## 8. Generación de documentación

```
function GenerateDocument(template, elements, output):
    doc = new DocumentGenerator()
    doc.NewDocument(templatePath)
    for element in elements:
        doc.InsertElement(element, templateSection)
        for attr in element.Attributes:
            doc.InsertAttribute(attr)
        for op in element.Operations:
            doc.InsertOperation(op)
    doc.Save(output, format=RTF|PDF|HTML)
```

## 9. Minería de código

```
function MineCode(sourcePath, language):
    miner = new CodeMiner()
    ast = ParseSource(sourcePath, language, intrinsics=LoadIntrinsics(language))
    for class in ast.Classes:
        element = repository.AddElement(class.Name, "Class")
        for method in class.Methods:
            op = element.Operations.Add(method.Name, method.ReturnType)
            for param in method.Parameters:
                op.Parameters.Add(param.Name, param.Type)
        for field in class.Fields:
            element.Attributes.Add(field.Name, field.Type)
    repository.UpdateModel()
```

## 10. Scripting host

```
function RunScript(scriptPath):
    engine = CreateScriptEngine(DetectLanguage(scriptPath))  // JScript/VBScript/JS
    engine.AddGlobal("Repository", repository)
    engine.AddGlobal("Session", session)
    engine.AddGlobal("Project", project)
    code = ReadFile(scriptPath)
    engine.Execute(code)
```

## 11. Búsqueda SQL

```
function SQLQuery(sql):
    rows = db.Execute(sql)
    xml = "<ResultSet>"
    for row in rows:
        xml += "<Row>" + Serialize(row) + "</Row>"
    xml += "</ResultSet>"
    return xml
```

## 12. Seguridad / permisos

```
function CheckPermission(user, action, object):
    if user.IsAdmin: return true
    perms = db.Query("SELECT * FROM t_secpermission WHERE ...")
    groups = db.Query("SELECT Group_ID FROM t_secusergroup WHERE User_ID=?", user.ID)
    for g in groups:
        if HasPermission(g, action, object.Type): return true
    return false
```

## 13. Versionado (baseline)

```
function CreateBaseline(packageId, name):
    snapshot = SerializePackageTree(packageId)
    db.Insert("t_snapshot", { Name: name, Data: snapshot, Created: Now() })
    db.Insert("t_version", { ... })
```

## 14. MDG loader

```
function LoadTechnology(xmlPath):
    tech = ParseXML(xmlPath)
    profile = tech.DiagramProfile.UMLProfile
    for st in profile.Content.Stereotypes:
        RegisterStereotype(st.name, st.AppliesTo)
    for mt in tech.ModelTemplates:
        RegisterTemplate(mt)
    for tb in tech.Toolboxes (if any):
        RegisterToolbox(tb)
```

## 15. Persistencia de cambios (Update)

```
function SaveElement(element):
    if element.ID == 0:
        id = db.Insert("t_object", MapToRow(element))
        element.ID = id
    else:
        db.Update("t_object", MapToRow(element), "Object_ID=?", element.ID)
    for attr in element.Attributes: SaveAttribute(attr, element.ID)
    for op in element.Operations: SaveOperation(op, element.ID)
    for tv in element.TaggedValues: SaveTaggedValue(tv, element.ID)
```

## 16. Exportación PNG (Cairo)

```
function ExportDiagramToPNG(diagram, path, width, height):
    surface = cairo_image_surface_create(CAIRO_FORMAT_ARGB32, width, height)
    cr = cairo_create(surface)
    RenderDiagram(diagram, cr)
    cairo_surface_write_to_png(surface, path)
    cairo_destroy(cr)
    cairo_surface_destroy(surface)
```

## 17. Publicación web

```
function PublishModel(rootPackage, outputDir):
    publisher = new ModelPublisher()
    publisher.SetOutputDir(outputDir)
    publisher.GenerateHTML(rootPackage)   // usa plantillas HTM/HTM2
    publisher.CopyResources()
```

## 18. Conexión a Firebird

```
function OpenFirebird(path):
    connStr = "Driver=Firebird;Database=" + path + ";..."
    return ODBC.Open(connStr)
```
