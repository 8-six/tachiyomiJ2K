package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.LazyReorder
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.lazyDraggedRow
import eu.kanade.tachiyomi.core.ui.components.lazyReorderHandle
import eu.kanade.tachiyomi.core.ui.components.liftedCardShape
import eu.kanade.tachiyomi.core.ui.components.reorderActions
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.TrackerPriorityRow
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerOrder
import eu.kanade.tachiyomi.feature.tracking.state.toOrder
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The trackers details come from, first to last, as rows of the page: a drag reorders them and a press opens one. */
internal fun LazyListScope.trackerPriorityItems(
    order: TrackerOrder,
    reorder: LazyReorder,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    item {
        TachiGroupTitle(
            title = stringResource(R.string.tracker_details_per_tracker),
            modifier = Modifier.padding(horizontal = TachiTokens.CardMargin),
        )
    }

    itemsIndexed(order.rows, key = { _, tracker -> tracker.key }) { index, _ ->
        ReorderableTracker(index = index, order = order, reorder = reorder, onEvent = onEvent)
    }
}

@Composable
private fun LazyItemScope.ReorderableTracker(
    index: Int,
    order: TrackerOrder,
    reorder: LazyReorder,
    onEvent: (TrackerDetailsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tracker = order.rows.getOrNull(index) ?: return
    // The drag outlives recompositions, so it reads the newest order and callback through these.
    val currentOrder by rememberUpdatedState(order)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val save = {
        currentOnEvent(TrackerDetailsEvent.OrderSaved(TrackerDetailsOrder.TRACKERS, currentOrder.rows.toOrder()))
    }

    val placement =
        if (reorder.draggedKey == tracker.key) {
            Modifier.lazyDraggedRow(reorder = reorder, card = liftedCardShape())
        } else {
            tachiRowMotion()
        }

    Box(
        modifier =
            modifier.then(placement).reorderActions(
                labels = stringResource(UiR.string.ui_move_up) to stringResource(UiR.string.ui_move_down),
                index = index,
                lastIndex = order.rows.lastIndex,
            ) { to ->
                order.move(index = index, to = to)
                save()
            },
    ) {
        TrackerPriorityRow(
            tracker = tracker,
            onClick = { onEvent(TrackerDetailsEvent.TrackerOpened(tracker.syncId)) },
            modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == order.rows.lastIndex),
            handleModifier =
                Modifier.lazyReorderHandle(
                    key = tracker.key,
                    reorder = reorder,
                    onMove = { from, to -> currentOrder.trade(from = from as String, to = to as String) },
                    onEnd = { isDropped -> if (isDropped) save() else currentOrder.cancel() },
                ),
        )
    }
}
