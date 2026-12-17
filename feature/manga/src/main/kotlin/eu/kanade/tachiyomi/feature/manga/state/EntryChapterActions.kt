package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListing

/** J2K's chapter menu: read marks, bookmarks, downloads and links for one chapter of the list. */
internal class EntryChapterActions(
    private val key: WorkKey,
    private val services: EntryServices,
) {
    /** Runs [event] on the chapter it names in [state]; returns what the screen shows next, if anything. */
    suspend fun run(
        event: EntryChapterEvent,
        state: EntryUiState,
    ): EntryEvent? {
        val source = state.source
        val chapter = source?.run { entry.chapters.find { stored -> stored.path == event.path } }

        return if (source == null || chapter == null) {
            null
        } else {
            run(event = event, chapter = chapter, source = source, downloads = state.downloads)
        }
    }

    private suspend fun run(
        event: EntryChapterEvent,
        chapter: Chapter,
        source: EntrySource,
        downloads: Map<String, EntryChapterDownload>,
    ): EntryEvent? =
        when (event) {
            is EntryChapterEvent.ReadToggled -> {
                markRead(chapters = listOf(chapter), isRead = !chapter.isRead, downloads = downloads)
            }

            is EntryChapterEvent.PreviousMarked -> {
                val listed = visibleChapters(source = source, downloads = downloads)
                val shown = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults)
                val previous =
                    ChapterListing.previous(listed = listed, path = chapter.path, isDescending = shown.isDescending)

                markRead(chapters = previous, isRead = event.isRead, downloads = downloads)
            }

            is EntryChapterEvent.BookmarkToggled -> {
                bookmark(chapter = chapter, isBookmarked = !chapter.isBookmarked, color = chapter.bookmarkColor)
            }

            is EntryChapterEvent.BookmarkColorSet -> {
                bookmark(
                    chapter = chapter,
                    isBookmarked = chapter.isBookmarked || event.color != 0,
                    color = event.color,
                )
            }

            is EntryChapterEvent.DownloadRequested -> {
                services.downloads.run(key = key, chapterPaths = listOf(chapter.path), action = event.action)
                null
            }

            is EntryChapterEvent.Shared -> {
                link(chapter = chapter, isShare = true)
            }

            is EntryChapterEvent.OpenedInBrowser -> {
                link(chapter = chapter, isShare = false)
            }
        }

    // J2K's "Remove after marked as read" deletes the downloads of chapters marked read, keeping bookmarked ones
    // unless "Remove bookmarked chapters" is on.
    private suspend fun markRead(
        chapters: List<Chapter>,
        isRead: Boolean,
        downloads: Map<String, EntryChapterDownload>,
    ): EntryEvent? {
        val preferences = services.preferences

        services.chapters.setChaptersRead(key = key, paths = chapters.map { chapter -> chapter.path }, isRead = isRead)

        if (isRead && preferences.removeAfterMarkedAsRead().get()) {
            val isRemovingBookmarked = preferences.removeBookmarkedChapters().get()
            val removable =
                chapters.filter { chapter ->
                    downloads[chapter.path]?.status == EntryDownloadStatus.DOWNLOADED &&
                        (isRemovingBookmarked || !chapter.isBookmarked)
                }

            if (removable.isNotEmpty()) {
                services.downloads.run(
                    key = key,
                    chapterPaths = removable.map { chapter -> chapter.path },
                    action = EntryDownloadAction.DELETE,
                )
            }
        }

        return null
    }

    private suspend fun bookmark(
        chapter: Chapter,
        isBookmarked: Boolean,
        color: Int,
    ): EntryEvent? {
        services.chapters.setChapterBookmark(
            key = key,
            chapterPath = chapter.path,
            isBookmarked = isBookmarked,
            bookmarkColor = color,
        )

        return null
    }

    private suspend fun link(
        chapter: Chapter,
        isShare: Boolean,
    ): EntryEvent {
        val url =
            services.links.chapterUrl(
                key = key,
                chapter =
                    EntryLinkChapter(
                        path = chapter.path,
                        title = chapter.title,
                        chapterNumber = chapter.chapterNumber,
                    ),
            )

        return linkEvent(url = url, isShare = isShare)
    }
}

internal fun linkEvent(
    url: String?,
    isShare: Boolean,
): EntryEvent =
    if (url.isNullOrBlank()) {
        EntryEvent.MessageRaised(EntryMessage.LinkUnavailable)
    } else {
        EntryEvent.LinkReady(EntryLink(url = url, isShare = isShare))
    }
