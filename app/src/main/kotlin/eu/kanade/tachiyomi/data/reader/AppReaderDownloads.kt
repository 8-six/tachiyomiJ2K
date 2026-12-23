package eu.kanade.tachiyomi.data.reader

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.chapterToRemoveAfterRead
import eu.kanade.tachiyomi.core.download.shouldRemoveAfterReading
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.library.update.categoryIds
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.domain.session.orderedChapters
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDownloads
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadAction
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadStatus
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloads
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * J2K's "Remove after read" for both readers: once a chapter is read, the downloaded chapter `remove_after_read_slots`
 * behind it in reading order goes (the read one itself at 0), unless the work sits in an excluded category or the
 * chapter is bookmarked and bookmarked chapters are kept. Opening a chapter runs J2K's "Download ahead"
 * (`auto_download_while_reading`) through the same download queue.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppReaderDownloads(
    private val library: LibraryRepository,
    private val categories: CategoryRepository,
    private val downloads: RecentsDownloads,
    private val preferences: Preferences,
    @param:ApplicationScope private val scope: CoroutineScope,
) : ReaderDownloads {
    override fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    ) {
        val slots = preferences.removeAfterReadSlots().get()

        if (slots >= 0) scope.launch { removeAfterRead(key = key, chapterPath = chapterPath, slots = slots) }
    }

    override fun chapterOpened(
        key: WorkKey,
        chapterPath: String,
    ) {
        val ahead = preferences.autoDownloadWhileReading().get()

        if (ahead > 0) scope.launch { downloadAhead(key = key, chapterPath = chapterPath, ahead = ahead) }
    }

    override suspend fun downloadedChapters(
        key: WorkKey,
        chapterPaths: Set<String>,
    ): Set<String> {
        val chapters = chapterPaths.associateWith { path -> RecentsDownloadChapter(work = key, chapterPath = path) }
        val states = downloads.states(chapters.values.toSet()).first()

        return chapterPaths.filterTo(mutableSetOf()) { path ->
            states[chapters.getValue(path)]?.status == RecentsDownloadStatus.DOWNLOADED
        }
    }

    private suspend fun downloadAhead(
        key: WorkKey,
        chapterPath: String,
        ahead: Int,
    ) {
        val stored = library.getWork(key) ?: return
        val order = orderedChapters(stored.chapters)
        val chapters = order.associateWith { chapter -> RecentsDownloadChapter(work = key, chapterPath = chapter.path) }
        val states = downloads.states(chapters.values.toSet()).first()
        val targets =
            downloadAheadChapters(
                readingOrder = order,
                openChapterPath = chapterPath,
                isFavorite = stored.work.isFavorite,
                chaptersAhead = ahead,
                // A chapter the queue cannot download is left out of the states and so never queued.
                isDownloaded = { chapter ->
                    states[chapters.getValue(chapter)]?.status != RecentsDownloadStatus.NOT_DOWNLOADED
                },
            )

        targets.forEach { chapter ->
            downloads
                .run(
                    RecentsDownloadRequest(
                        chapter = chapters.getValue(chapter),
                        action = RecentsDownloadAction.DOWNLOAD,
                    ),
                )
        }
    }

    private suspend fun removeAfterRead(
        key: WorkKey,
        chapterPath: String,
        slots: Int,
    ) {
        val stored = library.getWork(key)
        val order = if (stored == null) emptyList() else orderedChapters(stored.chapters)
        val target =
            chapterToRemoveAfterRead(
                readingOrder = order,
                currentIndex = order.indexOfFirst { chapter -> chapter.path == chapterPath },
                slots = slots,
            )
        val isRemoved =
            target != null &&
                shouldRemoveAfterReading(
                    removeAfterReadSlots = slots,
                    hasTarget = true,
                    workCategoryIds = categories.getWorkCategoryIds(key),
                    excludedCategoryIds = preferences.removeExcludeCategories().categoryIds(),
                    isBookmarked = target.isBookmarked,
                    removeBookmarkedChapters = preferences.removeBookmarkedChapters().get(),
                )
        val chapter = target?.let { found -> RecentsDownloadChapter(work = key, chapterPath = found.path) }

        if (isRemoved && chapter != null && isDownloaded(chapter)) {
            downloads.run(RecentsDownloadRequest(chapter = chapter, action = RecentsDownloadAction.DELETE))
        }
    }

    private suspend fun isDownloaded(chapter: RecentsDownloadChapter): Boolean =
        downloads.states(setOf(chapter)).first()[chapter]?.status == RecentsDownloadStatus.DOWNLOADED
}
