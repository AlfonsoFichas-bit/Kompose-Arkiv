# 07 — MDG y tecnologías

## Concepto

EA extiende el metamodelo UML mediante **tecnologías** (MDG = Model Driven Generation). Cada tecnología es un archivo XML que define:
- Perfiles UML (estereotipos, tagged values, restricciones).
- Diagramas personalizados (alias, estilo).
- Toolboxes (herramientas de dibujo).
- Patrones de modelo (model templates).
- Transformaciones de código.
- Menús y add-ins.

## Estructura de un MDG (ejemplo: SimpleDiagram.xml)

```xml
<MDG.Technology version="1.0">
  <Documentation id="..." name="..." version="1" .../>
  <DiagramProfile>
    <UMLProfile profiletype="uml2">
      <Documentation .../>
      <Content>
        <Stereotypes>
          <Stereotype name="..." alias="...">
            <AppliesTo>
              <Apply type="Diagram_Logical">
                <Property name="alias" value="..."/>
                <Property name="styleex" value="DSO=1;"/>
              </Apply>
            </AppliesTo>
          </Stereotype>
        </Stereotypes>
      </Content>
    </UMLProfile>
  </DiagramProfile>
  <ModelTemplates>
    <Model name="..." location="..." default="yes" icon="31" filter="..."/>
  </ModelTemplates>
</MDG.Technology>
```

## Tecnologías internas (InternalTechnologies/)

~68 archivos: UML extendido (`Ex_*`), BPMN, ArchiMate, SysML, SoaML, MARTE, NIEM, UBL, BMM, BRM, CMMN, DMN, IFML, DFD, ERD, Database Engineering, Code Engineering, Data Modeling, Documentación, etc.

## Tecnologías MDG (MDGTechnologies/)

~40 archivos: AML, ArchiMate 2/3, BPMN 1.0/1.1/2.0, CyberSecurity, DFD, DynChart, EAScriptLib, Enterprise Information Models, Eriksson-Penker, Executable State Machines, GoF, GRA-UML, ICONIX, IFML, Kanban, LieberLieber Autosar, MindMapping, NIEM, ODM, Project Management, RiskTaxonomy, SimpleDiagram, SimpleUI, SOMF, Spem, Strategic, Teradata, UBL2.1, UPCC, WebProfile, Whiteboard, Wireframing.

## Implicaciones para el clon

- El clon debe soportar la carga de tecnologías MDG (XML) para extender el metamodelo.
- El motor de perfiles debe aplicar estereotipos, tagged values y restricciones a los elementos.
- El toolbox debe generarse dinámicamente a partir del MDG.
- Los diagramas personalizados requieren alias y `styleex`.

## Pseudocódigo del cargador MDG

```
function LoadTechnology(xmlPath):
  tech = ParseXML(xmlPath)
  profile = tech.DiagramProfile.UMLProfile
  for stereotype in profile.Content.Stereotypes:
    RegisterStereotype(stereotype.name, appliesTo=stereotype.AppliesTo)
    for prop in stereotype.Properties:
      SetDefaultProperty(stereotype.name, prop.name, prop.value)
  for model in tech.ModelTemplates:
    RegisterTemplate(model.name, model.location, model.groupName)
  for toolbox in tech.Toolbox (if present):
    RegisterToolbox(toolbox)
```
