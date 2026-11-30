package com.example.komposearkiv.mdg

/**
 * Decoupled base MDG XML loader (`docs/07-mdg-and-technologies.md`).
 * Parses `<MDG.Technology>` metadata, stereotypes, and model templates without hardcoding internal EA technologies.
 */
data class MdgDocumentation(
    val id: String,
    val name: String,
    val version: String,
    val notes: String = "",
)

data class MdgStereotypeDef(
    val name: String,
    val alias: String = "",
    val appliesTo: List<String> = emptyList(),
    val properties: Map<String, String> = emptyMap(),
)

data class MdgModelTemplate(
    val name: String,
    val location: String,
    val isDefault: Boolean = false,
)

data class MdgTechnology(
    val documentation: MdgDocumentation,
    val stereotypes: List<MdgStereotypeDef>,
    val modelTemplates: List<MdgModelTemplate>,
)

class MdgTechnologyRegistry {
    private val technologies = linkedMapOf<String, MdgTechnology>()

    fun register(tech: MdgTechnology) {
        technologies[tech.documentation.id] = tech
    }

    fun getAll(): List<MdgTechnology> = technologies.values.toList()

    fun findStereotype(name: String): MdgStereotypeDef? =
        technologies.values.asSequence().flatMap { it.stereotypes.asSequence() }.firstOrNull { it.name == name }
}

object MdgTechnologyLoader {
    private val docTagRegex = Regex("""<Documentation\b([^>]*)/?>""", RegexOption.IGNORE_CASE)
    private val stereotypeBlockRegex = Regex(
        """<Stereotype\b([^>]*)>(.*?)</Stereotype>|<Stereotype\b([^>]*)/?>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val applyRegex = Regex("""<Apply\b([^>]*)>""", RegexOption.IGNORE_CASE)
    private val propRegex = Regex("""<Property\b([^>]*)/?>""", RegexOption.IGNORE_CASE)
    private val templateRegex = Regex("""<Model\b([^>]*)/?>""", RegexOption.IGNORE_CASE)
    private val attrRegex = Regex("""([A-Za-z_][A-Za-z0-9_:-]*)\s*=\s*"([^"]*)"""")

    fun parse(xml: String): MdgTechnology {
        val docAttrs = docTagRegex.find(xml)?.groupValues?.get(1)?.let(::parseAttrs).orEmpty()
        val documentation = MdgDocumentation(
            id = docAttrs["id"].orEmpty().ifBlank { docAttrs["name"].orEmpty() },
            name = docAttrs["name"].orEmpty(),
            version = docAttrs["version"].orEmpty().ifBlank { "1.0" },
            notes = docAttrs["notes"].orEmpty(),
        )

        val stereotypes = stereotypeBlockRegex.findAll(xml).map { m ->
            val attrsRaw = m.groupValues[1].ifBlank { m.groupValues[3] }
            val body = m.groupValues[2]
            val attrs = parseAttrs(attrsRaw)
            val appliesTo = applyRegex.findAll(body).mapNotNull { parseAttrs(it.groupValues[1])["type"] }.toList()
            val props = linkedMapOf<String, String>()
            propRegex.findAll(body).forEach { pm ->
                val pAttrs = parseAttrs(pm.groupValues[1])
                val pName = pAttrs["name"] ?: return@forEach
                props[pName] = pAttrs["value"].orEmpty()
            }
            MdgStereotypeDef(
                name = attrs["name"].orEmpty(),
                alias = attrs["alias"].orEmpty(),
                appliesTo = appliesTo,
                properties = props,
            )
        }.filter { it.name.isNotBlank() }.toList()

        val templates = templateRegex.findAll(xml).map { tm ->
            val attrs = parseAttrs(tm.groupValues[1])
            MdgModelTemplate(
                name = attrs["name"].orEmpty(),
                location = attrs["location"].orEmpty(),
                isDefault = attrs["default"].equals("yes", ignoreCase = true),
            )
        }.filter { it.name.isNotBlank() }.toList()

        return MdgTechnology(
            documentation = documentation,
            stereotypes = stereotypes,
            modelTemplates = templates,
        )
    }

    private fun parseAttrs(raw: String): Map<String, String> =
        attrRegex.findAll(raw).associate { it.groupValues[1] to it.groupValues[2] }
}
