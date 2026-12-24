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
    /** The trackers the sheet opens with, as J2K: the logged-in ones; with none, each one offers its login. */
    val listed: List<TrackerItem>
        get() = items.filter { item -> item.isLogged }.ifEmpty { items }

    /** The logged-out trackers behind "Add another tracker". */
    val offered: List<TrackerItem>
        get() = if (items.any { item -> item.isLogged }) items.filterNot { item -> item.isLogged } else emptyList()

    /** How many logged-in trackers link the work, J2K's "Tracked" state of the details button. */
    val linkedCount: Int
        get() = items.count { item -> item.isLogged && item.entry != null }
}

fun TrackingSheetUiState.item(syncId: Int): TrackerItem? = items.firstOrNull { it.syncId == syncId }
