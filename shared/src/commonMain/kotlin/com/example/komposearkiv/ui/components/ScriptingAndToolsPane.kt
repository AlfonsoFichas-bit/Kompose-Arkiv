package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.api.BasicEaScriptHost
import com.example.komposearkiv.api.EaApiRepository
import com.example.komposearkiv.api.EaApiSession
import com.example.komposearkiv.codegen.CodeEngineering
import com.example.komposearkiv.codegen.CodeLanguage
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.docsgen.DocumentFormat
import com.example.komposearkiv.docsgen.EaDocumentGenerator
import com.example.komposearkiv.mdg.MdgTechnologyLoader
import com.example.komposearkiv.theme.ArkivColors

private enum class ToolsSubTab(val label: String) {
    Scripting("Scripting (COM API)"),
    Docs("Doc Generator"),
    Code("Code Engineering"),
    Mdg("MDG XML"),
}

@Composable
fun ScriptingAndToolsPane(
    repo: ModelRepository,
    selectedPackageId: Int,
    selectedElementId: Int?,
    onModelMutated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(ToolsSubTab.Scripting) }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(8.dp),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Automation, Docs & Code",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                ToolsSubTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) ArkivColors.SelectionBlue else ArkivColors.SurfaceSubtle)
                            .border(
                                1.dp,
                                if (selected) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                                RoundedCornerShape(5.dp),
                            )
                            .clickable { activeTab = tab }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
                        )
                    }
                }
            }
            HorizontalDivider(color = ArkivColors.DividerHairline)

            when (activeTab) {
                ToolsSubTab.Scripting -> ScriptRunnerTab(repo, selectedPackageId, onModelMutated)
                ToolsSubTab.Docs -> DocsGeneratorTab(repo, selectedPackageId)
                ToolsSubTab.Code -> CodeEngineeringTab(repo, selectedPackageId, selectedElementId, onModelMutated)
                ToolsSubTab.Mdg -> MdgLoaderTab()
            }
        }
    }
}

@Composable
private fun ScriptRunnerTab(
    repo: ModelRepository,
    selectedPackageId: Int,
    onModelMutated: () -> Unit,
) {
    var script by remember {
        mutableStateOf(
            """
            Repository.EnsureOutputVisible("Script");
            var pkg = Repository.GetTreeSelectedPackage();
            var el = pkg.Elements.AddNew("AuditLog", "Class");
            el.Stereotype = "entity";
            el.Update();
            Session.Output("Created element in " + pkg.Name);
            Session.Output(el.Name);
            """.trimIndent(),
        )
    }
    var outputText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("EA COM API Script Host (Partial Subset)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextSecondary)
        CodeEditorBox(script, { script = it }, Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("Run Script") {
                val apiRepo = EaApiRepository(repo, selectedPackageId = selectedPackageId)
                val session = EaApiSession()
                val res = BasicEaScriptHost(apiRepo, session).run(script)
                outputText = if (res.success) {
                    res.outputs.joinToString("\n").ifBlank { "(Executed successfully, no output)" }
                } else {
                    "Error: ${res.error}"
                }
                onModelMutated()
            }
        }
        Text("Session Output:", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextMuted)
        OutputPreviewBox(outputText, Modifier.height(120.dp))
    }
}

@Composable
private fun DocsGeneratorTab(repo: ModelRepository, selectedPackageId: Int) {
    var format by remember { mutableStateOf(DocumentFormat.HTML) }
    var generated by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Format:", fontSize = 12.sp, color = ArkivColors.TextSecondary)
            DocumentFormat.entries.forEach { f ->
                val sel = f == format
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (sel) ArkivColors.SelectionBlue else ArkivColors.SurfaceSubtle)
                        .border(1.dp, if (sel) ArkivColors.AccentBlue else ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
                        .clickable { format = f }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(f.name, fontSize = 11.sp, color = if (sel) ArkivColors.AccentBlue else ArkivColors.TextPrimary)
                }
            }
            PrimaryButton("Generate Package Report") {
                val gen = EaDocumentGenerator()
                gen.populateFromPackage(repo, selectedPackageId)
                generated = gen.save(format)
            }
        }
        OutputPreviewBox(generated, Modifier.weight(1f))
    }
}

@Composable
private fun CodeEngineeringTab(
    repo: ModelRepository,
    selectedPackageId: Int,
    selectedElementId: Int?,
    onModelMutated: () -> Unit,
) {
    var codeText by remember {
        mutableStateOf(
            """
            class ShoppingCart {
                private var total: Double
                fun addItem(sku: String, qty: Int): Boolean {
                }
            }
            """.trimIndent(),
        )
    }
    var status by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton("Forward -> Kotlin") {
                val elId = selectedElementId ?: repo.getAllElements().firstOrNull()?.objectId
                val el = elId?.let { repo.getElement(it) }
                if (el != null) {
                    codeText = CodeEngineering.generateSource(
                        element = el,
                        attributes = repo.getAttributes(el.objectId),
                        operations = repo.getOperations(el.objectId),
                        language = CodeLanguage.KOTLIN,
                    )
                    status = "Generated Kotlin for ${el.name}"
                }
            }
            PrimaryButton("Forward -> Java") {
                val elId = selectedElementId ?: repo.getAllElements().firstOrNull()?.objectId
                val el = elId?.let { repo.getElement(it) }
                if (el != null) {
                    codeText = CodeEngineering.generateSource(
                        element = el,
                        attributes = repo.getAttributes(el.objectId),
                        operations = repo.getOperations(el.objectId),
                        language = CodeLanguage.JAVA,
                    )
                    status = "Generated Java for ${el.name}"
                }
            }
            PrimaryButton("Reverse <- Kotlin") {
                val created = CodeEngineering.reverseEngineerKotlin(codeText, selectedPackageId, repo)
                onModelMutated()
                status = "Reverse engineered ${created.size} element(s): ${created.joinToString { it.name }}"
            }
        }
        if (status.isNotBlank()) {
            Text(status, fontSize = 11.5.sp, color = ArkivColors.AccentBlue)
        }
        CodeEditorBox(codeText, { codeText = it }, Modifier.weight(1f))
    }
}

@Composable
private fun MdgLoaderTab() {
    var xmlText by remember {
        mutableStateOf(
            """
            <MDG.Technology version="1.0">
              <Documentation id="SimpleDiagram" name="Simple Diagram" version="1.0" />
              <DiagramProfile>
                <UMLProfile profiletype="uml2">
                  <Content>
                    <Stereotypes>
                      <Stereotype name="Microservice" alias="Service">
                        <AppliesTo>
                          <Apply type="Component">
                            <Property name="protocol" value="gRPC" />
                          </Apply>
                        </AppliesTo>
                      </Stereotype>
                    </Stereotypes>
                  </Content>
                </UMLProfile>
              </DiagramProfile>
            </MDG.Technology>
            """.trimIndent(),
        )
    }
    var summary by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CodeEditorBox(xmlText, { xmlText = it }, Modifier.weight(1f))
        PrimaryButton("Parse MDG XML") {
            val tech = MdgTechnologyLoader.parse(xmlText)
            summary = buildString {
                appendLine("Technology: ${tech.documentation.name} (id=${tech.documentation.id}, v${tech.documentation.version})")
                appendLine("Stereotypes (${tech.stereotypes.size}):")
                tech.stereotypes.forEach { s ->
                    appendLine("  - ${s.name} appliesTo=${s.appliesTo} props=${s.properties}")
                }
                appendLine("Templates (${tech.modelTemplates.size})")
            }
        }
        OutputPreviewBox(summary, Modifier.height(120.dp))
    }
}

@Composable
private fun CodeEditorBox(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(6.dp))
            .padding(10.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = ArkivColors.TextPrimary),
            cursorBrush = SolidColor(ArkivColors.AccentBlue),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun OutputPreviewBox(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, ArkivColors.PaneBorder, RoundedCornerShape(6.dp))
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
    ) {
        Text(text = text, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = ArkivColors.TextSecondary)
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(ArkivColors.AccentBlue)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}
