package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind

internal class LegacyBackupEncoder {
    fun encode(
        state: LibraryState,
        flags: Int = BackupConst.BACKUP_ALL,
        categoryIds: Map<CategoryKey, Long> = emptyMap(),
    ): LegacyBackup {
        val hasCategories = flags has BackupConst.BACKUP_CATEGORY
        val records = if (hasCategories) withOwnOrders(state.categories) else emptyList()
        val categories =
            records.map { category ->
                val key = CategoryKey(kind = category.kind, name = category.name)

                toLegacyCategory(category).copy(id = categoryIds[key] ?: 0L)
            }

        val orderByKey =
            records.associate { category -> CategoryKey(kind = category.kind, name = category.name) to category.order }

        val hasRead = flags has BackupConst.BACKUP_READ_MANGA
        val selected =
            state.works.filter { record ->
                val hasReadProgress = hasRead && !record.work.isFavorite && hasProgress(record)

                record.work.isFavorite || hasReadProgress
            }

        val works = selected.map { record -> toLegacyWork(record, orderByKey, flags) }

        return LegacyBackup(entries = works, categories = categories)
    }

    private fun hasProgress(record: WorkRecord): Boolean =
        record.chapters.any { chapter -> chapter.isRead || chapter.position.index != 0L }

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
        flags: Int,
    ): LegacyWork {
        val work = record.work
        val metadata = record.metadata
        val hasCustomInfo = flags has BackupConst.BACKUP_CUSTOM_INFO
        val hasChapters = flags has BackupConst.BACKUP_CHAPTER
        val hasHistory = flags has BackupConst.BACKUP_HISTORY
        val hasTracking = flags has BackupConst.BACKUP_TRACK
        val custom = if (hasCustomInfo) record.customInfo else null
        val (chapters, highlights) = contentFor(record = record, hasChapters = hasChapters)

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
            chapters = chapters,
            categories =
                record.categoryKeys
                    .mapNotNull { key -> orderByKey[key] }
                    .distinct(),
            tracking = if (hasTracking) record.tracking.map(::toLegacyTracking) else emptyList(),
            favorite = work.isFavorite,
            chapterFlags = metadata.chapterFlags,
            brokenHistory = emptyList(),
            viewerFlags = metadata.viewerFlags,
            history = encodeHistory(record = record, hasHistory = hasHistory),
            updateStrategy = metadata.updateStrategy,
            excludedScanlators = BackupConversions.scanlators(metadata.filteredScanlators),
            memo = BackupConversions.normalizeMemo(metadata.memo),
            customStatus = custom?.status,
            customTitle = custom?.title,
            customArtist = custom?.artist,
            customAuthor = custom?.author,
            customDescription = custom?.description,
            customGenre = custom?.genres,
            mergedMembers = encodeMergedMembers(record),
            scanlatorPriority = BackupConversions.scanlators(metadata.scanlatorPriority),
            smartMergeMode = metadata.smartMergeMode,
            preferredTracker = metadata.preferredTracker,
            contentType = contentTypeFor(work.kind),
            contentTypeLocked = metadata.isContentTypeLocked,
            highlights = highlights,
            customCover = custom?.cover?.bytes,
            customGenresOverridden = custom?.genres?.let { true },
        )
    }

    private fun contentFor(
        record: WorkRecord,
        hasChapters: Boolean,
    ): Pair<List<LegacyChapter>, List<LegacyHighlight>> {
        val detailsByPath = record.chapterDetails.associateBy { it.path }
        val chapters =
            if (hasChapters) {
                record.chapters.map { chapter ->
                    toLegacyChapter(chapter = chapter, detail = detailsByPath[chapter.path])
                }
            } else {
                emptyList()
            }

        val highlights =
            if (hasChapters) {
                record.highlights.map { highlight ->
                    LegacyHighlight(
                        chapterUrl = highlight.chapterPath,
                        start = highlight.start,
                        end = highlight.end,
                        text = highlight.text,
                        color = highlight.color,
                        note = highlight.note,
                        dateCreated = highlight.dateCreated,
                    )
                }
            } else {
                emptyList()
            }

        return chapters to highlights
    }

    private fun encodeHistory(
        record: WorkRecord,
        hasHistory: Boolean,
    ): List<LegacyHistory> =
        if (hasHistory) {
            record.history.map { item ->
                LegacyHistory(
                    url = item.chapterPath,
                    lastRead = item.lastRead,
                    readDuration = item.readDuration,
                )
            }
        } else {
            emptyList()
        }

    private fun encodeMergedMembers(record: WorkRecord): List<LegacyMergedMember> =
        record.mergedMembers.map { member ->
            LegacyMergedMember(
                source = member.memberKey.sourceId,
                url = member.memberKey.path,
                title = member.title,
                thumbnailUrl = member.thumbnailUrl,
                priority = member.priority,
                isInfoManga = member.isInfo,
                getChapterUpdates = member.getChapterUpdates,
            )
        }

    private fun toLegacyChapter(
        chapter: Chapter,
        detail: ChapterRecord?,
    ): LegacyChapter =
        LegacyChapter(
            url = chapter.path,
            name = chapter.title,
            scanlator = detail?.scanlator,
            read = chapter.isRead,
            bookmarked = chapter.isBookmarked,
            position = chapter.position.index,
            dateFetch = detail?.dateFetch ?: 0,
            dateUpload = detail?.dateUpload ?: 0,
            chapterNumber = detail?.chapterNumber?.toFloat() ?: NO_CHAPTER_NUMBER,
            sourceOrder = chapter.sourceOrder,
            memo = BackupConversions.normalizeMemo(detail?.memo),
            pagesLeft = (detail?.pagesLeft ?: 0L).toInt(),
            bookmarkColor = detail?.bookmarkColor ?: 0,
            blacklisted = detail?.isBlacklisted ?: false,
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

    private infix fun Int.has(flag: Int): Boolean = and(flag) == flag

    private companion object {
        const val LEGACY_MANGA = 0
        const val LEGACY_NOVEL = 1
    }
}

// A work names its categories by their order alone, and restoring into a library that has some repeats orders.
private fun withOwnOrders(categories: List<CategoryRecord>): List<CategoryRecord> =
    categories.groupBy { category -> category.kind }.values.flatMap { sameKind ->
        if (sameKind.distinctBy { category -> category.order }.size == sameKind.size) {
            sameKind
        } else {
            sameKind
                .sortedWith(compareBy({ category -> category.order }, { category -> category.name }))
                .mapIndexed { index, category -> category.copy(order = index) }
        }
    }
