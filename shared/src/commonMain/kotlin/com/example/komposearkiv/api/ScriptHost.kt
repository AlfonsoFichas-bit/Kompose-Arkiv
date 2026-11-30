package com.example.komposearkiv.api

data class ScriptExecutionResult(
    val success: Boolean,
    val outputs: List<String>,
    val error: String? = null,
)

/**
 * Partial, decoupled scripting host (`docs/09-scripting.md`).
 * Exposes `Repository` and `Session` to basic EA-style script statements without coupling to `SScript.dll` internals.
 */
class BasicEaScriptHost(
    private val repository: EaApiRepository,
    private val session: EaApiSession = EaApiSession(),
) {
    private val vars = mutableMapOf<String, Any?>()

    fun run(script: String): ScriptExecutionResult {
        vars.clear()
        val lines = script.lines()
            .map { it.substringBefore("//").trim().removeSuffix(";").trim() }
            .filter { it.isNotEmpty() && !it.startsWith("function ") && it != "{" && it != "}" }

        return try {
            for (line in lines) {
                executeStatement(line)
            }
            ScriptExecutionResult(success = true, outputs = session.outputs.toList())
        } catch (e: Exception) {
            ScriptExecutionResult(success = false, outputs = session.outputs.toList(), error = e.message)
        }
    }

    private fun executeStatement(line: String) {
        // Variable declaration: var x as EA.Element = ... OR var x = ...
        if (line.startsWith("var ")) {
            val rest = line.removePrefix("var ").trim()
            if ("=" in rest) {
                val lhs = rest.substringBefore("=").trim().substringBefore(" as ").trim()
                val rhs = rest.substringAfter("=").trim()
                vars[lhs] = evalExpr(rhs)
            } else {
                val name = rest.substringBefore(" as ").trim()
                vars[name] = null
            }
            return
        }

        // Assignment: a.Prop = val OR a = expr
        if ("=" in line && !line.contains("==")) {
            val lhs = line.substringBefore("=").trim()
            val rhs = line.substringAfter("=").trim()
            val value = evalExpr(rhs)
            if ("." in lhs) {
                val targetName = lhs.substringBeforeLast(".")
                val propName = lhs.substringAfterLast(".")
                setProperty(vars[targetName], propName, value)
            } else {
                vars[lhs] = value
            }
            return
        }

        // Standalone call
        evalExpr(line)
    }

    private fun evalExpr(expr: String): Any? {
        val trimmed = expr.trim()
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\"")) ||
            (trimmed.startsWith("'") && trimmed.endsWith("'"))
        ) {
            return trimmed.substring(1, trimmed.length - 1)
        }
        trimmed.toIntOrNull()?.let { return it }

        return when {
            trimmed.startsWith("Repository.") -> {
                val chain = splitMemberChain(trimmed.removePrefix("Repository."))
                var current: Any? = evalRepositoryCall(chain.first())
                for (i in 1 until chain.size) {
                    current = evalMember(current, chain[i])
                }
                current
            }
            trimmed.startsWith("Session.") -> evalSessionCall(trimmed.removePrefix("Session."))
            "." in trimmed -> {
                val chain = splitMemberChain(trimmed)
                var current: Any? = vars[chain.first()]
                for (i in 1 until chain.size) {
                    current = evalMember(current, chain[i])
                }
                current
            }
            else -> vars[trimmed]
        }
    }

    private fun splitMemberChain(expr: String): List<String> {
        val parts = mutableListOf<String>()
        val sb = StringBuilder()
        var parenDepth = 0
        var inQuote: Char? = null
        for (ch in expr) {
            when {
                inQuote != null -> {
                    sb.append(ch)
                    if (ch == inQuote) inQuote = null
                }
                ch == '"' || ch == '\'' -> {
                    inQuote = ch
                    sb.append(ch)
                }
                ch == '(' -> {
                    parenDepth++
                    sb.append(ch)
                }
                ch == ')' -> {
                    if (parenDepth > 0) parenDepth--
                    sb.append(ch)
                }
                ch == '.' && parenDepth == 0 -> {
                    parts += sb.toString()
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) parts += sb.toString()
        return parts
    }

    private fun evalRepositoryCall(call: String): Any? = when {
        call.startsWith("EnsureOutputVisible(") -> {
            val arg = extractArgs(call).firstOrNull().orEmpty()
            repository.ensureOutputVisible(arg)
            Unit
        }
        call == "GetTreeSelectedPackage()" -> repository.getTreeSelectedPackage()
        call.startsWith("GetElementByID(") -> {
            val id = extractArgs(call).firstOrNull()?.toIntOrNull() ?: 0
            repository.getElementById(id)
        }
        call.startsWith("GetPackageByID(") -> {
            val id = extractArgs(call).firstOrNull()?.toIntOrNull() ?: 0
            repository.getPackageById(id)
        }
        call.startsWith("SQLQuery(") -> {
            val sql = extractArgs(call).firstOrNull().orEmpty()
            repository.sqlQuery(sql)
        }
        else -> null
    }

    private fun evalSessionCall(call: String): Any? = when {
        call.startsWith("Output(") -> {
            val rawArg = call.removePrefix("Output(").removeSuffix(")").trim()
            val evaluated = evalExpr(rawArg)?.toString().orEmpty()
            session.output(evaluated)
            Unit
        }
        else -> null
    }

    private fun evalMember(target: Any?, member: String): Any? {
        if (target == null) return null
        return when (target) {
            is EaApiPackage -> when (member) {
                "Elements" -> target.elements
                "Packages" -> target.packages
                "Diagrams" -> target.diagrams
                "Name" -> target.name
                "PackageID" -> target.packageId
                "ParentID" -> target.parentId
                "Update()" -> target.update()
                else -> null
            }
            is EaApiElement -> when (member) {
                "Name" -> target.name
                "Stereotype" -> target.stereotype
                "Type" -> target.type
                "Notes" -> target.notes
                "ElementID" -> target.elementId
                "Attributes" -> target.attributes
                "Methods" -> target.methods
                "Update()" -> target.update()
                else -> null
            }
            is EaCollection<*> -> when {
                member == "Count" -> target.count
                member == "Refresh()" -> {
                    target.refresh()
                    Unit
                }
                member.startsWith("AddNew(") -> {
                    val args = extractArgs(member)
                    target.addNew(args.getOrElse(0) { "" }, args.getOrElse(1) { "" })
                }
                member.startsWith("GetAt(") -> {
                    val idx = extractArgs(member).firstOrNull()?.toIntOrNull() ?: 0
                    target.getAt(idx)
                }
                else -> null
            }
            else -> null
        }
    }

    private fun setProperty(target: Any?, propName: String, value: Any?) {
        val str = value?.toString().orEmpty()
        when (target) {
            is EaApiElement -> when (propName) {
                "Name" -> target.name = str
                "Stereotype" -> target.stereotype = str
                "Notes" -> target.notes = str
                "Alias" -> target.alias = str
                "Status" -> target.status = str
            }
            is EaApiPackage -> when (propName) {
                "Name" -> target.name = str
                "Notes" -> target.notes = str
            }
            is EaApiConnector -> when (propName) {
                "Name" -> target.name = str
                "Stereotype" -> target.stereotype = str
                "Notes" -> target.notes = str
            }
        }
    }

    private fun extractArgs(call: String): List<String> {
        val inside = call.substringAfter("(", "").substringBeforeLast(")", "")
        if (inside.isBlank()) return emptyList()
        return inside.split(",").map { part ->
            val p = part.trim()
            if ((p.startsWith("\"") && p.endsWith("\"")) || (p.startsWith("'") && p.endsWith("'"))) {
                p.substring(1, p.length - 1)
            } else {
                vars[p]?.toString() ?: p
            }
        }
    }
}
