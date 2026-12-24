package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.MediaKind

/** The work's own actions on the details screen. */
sealed interface EntryWorkEvent {
    /** J2K's favorite button: removes the work, or adds it as the default category setting says. */
    data object FavoriteToggled : EntryWorkEvent

    data class CategoriesPicked(
        val names: Set<String>,
    ) : EntryWorkEvent

    /** J2K's "New category" on its category sheet. */
    data class CategoryCreated(
        val name: String,
    ) : EntryWorkEvent

    data object CategoryPickDismissed : EntryWorkEvent

    data object RemovalUndone : EntryWorkEvent

    data object ReadUndone : EntryReadMarkEvent

    /** J2K's pull to refresh: details and chapters from the source. */
    data object Refreshed : EntryRefreshEvent

    /** The read button of a fully read work starts it over: every chapter becomes unread. */
    data class RereadStarted(
        /** Runs once every chapter is unread, so the reader opens on the reset state. */
        val then: () -> Unit,
    ) : EntryWorkEvent

    data object Shared : EntryWorkEvent

    data object OpenedInBrowser : EntryWorkEvent

    /** A failed refresh opened the work's page in the WebView; the work refreshes once when the screen shows again. */
    data object RefreshWebViewOpened : EntryRefreshEvent

    data object LinkHandled : EntryWorkEvent

    /** J2K's answer about downloads of chapters the source removed, kept for later with [isRemembered]. */
    data class RemovedDownloadsAnswered(
        val isDeleted: Boolean,
        val isRemembered: Boolean,
    ) : EntryRefreshEvent

    data object MessageShown : EntryReadMarkEvent

    /** J2K's long press on the favorite button, or "Edit categories" in its menu: the category sheet for this work. */
    data object CategoriesEditOpened : EntryWorkEvent

    /** A tap on the description or its More and Less buttons. */
    data object DescriptionToggled : EntryWorkEvent

    /**
     * J2K's "Read as book" or "Read as comic" for a Local work: stores it as [kind] and locks that choice, so the start
     * repair and later scans keep it.
     */
    data class ReadAs(
        val kind: MediaKind,
    ) : EntryWorkEvent

    /** The cover loaded and [accent] is its main color, or null when it has none. */
    data class CoverAccentRead(
        val accent: Int?,
    ) : EntryWorkEvent
}
