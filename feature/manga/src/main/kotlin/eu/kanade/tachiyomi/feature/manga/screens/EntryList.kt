package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverActions
import eu.kanade.tachiyomi.feature.manga.components.EntryHeaderItem
import eu.kanade.tachiyomi.feature.manga.components.EntryRelationsRow
import eu.kanade.tachiyomi.feature.manga.components.EntrySuggestionsRow
import eu.kanade.tachiyomi.feature.manga.state.EntryScrollLabels
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.scrollBubbles
import eu.kanade.tachiyomi.feature.manga.state.scrollMode

private val ReadButtonClearance = 96.dp

@Suppress("LongParameterList", "LongMethod") // The inputs plus the list overlay.
@Composable
internal fun ChapterList(
    state: EntryUiState,
    actions: EntryActions,
    suggestions: EntrySuggestions,
    listState: LazyListState,
    query: String?,
    barHeight: Dp,
    cover: EntryCoverActions,
    onFilter: () -> Unit,
) {
    val stage = rememberRevealStage(listState = listState, isLoading = state.isLoading)
    val chapters = remember(state.chapters, query, stage) { state.chapters.matching(query).revealedAt(stage) }
    val mode = remember(state.chapters) { scrollMode(state.chapters) }
    val rollingItems = if (stage >= REVEAL_ALL) 2 else 0
    val emptyItems = if (state.chapters.isEmpty() && stage >= REVEAL_ALL) 1 else 0
    val leadingItems = 1 + rollingItems + emptyItems
    val bubbles =
        remember(chapters, mode, leadingItems) {
            EntryScrollLabels(scrollBubbles(chapters, mode, leadingItems))
        }

    Box(modifier = Modifier.fillMaxSize()) {
        // The last rows scroll clear of the floating read button.
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag(ENTRY_CHAPTERS_TAG),
            contentPadding = PaddingValues(bottom = ReadButtonClearance),
        ) {
            item(key = "header", contentType = "header") {
                EntryHeaderItem(
                    state = state,
                    actions = actions,
                    cover = cover,
                    isBodyShown = stage >= REVEAL_ROWS,
                    topInset = barHeight,
                    onFilter = onFilter,
                )
            }

            if (state.isLoading) item(key = "loading", contentType = "loading") { LoadingState() }

            if (stage >= REVEAL_ALL) {
                suggestionRows(title = state.title, suggestions = suggestions, actions = actions)

                if (state.chapters.isEmpty()) item(key = "empty", contentType = "empty") { NoChapters() }
            }

            chapterRows(state = state, actions = actions, chapters = chapters)
        }

        ChapterFastScroller(
            listState = listState,
            labels = bubbles,
            modifier = Modifier.matchParentSize().padding(top = barHeight),
        )
    }
}

private fun LazyListScope.suggestionRows(
    title: String,
    suggestions: EntrySuggestions,
    actions: EntryActions,
) {
    val open = { item: EntrySuggestion -> actions.onSuggestionsEvent(EntrySuggestionsEvent.Clicked(item)) }

    // A lazy item composes only on screen, so the source is searched once the row's place scrolls into view.
    item(key = "suggestions", contentType = "suggestions") {
        // The view model searches once, so the repeats of a recomposition cost nothing.
        SideEffect { actions.onSuggestionsEvent(EntrySuggestionsEvent.Shown(title)) }
        EntrySuggestionsRow(
            suggestions = suggestions,
            onClick = open,
            onRetry = { actions.onSuggestionsEvent(EntrySuggestionsEvent.Retried(title)) },
            onShowAll = actions.onSuggestionsOpen,
        )
    }

    item(key = "relations", contentType = "relations") {
        EntryRelationsRow(suggestions = suggestions, onClick = open)
    }
}

@Composable
private fun NoChapters() {
    Text(
        text = stringResource(R.string.entry_no_chapters),
        modifier = Modifier.padding(16.dp),
        style = MaterialTheme.typography.bodyMedium,
    )
}
