package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind

internal class LegacyBackupEncoder {
    fun encode(state: LibraryState): LegacyBackup {
        val categories = state.categories.map(::toLegacyCategory)
        val orderByKey =
            state.categories.associate { category ->
                CategoryKey(kind = category.kind, name = category.name) to category.order
            }

        val works =
            state.works.map { record ->
                toLegacyWork(record, orderByKey)
            }

        return LegacyBackup(entries = works, categories = categories)
    }

    private fun toLegacyCategory(category: CategoryRecord): LegacyCategory =
        LegacyCategory(
            name = category.name,
            order = category.order,
            flags = category.flags,
            mangaSort = category.mangaSort,
            parentName = category.parentName,
            trackerStatus = category.trackerStatus,
            updateInterval = category.updateInterval,
            dateAdded = category.dateAdded,
            dateModified = category.dateModified,
            contentType = contentTypeFor(category.kind),
        )

    private fun toLegacyWork(
        record: WorkRecord,
        orderByKey: Map<CategoryKey, Int>,
    ): LegacyWork {
        val work = record.work
        val metadata = record.metadata
        val custom = record.customInfo

        return LegacyWork(
            source = work.key.sourceId,
            url = work.key.path,
            title = work.title,
            artist = metadata.artist,
            author = metadata.author,
            description = metadata.description,
            genre = metadata.genres,
            status = metadata.status,
            thumbnailUrl = metadata.thumbnailUrl,
            dateAdded = metadata.dateAdded,
            viewer = metadata.viewerFlags,
            chapters = record.chapters.map(::toLegacyChapter),
            categories =
                record.categoryKeys
                    .mapNotNull { key -> orderByKey[key] }
                    .distinct(),
            tracking = record.tracking.map(::toLegacyTracking),
            favorite = work.isFavorite,
            chapterFlags = metadata.chapterFlags,
            brokenHistory = emptyList(),
            viewerFlags = metadata.viewerFlags,
            history =
                record.history.map { item ->
                    LegacyHistory(
                        url = item.chapterPath,
                        lastRead = item.lastRead,
                        readDuration = item.readDuration,
                    )
                },
            contentType = contentTypeFor(work.kind),
            customStatus = custom?.status,
            customTitle = custom?.title,
            customArtist = custom?.artist,
            customAuthor = custom?.author,
            customDescription = custom?.description,
            customGenre = custom?.genres,
            customCover = custom?.cover?.bytes,
            customGenresOverridden = custom?.genres?.let { true },
        )
    }

    private fun toLegacyChapter(chapter: Chapter): LegacyChapter =
        LegacyChapter(
            url = chapter.path,
            name = chapter.title,
            read = chapter.isRead,
            bookmarked = chapter.isBookmarked,
            position = chapter.position.index,
            sourceOrder = chapter.sourceOrder,
        )

    private fun toLegacyTracking(track: TrackingRecord): LegacyTracking =
        LegacyTracking(
            syncId = track.syncId,
            libraryId = track.libraryId,
            mediaIdInt = 0,
            trackingUrl = track.trackingUrl,
            title = track.title,
            lastChapterRead = track.lastChapterRead,
            totalChapters = track.totalChapters,
            score = track.score,
            status = track.status,
            startedReadingDate = track.startedReadingDate,
            finishedReadingDate = track.finishedReadingDate,
            isPrivate = track.isPrivate,
            mediaId = track.mediaId,
        )

    private fun contentTypeFor(kind: MediaKind): Int =
        when (kind) {
            MediaKind.MANGA -> LEGACY_MANGA
            MediaKind.NOVEL -> LEGACY_NOVEL
        }

    private companion object {
        const val LEGACY_MANGA = 0
        const val LEGACY_NOVEL = 1
    }
}
