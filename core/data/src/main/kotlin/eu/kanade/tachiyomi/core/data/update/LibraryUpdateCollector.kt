package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateFailure
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateReport
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork

/**
 * Gathers what one run did from several sources at once. It locks instead of using a Mutex so that the report can
 * still be read after the run was cancelled, when a suspending lock would throw.
 */
internal class LibraryUpdateCollector(
    private val target: LibraryUpdateTarget,
) {
    private val lock = Any()
    private val running = LinkedHashSet<LibraryUpdateWork>()
    private val newChapters = mutableListOf<LibraryUpdateNewChapters>()
    private val failures = mutableListOf<LibraryUpdateFailure>()
    private val removed = mutableMapOf<WorkKey, List<String>>()
    private var rank = emptyMap<WorkKey, Int>()
    private var skipped = 0
    private var skippedWorks = emptyList<LibraryUpdateSkip>()
    private var total = 0
    private var largestMeteredQueue = 0
    private var done = 0

    /** [total] counts only the works the run fetches, not those it fails up front. */
    fun begin(
        plan: LibraryUpdatePlan,
        total: Int,
        largestMeteredQueue: Int = 0,
    ) {
        synchronized(lock) {
            rank = plan.works.withIndex().associate { (index, work) -> work.key to index }
            skipped = plan.skipped
            skippedWorks = plan.skippedWorks
            this.total = total
            this.largestMeteredQueue = largestMeteredQueue
        }
    }

    fun started(work: LibraryUpdateWork): LibraryUpdateProgress =
        synchronized(lock) {
            running += work
            progress()
        }

    fun finished(work: LibraryUpdateWork): LibraryUpdateProgress =
        synchronized(lock) {
            running -= work
            done++
            progress()
        }

    fun synced(
        work: LibraryUpdateWork,
        chapters: LibraryUpdateNewChapters?,
        removedPaths: List<String>,
    ) {
        synchronized(lock) {
            chapters?.let(newChapters::add)

            if (removedPaths.isNotEmpty()) removed[work.key] = removedPaths
        }
    }

    fun fail(
        work: LibraryUpdateWork,
        reason: String,
    ) {
        synchronized(lock) { failures += LibraryUpdateFailure(work = work, reason = reason) }
    }

    fun report(isCancelled: Boolean): LibraryUpdateReport =
        synchronized(lock) {
            LibraryUpdateReport(
                target = target,
                newChapters = newChapters.sortedBy { entry -> rank[entry.work.key] },
                failures = failures.sortedBy { failure -> rank[failure.work.key] },
                removedChapterPaths = removed.toMap(),
                skipped = skipped,
                skippedWorks = skippedWorks,
                isCancelled = isCancelled,
            )
        }

    private fun progress(): LibraryUpdateProgress =
        LibraryUpdateProgress(
            done = done,
            total = total,
            current = running.toList(),
            largestMeteredQueue = largestMeteredQueue,
        )
}
