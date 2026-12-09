package com.example.komposearkiv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.komposearkiv.api.BasicEaScriptHost
import com.example.komposearkiv.api.EaApiRepository
import com.example.komposearkiv.api.EaApiSession
import com.example.komposearkiv.codegen.CodeEngineering
import com.example.komposearkiv.codegen.CodeLanguage
import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaDiagram
import com.example.komposearkiv.diagram.export.PngFileWriter
import com.example.komposearkiv.docsgen.DocumentFormat
import com.example.komposearkiv.docsgen.EaDocumentGenerator
import com.example.komposearkiv.i18n.LocalAppLanguage
import com.example.komposearkiv.i18n.UmlTerminology
import com.example.komposearkiv.i18n.str
import com.example.komposearkiv.integrations.BpsimSimulator
import com.example.komposearkiv.mdg.MdgTechnologyLoader
import com.example.komposearkiv.model.EngineeringSubTab
import com.example.komposearkiv.security.SecurityAndVersioningManager
import com.example.komposearkiv.theme.ArkivColors

@Composable
fun ScriptingAndToolsPane(
    repo: ModelRepository,
    selectedPackageId: Int,
    selectedElementId: Int?,
    activeSubTab: EngineeringSubTab = EngineeringSubTab.CodeEngineering,
    onSelectSubTab: (EngineeringSubTab) -> Unit = {},
    securityManager: SecurityAndVersioningManager = remember { SecurityAndVersioningManager() },
    defaultSaveDirectoryPath: String = "",
    generatedCodeOverride: Pair<CodeLanguage, String>? = null,
    activeDiagram: EaDiagram? = null,
    defaultDiagramStyleEx: String = "",
    onOpenImportedDiagram: (EaDiagram) -> Unit = {},
    onModelMutated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    Surface(
        modifier = modifier.fillMaxSize(),
        color = ArkivColors.SurfaceWhite,
        border = BorderStroke(1.dp, ArkivColors.PaneBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArkivColors.SurfaceSubtle)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = str("wb_title"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArkivColors.TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                EngineeringSubTab.entries.forEach { tab ->
                    val selected = tab == activeSubTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) ArkivColors.SelectionBlueSubtle else Color.White)
                            .border(
                                1.dp,
                                if (selected) ArkivColors.AccentBlue else ArkivColors.ControlBorder,
                                RoundedCornerShape(5.dp),
                            )
                            .clickable { onSelectSubTab(tab) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = UmlTerminology.engineeringSubTabLabel(tab, lang),
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) ArkivColors.AccentBlue else ArkivColors.TextSecondary,
                        )
                    }
                }
            }
            HorizontalDivider(color = ArkivColors.PaneBorder)

            when (activeSubTab) {
                EngineeringSubTab.CodeEngineering -> CodeEngineeringTab(
                    repo = repo,
                    selectedPackageId = selectedPackageId,
                    selectedElementId = selectedElementId,
                    defaultSaveDirectoryPath = defaultSaveDirectoryPath,
                    generatedCodeOverride = generatedCodeOverride,
                    onModelMutated = onModelMutated,
                )
                EngineeringSubTab.Interchange -> ModelInterchangeTab(
                    repo = repo,
                    selectedPackageId = selectedPackageId,
                    activeDiagram = activeDiagram,
                    defaultDiagramStyleEx = defaultDiagramStyleEx,
                    defaultSaveDirectoryPath = defaultSaveDirectoryPath,
                    onModelMutated = onModelMutated,
                    onOpenImportedDiagram = onOpenImportedDiagram,
                )
                EngineeringSubTab.Documentation -> DocsGeneratorTab(repo, selectedPackageId, defaultSaveDirectoryPath)
                EngineeringSubTab.Scripting -> ScriptRunnerTab(repo, selectedPackageId, onModelMutated)
                EngineeringSubTab.Simulation -> SimulationWorkbenchTab(repo, selectedPackageId)
                EngineeringSubTab.MdgProfiles -> MdgLoaderTab()
                EngineeringSubTab.Baselines -> BaselinesAndLocksTab(repo, selectedPackageId, selectedElementId, securityManager, defaultSaveDirectoryPath)
            }
        }
    }
}

@Composable
private fun CodeEngineeringTab(
    repo: ModelRepository,
    selectedPackageId: Int,
    selectedElementId: Int?,
    defaultSaveDirectoryPath: String,
    generatedCodeOverride: Pair<CodeLanguage, String>?,
    onModelMutated: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedLang by remember { mutableStateOf(CodeLanguage.KOTLIN) }
    var codeText by remember {
        mutableStateOf(
            """
            CREATE TABLE invoices (
                id UUID PRIMARY KEY,
                order_id UUID NOT NULL REFERENCES orders(id),
                amount_cents BIGINT NOT NULL,
                issued_at TIMESTAMPTZ NOT NULL
            );
            """.trimIndent(),
        )
    }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(generatedCodeOverride) {
        if (generatedCodeOverride != null) {
            selectedLang = generatedCodeOverride.first
            codeText = generatedCodeOverride.second
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val appLang = LocalAppLanguage.current
            Text(str("wb_code_lang_label"), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = ArkivColors.TextSecondary)
            CodeLanguage.entries.forEach { lang ->
                SecondaryChip(lang.label, active = selectedLang == lang) { selectedLang = lang }
            }

            PrimaryButton(str("wb_forward_element", selectedLang.label)) {
                val elId = selectedElementId ?: repo.getElementsByPackage(selectedPackageId).firstOrNull()?.objectId
                    ?: repo.getAllElements().firstOrNull()?.objectId
                val el = elId?.let { repo.getElement(it) }
                if (el != null) {
                    codeText = CodeEngineering.generateSource(
                        element = el,
                        attributes = repo.getAttributes(el.objectId),
                        operations = repo.getOperations(el.objectId),
                        language = selectedLang,
                        repo = repo,
                    )
                    status = appLang.str("wb_status_generated_element", selectedLang.label, el.name)
                }
            }

            PrimaryButton(str("wb_forward_package")) {
                codeText = CodeEngineering.generatePackageSource(repo, selectedPackageId, selectedLang)
                status = appLang.str("wb_status_generated_pkg", selectedLang.label, selectedPackageId)
            }

            SecondaryChip(str("wb_save_exports_ext", selectedLang.extension)) {
                val pkgName = repo.getPackage(selectedPackageId)?.name ?: "generated_code"
                val langCapture = selectedLang
                val textCapture = codeText
                scope.launch {
                    val path = PngFileWriter.saveTextWithDialogAsync(
                        defaultFileName = pkgName,
                        extension = langCapture.extension,
                        content = textCapture,
                        dialogTitle = appLang.str("filedlg_save_code", langCapture.label),
                        initialDirectoryPath = defaultSaveDirectoryPath,
                    )
                    status = if (path != null) {
                        appLang.str("wb_status_saved_source", path)
                    } else {
                        appLang.str("wb_status_save_cancelled")
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val appLang = LocalAppLanguage.current
            Text(
                str("wb_reverse_into_pkg", selectedPackageId),
                fontSize = 11.5.sp,
                color = ArkivColors.TextMuted,
            )
            SecondaryChip(str("wb_reverse_kotlin_java")) {
                val created = CodeEngineering.reverseEngineerKotlin(codeText, selectedPackageId, repo)
                onModelMutated()
                status = appLang.str("wb_status_reversed_classes", created.size, created.joinToString { it.name })
            }
            SecondaryChip(str("wb_reverse_sql_ddl")) {
                val created = CodeEngineering.reverseEngineerSqlDdl(codeText, selectedPackageId, repo)
                onModelMutated()
                status = appLang.str("wb_status_reversed_tables", created.size, created.joinToString { it.name })
            }
        }

        if (status.isNotBlank()) {
            Text(status, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = ArkivColors.AccentBlue)
        }
        CodeEditorBox(codeText, { codeText = it }, Modifier.weight(1f))
    }
}

@Composable
private fun DocsGeneratorTab(
    repo: ModelRepository,
    selectedPackageId: Int,
    defaultSaveDirectoryPath: String,
) {
    val scope = rememberCoroutineScope()
    val appLang = LocalAppLanguage.current
    var format by remember { mutableStateOf(DocumentFormat.HTML) }
    var generated by remember { mutableStateOf("") }
    var savedStatus by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(str("wb_report_format_label"), fontSize = 12.sp, color = ArkivColors.TextSecondary)
            DocumentFormat.entries.forEach { f ->
                SecondaryChip(f.name, active = f == format) { format = f }
            }
            PrimaryButton(str("wb_generate_pkg_spec")) {
                val gen = EaDocumentGenerator()
                gen.populateFromPackage(repo, selectedPackageId)
                generated = gen.save(format)
                savedStatus = appLang.str("wb_status_generated_report", format.name, generated.length)
            }
            if (generated.isNotBlank()) {
                SecondaryChip(str("wb_export_report_file")) {
                    val ext = when (format) {
                        DocumentFormat.HTML -> "html"
                        DocumentFormat.MARKDOWN -> "md"
                        DocumentFormat.RTF -> "rtf"
                    }
                    val pkgName = repo.getPackage(selectedPackageId)?.name ?: "package_report"
                    val fmtName = format.name
                    val reportContent = generated
                    scope.launch {
                        val out = PngFileWriter.saveTextWithDialogAsync(
                            defaultFileName = pkgName,
                            extension = ext,
                            content = reportContent,
                            dialogTitle = appLang.str("filedlg_save_report", fmtName),
                            initialDirectoryPath = defaultSaveDirectoryPath,
                        )
                        savedStatus = if (out != null) {
                            appLang.str("wb_status_saved_report", out)
                        } else {
                            appLang.str("wb_status_save_cancelled")
                        }
                    }
                }
            }
        }
        if (savedStatus.isNotBlank()) {
            Text(savedStatus, fontSize = 11.5.sp, color = ArkivColors.AccentBlue)
        }
        OutputPreviewBox(
            generated.ifBlank { str("wb_docs_empty_hint") },
            Modifier.weight(1f),
        )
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
            var el = pkg.Elements.AddNew("AuditEvent", "Class");
            el.Stereotype = "domain-event";
            el.Update();
            Session.Output("Created element in package: " + pkg.Name);
            Session.Output("New Element: " + el.Name + " [" + el.Stereotype + "]");
            """.trimIndent(),
        )
    }
    var outputText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val appLang = LocalAppLanguage.current
            Text(
                str("wb_script_host_title"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextSecondary,
            )
            Spacer(Modifier.weight(1f))
            SecondaryChip(str("wb_script_tmpl_event")) {
                script = """
                    var pkg = Repository.GetTreeSelectedPackage();
                    var el = pkg.Elements.AddNew("OrderDispatchedEvent", "Class");
                    el.Stereotype = "event";
                    el.Update();
                    Session.Output("Created " + el.Name);
                """.trimIndent()
            }
            SecondaryChip(str("wb_script_tmpl_req")) {
                script = """
                    var pkg = Repository.GetTreeSelectedPackage();
                    var req = pkg.Elements.AddNew("REQ-204 Audit Trail", "Requirement");
                    req.Stereotype = "Security";
                    req.Update();
                    Session.Output("Created requirement: " + req.Name);
                """.trimIndent()
            }
            PrimaryButton(str("wb_run_script_btn")) {
                val apiRepo = EaApiRepository(repo, selectedPackageId = selectedPackageId)
                val session = EaApiSession()
                val res = BasicEaScriptHost(apiRepo, session).run(script)
                outputText = if (res.success) {
                    res.outputs.joinToString("\n").ifBlank {
                        appLang.str("wb_script_no_output")
                    }
                } else {
                    appLang.str("wb_script_error_prefix", res.error ?: "")
                }
                onModelMutated()
            }
        }
        CodeEditorBox(script, { script = it }, Modifier.weight(1f))
        Text(str("wb_session_output_label"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ArkivColors.TextMuted)
        OutputPreviewBox(outputText, Modifier.height(125.dp))
    }
}

@Composable
private fun SimulationWorkbenchTab(repo: ModelRepository, selectedPackageId: Int) {
    val appLang = LocalAppLanguage.current
    var tokensText by remember { mutableStateOf("12") }
    var reportSummary by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                str("wb_bpsim_title", selectedPackageId),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            Text(str("wb_bpsim_tokens_label"), fontSize = 11.5.sp, color = ArkivColors.TextSecondary)
            FluentCompactInputBox(tokensText, { tokensText = it }, widthDp = 64)
            PrimaryButton(str("wb_bpsim_run_btn")) {
                val simulator = BpsimSimulator()
                val count = (tokensText.toIntOrNull() ?: 10).coerceIn(1, 200)
                val report = simulator.runSimulation(repo, selectedPackageId, tokenCount = count)
                reportSummary = buildString {
                    appendLine(appLang.str("wb_bpsim_report_header"))
                    appendLine("${appLang.str("wb_bpsim_tokens_simulated")} : ${report.tokensSimulated}")
                    appendLine("${appLang.str("wb_bpsim_total_elapsed")} : ${report.totalElapsedMinutes} min")
                    appendLine()
                    appendLine(appLang.str("wb_bpsim_throughput_header"))
                    report.visitCounts.forEach { (objId, visits) ->
                        val el = repo.getElement(objId)
                        val typeLbl = el?.let { UmlTerminology.objectTypeLabel(it.objectType, appLang) } ?: "?"
                        appendLine("  • ${el?.name ?: "#$objId"} ($typeLbl) -> $visits")
                    }
                    appendLine()
                    appendLine(appLang.str("wb_bpsim_trace_header"))
                    report.trace.take(30).forEach { ev ->
                        appendLine("  [${ev.stepIndex}] ${ev.elementName} (${UmlTerminology.objectTypeLabel(ev.objectType, appLang)}) +${ev.elapsedMinutes}m")
                    }
                }
            }
        }
        OutputPreviewBox(
            reportSummary.ifBlank { str("wb_bpsim_empty_hint") },
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun MdgLoaderTab() {
    var xmlText by remember {
        mutableStateOf(
            """
            <MDG.Technology version="1.0">
              <Documentation id="SoftwareArchC4" name="C4 &amp; Microservices MDG" version="2.5" />
              <DiagramProfile>
                <UMLProfile profiletype="uml2">
                  <Content>
                    <Stereotypes>
                      <Stereotype name="Microservice" alias="Service">
                        <AppliesTo>
                          <Apply type="Component">
                            <Property name="protocol" value="gRPC / HTTP2" />
                            <Property name="sla" value="99.95%" />
                          </Apply>
                        </AppliesTo>
                      </Stereotype>
                      <Stereotype name="AggregateRoot" alias="Aggregate">
                        <AppliesTo>
                          <Apply type="Class">
                            <Property name="boundedContext" value="Commerce" />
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

    val appLang = LocalAppLanguage.current
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                str("wb_mdg_title"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            PrimaryButton(str("wb_mdg_parse_btn")) {
                val tech = MdgTechnologyLoader.parse(xmlText)
                summary = buildString {
                    appendLine("MDG: ${tech.documentation.name} (id=${tech.documentation.id}, v${tech.documentation.version})")
                    appendLine(appLang.str("wb_mdg_stereotypes_count", tech.stereotypes.size))
                    tech.stereotypes.forEach { s ->
                        appendLine("  • «${s.name}» appliesTo=${s.appliesTo} taggedDefaults=${s.properties}")
                    }
                    appendLine(appLang.str("wb_mdg_templates_count", tech.modelTemplates.size))
                }
            }
        }
        CodeEditorBox(xmlText, { xmlText = it }, Modifier.weight(1f))
        OutputPreviewBox(
            summary.ifBlank { str("wb_mdg_empty_hint") },
            Modifier.height(120.dp),
        )
    }
}

@Composable
private fun BaselinesAndLocksTab(
    repo: ModelRepository,
    selectedPackageId: Int,
    selectedElementId: Int?,
    securityManager: SecurityAndVersioningManager,
    defaultSaveDirectoryPath: String,
) {
    val scope = rememberCoroutineScope()
    val appLang = LocalAppLanguage.current
    var snapshotVersion by remember { mutableStateOf("v1.0-RC1") }
    var snapshotNotes by remember { mutableStateOf("Architecture milestone baseline") }
    var revision by remember { mutableStateOf(0) }
    var baselineStatus by remember { mutableStateOf("") }

    val pkg = remember(selectedPackageId, revision) { repo.getPackage(selectedPackageId) }
    val snapshots = remember(pkg?.eaGuid, revision) {
        pkg?.let { securityManager.getSnapshotsForElement(it.eaGuid) }.orEmpty()
    }
    var previewXml by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = str("wb_baselines_title", pkg?.name ?: str("wb_pkg_fallback_num", selectedPackageId)),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ArkivColors.TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            if (selectedElementId != null) {
                val lock = remember(selectedElementId, revision) { securityManager.getLock("Element", selectedElementId.toString()) }
                SecondaryChip(
                    label = if (lock != null) {
                        str("wb_unlock_element", selectedElementId)
                    } else {
                        str("wb_lock_element", selectedElementId)
                    },
                    active = lock != null,
                ) {
                    if (lock != null) {
                        securityManager.releaseLock("architect", "Element", selectedElementId.toString())
                    } else {
                        securityManager.acquireLock("architect", "Element", selectedElementId.toString())
                    }
                    revision++
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FluentCompactInputBox(snapshotVersion, { snapshotVersion = it }, widthDp = 110)
            FluentCompactInputBox(snapshotNotes, { snapshotNotes = it }, modifier = Modifier.weight(1f))
            PrimaryButton(str("wb_capture_baseline_btn")) {
                val snap = securityManager.createPackageBaseline(
                    repo = repo,
                    packageId = selectedPackageId,
                    snapshotName = snapshotVersion.ifBlank { "Baseline" },
                    notes = snapshotNotes,
                )
                if (snap != null) {
                    previewXml = snap.strContent
                    revision++
                }
            }
            if (previewXml.isNotBlank()) {
                SecondaryChip(str("wb_export_baseline_xml")) {
                    val baseStem = "${pkg?.name ?: "package"}-${snapshotVersion.ifBlank { "baseline" }}"
                    val xmlCapture = previewXml
                    scope.launch {
                        val savedPath = PngFileWriter.saveTextWithDialogAsync(
                            defaultFileName = baseStem,
                            extension = "xml",
                            content = xmlCapture,
                            dialogTitle = appLang.str("filedlg_save_baseline"),
                            initialDirectoryPath = defaultSaveDirectoryPath,
                        )
                        baselineStatus = if (savedPath != null) {
                            appLang.str("wb_status_saved_baseline", savedPath)
                        } else {
                            appLang.str("wb_status_save_cancelled")
                        }
                    }
                }
            }
        }

        if (baselineStatus.isNotBlank()) {
            Text(baselineStatus, fontSize = 11.5.sp, color = ArkivColors.AccentBlue)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            snapshots.forEach { snap ->
                SecondaryChip("${snap.snapshotName} (#${snap.position})") {
                    previewXml = snap.strContent
                }
            }
        }

        OutputPreviewBox(
            text = previewXml.ifBlank { str("wb_baselines_empty_hint") },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SecondaryChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) ArkivColors.SelectionBlueSubtle else ArkivColors.SurfaceSubtle)
            .border(1.dp, if (active) ArkivColors.AccentBlue else ArkivColors.ControlBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) ArkivColors.AccentBlue else ArkivColors.TextPrimary,
        )
    }
}

@Composable
private fun FluentCompactInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    widthDp: Int? = null,
    modifier: Modifier = Modifier,
) {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (field.text != value) {
            field = TextFieldValue(value, TextRange(value.length))
        }
    }
    Box(
        modifier = modifier
            .then(if (widthDp != null) Modifier.width(widthDp.dp) else Modifier)
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ArkivColors.SurfaceSubtle)
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = field,
            onValueChange = { next ->
                field = next
                if (next.text != value) onValueChange(next.text)
            },
            singleLine = true,
            textStyle = TextStyle(fontSize = 11.5.sp, color = ArkivColors.TextPrimary),
            cursorBrush = SolidColor(ArkivColors.AccentBlue),
            modifier = Modifier
                .fillMaxWidth()
                .desktopTextFieldDeleteSupport(
                    value = field,
                    onValueChange = { next ->
                        field = next
                        if (next.text != value) onValueChange(next.text)
                    },
                ),
        )
    }
}

@Composable
private fun CodeEditorBox(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (field.text != value) {
            field = TextFieldValue(value, TextRange(value.length))
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, ArkivColors.ControlBorder, RoundedCornerShape(6.dp))
            .padding(10.dp),
    ) {
        BasicTextField(
            value = field,
            onValueChange = { next ->
                field = next
                if (next.text != value) onValueChange(next.text)
            },
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = ArkivColors.TextPrimary),
            cursorBrush = SolidColor(ArkivColors.AccentBlue),
            modifier = Modifier
                .fillMaxSize()
                .desktopTextFieldDeleteSupport(
                    value = field,
                    onValueChange = { next ->
                        field = next
                        if (next.text != value) onValueChange(next.text)
                    },
                ),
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
