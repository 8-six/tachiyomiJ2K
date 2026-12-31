package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.horizontalSwipe
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryEmpty
import eu.kanade.tachiyomi.feature.library.components.LibraryExploreRow
import eu.kanade.tachiyomi.feature.library.components.LibraryGridActions
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibraryNoResult
import eu.kanade.tachiyomi.feature.library.components.LibraryScroller
import eu.kanade.tachiyomi.feature.library.components.LibrarySectionsGrid
import eu.kanade.tachiyomi.feature.library.components.swipeAction
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

@Suppress("LongParameterList") // State, the grid model and the callbacks the body needs.
@Composable
internal fun LibraryBody(
    state: LibraryUiState,
    model: LibraryGridModel,
    scroller: LibraryScroller,
    bottomPadding: Dp,
    actions: LibraryGridActions,
    searchField: TextFieldState,
    modifier: Modifier = Modifier,
    onBrowseClick: () -> Unit = {},
    onImportClick: () -> Unit = {},
    onGlobalSearch: ((String) -> Unit)? = null,
) {
    // The field itself, not the state's copy of it: the row must keep up with the typing.
    val query =
        searchField.text
            .toString()
            .trim()
            .takeIf { typed -> typed.isNotEmpty() && onGlobalSearch != null }

    val explore: (@Composable () -> Unit)? =
        query?.let { typed ->
            { LibraryExploreRow(query = typed, onClick = { onGlobalSearch?.invoke(typed) }) }
        }

    // What the navigation bar covers: the grid scrolls behind it, and the states centre above it.
    val barPadding = LocalBottomBarPadding.current
    val swipe =
        Modifier.horizontalSwipe(
            state.categorySwitcher.swipeAction(onEvent = actions.onEvent, onSwipeToNext = actions.onSwipeToNext),
        )

    when {
        state.isLoading && !state.hasEntries -> {
            Box(modifier = modifier.fillMaxSize().bottomBarPadding(), contentAlignment = Alignment.Center) {
                DelayedLoadingState()
            }
        }

        state.error != null && !state.hasEntries -> {
            Box(modifier = modifier.fillMaxSize().bottomBarPadding(), contentAlignment = Alignment.Center) {
                ErrorState(
                    title = stringResource(R.string.library_error),
                    onRetry = { actions.onEvent(LibraryEvent.RetryRequested) },
                )
            }
        }

        state.hasEntries -> {
            val edge = LocalTachiSpacing.current.scaled(GridEdge)

            LibrarySectionsGrid(
                model = model,
                actions = actions,
                scroller = scroller,
                contentPadding =
                    PaddingValues(start = edge, top = edge, end = edge, bottom = bottomPadding + barPadding),
                footer = explore,
                modifier = modifier.fillMaxSize().then(swipe),
            )
        }

        // With every category hidden the works are only out of sight.
        state.scope != null || state.isFilterActive || !state.content?.entries.isNullOrEmpty() -> {
            Column(modifier = modifier.fillMaxSize().then(swipe).bottomBarPadding()) {
                LibraryNoResult(modifier = Modifier.weight(1f))
                explore?.let { row ->
                    Box(modifier = Modifier.padding(horizontal = TachiTokens.CardMargin)) { row() }
                }
            }
        }

        else -> {
            LibraryEmpty(
                onBrowse = onBrowseClick,
                onImport = onImportClick,
                isImportEnabled = state.importStatus != LibraryImportStatus.Running,
                modifier = modifier.then(swipe).bottomBarPadding(),
            )
        }
    }
}

internal fun LibraryUiState.isSectionHeaderShown(): Boolean {
    // J2K hides the header when the library is one ungrouped list with nothing to fold.
    val isSingleUngroupedList =
        grouping == LibraryGrouping.UNGROUPED && sections.singleOrNull()?.key == LibraryGroupKey.All

    return !isSingleUngroupedList
}
