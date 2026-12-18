package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent

/**
 * A tapped suggestion is stored before it opens, so its details find it; the screen opens it once. A tracker's entry
 * is not in any source yet, so J2K searches every source for its title. A keyed launch runs once per opened work or
 * title, where a side effect would run on every recomposition.
 */
@Suppress("UnnecessaryLaunchedEffect")
@Composable
internal fun EntrySuggestionsEffect(
    suggestions: EntrySuggestions,
    onEvent: (EntrySuggestionsEvent) -> Unit,
    onSuggestionOpen: (WorkKey) -> Unit,
    onSearch: (query: String) -> Unit,
) {
    val latestOnEvent by rememberUpdatedState(onEvent)
    val latestOnSuggestionOpen by rememberUpdatedState(onSuggestionOpen)
    val latestOnSearch by rememberUpdatedState(onSearch)
    val openedEntry = suggestions.openedEntry
    val searchedTitle = suggestions.searchedTitle

    LaunchedEffect(openedEntry) {
        if (openedEntry != null) {
            latestOnEvent(EntrySuggestionsEvent.EntryOpened)
            latestOnSuggestionOpen(openedEntry)
        }
    }

    LaunchedEffect(searchedTitle) {
        if (searchedTitle != null) {
            latestOnEvent(EntrySuggestionsEvent.SearchOpened)
            latestOnSearch(searchedTitle)
        }
    }
}
