package com.example.komposearkiv.i18n

import org.w3c.dom.Element
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

actual object XmlStringCatalog {
    private const val DEFAULT_RESOURCE_PATH = "/i18n/values/strings.xml"
    private val bundleCache = ConcurrentHashMap<String, Map<String, String>>()

    private val defaultBundle: Map<String, String> by lazy {
        loadXmlMap(
            resourcePath = DEFAULT_RESOURCE_PATH,
            devFallbackRelative = "shared/src/commonMain/composeResources/values/strings.xml",
        )
    }

    private fun bundleForCode(langCode: String): Map<String, String> {
        val normalized = langCode.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty() || normalized == "en") return defaultBundle
        return bundleCache.computeIfAbsent(normalized) { code ->
            loadXmlMap(
                resourcePath = "/i18n/values-$code/strings.xml",
                devFallbackRelative = "shared/src/commonMain/composeResources/values-$code/strings.xml",
            )
        }
    }

    actual fun get(language: AppLanguage, key: String, vararg args: Any): String {
        val localized = bundleForCode(language.code)[key]
            ?: defaultBundle[key]
            ?: key
        if (args.isEmpty()) return localized
        return runCatching {
            String.format(Locale.ROOT, localized, *args)
        }.getOrDefault(localized)
    }

    actual fun keysFor(language: AppLanguage): Set<String> =
        if (language == AppLanguage.EN) defaultBundle.keys else bundleForCode(language.code).keys

    private fun loadXmlMap(
        resourcePath: String,
        devFallbackRelative: String,
    ): Map<String, String> {
        val stream: InputStream = XmlStringCatalog::class.java.getResourceAsStream(resourcePath)
            ?: openDevFallbackStream(devFallbackRelative)
            ?: return emptyMap()

        return stream.use { input ->
            parseStringsXml(input)
        }
    }

    private fun openDevFallbackStream(relativePath: String): InputStream? {
        val direct = File(relativePath)
        if (direct.isFile) return direct.inputStream()
        val fromModule = File("src/commonMain/composeResources", relativePath.substringAfter("composeResources/"))
        if (fromModule.isFile) return fromModule.inputStream()
        return null
    }

    private fun parseStringsXml(input: InputStream): Map<String, String> = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        val doc = factory.newDocumentBuilder().parse(input)
        val nodes = doc.getElementsByTagName("string")
        val map = LinkedHashMap<String, String>(nodes.length)
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            val name = el.getAttribute("name").trim()
            if (name.isNotEmpty()) {
                map[name] = unescapeAndroidXmlText(el.textContent ?: "")
            }
        }
        map
    }.getOrDefault(emptyMap())

    private fun unescapeAndroidXmlText(raw: String): String =
        raw.replace("\\'", "'")
            .replace("\\\"", "\"")
            .replace("\\n", "\n")
            .replace("\\t", "\t")
}
