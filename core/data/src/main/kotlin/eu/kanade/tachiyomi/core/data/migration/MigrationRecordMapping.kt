package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationCustomInfo
import eu.kanade.tachiyomi.domain.migration.MigrationDestination
import eu.kanade.tachiyomi.domain.migration.MigrationReadHistory
import eu.kanade.tachiyomi.domain.migration.MigrationSource
import eu.kanade.tachiyomi.domain.migration.MigrationTracking

internal fun WorkRecord.toMigrationSource(downloadedChapterPaths: Set<String>): MigrationSource =
    MigrationSource(
        work = work,
        author = metadata.author,
        dateAdded = metadata.dateAdded,
        chapters = chapters,
        categories = categoryKeys.filter { it.kind == work.kind }.map { it.name },
        history = history.map { it.toMigrationReadHistory() },
        tracking = tracking.map { it.toMigrationTracking() },
        downloadedChapterPaths = downloadedChapterPaths,
        customInfo = customInfo?.takeIf { it.hasMetadataOverrides }?.toMigrationCustomInfo(),
        hasCustomCover = customInfo?.hasCover == true,
    )

internal fun WorkRecord.toMigrationDestination(): MigrationDestination =
    MigrationDestination(
        candidate =
            MigrationCandidate(
                key = work.key,
                title = work.title,
                author = metadata.author,
                kind = work.kind,
                chapterCount = chapters.size,
            ),
        chapters = chapters,
        history = history.map { it.toMigrationReadHistory() },
        tracking = tracking.map { it.toMigrationTracking() },
    )

internal fun HistoryRecord.toMigrationReadHistory(): MigrationReadHistory =
    MigrationReadHistory(
        chapterPath = chapterPath,
        lastRead = lastRead,
        readDuration = readDuration,
    )

internal fun WorkCustomInfo.toMigrationCustomInfo(): MigrationCustomInfo =
    MigrationCustomInfo(
        title = title,
        author = author,
        artist = artist,
        description = description,
        genres = genres,
        status = status,
    )

internal fun TrackingRecord.toMigrationTracking(): MigrationTracking =
    MigrationTracking(
        syncId = syncId,
        libraryId = libraryId,
        mediaId = mediaId,
        trackingUrl = trackingUrl,
        title = title,
        lastChapterRead = lastChapterRead,
        totalChapters = totalChapters,
        score = score,
        status = status,
        startedReadingDate = startedReadingDate,
        finishedReadingDate = finishedReadingDate,
        isPrivate = isPrivate,
    )
