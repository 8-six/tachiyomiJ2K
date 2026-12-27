package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

@Immutable
data class TrackingSheetUiState(
    val isLoading: Boolean = true,
    /** Every tracker that can follow the work, the logged-in ones first. */
    val items: List<TrackerItem> = emptyList(),
    /** Trackers with a call in flight, which show J2K's progress over their logo. */
    val busy: Set<Int> = emptySet(),
    /** Trackers whose last call failed, which show their title in the error color as Komikku does. */
    val failed: Set<Int> = emptySet(),
    /** Whether the linked trackers are being read again, which turns the refresh button off. */
    val isRefreshing: Boolean = false,
    val search: TrackSearchState? = null,
    val dialog: TrackingDialog? = null,
    val message: TrackingMessage? = null,
    /** The page of a browser login to open. */
    val authUrl: String? = null,
) {
    /** The trackers that follow the work, each on a card of its own. */
    val linked: List<TrackerItem>
        get() = items.filter { item -> item.isLinked }

    /** The other trackers, to add the work to or log in to first. */
    val offered: List<TrackerItem>
        get() = items.filterNot { item -> item.isLinked }

    /** How many trackers link the work, J2K's "Tracked" state of the details button. */
    val linkedCount: Int
        get() = linked.size
}

fun TrackingSheetUiState.item(syncId: Int): TrackerItem? = items.firstOrNull { it.syncId == syncId }
