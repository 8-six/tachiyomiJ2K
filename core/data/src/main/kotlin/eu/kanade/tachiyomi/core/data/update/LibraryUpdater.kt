package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.data.merge.MergedLibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateEngine
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateReport
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Runs J2K's library update over the database: up to five sources at once, one work at a time per source. A tracking
 * run asks [tracking] for one work at a time instead, sources installed or not, as J2K's tracking update does.
 *
 * Cancelling the caller stops the run before the next work, and before the write of a work whose fetch was under
 * way; a write that started finishes, so the report matches the database. [run] then returns the report of the
 * finished works with [LibraryUpdateReport.isCancelled] set instead of throwing, so the caller can still tell the user
 * what landed. The caller's next suspension point throws, so it must use the report without suspending or inside
 * `NonCancellable`.
 */
class LibraryUpdater(
    private val source: LibraryUpdateSource,
    chapterSync: LibraryChapterSync,
    private val candidateReader: LibraryUpdateCandidateReader,
    private val tracking: LibraryTrackSync,
    private val clock: () -> Long,
    private val ioDispatcher: CoroutineDispatcher,
) : LibraryUpdateEngine {
    private val workUpdater =
        LibraryWorkUpdater(
            source = source,
            chapterSync = chapterSync,
            tracking = tracking,
            clock = clock,
            // A merged source in front of the installed ones also writes merged works in one go.
            merged = (source as? MergedLibraryUpdateSource)?.merged,
        )

    // The contract returns a cancelled run's report instead of throwing; see the class KDoc.
    @Suppress("SuspendFunSwallowedCancellation")
    override suspend fun run(
        request: LibraryUpdateRequest,
        settings: LibraryUpdateSettings,
        onProgress: suspend (LibraryUpdateProgress) -> Unit,
    ): LibraryUpdateReport {
        val collector = LibraryUpdateCollector(request.target)

        return try {
            withContext(ioDispatcher) {
                update(request = request, settings = settings, collector = collector, onProgress = onProgress)
            }

            collector.report(isCancelled = false)
        } catch (error: CancellationException) {
            // Only the caller's cancellation is a stop; any other CancellationException is a real error.
            if (currentCoroutineContext().isActive) throw error

            collector.report(isCancelled = true)
        }
    }

    private suspend fun update(
        request: LibraryUpdateRequest,
        settings: LibraryUpdateSettings,
        collector: LibraryUpdateCollector,
        onProgress: suspend (LibraryUpdateProgress) -> Unit,
    ) {
        val candidates = candidateReader.candidates()
        val isLibraryWide = request.keys.isEmpty() && request.categoryIds.isEmpty()
        val scheduled = if (isLibraryWide) candidateReader.dueCandidates(candidates, clock()) else candidates
        val plan = LibraryUpdateSelector.select(scheduled, request, settings)

        if (request.target == LibraryUpdateTarget.TRACKING) {
            collector.begin(plan = plan, total = plan.works.size)
            plan.works.forEach { work -> runWork(work, collector, onProgress) { tracking.refresh(work.key) } }

            return
        }

        val (available, missing) = plan.works.partition { work -> source.isAvailable(work.key.sourceId) }

        collector.begin(
            plan = plan,
            total = available.size,
            // J2K warns about a chapter update only.
            largestMeteredQueue =
                if (request.target == LibraryUpdateTarget.CHAPTERS) largestMeteredQueue(available) else 0,
        )
        missing.forEach { work -> collector.fail(work, SOURCE_NOT_INSTALLED) }

        bySource(available, collector, onProgress) { work ->
            when (request.target) {
                LibraryUpdateTarget.CHAPTERS -> {
                    workUpdater.updateChapters(work, collector, isRefreshingCovers = settings.isRefreshingCovers)
                }

                LibraryUpdateTarget.DETAILS -> {
                    workUpdater.updateDetails(work)
                }

                LibraryUpdateTarget.COVERS -> {
                    workUpdater.updateCover(work)
                }

                LibraryUpdateTarget.TRACKING -> {
                    error("A tracking run doesn't go by source")
                }
            }
        }
    }

    private fun largestMeteredQueue(works: List<LibraryUpdateWork>): Int =
        works
            .filter { work -> source.isMetered(work.key.sourceId) }
            .groupingBy { work -> work.key.sourceId }
            .eachCount()
            .values
            .fold(0) { largest, count -> largest.coerceAtLeast(count) }

    private suspend fun bySource(
        works: List<LibraryUpdateWork>,
        collector: LibraryUpdateCollector,
        onProgress: suspend (LibraryUpdateProgress) -> Unit,
        update: suspend (LibraryUpdateWork) -> Unit,
    ) {
        val semaphore = Semaphore(MAX_CONCURRENT_SOURCES)

        coroutineScope {
            works.groupBy { work -> work.key.sourceId }.values.forEach { sourceWorks ->
                launch {
                    semaphore.withPermit {
                        sourceWorks.forEach { work -> runWork(work, collector, onProgress) { update(work) } }
                    }
                }
            }
        }
    }

    // Extension sources may throw anything, and one work must not stop the run. The run's own cancellation rethrows
    // through ensureActive; only a source's cancellation, such as a timeout, becomes a failure.
    @Suppress("TooGenericExceptionCaught", "SuspendFunSwallowedCancellation")
    private suspend fun runWork(
        work: LibraryUpdateWork,
        collector: LibraryUpdateCollector,
        onProgress: suspend (LibraryUpdateProgress) -> Unit,
        update: suspend () -> Unit,
    ) {
        currentCoroutineContext().ensureActive()
        onProgress(collector.started(work))

        try {
            update()
        } catch (error: CancellationException) {
            currentCoroutineContext().ensureActive()
            collector.fail(work, error.reason())
        } catch (error: Exception) {
            collector.fail(work, error.reason())
        }

        onProgress(collector.finished(work))
    }

    private fun Throwable.reason(): String = message ?: javaClass.simpleName

    private companion object {
        // J2K's request semaphore: more parallel sources risk bans and gain little.
        const val MAX_CONCURRENT_SOURCES = 5
        const val SOURCE_NOT_INSTALLED = "Source not installed"
    }
}
