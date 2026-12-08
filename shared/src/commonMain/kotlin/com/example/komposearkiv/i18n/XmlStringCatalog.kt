package com.example.komposearkiv.i18n

/**
 * Multiplatform XML string catalog backed by `composeResources/values/strings.xml` (default)
 * and `composeResources/values-<code >/strings.xml` (e.g. `values-es/strings.xml`, `values-pt/strings.xml`).
 *
 * Allows adding new languages by simply adding a `values-<lang>/strings.xml` file and an
 * entry in [AppLanguage], with automatic fallback to `values/strings.xml` for any untranslated keys.
 */
expect object XmlStringCatalog {
    fun get(language: AppLanguage, key: String, vararg args: Any): String
    fun keysFor(language: AppLanguage): Set<String>
}
