package eu.kanade.tachiyomi.data.migration

import android.util.Log
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocation
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocator
import eu.kanade.tachiyomi.core.data.migration.MigrationRemainingDownloads
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapterMove
import eu.kanade.tachiyomi.core.download.DownloadIndex
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadRelocator
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.DownloadUsageScanner
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.data.library.update.toDownloadChapter
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

@Suppress("LongParameterList") // Receives the download storage collaborators from the app graph.
class AppMigrationDownloadRelocator(
    private val library: LibraryRepository,
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val indexStore: DownloadIndexStore,
    private val sourceNames: (Long) -> String?,
    private val ioDispatcher: CoroutineDispatcher,
) : MigrationDownloadRelocator {
    private val relocationLock = Any()

    override suspend fun downloadedChapterPaths(work: WorkKey): Set<String> =
        withContext(ioDispatcher) {
            val snapshot = library.fullSnapshot()
            val record = snapshot.works.firstOrNull { entry -> entry.work.key == work }
            val name = sourceNames(work.sourceId)

            if (record == null || name == null) {
                emptySet()
            } else {
                val index = DownloadIndex()

                index.restore(indexStore.withLockedIndex { loaded -> loaded.snapshot() })
                DownloadRelocator(storage = storage, layout = layout, index = index)
                    .downloadedChapterPaths(
                        work = record.toDownloadWork(name),
                        chapters = record.chapters.map { chapter -> chapter.toDownloadChapter() },
                    )
            }
        }

    override suspend fun relocate(plan: MigrationPlan): MigrationDownloadRelocation =
        withContext(ioDispatcher) {
            val snapshot = library.fullSnapshot()
            val source = snapshot.works.firstOrNull { entry -> entry.work.key == plan.source.key }
            val destination = snapshot.works.firstOrNull { entry -> entry.work.key == plan.destination.key }
            val sourceName = sourceNames(plan.source.key.sourceId)
            val destinationName = sourceNames(plan.destination.key.sourceId)

            if (source == null || destination == null) {
                MigrationDownloadRelocation(missing = plan.downloads.size)
            } else if (sourceName == null || destinationName == null) {
                MigrationDownloadRelocation(missing = plan.downloads.size)
            } else {
                relocateMoves(
                    plan = plan,
                    works = snapshot.works,
                    source = source,
                    destination = destination,
                    sourceName = sourceName,
                    destinationName = destinationName,
                )
            }
        }

    override suspend fun remaining(work: WorkKey): MigrationRemainingDownloads =
        withContext(ioDispatcher) {
            val record = library.fullSnapshot().works.firstOrNull { entry -> entry.work.key == work }
            val target = record?.toDownloadWorkOrNull()

            if (record == null || target == null) {
                MigrationRemainingDownloads()
            } else {
                val usage =
                    DownloadUsageScanner(storage = storage, layout = layout).chapters(
                        work = target,
                        chapters = record.chapters.map { chapter -> chapter.toDownloadChapter() },
                    )

                MigrationRemainingDownloads(count = usage.count, bytes = usage.bytes)
            }
        }

    private fun relocateMoves(
        plan: MigrationPlan,
        works: List<WorkRecord>,
        source: WorkRecord,
        destination: WorkRecord,
        sourceName: String,
        destinationName: String,
    ): MigrationDownloadRelocation {
        val moves = movesFor(plan = plan, source = source, destination = destination)
        val unresolved = plan.downloads.size - moves.size

        if (moves.isEmpty()) {
            return MigrationDownloadRelocation(missing = unresolved)
        }

        synchronized(relocationLock) {
            val before = indexStore.withLockedIndex { loaded -> loaded.snapshot() }
            val working = DownloadIndex()

            working.restore(before)
            val relocator = DownloadRelocator(storage = storage, layout = layout, index = working)

            working.refresh(
                works = works.mapNotNull { record -> record.toDownloadWorkOrNull() },
                storage = storage,
                layout = layout,
            )
            val relocation =
                relocator.relocate(
                    source = source.toDownloadWork(sourceName),
                    destination = destination.toDownloadWork(destinationName),
                    chapters = moves,
                    keepSource = plan.mode == MigrationMode.COPY,
                )
            val isIndexChanged = relocation.reassociated > 0 || relocation.existing > 0

            persistChanges(before = before, after = working.snapshot(), save = isIndexChanged)

            return MigrationDownloadRelocation(
                reassociated = relocation.reassociated,
                existing = relocation.existing,
                missing = relocation.missing + unresolved,
                failed = relocation.failed,
            )
        }
    }

    private fun movesFor(
        plan: MigrationPlan,
        source: WorkRecord,
        destination: WorkRecord,
    ): List<DownloadChapterMove> =
        plan.downloads.mapNotNull { download ->
            val sourceChapter = source.chapters.firstOrNull { chapter -> chapter.path == download.sourceChapterPath }
            val destinationChapter =
                destination.chapters.firstOrNull { chapter -> chapter.path == download.targetChapterPath }

            if (sourceChapter == null || destinationChapter == null) {
                null
            } else {
                DownloadChapterMove(
                    source = sourceChapter.toDownloadChapter(),
                    destination = destinationChapter.toDownloadChapter(),
                )
            }
        }

    private fun WorkRecord.toDownloadWork(name: String): DownloadWork =
        DownloadWork(
            source = DownloadSource(id = work.key.sourceId, name = name),
            path = work.key.path,
            title = work.title,
        )

    // A work whose source is not installed has no directory name, so its downloads are not scanned.
    private fun WorkRecord.toDownloadWorkOrNull(): DownloadWork? {
        val name = sourceNames(work.key.sourceId) ?: return null

        return toDownloadWork(name)
    }

    private fun persistChanges(
        before: Map<DownloadWorkKey, Set<String>>,
        after: Map<DownloadWorkKey, Set<String>>,
        save: Boolean,
    ) {
        try {
            indexStore.applySnapshotChanges(before = before, after = after, save = save)
        } catch (error: IOException) {
            // The files are already in place; the next refresh rebuilds the index from disk.
            Log.w(TAG, "Cannot save the download index after migration", error)
        }
    }

    private companion object {
        const val TAG = "TachiDownload"
    }
}
