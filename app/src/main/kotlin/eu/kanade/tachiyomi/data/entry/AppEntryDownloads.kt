package eu.kanade.tachiyomi.data.entry

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateDownloads
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterDownload
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadAction
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloads
import eu.kanade.tachiyomi.feature.recents.state.RecentsChapterDownload
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadAction
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadStatus
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloads
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The details screen's download menu over the same queue adapter as the Recents rows, so both read one download
 * index and a local work gets no download entries on either.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppEntryDownloads(
    private val downloads: RecentsDownloads,
    private val removed: LibraryUpdateDownloads,
) : EntryDownloads {
    override suspend fun deleteRemoved(
        key: WorkKey,
        chapterPaths: List<String>,
    ) {
        removed.deleteRemovedChapters(mapOf(key to chapterPaths))
    }

    override fun states(
        key: WorkKey,
        chapterPaths: Set<String>,
    ): Flow<Map<String, EntryChapterDownload>> {
        val chapters =
            chapterPaths.mapTo(mutableSetOf()) { path -> RecentsDownloadChapter(work = key, chapterPath = path) }

        return downloads.states(chapters).map { states ->
            states.entries.associate { (chapter, download) -> chapter.chapterPath to download.toEntry() }
        }
    }

    override suspend fun run(
        key: WorkKey,
        chapterPaths: List<String>,
        action: EntryDownloadAction,
    ) {
        chapterPaths.forEach { path ->
            downloads.run(
                RecentsDownloadRequest(
                    chapter = RecentsDownloadChapter(work = key, chapterPath = path),
                    action = action.toRecents(),
                ),
            )
        }
    }
}

private fun RecentsChapterDownload.toEntry(): EntryChapterDownload =
    EntryChapterDownload(
        status =
            when (status) {
                RecentsDownloadStatus.NOT_DOWNLOADED -> EntryDownloadStatus.NOT_DOWNLOADED
                RecentsDownloadStatus.QUEUED -> EntryDownloadStatus.QUEUED
                RecentsDownloadStatus.DOWNLOADING -> EntryDownloadStatus.DOWNLOADING
                RecentsDownloadStatus.DOWNLOADED -> EntryDownloadStatus.DOWNLOADED
                RecentsDownloadStatus.ERROR -> EntryDownloadStatus.ERROR
            },
        progress = progress,
    )

private fun EntryDownloadAction.toRecents(): RecentsDownloadAction =
    when (this) {
        EntryDownloadAction.DOWNLOAD -> RecentsDownloadAction.DOWNLOAD
        EntryDownloadAction.START_NOW -> RecentsDownloadAction.START_NOW
        EntryDownloadAction.CANCEL -> RecentsDownloadAction.CANCEL
        EntryDownloadAction.DELETE -> RecentsDownloadAction.DELETE
        EntryDownloadAction.RETRY -> RecentsDownloadAction.RETRY
    }
