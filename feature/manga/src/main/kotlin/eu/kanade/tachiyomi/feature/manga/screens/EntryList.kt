package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.ChapterCountRow
import eu.kanade.tachiyomi.feature.manga.components.EntryRelationsRow
import eu.kanade.tachiyomi.feature.manga.components.EntrySectionGap
import eu.kanade.tachiyomi.feature.manga.components.EntrySuggestionsRow
import eu.kanade.tachiyomi.feature.manga.state.EntryScrollLabels
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.isAwaitingChapters
import eu.kanade.tachiyomi.feature.manga.state.scrollBubbles
import eu.kanade.tachiyomi.feature.manga.state.scrollMode

// The selection bar's two rows and the space around them.
private val SelectionBarClearance = 152.dp

/** The selection bar spans the list, so the last chapter scrolls clear of it. The read button moves aside instead. */
internal val EntryUiState.listClearance: Dp
    get() = if (selection.isActive) SelectionBarClearance else 0.dp

// The suggestions and the relations rows.
private const val SUGGESTION_ITEMS = 2

@Suppress("LongParameterList", "LongMethod") // The inputs plus the list overlay.
@Composable
internal fun ChapterList(
    state: EntryUiState,
    actions: EntryActions,
    /** Null when the rows of related works show in the header's own pane. */
    suggestions: EntrySuggestions?,
    listState: LazyListState,
    stage: Int,
    barSpace: PaddingValues,
    onFilter: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = state.listClearance),
    /** Null when the header has its own pane. */
    header: (@Composable () -> Unit)? = null,
    scrollToChapterPath: String? = null,
    onScrollToChapterReady: () -> Unit = {},
) {
    val chapters = remember(state.chapters, stage) { state.chapters.revealedAt(stage) }
    // With the first rows: a block that came a frame later would push them down.
    val shownSuggestions = suggestions.takeIf { stage >= REVEAL_ROWS }
    val rollingItems = if (shownSuggestions != null) SUGGESTION_ITEMS else 0
    val isAwaiting = state.isAwaitingChapters
    val isFirstFetch = isAwaiting && !state.isLoading
    val emptyItems = state.emptyItems(stage = stage, isAwaiting = isAwaiting)
    // The header, when it is in this list, and the chapter count.
    val leadingItems = (if (header != null) 2 else 1) + rollingItems + emptyItems
    val chapterStartIndex =
        state.chapterStartIndex(
            hasHeader = header != null,
            rollingItems = rollingItems,
            emptyItems = emptyItems,
            isFirstFetch = isFirstFetch,
        )
    val targetIndex =
        chapterItemIndex(
            chapterPath = scrollToChapterPath,
            chapters = chapters,
            startIndex = chapterStartIndex,
        )
    val topInsetPx = with(LocalDensity.current) { barSpace.calculateTopPadding().toPx() }
    val isListSettled = state.isListSettled(stage = stage, isAwaiting = isAwaiting)

    ChapterReturnEffect(
        scrollToChapterPath = scrollToChapterPath,
        targetIndex = targetIndex,
        isListSettled = isListSettled,
        listState = listState,
        topInsetPx = topInsetPx,
        onScrollToChapterReady = onScrollToChapterReady,
    )

    val bubbles =
        remember(chapters, leadingItems) {
            EntryScrollLabels { scrollBubbles(chapters, scrollMode(state.chapters), leadingItems) }
        }

    ChapterFastScroller(listState = listState, labels = bubbles, topSpace = barSpace, modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag(ENTRY_CHAPTERS_TAG),
            contentPadding = contentPadding,
        ) {
            headerRows(header = header, isLoading = state.isLoading)

            if (shownSuggestions != null) {
                suggestionRows(state = state, suggestions = shownSuggestions, actions = actions)
            }

            countRow(state = state, isShown = stage >= REVEAL_ROWS && !isAwaiting, onFilter = onFilter)

            standInRows(
                isFirstFetch = isFirstFetch,
                isEmpty = emptyItems > 0,
                isLocal = state.header.isLocal,
            )

            chapterRows(state = state, actions = actions, chapters = chapters, listState = listState)
        }
    }
}

@Suppress("LongParameterList") // The list state, the target and its callback.
@Composable
private fun ChapterReturnEffect(
    scrollToChapterPath: String?,
    targetIndex: Int?,
    isListSettled: Boolean,
    listState: LazyListState,
    topInsetPx: Float,
    onScrollToChapterReady: () -> Unit,
) {
    val ready by rememberUpdatedState(onScrollToChapterReady)

    LaunchedEffect(scrollToChapterPath, targetIndex, isListSettled) {
        if (scrollToChapterPath != null && targetIndex != null) {
            listState.scrollToItem(index = targetIndex, scrollOffset = -listState.coveredBy(topInsetPx))
            ready()
        } else if (scrollToChapterPath != null && isListSettled) {
            // The chapter is filtered out or gone; the request is finished even if there is no row to show.
            ready()
        }
    }
}

private fun EntryUiState.emptyItems(
    stage: Int,
    isAwaiting: Boolean,
): Int = if (chapters.isEmpty() && stage >= REVEAL_ALL && !isAwaiting) 1 else 0

private fun EntryUiState.chapterStartIndex(
    hasHeader: Boolean,
    rollingItems: Int,
    emptyItems: Int,
    isFirstFetch: Boolean,
): Int =
    (if (hasHeader) 1 else 0) +
        (if (isLoading) 1 else 0) +
        rollingItems +
        1 +
        (if (isFirstFetch) 1 else 0) +
        emptyItems

private fun EntryUiState.isListSettled(
    stage: Int,
    isAwaiting: Boolean,
): Boolean = !isLoading && !isAwaiting && stage >= REVEAL_ALL

// The header, when it shows in this list, and the spinner under it while the work loads.
private fun LazyListScope.headerRows(
    header: (@Composable () -> Unit)?,
    isLoading: Boolean,
) {
    if (header != null) item(key = "header", contentType = "header") { header() }

    if (isLoading) item(key = "loading", contentType = "loading") { DelayedLoadingState() }
}

// What stands where there are no chapter rows: their place held while a first fetch runs, or that there are none.
private fun LazyListScope.standInRows(
    isFirstFetch: Boolean,
    isEmpty: Boolean,
    isLocal: Boolean,
) {
    if (isFirstFetch) item(key = "skeleton", contentType = "skeleton") { ChapterSkeleton() }

    if (isEmpty) item(key = "empty", contentType = "empty") { NoChapters(isLocal = isLocal) }
}

// As J2K, the count and its filter sit right above the chapters they are about.
private fun LazyListScope.countRow(
    state: EntryUiState,
    isShown: Boolean,
    onFilter: () -> Unit,
) {
    item(key = "count", contentType = "count") {
        if (isShown) ChapterCountRow(state = state, onFilter = onFilter)
    }
}

internal fun LazyListScope.suggestionRows(
    state: EntryUiState,
    suggestions: EntrySuggestions,
    actions: EntryActions,
) {
    val title = state.title
    // The searches go through the source's rate limiter, so they wait until the chapters came or failed.
    val isSearchDue = !state.isAwaitingChapters
    val open = { item: EntrySuggestion -> actions.onSuggestionsEvent(EntrySuggestionsEvent.Clicked(item)) }

    item(key = "relations", contentType = "relations") {
        EntryRelationsRow(
            suggestions = suggestions,
            onClick = open,
            modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(EntrySectionGap)),
        )
    }

    // A lazy item composes only on screen, so the source is searched once the row's place scrolls into view.
    item(key = "suggestions", contentType = "suggestions") {
        // The view model searches once, so the repeats of a recomposition cost nothing.
        SideEffect { if (isSearchDue) actions.onSuggestionsEvent(EntrySuggestionsEvent.Shown(title)) }
        EntrySuggestionsRow(
            suggestions = suggestions,
            onClick = open,
            onRetry = { actions.onSuggestionsEvent(EntrySuggestionsEvent.Retried(title)) },
            onShowAll = actions.onSuggestionsOpen,
            modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(EntrySectionGap)),
        )
    }
}

@Composable
private fun NoChapters(isLocal: Boolean) {
    // Only the local source has a folder to add the files to.
    EmptyState(
        title = stringResource(if (isLocal) R.string.entry_no_chapters_local else R.string.entry_no_chapters),
    )
}
