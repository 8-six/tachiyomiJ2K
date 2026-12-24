package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

@Immutable
data class TrackingSheetUiState(
    val isLoading: Boolean = true,
    val items: List<TrackerItem> = emptyList(),
    /** Trackers with a call in flight, which show J2K's progress over their logo. */
    val busy: Set<Int> = emptySet(),
    /** Trackers whose last call failed, which show their title in the error color as Komikku does. */
    val failed: Set<Int> = emptySet(),
    /** Whether the linked trackers are being read again, which turns the refresh button off. */
    val isRefreshing: Boolean = false,
    /** Whether the sheet shows the editor of every linked tracker instead of the cards. */
    val isEditing: Boolean = false,
    val search: TrackSearchState? = null,
    val dialog: TrackingDialog? = null,
    val message: TrackingMessage? = null,
    /** The page of a browser login to open. */
    val authUrl: String? = null,
) {
    /** How many logged-in trackers link the work, J2K's "Tracked" state of the details button. */
    val linkedCount: Int
        get() = items.count { item -> item.isLogged && item.entry != null }
}

fun TrackingSheetUiState.item(syncId: Int): TrackerItem? = items.firstOrNull { it.syncId == syncId }
