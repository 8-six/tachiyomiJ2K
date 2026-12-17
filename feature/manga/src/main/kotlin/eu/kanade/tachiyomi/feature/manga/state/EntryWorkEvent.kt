package eu.kanade.tachiyomi.feature.manga.state

/** The work's own actions on the details screen. */
sealed interface EntryWorkEvent {
    /** J2K's favorite button: removes the work, or adds it as the default category setting says. */
    data object FavoriteToggled : EntryWorkEvent

    data class CategoriesPicked(
        val names: Set<String>,
    ) : EntryWorkEvent

    data object CategoryPickDismissed : EntryWorkEvent

    data object RemovalUndone : EntryWorkEvent

    /** J2K's pull to refresh: details and chapters from the source. */
    data object Refreshed : EntryWorkEvent

    data object Shared : EntryWorkEvent

    data object OpenedInBrowser : EntryWorkEvent

    data object LinkHandled : EntryWorkEvent

    data object MessageShown : EntryWorkEvent
}
