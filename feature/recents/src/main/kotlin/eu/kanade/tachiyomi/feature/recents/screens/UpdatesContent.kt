package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.UpdatesDayHeader
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowStyle
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesSection
import eu.kanade.tachiyomi.feature.recents.state.UpdatesUiState
import eu.kanade.tachiyomi.feature.recents.state.forWork
import eu.kanade.tachiyomi.feature.recents.state.isExpanded

@Suppress("LongParameterList", "LongMethod") // The state, its events, the two ways out and the options button.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesContent(
    state: UpdatesUiState,
    onEvent: (UpdatesEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val swipe = rememberUpdatesReadToggle(host = snackbar, onEvent = onEvent)

    UpdatesBody(
        state = state,
        actions =
            UpdatesListActions(
                onEvent = onEvent,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onSwipe = swipe,
            ),
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
private fun UpdatesBody(
    state: UpdatesUiState,
    actions: UpdatesListActions,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = modifier.fillMaxSize().bottomBarPadding())
        }

        state.hasError -> {
            ErrorState(
                title = stringResource(R.string.recents_updates_error),
                modifier = modifier.fillMaxSize().bottomBarPadding(),
            )
        }

        state.sections.isEmpty() -> {
            EmptyState(
                title =
                    stringResource(
                        if (state.query.isBlank()) R.string.recents_no_updates else R.string.recents_no_results,
                    ),
                modifier = modifier.fillMaxSize().bottomBarPadding(),
                icon = if (state.query.isBlank()) Icons.Outlined.Info else Icons.Default.Search,
            )
        }

        else -> {
            UpdatesList(state = state, actions = actions, modifier = modifier)
        }
    }
}

@Composable
private fun UpdatesList(
    state: UpdatesUiState,
    actions: UpdatesListActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val style =
        UpdatesRowStyle(
            isTitleFirst = state.isTitleFirst,
            isUniformCovers = state.isUniformCovers,
            isOutlineOnCovers = state.isOutlineOnCovers,
            isUpdatedTimeShown = state.isUpdatedTimeShown,
            isSortedByFetch = state.isSortedByFetch,
            now = state.builtAt,
        )

    RecentsLoadMoreEffect(
        listState = listState,
        hasMore = state.hasMore,
        onLoadMore = { actions.onEvent(UpdatesEvent.LoadMore) },
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(bottom = LocalTachiSpacing.current.scaled(16.dp) + LocalBottomBarPadding.current),
    ) {
        state.sections.forEachIndexed { index, section ->
            updatesSection(
                section = section,
                state = state,
                style = style,
                actions = actions,
                isFirst = index == 0,
            )
        }
    }
}

@Suppress("LongParameterList") // The section, the whole state, its style, its actions and its position.
private fun LazyListScope.updatesSection(
    section: UpdatesSection,
    state: UpdatesUiState,
    style: UpdatesRowStyle,
    actions: UpdatesListActions,
    isFirst: Boolean,
) {
    item(key = "day|${section.day}", contentType = "day") {
        UpdatesDayHeader(
            day = section.day,
            seriesCount = section.seriesCount,
            now = style.now,
            lastUpdatedAt = state.lastUpdatedAt,
            isFirst = isFirst,
        )
    }

    itemsIndexed(
        items = section.items,
        key = { _, item -> item.key },
        contentType = { _, _ -> "update" },
    ) { index, item ->
        SwipeableUpdatesRow(
            item = item,
            isExpanded = state.isExpanded(item),
            style = style,
            isFirst = index == 0,
            isLast = index == section.items.lastIndex,
            actions = actions,
            downloads = state.downloads.forWork(item.work.key),
        )
    }
}
