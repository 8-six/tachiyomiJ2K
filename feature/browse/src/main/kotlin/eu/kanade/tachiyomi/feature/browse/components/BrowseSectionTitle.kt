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
