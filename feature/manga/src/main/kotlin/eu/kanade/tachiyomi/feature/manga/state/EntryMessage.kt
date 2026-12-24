package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue

/** A one-time note the screen shows, then reports with [EntryWorkEvent.MessageShown]. */
sealed interface EntryMessage {
    /**
     * [reason] is the source's own message, when it gave one. [hasWebView] offers the work's page in the WebView, as
     * J2K does for any web source; [webIssue] says why when the site asks for a Cloudflare check or a login.
     */
    data class RefreshFailed(
        val reason: String?,
        val webIssue: CatalogWebIssue? = null,
        val hasWebView: Boolean = false,
    ) : EntryMessage

    data object SourceUnavailable : EntryMessage

    data object TrackingRefreshed : EntryMessage

    data object TrackingRefreshFailed : EntryMessage

    /** The edits were saved, but the service did not give the chosen cover. */
    data object CoverNotSaved : EntryMessage

    data class DetailsSynced(
        val result: EntrySyncResult,
    ) : EntryMessage

    data object LinkUnavailable : EntryMessage

    /** The work left the library; [EntryWorkEvent.RemovalUndone] puts it back. */
    data object RemovedFromLibrary : EntryMessage

    /** One chapter was marked; [EntryWorkEvent.ReadUndone] puts it back as it was. */
    data class ChapterMarked(
        val path: String,
        val isRead: Boolean,
    ) : EntryMessage

    /** [chapters] went into the book; [skipped] were not downloaded or could not be read. */
    data class EpubExported(
        val chapters: Int,
        val skipped: Int,
    ) : EntryMessage

    /** No chapter of the choice is downloaded, so there is nothing to put in a book. */
    data object EpubNothingToExport : EntryMessage

    /** [reason] is the system's message, when it gave one. */
    data class EpubExportFailed(
        val reason: String?,
    ) : EntryMessage
}
