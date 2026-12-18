package eu.kanade.tachiyomi.feature.library.components

import java.util.Locale

private const val REGIONAL_INDICATOR_A = 0x1F1E6
private const val REGION_LENGTH = 2

// The country whose flag stands for a language that has no region in its tag.
private val LanguageCountries =
    mapOf(
        "en" to "GB",
        "pt" to "BR",
        "es" to "ES",
        "ja" to "JP",
        "ko" to "KR",
        "zh" to "CN",
        "fr" to "FR",
        "de" to "DE",
        "it" to "IT",
        "ru" to "RU",
        "id" to "ID",
        "th" to "TH",
        "vi" to "VN",
        "tr" to "TR",
        "ar" to "SA",
        "pl" to "PL",
        "uk" to "UA",
        "nl" to "NL",
        "hi" to "IN",
    )

/**
 * The flag emoji for a language tag such as `en` or `pt-BR`, or null when no flag stands for it,
 * as for `all` or `multi`. A flag is two regional indicator letters, so no picture is shipped.
 */
internal fun languageFlag(tag: String): String? {
    val parts = tag.split('-', '_')
    val language = parts.first().lowercase(Locale.ROOT)
    val region =
        parts
            .getOrNull(1)
            ?.takeIf { part -> part.length == REGION_LENGTH && part.all(Char::isLetter) }
            ?.uppercase(Locale.ROOT)
    val country = region ?: LanguageCountries[language] ?: return null

    return country
        .map { letter -> String(Character.toChars(REGIONAL_INDICATOR_A + (letter - 'A'))) }
        .joinToString(separator = "")
}
