package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

object MigrationPlanner {
    fun plan(
        source: MigrationSource,
        destination: MigrationDestination,
        mode: MigrationMode,
        now: Long,
        enhancedTrackers: List<MigrationEnhancedTracker> = emptyList(),
    ): MigrationPlanningResult {
        val rejection = rejectionFor(source = source, destination = destination)

        if (rejection != null) {
            return MigrationPlanningResult.Rejected(rejection)
        }

        val conflicts = mutableListOf<MigrationConflict>()
        val mapped =
            MigrationChapterMapper.map(
                source = source.chapters,
                destination = destination.chapters,
                kind = source.work.kind,
                conflicts = conflicts,
            )
        val history =
            mergeHistory(
                source = source,
                destination = destination,
                sourceToDestination = mapped.sourceToDestination,
                conflicts = conflicts,
            )
        val downloads = mapDownloads(source = source, sourceToDestination = mapped.sourceToDestination)
        val tracking =
            mergeTracking(
                source = source.tracking,
                destination = destination.tracking,
                sourceKey = source.work.key,
                destinationKey = destination.candidate.key,
                enhancedTrackers = enhancedTrackers,
            )
        val categories = source.categories.filter { it.isNotBlank() }.distinct()
        val unmatchedChapters = source.chapters.filter { it.path !in mapped.sourceToDestination }
        val unmatched =
            MigrationUnmatched(
                sourceChapters = unmatchedChapters.map { it.path },
                history = history.unmatched,
                downloads = downloads.unmatched,
                sourceChapterTitles = unmatchedChapters.map { it.title },
            )

        return MigrationPlanningResult.Planned(
            MigrationPlan(
                source = source.work,
                destination = destinationWork(source = source, destination = destination),
                destinationAuthor = destination.candidate.author,
                destinationDateAdded = if (mode == MigrationMode.MOVE) source.dateAdded else now,
                mode = mode,
                chapters = mapped.writes,
                history = history.entries,
                categories = categories,
                tracking = tracking,
                downloads = downloads.entries,
                unmatched = unmatched,
                conflicts = conflicts,
                customInfo = source.customInfo,
                hasCustomCover = source.hasCustomCover,
            ),
        )
    }

    private fun destinationWork(
        source: MigrationSource,
        destination: MigrationDestination,
    ): Work =
        Work(
            key = destination.candidate.key,
            title = destination.candidate.title,
            kind = source.work.kind,
            isFavorite = true,
        )

    private fun rejectionFor(
        source: MigrationSource,
        destination: MigrationDestination,
    ): MigrationPlanningResult.Rejection? {
        val sourceKind = source.work.kind
        val destinationKind = destination.candidate.kind

        return when {
            sourceKind != destinationKind -> {
                MigrationPlanningResult.Rejection.FormatMismatch(
                    sourceKind = sourceKind,
                    destinationKind = destinationKind,
                )
            }

            source.work.key == destination.candidate.key -> {
                MigrationPlanningResult.Rejection.SameWork(destination.candidate.key)
            }

            else -> {
                null
            }
        }
    }

    private fun mergeHistory(
        source: MigrationSource,
        destination: MigrationDestination,
        sourceToDestination: Map<String, String>,
        conflicts: MutableList<MigrationConflict>,
    ): HistoryMerge {
        val unmatched = mutableListOf<MigrationReadHistory>()
        val mappedSource = mutableMapOf<String, MigrationReadHistory>()

        for (entry in source.history) {
            val targetPath = sourceToDestination[entry.chapterPath]

            if (targetPath == null) {
                unmatched += entry
            } else {
                val existing = mappedSource[targetPath]

                mappedSource[targetPath] =
                    if (existing == null) {
                        entry.copy(chapterPath = targetPath)
                    } else {
                        existing.copy(
                            lastRead = maxOf(a = existing.lastRead, b = entry.lastRead),
                            readDuration = maxOf(a = existing.readDuration, b = entry.readDuration),
                        )
                    }
            }
        }

        val destinationByPath = mergeDestinationHistory(history = destination.history)
        val paths = (destinationByPath.keys + mappedSource.keys).sorted()
        val entries = mutableListOf<MigrationReadHistory>()

        for (path in paths) {
            val existing = destinationByPath[path]
            val mapped = mappedSource[path]
            val lastRead = maxOf(a = existing?.lastRead ?: 0L, b = mapped?.lastRead ?: 0L)
            val readDuration = maxOf(a = existing?.readDuration ?: 0L, b = mapped?.readDuration ?: 0L)

            recordHistoryConflict(
                path = path,
                existing = existing,
                mapped = mapped,
                conflicts = conflicts,
            )
            entries += MigrationReadHistory(chapterPath = path, lastRead = lastRead, readDuration = readDuration)
        }

        return HistoryMerge(entries = entries, unmatched = unmatched)
    }

    private fun mergeDestinationHistory(history: List<MigrationReadHistory>): Map<String, MigrationReadHistory> {
        val merged = mutableMapOf<String, MigrationReadHistory>()

        for (entry in history) {
            val existing = merged[entry.chapterPath]

            merged[entry.chapterPath] =
                if (existing == null) {
                    entry
                } else {
                    existing.copy(
                        lastRead = maxOf(a = existing.lastRead, b = entry.lastRead),
                        readDuration = maxOf(a = existing.readDuration, b = entry.readDuration),
                    )
                }
        }

        return merged
    }

    private fun recordHistoryConflict(
        path: String,
        existing: MigrationReadHistory?,
        mapped: MigrationReadHistory?,
        conflicts: MutableList<MigrationConflict>,
    ) {
        if (existing == null || mapped == null) return

        val hasDestinationState = existing.lastRead > 0L || existing.readDuration > 0L
        val hasDifference = existing.lastRead != mapped.lastRead || existing.readDuration != mapped.readDuration

        if (hasDestinationState && hasDifference) {
            conflicts +=
                MigrationConflict.ExistingHistory(
                    destinationPath = path,
                    sourceLastRead = mapped.lastRead,
                    destinationLastRead = existing.lastRead,
                    sourceReadDuration = mapped.readDuration,
                    destinationReadDuration = existing.readDuration,
                )
        }
    }

    private fun mapDownloads(
        source: MigrationSource,
        sourceToDestination: Map<String, String>,
    ): DownloadMapping {
        val entries = mutableListOf<MigrationDownload>()
        val unmatched = mutableListOf<String>()

        for (sourcePath in source.downloadedChapterPaths.sorted()) {
            val targetPath = sourceToDestination[sourcePath]

            if (targetPath == null) {
                unmatched += sourcePath
            } else {
                entries += MigrationDownload(sourceChapterPath = sourcePath, targetChapterPath = targetPath)
            }
        }

        return DownloadMapping(entries = entries, unmatched = unmatched)
    }

    private fun mergeTracking(
        source: List<MigrationTracking>,
        destination: List<MigrationTracking>,
        sourceKey: WorkKey,
        destinationKey: WorkKey,
        enhancedTrackers: List<MigrationEnhancedTracker>,
    ): List<MigrationTracking> {
        val bySync = linkedMapOf<Int, MigrationTracking>()

        for (track in destination) {
            bySync[track.syncId] = track
        }

        for (track in source) {
            val existing = bySync[track.syncId]

            if (existing == null) {
                val migrated =
                    migrateEnhancedTracking(
                        track = track,
                        sourceKey = sourceKey,
                        destinationKey = destinationKey,
                        enhancedTrackers = enhancedTrackers,
                    )

                if (migrated != null) bySync[track.syncId] = migrated
            } else {
                bySync[track.syncId] =
                    existing.copy(lastChapterRead = maxOf(a = existing.lastChapterRead, b = track.lastChapterRead))
            }
        }

        return bySync.values.sortedBy { it.syncId }
    }

    private fun migrateEnhancedTracking(
        track: MigrationTracking,
        sourceKey: WorkKey,
        destinationKey: WorkKey,
        enhancedTrackers: List<MigrationEnhancedTracker>,
    ): MigrationTracking? {
        val service =
            enhancedTrackers.firstOrNull { tracker ->
                track.trackingUrl == sourceKey.path && tracker.accepts(sourceKey)
            } ?: return track

        return if (service.accepts(destinationKey)) {
            track.copy(trackingUrl = destinationKey.path)
        } else {
            null
        }
    }

    private data class HistoryMerge(
        val entries: List<MigrationReadHistory>,
        val unmatched: List<MigrationReadHistory>,
    )

    private data class DownloadMapping(
        val entries: List<MigrationDownload>,
        val unmatched: List<String>,
    )
}
