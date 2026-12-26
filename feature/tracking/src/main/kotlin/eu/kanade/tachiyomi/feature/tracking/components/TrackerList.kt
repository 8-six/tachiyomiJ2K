package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState

private val CardGap = 8.dp
private val ListEnd = 16.dp

/** The listed trackers over the folded ones the user could still log in to. */
@Composable
internal fun TrackerList(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
) {
    // J2K reads a tracker again after its entry was opened in the browser, where the user may have changed it.
    var openedInBrowser by rememberSaveable { mutableStateOf<Int?>(null) }
    var isMoreShown by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(actions) {
        openedInBrowser?.let { syncId -> actions.onEvent(TrackingSheetEvent.BrowserReturned(syncId)) }
        openedInBrowser = null
        onPauseOrDispose {
            // Nothing to stop: the refresh is one event.
        }
    }

    LazyColumn(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = scaled(ListEnd))) {
        listedTrackers(
            state = state,
            actions = actions,
            onOpenBrowser = { syncId -> openedInBrowser = syncId },
        )

        if (state.offered.isNotEmpty()) {
            offeredTrackers(
                state = state,
                actions = actions,
                isExpanded = isMoreShown,
                onToggle = { isMoreShown = !isMoreShown },
            )
        }
    }
}

// Every linked tracker is a card of its own; the ones to add next to each other share one.
private fun LazyListScope.listedTrackers(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
    onOpenBrowser: (Int) -> Unit,
) {
    val listed = state.listed

    itemsIndexed(listed, key = { _, item -> item.syncId }) { index, item ->
        val isBusy = item.syncId in state.busy

        if (item.entry != null) {
            TrackerCard(
                item = item,
                status = TrackerCardStatus(isBusy = isBusy, isFailed = item.syncId in state.failed),
                actions = actions,
                modifier = Modifier.placedIn(this).cardGap(hasGap = index > 0),
                onOpenBrowser = { onOpenBrowser(item.syncId) },
            )
        } else {
            val isFirst = index == 0 || listed[index - 1].entry != null
            val isLast = index == listed.lastIndex || listed[index + 1].entry != null

            UnlinkedTrackerRow(
                item = item,
                isBusy = isBusy,
                onEvent = actions.onEvent,
                modifier =
                    Modifier
                        .placedIn(this)
                        .cardGap(hasGap = isFirst && index > 0)
                        .tachiCardRow(isFirst = isFirst, isLast = isLast),
            )
        }
    }
}

private fun LazyListScope.offeredTrackers(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
    isExpanded: Boolean,
    onToggle: () -> Unit,
) {
    val offered = state.offered

    item(key = TRACKER_MORE_TRACKERS_TAG) {
        MoreTrackersRow(
            isExpanded = isExpanded,
            onToggle = onToggle,
            modifier =
                Modifier
                    .placedIn(this)
                    .cardGap(hasGap = true)
                    .tachiCardRow(isFirst = true, isLast = !isExpanded),
        )
    }

    if (isExpanded) {
        itemsIndexed(offered, key = { _, item -> item.syncId }) { index, item ->
            UnlinkedTrackerRow(
                item = item,
                isBusy = item.syncId in state.busy,
                onEvent = actions.onEvent,
                modifier =
                    Modifier.placedIn(this).tachiCardRow(isFirst = false, isLast = index == offered.lastIndex),
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun Modifier.cardGap(hasGap: Boolean): Modifier =
    if (hasGap) padding(top = LocalTachiSpacing.current.scaled(CardGap)) else this

// Rows fade in and slide to their place, unless the user asked for less motion.
@Composable
@ReadOnlyComposable
private fun Modifier.placedIn(scope: LazyItemScope): Modifier =
    if (LocalReduceMotion.current) this else with(scope) { animateItem() }
