package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import eu.kanade.tachiyomi.feature.recents.components.HistoryResetDialog
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowStyle
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import eu.kanade.tachiyomi.feature.recents.state.forWork
import eu.kanade.tachiyomi.feature.recents.state.isExpanded

const val HISTORY_LIST_TAG = "history_list"

@Suppress("LongParameterList", "LongMethod") // The state, its events, the two ways out and the options button.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryContent(
    state: HistoryUiState,
    onEvent: (HistoryEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    var resetTarget by remember { mutableStateOf<HistoryResetTarget?>(null) }
    val swipe = rememberHistorySwipeRemoval(host = snackbar, onEvent = onEvent)

    HistoryBody(
        state = state,
        actions =
            HistoryListActions(
                onEvent = onEvent,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onResetClick = { target -> resetTarget = target },
                onSwipe = swipe,
            ),
        modifier = modifier.fillMaxSize(),
    )

    resetTarget?.let { target ->
        HistoryResetDialog(
            chapterTitle = target.chapterTitle,
            onConfirm = { isWholeSeries ->
                onEvent(
                    if (isWholeSeries) {
                        HistoryEvent.WorkHistoryRemoved(target.work)
                    } else {
                        HistoryEvent.ChapterHistoryRemoved(work = target.work, chapterPath = target.chapterPath)
                    },
                )
                resetTarget = null
            },
            onDismiss = { resetTarget = null },
        )
    }
}

@Composable
private fun HistoryBody(
    state: HistoryUiState,
    actions: HistoryListActions,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = modifier.fillMaxSize().bottomBarPadding())
        }

        state.hasError -> {
            ErrorState(
                title = stringResource(R.string.recents_history_error),
                modifier = modifier.fillMaxSize().bottomBarPadding(),
            )
        }

        state.items.isEmpty() -> {
            EmptyState(
                title =
                    stringResource(
                        if (state.query.isBlank()) R.string.recents_no_history else R.string.recents_no_results,
                    ),
                modifier = modifier.fillMaxSize().bottomBarPadding(),
                icon = if (state.query.isBlank()) Icons.Outlined.Info else Icons.Default.Search,
            )
        }

        else -> {
            HistoryList(state = state, actions = actions, modifier = modifier)
        }
    }
}

@Composable
private fun HistoryList(
    state: HistoryUiState,
    actions: HistoryListActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val style =
        remember(key1 = state.isTitleFirst, key2 = state.isRemoveButtonShown, key3 = state.builtAt) {
            HistoryRowStyle(
                isTitleFirst = state.isTitleFirst,
                isUniformCovers = state.isUniformCovers,
                isOutlineOnCovers = state.isOutlineOnCovers,
                isRemoveButtonShown = state.isRemoveButtonShown,
                now = state.builtAt,
            )
        }

    RecentsLoadMoreEffect(
        listState = listState,
        hasMore = state.hasMore,
        onLoadMore = { actions.onEvent(HistoryEvent.LoadMore) },
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(HISTORY_LIST_TAG),
        contentPadding =
            PaddingValues(bottom = LocalTachiSpacing.current.scaled(16.dp) + LocalBottomBarPadding.current),
    ) {
        itemsIndexed(items = state.items, key = { _, item -> item.key }) { index, item ->
            SwipeableHistoryRow(
                item = item,
                isExpanded = state.isExpanded(item),
                style = style,
                isFirst = index == 0,
                isLast = index == state.items.lastIndex,
                actions = actions,
                downloads = state.downloads.forWork(item.work.key),
            )
        }
    }
}
