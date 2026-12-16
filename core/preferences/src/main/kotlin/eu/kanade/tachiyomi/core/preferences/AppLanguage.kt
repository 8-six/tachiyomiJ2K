package eu.kanade.tachiyomi.core.preferences

import java.util.Locale

enum class AppLanguage(
    val tag: String,
) {
    SYSTEM(""),
    ENGLISH("en"),
    PORTUGUESE_BRAZIL("pt-BR"),
    ;

    companion object {
        fun fromStored(stored: String?): AppLanguage =
            entries.firstOrNull { language -> language != SYSTEM && language.tag == stored } ?: SYSTEM

        fun localeFor(stored: String?): Locale? =
            when (fromStored(stored)) {
                SYSTEM -> null
                ENGLISH -> Locale.forLanguageTag("en")
                PORTUGUESE_BRAZIL -> Locale.forLanguageTag("pt-BR")
            }

        fun localeTagsFor(language: AppLanguage): List<String> =
            if (language == SYSTEM) emptyList() else listOf(language.tag)
    }
}
