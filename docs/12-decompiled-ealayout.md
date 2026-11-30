# 12 — Decompilación de EALayout151.dll (layout de diagramas)

Análisis realizado con REA/Ghidra sobre `EALayout151.dll` (644 KB, PE32/x86, compilado con MSVC). Esta DLL expone la clase `CLayoutManager` (18 exports). Se recuperó pseudocódigo C/C++ para los métodos principales.

## Métodos exportados (CLayoutManager)

| RVA | Firma |
|---|---|
| 0x6530 | `CLayoutManager()` (ctor por defecto) |
| 0x6570 | `~CLayoutManager()` (dtor) |
| 0x6600 | `CLayoutManager(const CLayoutManager&)` (copy ctor) |
| 0x67A0 | `operator=(const CLayoutManager&)` |
| 0x791A0 | vtable (`??_7CLayoutManager@@6B@`) |
| 0x6090 | `AddLink(long id, int srcIdx, int dstIdx, const wchar_t* label, long srcObj, long dstObj)` |
| 0x6270 | `AddObject(long id, int idx, bool flag, const wchar_t* name, RECT* rect)` |
| 0x5DA0 | `DoLayout(const wchar_t* param)` |
| 0x5BE0 | `GetDocSize(POINT* out)` |
| 0x5E30 | `GetLink(int idx, long* outId)` |
| 0x5FD0 | `GetLinkCount()` |
| 0x6030 | `GetObjectCount()` |
| 0x5F00 | `GetObjectW(int idx, long* outId, POINT* outPos, bool* outFlag)` |
| 0x6460 | `Initialize()` |
| 0x5C80 | `SetDocumentSize(int w, int h)` |
| 0x5D60 | `SetLayoutAll(bool)` |
| 0x63D0 | `SetOptions(const wchar_t* opts)` |
| 0x5D10 | `SetSelectedOnly(bool)` |

## Pseudocódigo recuperado

### `Initialize()`

```c
void CLayoutManager::Initialize() {
    if (this->m_data != NULL) {
        (*this->m_data->vtable[0])(1); // liberar anterior
    }
    this->m_data = new LayoutData(0x44); // estructura interna
}
```

`this + 4` apunta a una estructura interna de datos del layout (contenedor de objetos/enlaces).

### `SetDocumentSize(w, h)`

```c
void CLayoutManager::SetDocumentSize(int w, int h) {
    if (this->m_data == NULL) return;
    LayoutData::SetSize(this->m_data, w, h); // FUN_10001620
}
```

### `SetLayoutAll(flag)`

```c
void CLayoutManager::SetLayoutAll(bool flag) {
    if (this->m_data != NULL) {
        this->m_data->layoutAll = flag; // offset 0x2c
    }
}
```

### `AddObject(id, idx, flag, name, rect)`

```c
void CLayoutManager::AddObject(long id, int idx, bool flag, const wchar_t* name, RECT* rect) {
    if (this->m_data == NULL) return;
    ObjectNode* node = new ObjectNode(0x30);
    node->id = idx;                 // offset +0x04
    node->flag = flag;              // offset +0x08
    node->name = CopyString(name);  // offset +0x0C (longitud calculada)
    CopyRect(&node->rect, rect);    // offsets +0x10..+0x1C
    node->externalId = id;          // offset +0x20
    m_data->objects.Add(node);      // FUN_10039943 (lista dinámica)
}
```

### `AddLink(id, srcIdx, dstIdx, label, srcObj, dstObj)`

```c
void CLayoutManager::AddLink(long id, int srcIdx, int dstIdx, const wchar_t* label,
                            long srcObj, long dstObj) {
    if (this->m_data == NULL) return;
    LinkNode* node = new LinkNode(0x28);
    // busca los nodos de objeto origen/destino en m_data->objects
    for (i = 0; i < m_data->objectCount; i++) {
        ObjectNode* o = m_data->objects[i];
        if (o->externalId == srcObj) node->srcNode = o;
        if (o->externalId == dstObj) node->dstNode = o;
    }
    node->srcIdx = srcIdx;          // +0x0C
    node->dstIdx = dstIdx;          // +0x10
    node->label = CopyString(label); // +0x14
    node->srcObjId = srcObj;        // +0x18
    node->dstObjId = dstObj;        // +0x1C
    node->externalId = id;          // +0x24
    m_data->links.Add(node);        // FUN_10039943 (lista dinámica)
}
```

### `DoLayout(algorithmName)`

```c
bool CLayoutManager::DoLayout(const wchar_t* algorithmName) {
    if (this->m_data == NULL || m_data->root == NULL) return false;
    // Prepara bounds globales (min/max de todos los objetos)
    int minX = +9999999, maxX = -9999999;
    for (obj in m_data->objects):
        if (obj->rect.left < minX) minX = obj->rect.left;
        if (obj->rect.right > maxX) maxX = obj->rect.right;

    // Mapea objetos -> nodos de layout (CMapPtrToPtr)
    // Filtra por tipo de elemento (excluye activityparameter, providedinterface,
    // requiredinterface, actionpin, objectnode, port, part, text, boundary,
    // sequence, entrypoint, exitpoint, expansionnode, parameter)
    // según lista en local_e4.

    // Para cada enlace (m_data->links):
    //   - Si es nota/sequence/collaboration: se omite o se trata como nota.
    //   - Si no, crea un nodo de enlace (FUN_1000c510) con src/dst.
    //   - FUN_1000c730(nodoEnlace, 1, 1) ejecuta el enrutado.
    //   - Se añade al árbol de resultados (m_data->resultRoot).

    // Ajusta coordenadas por offset (minX/minY) si layoutAll.
    // Recorre el árbol de resultados y actualiza rects de objetos.
    // Devuelve true si se realizó layout.

    return true;
}
```

El pseudocódigo completo de `DoLayout` (función `FUN_10002510`) es extenso y se basa en:
- Mapas `CMapPtrToPtr` para asociar objetos ↔ nodos de layout.
- Listas dinámicas de nodos (objetos y enlaces).
- Enrutado ortogonal de enlaces (`FUN_1000c730`).
- Ajuste de coordenadas por bounding box global.

## Implicaciones para el clon

- El layout de EA es un **layouter ortogonal jerárquico** con:
  - Separación entre nodos (objetos) y enlaces.
  - Filtrado por tipo de elemento (algunos no participan).
  - Enrutado de enlaces con puntos intermedios.
  - Ajuste global por bounding box.
- Para el clon se recomienda reimplementar con un algoritmo de layout ortogonal (Sugiyama/Kandria) o usar una librería existente (MSAGL, ELK), manteniendo la interfaz `CLayoutManager` (Initialize, SetDocumentSize, AddObject, AddLink, DoLayout, GetObjectCount/GetLinkCount, GetObjectW/GetLink).

## Nota

Este pseudocódigo es la decompilación real de la DLL (Ghidra), no código fuente original. Los nombres `FUN_*` son funciones internas sin símbolo exportado.
