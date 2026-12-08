package com.example.komposearkiv.docsgen

import com.example.komposearkiv.core.data.ModelRepository
import com.example.komposearkiv.core.model.EaAttribute
import com.example.komposearkiv.core.model.EaElement
import com.example.komposearkiv.core.model.EaOperation
import com.example.komposearkiv.core.model.EaPackage

enum class DocumentFormat {
    HTML,
    RTF,
    MARKDOWN,
}

/**
 * Document generator aligned with `docs/10-pseudocode.md` Section 8 (`DocumentGenerator`).
 * Supports template placeholders and exports to HTML, RTF, or Markdown.
 */
class EaDocumentGenerator {
    private data class ElementEntry(
        val element: EaElement,
        val attributes: MutableList<EaAttribute> = mutableListOf(),
        val operations: MutableList<EaOperation> = mutableListOf(),
    )

    private var title: String = "Model Documentation"
    private var packageName: String = ""
    private val entries = mutableListOf<ElementEntry>()

    fun newDocument(documentTitle: String = "Model Documentation") {
        title = documentTitle
        packageName = ""
        entries.clear()
    }

    fun insertPackage(pkg: EaPackage) {
        packageName = pkg.name
    }

    fun insertElement(element: EaElement) {
        entries += ElementEntry(element)
    }

    fun insertAttribute(attribute: EaAttribute) {
        entries.lastOrNull { it.element.objectId == attribute.objectId }?.attributes?.add(attribute)
    }

    fun insertOperation(operation: EaOperation) {
        entries.lastOrNull { it.element.objectId == operation.objectId }?.operations?.add(operation)
    }

    fun populateFromPackage(repo: ModelRepository, packageId: Int) {
        val pkg = repo.getPackage(packageId) ?: return
        newDocument("Package Report — ${pkg.name}")
        insertPackage(pkg)
        for (el in repo.getElementsByPackage(packageId)) {
            insertElement(el)
            repo.getAttributes(el.objectId).forEach { insertAttribute(it) }
            repo.getOperations(el.objectId).forEach { insertOperation(it) }
        }
    }

    fun applyElementTemplate(template: String, element: EaElement): String =
        template
            .replace("{Package.Name}", packageName)
            .replace("{Element.Name}", element.name)
            .replace("{Element.Type}", element.objectType)
            .replace("{Element.Stereotype}", element.stereotype)
            .replace("{Element.Notes}", element.note)
            .replace("{Element.Status}", element.status)

    fun save(format: DocumentFormat): String = when (format) {
        DocumentFormat.HTML -> renderHtml()
        DocumentFormat.RTF -> renderRtf()
        DocumentFormat.MARKDOWN -> renderMarkdown()
    }

    private fun renderHtml(): String = buildString {
        appendLine("<!DOCTYPE html>")
        appendLine("<html><head><meta charset=\"UTF-8\"><title>${escapeHtml(title)}</title>")
        appendLine("<style>body{font-family:Segoe UI,sans-serif;margin:28px;color:#1e293b}h1{color:#0f6cbd}table{border-collapse:collapse;width:100%;margin:8px 0 18px}th,td{border:1px solid #cbd5e1;padding:6px 10px;text-align:left;font-size:13px}th{background:#f1f5f9}</style>")
        appendLine("</head><body>")
        appendLine("<h1>${escapeHtml(title)}</h1>")
        if (packageName.isNotBlank()) {
            appendLine("<p><strong>Package:</strong> ${escapeHtml(packageName)}</p>")
        }
        for (entry in entries) {
            val el = entry.element
            val badge = com.example.komposearkiv.i18n.UmlTerminology.elementQualifierBadge(
                objectType = el.objectType,
                stereotype = el.stereotype,
                multiplicity = el.multiplicity,
            )
            val qualHtml = if (badge.isNotBlank()) " ${escapeHtml(badge)}" else ""
            appendLine("<h2>${escapeHtml(el.name)} <small>(${escapeHtml(el.objectType)}$qualHtml)</small></h2>")
            if (el.note.isNotBlank()) appendLine("<p>${escapeHtml(el.note)}</p>")
            if (entry.attributes.isNotEmpty()) {
                appendLine("<table><tr><th>Attribute</th><th>Type</th><th>Scope</th></tr>")
                for (a in entry.attributes) {
                    appendLine("<tr><td>${escapeHtml(a.name)}</td><td>${escapeHtml(a.type)}</td><td>${escapeHtml(a.scope)}</td></tr>")
                }
                appendLine("</table>")
            }
            if (entry.operations.isNotEmpty()) {
                appendLine("<table><tr><th>Operation</th><th>Return</th><th>Scope</th></tr>")
                for (o in entry.operations) {
                    val p = o.params.joinToString(", ") { "${it.name}: ${it.type}" }
                    appendLine("<tr><td>${escapeHtml(o.name)}(${escapeHtml(p)})</td><td>${escapeHtml(o.returnType)}</td><td>${escapeHtml(o.scope)}</td></tr>")
                }
                appendLine("</table>")
            }
        }
        appendLine("</body></html>")
    }

    private fun renderRtf(): String = buildString {
        appendLine("""{\rtf1\ansi\deff0 {\fonttbl{\f0 Segoe UI;}}""")
        appendLine("""\fs28\b ${escapeRtf(title)}\b0\par""")
        if (packageName.isNotBlank()) {
            appendLine("""\fs20 Package: ${escapeRtf(packageName)}\par""")
        }
        for (entry in entries) {
            val el = entry.element
            val badge = com.example.komposearkiv.i18n.UmlTerminology.elementQualifierBadge(
                objectType = el.objectType,
                stereotype = el.stereotype,
                multiplicity = el.multiplicity,
            )
            val qualRtf = if (badge.isNotBlank()) " ${escapeRtf(badge)}" else ""
            appendLine("""\par\fs24\b ${escapeRtf(el.name)} (${escapeRtf(el.objectType)}$qualRtf)\b0\par""")
            if (el.note.isNotBlank()) appendLine("""\fs20 ${escapeRtf(el.note)}\par""")
            for (a in entry.attributes) {
                appendLine("""\fs18 - ${escapeRtf(a.name)}: ${escapeRtf(a.type)}\par""")
            }
            for (o in entry.operations) {
                appendLine("""\fs18 + ${escapeRtf(o.name)}(): ${escapeRtf(o.returnType)}\par""")
            }
        }
        append("}")
    }

    private fun renderMarkdown(): String = buildString {
        appendLine("# $title")
        if (packageName.isNotBlank()) appendLine("**Package:** $packageName\n")
        for (entry in entries) {
            val el = entry.element
            val badge = com.example.komposearkiv.i18n.UmlTerminology.elementQualifierBadge(
                objectType = el.objectType,
                stereotype = el.stereotype,
                multiplicity = el.multiplicity,
            )
            val qualMd = if (badge.isNotBlank()) " $badge" else ""
            appendLine("## ${el.name} (`${el.objectType}`$qualMd)")
            if (el.note.isNotBlank()) appendLine("\n${el.note}\n")
            if (entry.attributes.isNotEmpty()) {
                appendLine("**Attributes:**")
                entry.attributes.forEach { appendLine("- `${it.scope}` ${it.name}: `${it.type}`") }
            }
            if (entry.operations.isNotEmpty()) {
                appendLine("**Operations:**")
                entry.operations.forEach {
                    val p = it.params.joinToString(", ") { param -> "${param.name}: ${param.type}" }
                    appendLine("- `${it.scope}` ${it.name}($p): `${it.returnType}`")
                }
            }
            appendLine()
        }
    }

    private fun escapeHtml(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun escapeRtf(s: String): String =
        s.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}")
}
