package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesSort

@Immutable
data class SourcesFilterUiState(
    val isLoading: Boolean = true,
    val groups: List<SourcesFilterGroup> = emptyList(),
    val sort: SourcesSort = SourcesSort.ALPHA,
    val query: String = "",
    val isSearchOpen: Boolean = false,
    /** The languages whose sources are in view. A search shows the matches of every language. */
    val openLanguages: Set<String> = emptySet(),
    /** The last enable or disable all, until its snackbar is shown. */
    val notice: SourcesToggleNotice? = null,
) {
    val isSearching: Boolean
        get() = query.isNotBlank()
}

fun SourcesFilterUiState.reduce(event: SourcesFilterEvent): SourcesFilterUiState =
    when (event) {
        is SourcesFilterEvent.QueryChanged -> copy(query = event.query)

        SourcesFilterEvent.SearchOpened -> copy(isSearchOpen = true)

        SourcesFilterEvent.SearchClosed -> copy(isSearchOpen = false, query = "")

        is SourcesFilterEvent.LanguageFolded -> copy(openLanguages = openLanguages.folded(event))

        SourcesFilterEvent.NoticeShown -> copy(notice = null)

        is SourcesFilterEvent.LanguageToggled,
        is SourcesFilterEvent.LanguageSourcesToggled,
        is SourcesFilterEvent.SourceToggled,
        is SourcesFilterEvent.SortSelected,
        is SourcesFilterEvent.AllToggled,
        -> this
    }

private fun Set<String>.folded(event: SourcesFilterEvent.LanguageFolded): Set<String> =
    if (event.isOpen) this + event.language else this - event.language
