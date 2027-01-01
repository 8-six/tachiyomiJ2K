package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTipCard
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.RecentsItemRow
import eu.kanade.tachiyomi.feature.recents.components.RecentsRowActions
import eu.kanade.tachiyomi.feature.recents.components.TomorrowCovers
import eu.kanade.tachiyomi.feature.recents.components.TomorrowRow
import eu.kanade.tachiyomi.feature.recents.components.dayTitle
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsDates
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsRow
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.TOMORROW_KEY
import eu.kanade.tachiyomi.feature.recents.state.forWork
import eu.kanade.tachiyomi.feature.recents.state.rows
import java.time.LocalDate

const val RECENTS_SWIPE_TIP_TAG = "recents_swipe_tip"
const val RECENTS_LIST_TAG = "recents_list"

private const val TIP_KEY = "tip"
private val ListBottom = 16.dp

@Composable
internal fun RecentsList(
    state: RecentsUiState,
    actions: RecentsRowActions,
    bottomRoom: Dp,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val dates = rememberRecentsDates()
    val rows =
        remember(state.days, state.isJoined, state.openKeys) {
            state.days.map { day -> day.date to day.rows(isJoined = state.isJoined, openKeys = state.openKeys) }
        }

    RecentsLoadMoreEffect(
        listState = listState,
        hasMore = state.hasMore,
        readLimit = state.readLimit,
        onLoadMore = { actions.onEvent(RecentsEvent.LoadMore) },
    )
    KeepTopEffect(listState = listState, hasTip = state.isSwipeTipShown, hasTomorrow = state.tomorrow.isNotEmpty())

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(RECENTS_LIST_TAG),
        contentPadding = PaddingValues(bottom = scaled(ListBottom) + LocalBottomBarPadding.current + bottomRoom),
    ) {
        if (state.isSwipeTipShown) {
            item(key = TIP_KEY, contentType = TIP_KEY) {
                TachiTipCard(
                    text = stringResource(R.string.recents_swipe_tip),
                    onDismiss = { actions.onEvent(RecentsEvent.SwipeTipDismissed) },
                    modifier = tachiRowMotion().padding(top = scaled(8.dp)).testTag(RECENTS_SWIPE_TIP_TAG),
                )
            }
        }

        if (state.tomorrow.isNotEmpty()) tomorrow(state = state, actions = actions)

        for ((date, dayRows) in rows) {
            heading(date) { dates.dayTitle(date = date, today = state.today) }
            dayRows(rows = dayRows, state = state, actions = actions)
        }
    }
}

// The list holds on to its first row, so what comes in over it would be out of sight.
@Composable
private fun KeepTopEffect(
    listState: LazyListState,
    hasTip: Boolean,
    hasTomorrow: Boolean,
) {
    SideEffect(hasTip to hasTomorrow) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
            listState.requestScrollToItem(0)
        }
    }
}

private fun LazyListScope.tomorrow(
    state: RecentsUiState,
    actions: RecentsRowActions,
) {
    val isOpen = TOMORROW_KEY in state.openKeys && state.tomorrow.size > 1

    item(key = "$TOMORROW_KEY|title", contentType = "heading") {
        TachiSectionTitle(title = stringResource(R.string.recents_tomorrow), modifier = tachiRowMotion())
    }

    item(key = TOMORROW_KEY, contentType = TOMORROW_KEY) {
        TomorrowRow(
            releases = state.tomorrow,
            isOpen = isOpen,
            isOutlined = state.isOutlineOnCovers,
            onToggle = { actions.onEvent(RecentsEvent.ItemToggled(TOMORROW_KEY)) },
            onWorkClick = actions.links.onWork,
            modifier = tachiRowMotion(),
        )
    }

    if (isOpen) {
        item(key = "$TOMORROW_KEY|covers", contentType = "covers") {
            TomorrowCovers(releases = state.tomorrow, onWorkClick = actions.links.onWork, modifier = tachiRowMotion())
        }
    }
}

private fun LazyListScope.heading(
    date: LocalDate,
    title: @Composable () -> String,
) {
    item(key = "day|$date", contentType = "heading") { TachiSectionTitle(title = title(), modifier = tachiRowMotion()) }
}

private fun LazyListScope.dayRows(
    rows: List<RecentsRow>,
    state: RecentsUiState,
    actions: RecentsRowActions,
) {
    itemsIndexed(
        items = rows,
        key = { _, row -> row.key },
        contentType = { _, row -> row::class.simpleName },
    ) { index, row ->
        RecentsItemRow(
            row = row,
            downloads = state.downloads.forWork(row.item.work.key),
            isOutlined = state.isOutlineOnCovers,
            isFirst = index == 0,
            isLast = index == rows.lastIndex,
            actions = actions,
            modifier = tachiRowMotion(),
        )
    }
}
