package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.feature.browse.R
import java.util.Locale

private const val ALL_LANGUAGES = "all"
private const val OTHER_LANGUAGE = "other"
private const val URL_SCHEME_SEPARATOR = "://"

/** The name a section header shows, with J2K's names for Other and All (`LocaleHelper.getSourceDisplayName`). */
@Composable
@ReadOnlyComposable
internal fun browseSectionTitle(section: BrowseSection): String =
    when (section) {
        BrowseSection.Pinned -> stringResource(R.string.browse_section_pinned)
        BrowseSection.LastUsed -> stringResource(R.string.browse_section_last_used)
        BrowseSection.Local -> stringResource(R.string.browse_local_source)
        is BrowseSection.Language -> languageTitle(section.code)
        is BrowseSection.Repository -> repositoryTitle(section.url)
    }

@Composable
@ReadOnlyComposable
internal fun languageTitle(code: String): String =
    when (code) {
        "", OTHER_LANGUAGE -> stringResource(R.string.browse_section_other)
        ALL_LANGUAGES -> stringResource(R.string.browse_section_all)
        else -> languageName(languageTag = code, displayLocale = LocalConfiguration.current.locales[0])
    }

@Composable
@ReadOnlyComposable
private fun repositoryTitle(url: String?): String =
    url?.substringAfter(URL_SCHEME_SEPARATOR) ?: stringResource(R.string.browse_section_unknown_repository)

// "en" reads as "English" in the app language; an unknown tag stays as it is.
private fun languageName(
    languageTag: String,
    displayLocale: Locale,
): String {
    val name = Locale.forLanguageTag(languageTag).getDisplayName(displayLocale)

    return name
        .takeIf { displayName -> displayName.isNotBlank() && displayName != languageTag }
        ?.replaceFirstChar { first -> first.titlecase(displayLocale) }
        ?: languageTag
}
