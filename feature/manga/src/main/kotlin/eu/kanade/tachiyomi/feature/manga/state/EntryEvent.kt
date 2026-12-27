package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.download.ChapterDownload

/**
 * What the ViewModel feeds the reducer; the screen sends [EntryWorkEvent], [EntryChapterEvent] and [EntryListEvent].
 */
sealed interface EntryEvent {
    data class Loaded(
        val source: EntrySource,
        /** The list built from [source] off the main thread; without it the reducer builds it. */
        val list: EntryChapterList? = null,
    ) : EntryEvent

    data class DownloadsChanged(
        val downloads: Map<String, ChapterDownload>,
        /** The list built for these [downloads], when what is downloaded changed. */
        val list: EntryChapterList? = null,
    ) : EntryEvent

    data object Missing : EntryEvent

    data object Resumed : EntryEvent

    /** [isAsked] is false for the fetch a page starts by itself when it opens. */
    data class RefreshStarted(
        val isAsked: Boolean = true,
    ) : EntryEvent

    /** [message] is null when the refresh worked. */
    data class RefreshFinished(
        val message: EntryMessage?,
    ) : EntryEvent

    data class CategoryPickOpened(
        val pick: EntryCategoryPick,
    ) : EntryEvent

    data class LinkReady(
        val link: EntryLink,
    ) : EntryEvent

    /** A refresh removed downloaded chapters; null closes the question. */
    data class RemovedDownloadsAsked(
        val removed: RemovedDownloads?,
    ) : EntryEvent

    data class MessageRaised(
        val message: EntryMessage,
    ) : EntryEvent

    data object CategoryPickClosed : EntryEvent

    data class ServicePickChanged(
        val pick: EntryServicePick?,
    ) : EntryEvent

    data object LinkHandled : EntryEvent

    data object MessageShown : EntryEvent
}
