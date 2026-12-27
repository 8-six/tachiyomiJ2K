package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.text.languageName
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.feature.browse.R

private const val ALL_LANGUAGES = "all"
private const val OTHER_LANGUAGE = "other"
private const val URL_SCHEME_SEPARATOR = "://"

/** The title of a group of sources; [all] names the group of every source. */
@Composable
@ReadOnlyComposable
internal fun browseSectionTitle(
    section: BrowseSection,
    all: String,
): String =
    when (section) {
        BrowseSection.All -> all
        BrowseSection.Local -> stringResource(R.string.browse_local_source)
        is BrowseSection.Repository -> repositoryTitle(section.url)
    }

/** J2K's names for Other and All (`LocaleHelper.getSourceDisplayName`), and the language's own name for the rest. */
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
