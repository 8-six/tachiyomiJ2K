package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardPlace
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.HistoryChapterRow
import eu.kanade.tachiyomi.feature.recents.components.HistoryResetDialog
import eu.kanade.tachiyomi.feature.recents.components.HistoryRow
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowActions
import eu.kanade.tachiyomi.feature.recents.components.RecentsDates
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeading
import eu.kanade.tachiyomi.feature.recents.components.RecentsKindFilterMenu
import eu.kanade.tachiyomi.feature.recents.components.RecentsSearchBar
import eu.kanade.tachiyomi.feature.recents.components.dayTitle
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsDates
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import eu.kanade.tachiyomi.feature.recents.state.isExpanded
import java.time.LocalDate
import eu.kanade.tachiyomi.core.ui.R as UiR

const val HISTORY_LIST_TAG = "history_list"

private val ListBottom = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryContent(
    state: HistoryUiState,
    onEvent: (HistoryEvent) -> Unit,
    links: RecentsLinks,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val removal = rememberHistoryRemoval(host = snackbar, onEvent = onEvent)
    var resetTarget by remember { mutableStateOf<HistoryResetTarget?>(null) }
    val actions =
        remember(onEvent, links, removal) {
            HistoryRowActions(
                onEvent = onEvent,
                links = links,
                onRemove = removal,
                onReset = { item, chapter ->
                    resetTarget =
                        HistoryResetTarget(
                            work = item.work.key,
                            chapterPath = chapter.path,
                            chapterTitle = chapter.title,
                        )
                },
            )
        }

    TachiScaffold(
        modifier = modifier,
        topBar = { HistoryTopBar(state = state, onEvent = onEvent, onBack = onBack) },
        snackbarHost = { TachiSnackbarHost(hostState = snackbar) },
    ) { padding ->
        HistoryBody(state = state, actions = actions, padding = padding)
    }

    resetTarget?.let { target ->
        HistoryResetDialog(
            chapterTitle = target.chapterTitle,
            onConfirm = { isWholeSeries ->
                resetTarget = null
                onEvent(target.removal(isWholeSeries))
            },
            onDismiss = { resetTarget = null },
        )
    }
}

private fun HistoryResetTarget.removal(isWholeSeries: Boolean): HistoryEvent =
    if (isWholeSeries) {
        HistoryEvent.WorkRemoved(work)
    } else {
        HistoryEvent.ChaptersRemoved(work = work, chapterPaths = listOf(chapterPath))
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryTopBar(
    state: HistoryUiState,
    onEvent: (HistoryEvent) -> Unit,
    onBack: () -> Unit,
) {
    Column {
        TachiTopBar(
            title = stringResource(R.string.recents_history),
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.ui_back),
                    onClick = onBack,
                )
            },
            actions = {
                if (state.hasNovels) {
                    RecentsKindFilterMenu(
                        selected = state.kindFilter,
                        onPick = { kind -> onEvent(HistoryEvent.KindPicked(kind)) },
                    )
                }
            },
        )
        RecentsSearchBar(
            query = state.query,
            hint = stringResource(R.string.recents_search_history),
            onQueryChange = { query -> onEvent(HistoryEvent.QueryChanged(query)) },
            modifier = Modifier.tachiSearchCardPlace(),
        )
    }
}

@Composable
private fun HistoryBody(
    state: HistoryUiState,
    actions: HistoryRowActions,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val place = modifier.padding(padding).fillMaxSize()
    val isCut = state.query.isNotBlank() || state.kindFilter.kind != null

    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = place)
        }

        state.hasError -> {
            ErrorState(title = stringResource(R.string.recents_history_error), modifier = place)
        }

        state.items.isEmpty() && state.hasMore -> {
            RecentsLoadMoreOnEmptyEffect(
                readLimit = state.readLimit,
                onLoadMore = { actions.onEvent(HistoryEvent.LoadMore) },
            )
            DelayedLoadingState(modifier = place)
        }

        state.items.isEmpty() -> {
            EmptyState(
                title = stringResource(if (isCut) R.string.recents_no_results else R.string.recents_no_history),
                icon = if (isCut) Icons.Default.Search else Icons.Outlined.Info,
                modifier = place,
            )
        }

        else -> {
            HistoryList(state = state, actions = actions, padding = padding, modifier = modifier)
        }
    }
}

@Composable
private fun HistoryList(
    state: HistoryUiState,
    actions: HistoryRowActions,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val dates = rememberRecentsDates()

    RecentsLoadMoreEffect(
        listState = listState,
        hasMore = state.hasMore,
        readLimit = state.readLimit,
        onLoadMore = { actions.onEvent(HistoryEvent.LoadMore) },
    )
    LazyColumn(
        state = listState,
        modifier = modifier.padding(top = padding.calculateTopPadding()).fillMaxSize().testTag(HISTORY_LIST_TAG),
        contentPadding = padding.belowBar(end = scaled(ListBottom)),
    ) {
        for ((date, items) in state.days) {
            historyDay(date = date, items = items, state = state, dates = dates, actions = actions)
        }
    }
}

/** The room of a page's list, which starts under its bar and runs behind the system's navigation. */
@Composable
@ReadOnlyComposable
internal fun PaddingValues.belowBar(end: Dp): PaddingValues {
    val direction = LocalLayoutDirection.current

    return PaddingValues(
        start = calculateStartPadding(direction),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding() + end,
    )
}

private fun LazyListScope.historyDay(
    date: LocalDate,
    items: List<HistoryItem>,
    state: HistoryUiState,
    dates: RecentsDates,
    actions: HistoryRowActions,
) {
    item(key = "day|$date", contentType = "heading") {
        RecentsHeading(title = dates.dayTitle(date = date, today = state.today), modifier = tachiRowMotion())
    }

    items.forEachIndexed { index, item ->
        val isOpen = state.isExpanded(item)
        val isLastItem = index == items.lastIndex

        item(key = item.key, contentType = "work") {
            HistoryRow(
                item = item,
                isOpen = isOpen,
                isOutlined = state.isOutlineOnCovers,
                isFirst = index == 0,
                isLast = isLastItem && !isOpen,
                dates = dates,
                actions = actions,
                modifier = tachiRowMotion(),
            )
        }

        if (isOpen) {
            items(
                items = item.readChapters,
                key = { chapter -> "${item.key}|${chapter.path}" },
                contentType = { "chapter" },
            ) { chapter ->
                HistoryChapterRow(
                    item = item,
                    chapter = chapter,
                    isLast = isLastItem && chapter == item.readChapters.last(),
                    dates = dates,
                    actions = actions,
                    modifier = tachiRowMotion(),
                )
            }
        }
    }
}

@Preview
@Composable
private fun HistoryContentPreview() {
    TachiTheme(dynamicColor = false) {
        HistoryContent(
            state = HistoryUiState(today = LocalDate.ofEpochDay(0), isLoading = false),
            onEvent = {},
            links = RecentsLinks(),
            onBack = {},
        )
    }
}
