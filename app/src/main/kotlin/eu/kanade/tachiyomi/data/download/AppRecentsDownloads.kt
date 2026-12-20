package eu.kanade.tachiyomi.data.download

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.recents.state.RecentsChapterDownload
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadAction
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadStatus
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloads
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update

/**
 * The download button of the Recents, History and Updates rows, as J2K's `RecentsPresenter` drives it. The chapters
 * of a list are looked up in the library once; after that a queue change reads only the queue and the in-memory
 * download index, so progress ticks stay cheap. Local works keep their files and get no button.
 */
@SingleIn(AppScope::class)
@Inject
@ContributesBinding(AppScope::class)
@Suppress("LongParameterList") // The queue and its index, and the library and sources that name each target.
class AppRecentsDownloads(
    private val library: LibraryRepository,
    private val sources: SourceRegistry,
    private val manager: DownloadManager,
    private val downloads: DownloadCoordinator,
    private val indexStore: DownloadIndexStore,
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : RecentsDownloads {
    // Deleting a chapter the queue no longer holds changes the index but not the queue state, so it is counted here.
    private val deletions = MutableStateFlow(0)

    override fun states(
        chapters: Set<RecentsDownloadChapter>,
    ): Flow<Map<RecentsDownloadChapter, RecentsChapterDownload>> =
        flow {
            val targets = targets(chapters)

            emitAll(combine(manager.state, deletions) { queue, _ -> statesOf(targets = targets, queue = queue) })
        }.distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun run(request: RecentsDownloadRequest) {
        val target = targets(setOf(request.chapter))[request.chapter] ?: return

        when (request.action) {
            RecentsDownloadAction.DOWNLOAD -> {
                downloads.enqueue(listOf(target))
            }

            // J2K's "Start downloading now" also starts a paused queue.
            RecentsDownloadAction.START_NOW -> {
                manager.moveToFront(target.key)
                downloads.resume()
            }

            RecentsDownloadAction.CANCEL -> {
                downloads.cancel(target.key)
            }

            RecentsDownloadAction.DELETE -> {
                downloads.deleteChapter(target)
                deletions.update { count -> count + 1 }
            }

            // A failed chapter cleared from the queue is downloaded again from the start.
            RecentsDownloadAction.RETRY -> {
                if (!downloads.retry(target.key)) downloads.enqueue(listOf(target))
            }
        }
    }

    private suspend fun targets(chapters: Set<RecentsDownloadChapter>): Map<RecentsDownloadChapter, DownloadTarget> =
        chapters
            .groupBy { chapter -> chapter.work }
            .flatMap { (key, requested) -> workTargets(key = key, requested = requested) }
            .toMap()

    private suspend fun workTargets(
        key: WorkKey,
        requested: List<RecentsDownloadChapter>,
    ): List<Pair<RecentsDownloadChapter, DownloadTarget>> {
        val isLocal = key.sourceId == LocalSource.ID
        val name = if (isLocal) null else downloadSourceName(registry = sources, sourceId = key.sourceId)
        val entry = name?.let { library.getWork(key) }

        return if (name == null || entry == null) {
            emptyList()
        } else {
            val work =
                DownloadWork(
                    source = DownloadSource(id = key.sourceId, name = name),
                    path = key.path,
                    title = entry.work.title,
                )
            val byPath = entry.chapters.associateBy { chapter -> chapter.path }

            requested.mapNotNull { wanted ->
                byPath[wanted.chapterPath]?.let { chapter ->
                    val target =
                        DownloadTarget(
                            work = work,
                            chapter =
                                DownloadChapter(
                                    path = chapter.path,
                                    title = chapter.title,
                                    scanlator = chapter.scanlator,
                                    sourceOrder = chapter.sourceOrder,
                                    dateUpload = chapter.dateUpload,
                                    chapterNumber = chapter.chapterNumber,
                                ),
                        )

                    wanted to target
                }
            }
        }
    }

    private fun statesOf(
        targets: Map<RecentsDownloadChapter, DownloadTarget>,
        queue: DownloadQueueState,
    ): Map<RecentsDownloadChapter, RecentsChapterDownload> {
        val tasks = queue.tasks.associateBy { task -> task.key }

        return indexStore.withLockedIndex { index ->
            targets.mapValues { (_, target) ->
                tasks[target.key]?.toDownload()
                    ?: if (index.isChapterDownloaded(target = target, storage = storage, layout = layout)) {
                        RecentsChapterDownload(RecentsDownloadStatus.DOWNLOADED)
                    } else {
                        RecentsChapterDownload(RecentsDownloadStatus.NOT_DOWNLOADED)
                    }
            }
        }
    }

    private fun DownloadTask.toDownload(): RecentsChapterDownload =
        when (status) {
            DownloadStatus.QUEUED -> RecentsChapterDownload(RecentsDownloadStatus.QUEUED)
            DownloadStatus.DOWNLOADING -> RecentsChapterDownload(RecentsDownloadStatus.DOWNLOADING, progress.fraction)
            DownloadStatus.DOWNLOADED -> RecentsChapterDownload(RecentsDownloadStatus.DOWNLOADED)
            DownloadStatus.ERROR -> RecentsChapterDownload(RecentsDownloadStatus.ERROR)
        }
}
