# 09 — Scripting

## Motor

- `SScript.dll` + `SScripter.exe` hostean scripts JScript y VBScript (a través de Windows Script Host / ActiveScripting).
- `SSScriptAgent32.dll` (VEA) para profiling de scripts.
- `mozjs-70.dll` (SpiderMonkey) para JavaScript moderno (`Scripts/JavaScript/`).
- `SSEASL151.dll` expone "EA Scripting Language" (EASL) con 7 exports: `EASL_INIT`, `EASL_LOAD`, `EASL_EXEC`, `EASL_GET`, `EASL_SET`, `EASL_END`, `Free`.

## Lenguajes soportados

- JScript (`.js`) — `Scripts/JScript/`.
- VBScript (`.vbs`) — `Scripts/VBScript/`.
- JavaScript (`.js`) — `Scripts/JavaScript/` (mozjs).
- EA Scripting Language (EASL).

## Objetos disponibles en scripts

- `Repository` (IRepository) — acceso al modelo.
- `Session` — salida (`Session.Output`), prompts (`Session.Prompt`).
- `Project` (IProject) — administración del proyecto.

## Constantes

- `Scripts/JScript/EAConstants-JScript.js` / `Scripts/VBScript/EAConstants-VBScript.vbs` definen constantes de enumeración.

## Ejemplo: gestión de elementos (JScript)

```javascript
function ManageElementsExample() {
  Repository.EnsureOutputVisible("Script");
  var thePackage as EA.Package;
  thePackage = Repository.GetTreeSelectedPackage();
  if (thePackage != null && thePackage.ParentID != 0) {
    var elements as EA.Collection;
    elements = thePackage.Elements;
    var testElement as EA.Element;
    testElement = elements.AddNew("Login to Website", "UseCase");
    testElement.Stereotype = "testcase";
    testElement.Update();
    thePackage.Elements.Refresh();
    // ...
  }
}
```

## Ejemplo: gestión de diagramas

`Scripts/JScript/JScript - Manage Diagrams Example.js` (no incluido completo) muestra creación de diagramas, objetos de diagrama y conectores.

## Pseudocódigo del host de scripting

```
class ScriptHost {
  engine: ActiveScriptEngine (JScript/VBScript) o SpiderMonkey
  function Run(scriptPath):
    code = ReadFile(scriptPath)
    engine.AddCode(code)
    engine.SetGlobal("Repository", repository)
    engine.SetGlobal("Session", session)
    engine.Run()
  function InvokeFunction(name, args):
    return engine.Call(name, args)
}
```

## Eventos y add-ins

- EA soporta add-ins COM que se registran en el registro de Windows.
- Eventos: `EA_OnPostNewElement`, `EA_OnPreDeleteElement`, etc. (no presentes en el binario de forma explícita pero documentados por Sparx).

## Implicaciones para el clon

- El clon debe exponer los mismos objetos globales (`Repository`, `Session`) para compatibilidad de scripts.
- Soportar al menos JScript/VBScript (en Windows) o un motor compatible.
- Mantener las constantes de enumeración.
- Los add-ins COM requieren una interfaz `IDual*` estable.
