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

            is EntryChapterEvent.HiddenToggled -> {
                services.chapters.setChapterHidden(
                    key = key,
                    chapterPath = chapter.path,
                    isHidden = !chapter.isBlacklisted,
                )
                null
            }

            is EntryChapterEvent.Shared -> {
                link(chapter = chapter, isShare = true)
            }

            is EntryChapterEvent.OpenedInBrowser -> {
                link(chapter = chapter, isShare = false)
            }
        }

    /** Runs [action] on the chapters picked in [state], each through the same path as the chapter menu's action. */
    suspend fun runSelected(
        action: EntryBulkAction,
        state: EntryUiState,
    ) {
        val source = state.source ?: return
        val picked = source.entry.chapters.filter { chapter -> chapter.path in state.selection.paths }
        val downloads = state.downloads

        when (action) {
            EntryBulkAction.MARK_READ, EntryBulkAction.MARK_UNREAD -> {
                val isRead = action == EntryBulkAction.MARK_READ

                markRead(
                    chapters = picked.filter { chapter -> chapter.isRead != isRead },
                    isRead = isRead,
                    downloads = downloads,
                )
            }

            EntryBulkAction.MARK_PREVIOUS_READ -> {
                picked.singleOrNull()?.let { chapter ->
                    val event = EntryChapterEvent.PreviousMarked(path = chapter.path, isRead = true)

                    run(event = event, chapter = chapter, source = source, downloads = downloads)
                }
            }

            EntryBulkAction.BOOKMARK, EntryBulkAction.REMOVE_BOOKMARK -> {
                val isBookmarked = action == EntryBulkAction.BOOKMARK

                picked
                    .filter { chapter -> chapter.isBookmarked != isBookmarked }
                    .forEach { chapter ->
                        bookmark(chapter = chapter, isBookmarked = isBookmarked, color = chapter.bookmarkColor)
                    }
            }

            EntryBulkAction.DOWNLOAD -> {
                runDownloads(picked = picked, status = EntryDownloadStatus.NOT_DOWNLOADED, downloads = downloads)
            }

            EntryBulkAction.DELETE_DOWNLOAD -> {
                runDownloads(picked = picked, status = EntryDownloadStatus.DOWNLOADED, downloads = downloads)
            }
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

        val paths = chapters.map { chapter -> chapter.path }

        services.chapters.setChaptersRead(key = key, paths = paths, isRead = isRead)

        if (isRead) services.tracking.chaptersMarkedRead(key = key, chapterPaths = paths)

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

    // Queued, downloading and failed picks keep their state: only the chapter menu cancels or retries them.
    private suspend fun runDownloads(
        picked: List<Chapter>,
        status: EntryDownloadStatus,
        downloads: Map<String, EntryChapterDownload>,
    ) {
        val paths = picked.map { chapter -> chapter.path }.filter { path -> downloads[path]?.status == status }
        val action =
            if (status == EntryDownloadStatus.DOWNLOADED) EntryDownloadAction.DELETE else EntryDownloadAction.DOWNLOAD

        if (paths.isNotEmpty()) services.downloads.run(key = key, chapterPaths = paths, action = action)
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

        return linkEvent(url = url, isShare = isShare, isWebView = !isShare)
    }

    /** J2K's "Mark all as read/unread": the chapters the list shows, through the same path as one chapter's mark. */
    suspend fun markShown(
        state: EntryUiState,
        isRead: Boolean,
    ) {
        val source = state.source ?: return
        val shown = visibleChapters(source = source, downloads = state.downloads)

        markRead(
            chapters = shown.filter { chapter -> chapter.isRead != isRead },
            isRead = isRead,
            downloads = state.downloads,
        )
    }

    /** J2K's auto reread: every chapter of the work becomes unread. */
    suspend fun markAllUnread(state: EntryUiState) {
        val paths = state.source?.run { entry.chapters.map { chapter -> chapter.path } }.orEmpty()

        if (paths.isNotEmpty()) services.chapters.setChaptersRead(key = key, paths = paths, isRead = false)
    }
}

internal fun linkEvent(
    url: String?,
    isShare: Boolean,
    isWebView: Boolean = false,
): EntryEvent =
    if (url.isNullOrBlank()) {
        EntryEvent.MessageRaised(EntryMessage.LinkUnavailable)
    } else {
        EntryEvent.LinkReady(EntryLink(url = url, isShare = isShare, isWebView = isWebView))
    }
