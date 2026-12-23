package com.example.komposearkiv.interchange.xmi

internal class SafeXmlNode(
    val tagName: String,
    val attributes: Map<String, String>,
    val children: MutableList<SafeXmlNode> = mutableListOf(),
    var text: String = "",
) {
    val localName: String = tagName.substringAfter(':')
    fun attr(name: String): String = attributes[name].orEmpty()
}

/**
 * Lightweight pure-Kotlin XML escaper and XXE-safe parser that skips XML declarations, comments,
 * CDATA, and strictly ignores `<!DOCTYPE ...>` / `<!ENTITY ...>` blocks (zero XXE attack surface).
 */
internal object SafeXmlParser {

    fun xmlEscape(value: String): String {
        if (value.isEmpty()) return ""
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun xmlUnescape(raw: String): String {
        if (!raw.contains('&')) return raw
        return raw
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
    }

    fun parseSafeXml(xml: String): List<SafeXmlNode> {
        val roots = mutableListOf<SafeXmlNode>()
        val stack = ArrayDeque<SafeXmlNode>()
        var i = 0
        val n = xml.length

        while (i < n) {
            val lt = xml.indexOf('<', i)
            if (lt < 0) {
                if (stack.isNotEmpty()) {
                    stack.last().text += xmlUnescape(xml.substring(i))
                }
                break
            }
            if (lt > i && stack.isNotEmpty()) {
                val chunk = xml.substring(i, lt)
                if (chunk.isNotBlank()) {
                    stack.last().text += xmlUnescape(chunk)
                }
            }

            if (xml.startsWith("<!--", lt)) {
                val endComment = xml.indexOf("-->", lt + 4)
                i = if (endComment < 0) n else endComment + 3
                continue
            }
            if (xml.startsWith("<![CDATA[", lt)) {
                val endCdata = xml.indexOf("]]>", lt + 9)
                val body = if (endCdata < 0) xml.substring(lt + 9) else xml.substring(lt + 9, endCdata)
                if (stack.isNotEmpty()) stack.last().text += body
                i = if (endCdata < 0) n else endCdata + 3
                continue
            }
            if (xml.startsWith("<?", lt)) {
                val endPi = xml.indexOf("?>", lt + 2)
                i = if (endPi < 0) n else endPi + 2
                continue
            }
            if (xml.startsWith("<!", lt)) {
                // Safely skip <!DOCTYPE ...> (including internal subset [...]) without evaluating entities
                var cursor = lt + 2
                var bracketDepth = 0
                while (cursor < n) {
                    val c = xml[cursor]
                    if (c == '[') bracketDepth++
                    else if (c == ']' && bracketDepth > 0) bracketDepth--
                    else if (c == '>' && bracketDepth == 0) {
                        cursor++
                        break
                    }
                    cursor++
                }
                i = cursor
                continue
            }

            // Find closing '>' outside quoted attribute values
            var gt = lt + 1
            var inQuote: Char? = null
            while (gt < n) {
                val c = xml[gt]
                if (inQuote != null) {
                    if (c == inQuote) inQuote = null
                } else if (c == '"' || c == '\'') {
                    inQuote = c
                } else if (c == '>') {
                    break
                }
                gt++
            }
            if (gt >= n) break

            val rawInside = xml.substring(lt + 1, gt).trim()
            i = gt + 1
            if (rawInside.isEmpty()) continue

            if (rawInside.startsWith("/")) {
                val closeTag = rawInside.substring(1).trim()
                val closeLocal = closeTag.substringAfter(':')
                while (stack.isNotEmpty()) {
                    val popped = stack.removeLast()
                    if (popped.tagName == closeTag || popped.localName == closeLocal) break
                }
            } else {
                val selfClosing = rawInside.endsWith("/")
                val cleanBody = if (selfClosing) rawInside.dropLast(1).trim() else rawInside
                val (tagName, attrs) = parseTagHeader(cleanBody)
                if (tagName.isNotEmpty()) {
                    val node = SafeXmlNode(tagName = tagName, attributes = attrs)
                    if (stack.isEmpty()) {
                        roots += node
                    } else {
                        stack.last().children += node
                    }
                    if (!selfClosing) {
                        stack.addLast(node)
                    }
                }
            }
        }
        return roots
    }

    private fun parseTagHeader(header: String): Pair<String, Map<String, String>> {
        var idx = 0
        val len = header.length
        while (idx < len && !header[idx].isWhitespace()) idx++
        val tagName = header.substring(0, idx)
        if (idx >= len) return tagName to emptyMap()

        val attrs = LinkedHashMap<String, String>()
        while (idx < len) {
            while (idx < len && header[idx].isWhitespace()) idx++
            if (idx >= len) break
            val nameStart = idx
            while (idx < len && header[idx] != '=' && !header[idx].isWhitespace()) idx++
            val attrName = header.substring(nameStart, idx)
            while (idx < len && header[idx].isWhitespace()) idx++
            if (idx >= len || header[idx] != '=') continue
            idx++ // skip '='
            while (idx < len && header[idx].isWhitespace()) idx++
            if (idx >= len) break
            val quote = header[idx]
            if (quote == '"' || quote == '\'') {
                idx++
                val valStart = idx
                while (idx < len && header[idx] != quote) idx++
                val rawVal = header.substring(valStart, idx)
                if (idx < len) idx++
                if (attrName.isNotEmpty()) {
                    attrs[attrName] = xmlUnescape(rawVal)
                }
            } else {
                val valStart = idx
                while (idx < len && !header[idx].isWhitespace()) idx++
                val rawVal = header.substring(valStart, idx)
                if (attrName.isNotEmpty()) {
                    attrs[attrName] = xmlUnescape(rawVal)
                }
            }
        }
        return tagName to attrs
    }
}
