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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState

private const val OFFERED_TITLE_KEY = "offered"

private val CardGap = 12.dp
private val TitleTop = 20.dp
private val ListEnd = 16.dp

/** A card for each tracker that follows the work, over the others it could be added to. */
@Composable
internal fun TrackerList(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
) {
    // J2K reads a tracker again after its entry was opened in the browser, where the user may have changed it.
    var openedInBrowser by rememberSaveable { mutableStateOf<Int?>(null) }

    LifecycleResumeEffect(actions) {
        openedInBrowser?.let { syncId -> actions.onEvent(TrackingSheetEvent.BrowserReturned(syncId)) }
        openedInBrowser = null
        onPauseOrDispose {
            // Nothing to stop: the refresh is one event.
        }
    }

    LazyColumn(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = scaled(ListEnd))) {
        linkedTrackers(
            state = state,
            actions = actions,
            onOpenBrowser = { syncId -> openedInBrowser = syncId },
        )

        if (state.offered.isNotEmpty()) offeredTrackers(state = state, actions = actions)
    }
}

private fun LazyListScope.linkedTrackers(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
    onOpenBrowser: (Int) -> Unit,
) {
    itemsIndexed(state.linked, key = { _, item -> item.syncId }) { index, item ->
        TrackerCard(
            item = item,
            status = TrackerCardStatus(isBusy = item.syncId in state.busy, isFailed = item.syncId in state.failed),
            actions = actions,
            modifier = Modifier.placedIn(this).cardGap(hasGap = index > 0),
            onOpenBrowser = { onOpenBrowser(item.syncId) },
        )
    }
}

private fun LazyListScope.offeredTrackers(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
) {
    val offered = state.offered
    val hasLinked = state.linked.isNotEmpty()

    item(key = OFFERED_TITLE_KEY) {
        TachiGroupTitle(
            title =
                stringResource(
                    if (hasLinked) R.string.tracking_also_track_on else R.string.tracking_track_on,
                ),
            modifier =
                Modifier
                    .placedIn(this)
                    .padding(horizontal = TachiTokens.CardMargin)
                    .padding(top = if (hasLinked) scaled(TitleTop) else 0.dp),
        )
    }

    itemsIndexed(offered, key = { _, item -> item.syncId }) { index, item ->
        UnlinkedTrackerRow(
            item = item,
            isBusy = item.syncId in state.busy,
            onEvent = actions.onEvent,
            modifier =
                Modifier
                    .placedIn(this)
                    .tachiCardRow(isFirst = index == 0, isLast = index == offered.lastIndex),
        )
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
