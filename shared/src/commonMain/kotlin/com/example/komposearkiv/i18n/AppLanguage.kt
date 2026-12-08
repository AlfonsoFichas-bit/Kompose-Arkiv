package com.example.komposearkiv.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/**
 * Supported application interface languages for Kompose-Arkiv Studio.
 *
 * Translations live in Android/Compose Multiplatform XML catalogs:
 * - `shared/src/commonMain/composeResources/values/strings.xml` (`en`, default fallback)
 * - `shared/src/commonMain/composeResources/values-es/strings.xml` (`es`)
 *
 * To add future languages (e.g. `PT`, `FR`, `DE`), simply add `values-<code>/strings.xml`
 * and register the enum constant below.
 */
enum class AppLanguage(
    val code: String,
    val badge: String,
    val displayName: String,
    val nativeDescription: String,
) {
    EN(
        code = "en",
        badge = "EN",
        displayName = "English",
        nativeDescription = "English (UML 2.5 Standard)",
    ),
    ES(
        code = "es",
        badge = "ES",
        displayName = "Español",
        nativeDescription = "Español (Estándar UML 2.5)",
    ),
    ;

    fun toggled(): AppLanguage {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.EN }

@kotlin.concurrent.Volatile
var activeRuntimeLanguage: AppLanguage = AppLanguage.EN

/**
 * Resolves a localized string by XML resource key (`values/strings.xml` / `values-<code>/strings.xml`)
 * with optional `%1$s` / `%1$d` formatting arguments and automatic fallback to default `values/strings.xml`.
 */
fun AppLanguage.str(key: String, vararg args: Any): String =
    XmlStringCatalog.get(this, key, *args)

/**
 * Composable XML string resolver reactive to [LocalAppLanguage].
 */
@Composable
fun str(key: String, vararg args: Any): String =
    XmlStringCatalog.get(LocalAppLanguage.current, key, *args)
