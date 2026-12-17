package eu.kanade.tachiyomi.core.ui.text

import java.util.Locale

/** "en" reads as "English" in [displayLocale]; a tag Java does not know stays as it is. */
fun languageName(
    languageTag: String,
    displayLocale: Locale,
): String {
    val name = Locale.forLanguageTag(languageTag).getDisplayName(displayLocale)

    return name
        .takeIf { displayName -> displayName.isNotBlank() && displayName != languageTag }
        ?.replaceFirstChar { first -> first.titlecase(displayLocale) }
        ?: languageTag
}
