package eu.kanade.tachiyomi.feature.manga.state

/** The tracking entries of the overflow menu. */
sealed interface EntryTrackingEvent : EntryWorkEvent {
    data object Refreshed : EntryTrackingEvent

    data object DetailsSyncRequested : EntryTrackingEvent

    /** J2K's "Preferred service for details" opens its pick. */
    data object PreferredServiceRequested : EntryTrackingEvent

    data class PreferredServicePicked(
        val id: Int,
    ) : EntryTrackingEvent

    data object PreferredServiceDismissed : EntryTrackingEvent
}
