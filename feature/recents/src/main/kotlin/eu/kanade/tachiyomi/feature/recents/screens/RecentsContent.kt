package eu.kanade.tachiyomi.feature.recents.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.HistoryResetDialog
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowStyle
import eu.kanade.tachiyomi.feature.recents.components.RecentsCoverGap
import eu.kanade.tachiyomi.feature.recents.components.RecentsGroupHeader
import eu.kanade.tachiyomi.feature.recents.components.RecentsRowHorizontal
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowBody
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowStyle
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadButtons
import eu.kanade.tachiyomi.feature.recents.state.RecentsEntry
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsGroup
import eu.kanade.tachiyomi.feature.recents.state.RecentsSection
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.RecentsWorkDownloads
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.downloadChapter
import eu.kanade.tachiyomi.feature.recents.state.forWork

const val RECENTS_LIST_TAG = "recents_list"

private val LinkArrowSize = 18.dp

@Suppress("LongParameterList", "LongMethod") // The state, its events, the ways out and the top bar buttons.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsContent(
    state: RecentsUiState,
    onEvent: (RecentsEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onViewAll: (RecentsGroup) -> Unit = {},
) {
    var resetTarget by remember { mutableStateOf<HistoryResetTarget?>(null) }
    val historyEvents = remember(onEvent) { { event: HistoryEvent -> onEvent(RecentsEvent.HistoryChanged(event)) } }
    val actions =
        rememberRecentsListActions(
            host = snackbar,
            onEvent = onEvent,
            onWorkClick = onWorkClick,
            onChapterClick = onChapterClick,
            onResetClick = { target -> resetTarget = target },
        )

    RecentsBody(state = state, actions = actions, onViewAll = onViewAll, modifier = modifier.fillMaxSize())

    resetTarget?.let { target ->
        HistoryResetDialog(
            chapterTitle = target.chapterTitle,
            onConfirm = { isWholeSeries ->
                historyEvents(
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

// Reading rows send History events and the other rows Updates events; the ViewModel takes both.
@Composable
private fun rememberRecentsListActions(
    host: SnackbarHostState,
    onEvent: (RecentsEvent) -> Unit,
    onWorkClick: (RecentsWork) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    onResetClick: (HistoryResetTarget) -> Unit,
): RecentsListActions {
    val historyEvents = remember(onEvent) { { event: HistoryEvent -> onEvent(RecentsEvent.HistoryChanged(event)) } }
    val updatesEvents = remember(onEvent) { { event: UpdatesEvent -> onEvent(RecentsEvent.UpdatesChanged(event)) } }
    val historySwipe = rememberHistorySwipeRemoval(host = host, onEvent = historyEvents)
    val readToggle = rememberUpdatesReadToggle(host = host, onEvent = updatesEvents)

    return RecentsListActions(
        history =
            HistoryListActions(
                onEvent = historyEvents,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onResetClick = onResetClick,
                onSwipe = historySwipe,
            ),
        updates =
            UpdatesListActions(
                onEvent = updatesEvents,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onSwipe = readToggle,
            ),
        onLoadMore = { onEvent(RecentsEvent.LoadMore) },
    )
}

@Composable
private fun RecentsBody(
    state: RecentsUiState,
    actions: RecentsListActions,
    onViewAll: (RecentsGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = modifier.fillMaxSize().bottomBarPadding())
        }

        state.hasError -> {
            ErrorState(
                title = stringResource(R.string.recents_error),
                modifier = modifier.fillMaxSize().bottomBarPadding(),
            )
        }

        state.sections.isEmpty() -> {
            EmptyState(
                title =
                    stringResource(
                        if (state.query.isBlank()) R.string.recents_no_recents else R.string.recents_no_results,
                    ),
                modifier = modifier.fillMaxSize().bottomBarPadding(),
                icon = if (state.query.isBlank()) Icons.Outlined.Info else Icons.Default.Search,
            )
        }

        else -> {
            // Each grouping starts at its own top.
            key(state.isGrouped) {
                RecentsList(state = state, actions = actions, onViewAll = onViewAll, modifier = modifier)
            }
        }
    }
}

@Composable
private fun RecentsList(
    state: RecentsUiState,
    actions: RecentsListActions,
    onViewAll: (RecentsGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val styles =
        RecentsRowStyles(
            history =
                HistoryRowStyle(
                    isTitleFirst = state.isTitleFirst,
                    isUniformCovers = state.isUniformCovers,
                    isOutlineOnCovers = state.isOutlineOnCovers,
                    isRemoveButtonShown = state.isRemoveButtonShown,
                    now = state.builtAt,
                    areExtrasShown = false,
                ),
            updates =
                UpdatesRowStyle(
                    isTitleFirst = state.isTitleFirst,
                    isUniformCovers = state.isUniformCovers,
                    isOutlineOnCovers = state.isOutlineOnCovers,
                    isUpdatedTimeShown = true,
                    isSortedByFetch = false,
                    now = state.builtAt,
                ),
        )

    RecentsLoadMoreEffect(listState = listState, hasMore = state.hasMore, onLoadMore = actions.onLoadMore)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(RECENTS_LIST_TAG),
        contentPadding =
            PaddingValues(bottom = LocalTachiSpacing.current.scaled(16.dp) + LocalBottomBarPadding.current),
    ) {
        state.sections.forEach { section ->
            recentsSection(section = section, styles = styles, downloads = state.downloads, actions = actions)
            viewAllFooter(group = section.group, onViewAll = onViewAll)
        }
    }
}

private fun LazyListScope.recentsSection(
    section: RecentsSection,
    styles: RecentsRowStyles,
    downloads: RecentsDownloadButtons,
    actions: RecentsListActions,
) {
    section.group?.let { group ->
        item(key = "group|$group", contentType = "group") {
            RecentsGroupHeader(group = group)
        }
    }

    itemsIndexed(
        items = section.entries,
        key = { _, entry -> entry.key },
        contentType = { _, entry -> entry::class },
    ) { index, entry ->
        RecentsEntryRow(
            entry = entry,
            styles = styles,
            isFirst = index == 0,
            isLast = index == section.entries.lastIndex && section.group?.viewAllLabel() == null,
            downloads = downloads.forWork(entry.downloadChapter().work),
            actions = actions,
        )
    }
}

// J2K ends the grouped New chapters and Continue reading sections with a way to the whole list.
@StringRes
private fun RecentsGroup.viewAllLabel(): Int? =
    when (this) {
        RecentsGroup.NEW_CHAPTERS -> R.string.recents_view_all_updates
        RecentsGroup.CONTINUE_READING -> R.string.recents_view_history
        RecentsGroup.NEW_ADDITIONS -> null
    }

private fun LazyListScope.viewAllFooter(
    group: RecentsGroup?,
    onViewAll: (RecentsGroup) -> Unit,
) {
    val label = group?.viewAllLabel() ?: return

    item(key = "footer|$group", contentType = "footer") {
        ViewAllLink(label = label, onClick = { onViewAll(group) })
    }
}

// J2K's footer, in the column of the rows' text, closes the card of its section.
@Composable
private fun ViewAllLink(
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val textStart =
        spacing.scaled(RecentsRowHorizontal) + TachiTokens.LargeCover.width + spacing.scaled(RecentsCoverGap)

    Row(
        modifier =
            modifier
                .tachiCardRow(isFirst = false, isLast = true)
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = textStart, end = spacing.scaled(RecentsRowHorizontal)),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(LinkArrowSize),
        )
    }
}

@Suppress("LongParameterList") // The entry, where it sits on its card, and what every row of the list shares.
@Composable
private fun RecentsEntryRow(
    entry: RecentsEntry,
    styles: RecentsRowStyles,
    isFirst: Boolean,
    isLast: Boolean,
    downloads: RecentsWorkDownloads,
    actions: RecentsListActions,
    modifier: Modifier = Modifier,
) {
    when (entry) {
        is RecentsEntry.Reading -> {
            SwipeableHistoryRow(
                item = entry.item,
                isExpanded = false,
                style = styles.history,
                isFirst = isFirst,
                isLast = isLast,
                actions = actions.history,
                modifier = modifier,
                downloads = downloads,
            )
        }

        is RecentsEntry.NewChapter -> {
            SwipeableUpdatesRow(
                item = entry.item,
                isExpanded = false,
                style = styles.updates,
                isFirst = isFirst,
                isLast = isLast,
                actions = actions.updates,
                modifier = modifier,
                body = UpdatesRowBody.FetchedAndUpdated,
                downloads = downloads,
            )
        }

        is RecentsEntry.Addition -> {
            SwipeableUpdatesRow(
                item = entry.item,
                isExpanded = false,
                style = styles.updates,
                isFirst = isFirst,
                isLast = isLast,
                actions = actions.updates,
                modifier = modifier,
                body = UpdatesRowBody.Added(entry.dateAdded),
                downloads = downloads,
            )
        }
    }
}
