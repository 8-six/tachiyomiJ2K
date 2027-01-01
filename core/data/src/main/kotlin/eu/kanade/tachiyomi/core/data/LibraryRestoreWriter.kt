package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.database.Category as CategoryRow
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow
import eu.kanade.tachiyomi.core.domain.Chapter as DomainChapter

// One transaction restores work, chapter, history, tracking, highlight and merge rows.
@Suppress("LargeClass", "TooManyFunctions")
internal class LibraryRestoreWriter(
    private val queries: LibraryQueries,
) {
    fun restoreMissing(entries: List<WorkChapters>) {
        queries.transaction {
            for (entry in entries) {
                val (work, chapters) = entry
                val (sourceId, path) = work.key

                queries.insertWork(
                    source_id = sourceId,
                    path = path,
                    title = work.title,
                    kind = work.kind.name,
                    favorite = work.isFavorite,
                    artist = null,
                    author = null,
                    description = null,
                    status = 0,
                    thumbnail_url = null,
                    date_added = 0,
                    chapter_flags = 0,
                    viewer_flags = 0,
                )

                val stored = queries.workByKey(sourceId, path).executeAsOne()

                if (stored.kind != work.kind.name) continue

                for (chapter in chapters) {
                    queries.insertChapter(
                        work_id = stored.id,
                        path = chapter.path,
                        title = chapter.title,
                        source_order = chapter.sourceOrder,
                        position = chapter.position.index,
                        read = chapter.isRead,
                        bookmarked = chapter.isBookmarked,
                    )
                }
            }
        }
    }

    fun restore(
        state: LibraryState,
        options: LibraryRestoreOptions = LibraryRestoreOptions(),
        progress: RestoreProgressListener? = null,
    ): RestoreSummary =
        queries.transactionWithResult {
            val ignored = mutableListOf<RestoreIssue>()
            val existingByKey =
                queries
                    .categories()
                    .executeAsList()
                    .associateBy { CategoryKey(kind = MediaKind.valueOf(it.kind), name = it.name) }

            val categories =
                if (options.isRestoreCategories) {
                    restoreCategories(state.categories, existingByKey)
                } else {
                    emptyMap()
                }

            val totals =
                if (options.isRestoreLibrary) {
                    restoreWorks(
                        works = state.works,
                        categories = categories,
                        isRestoreCategories = options.isRestoreCategories,
                        ignored = ignored,
                        progress = progress,
                    )
                } else {
                    WorkRestoreTotals()
                }

            RestoreSummary(
                restoredWorks = totals.works,
                restoredCategories = if (options.isRestoreCategories) state.categories.size else 0,
                restoredChapters = totals.chapters,
                restoredHistoryEntries = totals.history,
                restoredTracks = totals.tracks,
                ignored = ignored,
                restoredHighlights = totals.highlights,
                restoredMergedMembers = totals.mergedMembers,
            )
        }

    private fun restoreWorks(
        works: List<WorkRecord>,
        categories: Map<CategoryKey, RestoredCategory>,
        isRestoreCategories: Boolean,
        ignored: MutableList<RestoreIssue>,
        progress: RestoreProgressListener?,
    ): WorkRestoreTotals {
        var restoredWorks = 0
        var restoredChapters = 0
        var restoredHistoryEntries = 0
        var restoredTracks = 0
        var restoredHighlights = 0
        var restoredMergedMembers = 0
        val restoredKeys = mutableSetOf<WorkKey>()

        for ((index, record) in works.withIndex()) {
            val counts =
                restoreWork(
                    record = record,
                    categories = categories,
                    isRestoreCategories = isRestoreCategories,
                    ignored = ignored,
                )

            if (counts != null) {
                restoredKeys += record.work.key
                restoredWorks += 1
                restoredChapters += counts.chapters
                restoredHistoryEntries += counts.history
                restoredTracks += counts.tracks
                restoredHighlights += counts.highlights
            }

            progress?.onWork(done = index + 1, total = works.size, title = record.work.title)
        }

        for (record in works) {
            if (record.work.key in restoredKeys) {
                restoredMergedMembers += restoreMergedMembers(record = record, ignored = ignored)
            }
        }

        return WorkRestoreTotals(
            works = restoredWorks,
            chapters = restoredChapters,
            history = restoredHistoryEntries,
            tracks = restoredTracks,
            highlights = restoredHighlights,
            mergedMembers = restoredMergedMembers,
        )
    }

    private fun restoreCategories(
        categories: List<CategoryRecord>,
        existingByKey: Map<CategoryKey, CategoryRow>,
    ): Map<CategoryKey, RestoredCategory> {
        val restoredCategories = mutableMapOf<CategoryKey, RestoredCategory>()

        for (category in categories) {
            val key = CategoryKey(kind = category.kind, name = category.name)
            val existing = existingByKey[key]

            restoredCategories[key] = existing?.let(::reuseCategory) ?: insertCategory(category)
        }

        val restoredByName =
            queries
                .categories()
                .executeAsList()
                .associateBy { CategoryKey(kind = MediaKind.valueOf(it.kind), name = it.name) }

        for (category in categories) {
            val parentName = category.parentName ?: continue
            val parent = restoredByName[CategoryKey(kind = category.kind, name = parentName)]
            val child = restoredByName[CategoryKey(kind = category.kind, name = category.name)]

            if (parent != null && child != null && child.parent_name != parent.name) {
                queries.updateCategoryParent(parent_name = parent.name, id = child.id)
            }
        }

        return restoredCategories
    }

    private fun reuseCategory(existing: CategoryRow): RestoredCategory {
        val isManual = existing.manga_sort == null
        val positionBase =
            if (isManual) {
                val maxPosition =
                    queries
                        .maxWorkCategoryPosition(category_id = existing.id)
                        .executeAsOne()
                        .max_position

                (maxPosition ?: -1L) + 1L
            } else {
                0L
            }

        return RestoredCategory(
            id = existing.id,
            isCreated = false,
            isManualExisting = isManual,
            positionBase = positionBase,
        )
    }

    private fun insertCategory(category: CategoryRecord): RestoredCategory {
        queries.insertCategoryRecord(
            name = category.name,
            kind = category.kind.name,
            sort_order = category.order.toLong(),
            flags = category.flags.toLong(),
            manga_sort = category.mangaSort?.toString(),
            parent_name = null,
            tracker_status = category.trackerStatus.toLong(),
            update_interval = category.updateInterval.toLong(),
            update_last_run = category.updateLastRun,
            date_added = category.dateAdded,
            date_modified = category.dateModified,
        )
        val query =
            queries.categoryByNameKind(
                name = category.name,
                kind = category.kind.name,
            )
        val inserted =
            checkNotNull(query.executeAsOneOrNull()) {
                "Inserted category is missing: ${category.kind}:${category.name}"
            }

        return RestoredCategory(
            id = inserted.id,
            isCreated = true,
            isManualExisting = false,
            positionBase = 0L,
        )
    }

    private fun restoreWork(
        record: WorkRecord,
        categories: Map<CategoryKey, RestoredCategory>,
        isRestoreCategories: Boolean,
        ignored: MutableList<RestoreIssue>,
    ): WorkRestoreCounts? {
        val work = record.work
        val workKey = work.key
        val existing = queries.workByKey(workKey.sourceId, workKey.path).executeAsOneOrNull()
        val workId = writeWork(record, existing)

        record.customInfo?.let { customInfo -> restoreCustomInfo(workId = workId, customInfo = customInfo) }

        if (isRestoreCategories) {
            restoreMemberships(
                workId = workId,
                workKey = workKey,
                record = record,
                categories = categories,
                ignored = ignored,
            )
        }

        val chapters = restoreChapters(workId, record)

        queries.fillMissingWorkDateAdded(workId)

        val highlights =
            restoreHighlights(
                workId = workId,
                workKey = workKey,
                highlights = record.highlights,
                ignored = ignored,
            )
        val history = restoreHistory(workId, record.history)
        val tracks = restoreTracking(workId, record.tracking)

        return WorkRestoreCounts(
            chapters = chapters,
            history = history,
            tracks = tracks,
            highlights = highlights,
        )
    }

    private fun writeWork(
        record: WorkRecord,
        existing: WorkRow?,
    ): Long {
        val localGenres =
            if (existing == null) {
                emptyList()
            } else {
                queries.genresByWork(existing.id).executeAsList()
            }

        val genres =
            if (existing == null || localGenres.isEmpty()) {
                record.metadata.genres
            } else {
                localGenres
            }

        val workId =
            if (existing == null) {
                insertWork(record)
            } else {
                updateWork(record, existing)
            }

        replaceGenres(workId, genres)

        return workId
    }

    private fun insertWork(record: WorkRecord): Long {
        val work = record.work
        val metadata = record.metadata
        val workKey = work.key

        queries.insertWorkRecord(
            source_id = workKey.sourceId,
            path = workKey.path,
            title = work.title,
            kind = work.kind.name,
            favorite = work.isFavorite,
            artist = metadata.artist,
            author = metadata.author,
            description = metadata.description,
            status = metadata.status.toLong(),
            thumbnail_url = metadata.thumbnailUrl,
            date_added = metadata.dateAdded,
            chapter_flags = metadata.chapterFlags.toLong(),
            viewer_flags = metadata.viewerFlags.toLong(),
            last_update = metadata.lastUpdate,
            initialized = metadata.isInitialized,
            hide_title = metadata.isTitleHidden,
            filtered_scanlators = metadata.filteredScanlators,
            scanlator_priority = metadata.scanlatorPriority,
            smart_merge_mode = metadata.smartMergeMode.toLong(),
            preferred_tracker = metadata.preferredTracker.toLong(),
            update_strategy = metadata.updateStrategy.toLong(),
            memo = metadata.memo,
            content_type_locked = metadata.isContentTypeLocked,
        )
        val inserted = queries.workByKey(workKey.sourceId, workKey.path).executeAsOneOrNull()

        return checkNotNull(inserted) {
            "Inserted work is missing: ${workKey.sourceId}:${workKey.path}"
        }.id
    }

    private fun updateWork(
        record: WorkRecord,
        existing: WorkRow,
    ): Long {
        val work = record.work
        val metadata = record.metadata
        val (kind, restoredContentTypeLocked) =
            resolveRestoredType(existing = existing, metadata = metadata, incomingKind = work.kind)
        val title = existing.title.takeIf { it.isNotBlank() } ?: work.title
        val state = if (existing.initialized) existing.sourceState() else metadata.sourceState()
        val hasIncomingScanlatorFields =
            metadata.scanlatorPriority != null ||
                metadata.smartMergeMode != 0 ||
                metadata.preferredTracker != 0

        queries.updateRestoredWork(
            title = title,
            kind = kind,
            favorite = work.isFavorite,
            artist = existing.artist ?: metadata.artist,
            author = existing.author ?: metadata.author,
            description = existing.description ?: metadata.description,
            status = state.status,
            thumbnail_url = existing.thumbnail_url ?: metadata.thumbnailUrl,
            date_added = metadata.dateAdded.takeIf { it > 0 } ?: existing.date_added,
            chapter_flags = metadata.chapterFlags.toLong(),
            viewer_flags = metadata.viewerFlags.toLong(),
            last_update = state.lastUpdate,
            initialized = existing.initialized || metadata.isInitialized,
            hide_title = existing.hide_title,
            filtered_scanlators =
                mergeFilteredScanlators(
                    local = existing.filtered_scanlators,
                    incoming = metadata.filteredScanlators,
                ),
            scanlator_priority =
                if (hasIncomingScanlatorFields) {
                    metadata.scanlatorPriority
                } else {
                    existing.scanlator_priority
                },
            smart_merge_mode =
                if (hasIncomingScanlatorFields) {
                    metadata.smartMergeMode.toLong()
                } else {
                    existing.smart_merge_mode
                },
            preferred_tracker =
                if (hasIncomingScanlatorFields) {
                    metadata.preferredTracker.toLong()
                } else {
                    existing.preferred_tracker
                },
            update_strategy = state.updateStrategy,
            memo = existing.memo.orMemo(metadata.memo),
            content_type_locked = restoredContentTypeLocked,
            id = existing.id,
        )

        return existing.id
    }

    private fun resolveRestoredType(
        existing: WorkRow,
        metadata: WorkMetadata,
        incomingKind: MediaKind,
    ): Pair<String, Boolean> {
        val isIncomingUnlockedManga = !metadata.isContentTypeLocked && incomingKind == MediaKind.MANGA
        val isKeepingLocalType = existing.content_type_locked || isIncomingUnlockedManga

        return if (isKeepingLocalType) {
            existing.kind to existing.content_type_locked
        } else {
            incomingKind.name to metadata.isContentTypeLocked
        }
    }

    private fun replaceGenres(
        workId: Long,
        genres: List<String>,
    ) {
        queries.deleteWorkGenres(workId)

        for ((index, genre) in genres.withIndex()) {
            queries.insertWorkGenre(
                work_id = workId,
                position = index.toLong(),
                name = genre,
            )
        }
    }

    private fun restoreChapters(
        workId: Long,
        record: WorkRecord,
    ): Int {
        val detailsByPath = record.chapterDetails.associateBy { chapter -> chapter.path }

        for (chapter in record.chapters) {
            val stored = queries.chapterByKey(workId, chapter.path).executeAsOneOrNull()
            val details = detailsByPath[chapter.path]

            if (stored == null) {
                insertRestoredChapter(workId = workId, chapter = chapter, details = details)
            } else {
                updateRestoredChapter(
                    workId = workId,
                    stored = stored,
                    chapter = chapter,
                    details = details,
                )
            }
        }

        return record.chapters.size
    }

    private fun insertRestoredChapter(
        workId: Long,
        chapter: DomainChapter,
        details: ChapterRecord?,
    ) {
        val extended =
            details ?: ChapterRecord(
                path = chapter.path,
                title = chapter.title,
                sourceOrder = chapter.sourceOrder,
                position = chapter.position.index,
                isRead = chapter.isRead,
                isBookmarked = chapter.isBookmarked,
            )

        queries.insertChapterRecord(
            work_id = workId,
            path = chapter.path,
            title = chapter.title,
            source_order = chapter.sourceOrder,
            position = chapter.position.index,
            read = chapter.isRead,
            bookmarked = chapter.isBookmarked,
            scanlator = extended.scanlator,
            bookmark_color = extended.bookmarkColor.toLong(),
            blacklisted = extended.isBlacklisted,
            date_fetch = extended.dateFetch,
            date_upload = extended.dateUpload,
            pages_left = extended.pagesLeft,
            chapter_number = extended.chapterNumber,
            memo = extended.memo,
        )
    }

    private fun updateRestoredChapter(
        workId: Long,
        stored: ChapterRow,
        chapter: DomainChapter,
        details: ChapterRecord?,
    ) {
        val local = mapChapterRecord(stored)
        val isLocalFurther = stored.position >= chapter.position.index
        val isRead = stored.read || chapter.isRead || details?.isRead == true
        val isBookmarked = stored.bookmarked || chapter.isBookmarked || details?.isBookmarked == true
        val bookmarkColor =
            if (local.bookmarkColor != 0) {
                local.bookmarkColor
            } else {
                details?.bookmarkColor ?: 0
            }

        val isBlacklisted = local.isBlacklisted || details?.isBlacklisted == true

        queries.updateChapterRecord(
            title = local.title,
            source_order = local.sourceOrder,
            position = if (isLocalFurther) stored.position else chapter.position.index,
            read = isRead,
            bookmarked = isBookmarked,
            scanlator = local.scanlator,
            bookmark_color = bookmarkColor.toLong(),
            blacklisted = isBlacklisted,
            date_fetch = local.dateFetch,
            date_upload = local.dateUpload,
            pages_left = if (isLocalFurther) local.pagesLeft else details?.pagesLeft ?: 0L,
            chapter_number = local.chapterNumber,
            memo = local.memo.orMemo(details?.memo),
            work_id = workId,
            path = chapter.path,
        )
    }

    private fun restoreHighlights(
        workId: Long,
        workKey: WorkKey,
        highlights: List<HighlightRecord>,
        ignored: MutableList<RestoreIssue>,
    ): Int {
        if (highlights.isEmpty()) return 0

        val existing =
            queries
                .highlightsByWork(workId)
                .executeAsList()
                .mapTo(mutableSetOf<Triple<String, Int, Int>>()) { row ->
                    Triple(
                        first = row.chapter_path,
                        second = row.start.toInt(),
                        third = row.end.toInt(),
                    )
                }

        var restored = 0

        for (highlight in highlights) {
            val isChapterStored =
                queries.chapterByKey(workId, highlight.chapterPath).executeAsOneOrNull() != null
            val key =
                Triple(
                    first = highlight.chapterPath,
                    second = highlight.start,
                    third = highlight.end,
                )

            if (!isChapterStored) {
                ignored +=
                    RestoreIssue(
                        location = workLocation(workKey.sourceId, workKey.path),
                        reason = "missing chapter ${highlight.chapterPath} for highlight",
                    )
            } else {
                restored += 1

                if (existing.add(key)) {
                    queries.insertHighlight(
                        work_id = workId,
                        chapter_path = highlight.chapterPath,
                        start = highlight.start.toLong(),
                        end = highlight.end.toLong(),
                        text = highlight.text,
                        color = highlight.color.toLong(),
                        note = highlight.note,
                        date_created = highlight.dateCreated,
                    )
                }
            }
        }

        return restored
    }

    private fun restoreMergedMembers(
        record: WorkRecord,
        ignored: MutableList<RestoreIssue>,
    ): Int {
        if (record.mergedMembers.isEmpty()) return 0

        val mergeWork = queries.workByKey(record.work.key.sourceId, record.work.key.path).executeAsOneOrNull()

        return if (mergeWork == null) {
            ignored +=
                RestoreIssue(
                    location = workLocation(record.work.key.sourceId, record.work.key.path),
                    reason = "missing merge work for merged members",
                )
            0
        } else {
            var restored = 0
            val seen = mutableSetOf<WorkKey>()

            for (member in record.mergedMembers) {
                if (!seen.add(member.memberKey)) {
                    ignored +=
                        RestoreIssue(
                            location = workLocation(mergeWork.source_id, mergeWork.path),
                            reason = "duplicate merged member ${member.memberKey.sourceId}:${member.memberKey.path}",
                        )
                    continue
                }

                restored += restoreMergedMember(mergeWork = mergeWork, member = member, ignored = ignored)
            }

            restored
        }
    }

    private fun restoreMergedMember(
        mergeWork: WorkRow,
        member: MergedMemberRecord,
        ignored: MutableList<RestoreIssue>,
    ): Int {
        val location = workLocation(mergeWork.source_id, mergeWork.path)
        val rejection = mergedMemberRejectionReason(mergeWork = mergeWork, member = member)

        if (rejection != null) {
            ignored += RestoreIssue(location = location, reason = rejection)

            return 0
        }

        val memberWork = findOrCreateMemberWork(mergeWork = mergeWork, member = member)

        return if (memberWork == null) {
            ignored +=
                RestoreIssue(
                    location = location,
                    reason = "missing merged member ${member.memberKey.sourceId}:${member.memberKey.path}",
                )
            0
        } else {
            upsertMergedMember(mergeWork = mergeWork, memberWork = memberWork, member = member)
            1
        }
    }

    private fun mergedMemberRejectionReason(
        mergeWork: WorkRow,
        member: MergedMemberRecord,
    ): String? =
        when {
            member.memberKey.path.isBlank() -> {
                "empty merged member url ${member.memberKey.sourceId}:${member.memberKey.path}"
            }

            member.memberKey.sourceId == mergeWork.source_id && member.memberKey.path == mergeWork.path -> {
                "self merged member ${member.memberKey.sourceId}:${member.memberKey.path}"
            }

            else -> {
                null
            }
        }

    private fun findOrCreateMemberWork(
        mergeWork: WorkRow,
        member: MergedMemberRecord,
    ): WorkRow? {
        val existing =
            queries
                .workByKey(member.memberKey.sourceId, member.memberKey.path)
                .executeAsOneOrNull()

        if (existing != null) return existing

        queries.insertWork(
            source_id = member.memberKey.sourceId,
            path = member.memberKey.path,
            title = member.title,
            kind = member.kind?.name ?: mergeWork.kind,
            favorite = false,
            artist = null,
            author = null,
            description = null,
            status = 0,
            thumbnail_url = member.thumbnailUrl,
            date_added = 0,
            chapter_flags = 0,
            viewer_flags = 0,
        )

        return queries
            .workByKey(member.memberKey.sourceId, member.memberKey.path)
            .executeAsOneOrNull()
    }

    private fun upsertMergedMember(
        mergeWork: WorkRow,
        memberWork: WorkRow,
        member: MergedMemberRecord,
    ) {
        val existing =
            queries
                .mergedMemberByKey(merge_id = mergeWork.id, work_id = memberWork.id)
                .executeAsOneOrNull()

        if (existing == null) {
            queries.insertMergedMember(
                merge_id = mergeWork.id,
                work_id = memberWork.id,
                priority = member.priority.toLong(),
                is_info = member.isInfo,
                get_chapter_updates = member.getChapterUpdates,
            )
        } else {
            queries.updateMergedMember(
                priority = member.priority.toLong(),
                is_info = member.isInfo,
                get_chapter_updates = member.getChapterUpdates,
                merge_id = mergeWork.id,
                work_id = memberWork.id,
            )
        }
    }

    private fun restoreCustomInfo(
        workId: Long,
        customInfo: WorkCustomInfo,
    ) {
        val existingCover = queries.customInfoWithCoverByWork(workId).executeAsOneOrNull()?.cover
        val cover = customInfo.cover?.bytes ?: existingCover

        queries.insertWorkCustomInfo(
            work_id = workId,
            title = customInfo.title,
            artist = customInfo.artist,
            author = customInfo.author,
            description = customInfo.description,
            status = customInfo.status?.toLong(),
            genres_overridden = if (customInfo.genres == null) 0L else 1L,
            cover = cover,
        )
        queries.deleteWorkCustomGenres(workId)

        for ((index, genre) in customInfo.genres.orEmpty().withIndex()) {
            queries.insertWorkCustomGenre(
                work_id = workId,
                position = index.toLong(),
                name = genre,
            )
        }
    }

    private fun restoreMemberships(
        workId: Long,
        workKey: WorkKey,
        record: WorkRecord,
        categories: Map<CategoryKey, RestoredCategory>,
        ignored: MutableList<RestoreIssue>,
    ) {
        val resolved =
            resolveMemberships(workKey = workKey, record = record, categories = categories, ignored = ignored)

        if (resolved.isNotEmpty()) {
            replaceMemberships(workId = workId, resolved = resolved, positions = record.categoryPositions)
        }
    }

    private fun resolveMemberships(
        workKey: WorkKey,
        record: WorkRecord,
        categories: Map<CategoryKey, RestoredCategory>,
        ignored: MutableList<RestoreIssue>,
    ): List<Pair<CategoryKey, RestoredCategory>> {
        val resolved = mutableListOf<Pair<CategoryKey, RestoredCategory>>()

        for (categoryKey in record.categoryKeys) {
            val category = categories[categoryKey]

            if (category == null) {
                ignored +=
                    RestoreIssue(
                        location = workLocation(workKey.sourceId, workKey.path),
                        reason = "missing category ${categoryKey.kind}:${categoryKey.name}",
                    )
                continue
            }

            if (resolved.none { (_, resolvedCategory) -> resolvedCategory.id == category.id }) {
                resolved += categoryKey to category
            }
        }

        return resolved
    }

    private fun replaceMemberships(
        workId: Long,
        resolved: List<Pair<CategoryKey, RestoredCategory>>,
        positions: Map<CategoryKey, Int>,
    ) {
        val resolvedIds = resolved.mapTo(mutableSetOf()) { (_, category) -> category.id }
        val existingIds =
            queries
                .categoriesByWork(workId)
                .executeAsList()
                .mapTo(mutableSetOf()) { category -> category.id }

        for (existingId in existingIds) {
            if (existingId !in resolvedIds) {
                queries.deleteWorkCategory(work_id = workId, category_id = existingId)
            }
        }

        for ((categoryKey, category) in resolved) {
            if (category.id !in existingIds) {
                val importedPosition = positions[categoryKey]
                val position =
                    when {
                        category.isCreated -> {
                            importedPosition?.toLong()
                        }

                        category.isManualExisting -> {
                            importedPosition?.let { base -> category.positionBase + base.toLong() }
                        }

                        else -> {
                            null
                        }
                    }

                queries.insertWorkCategoryWithPosition(
                    work_id = workId,
                    category_id = category.id,
                    position = position,
                )
            }
        }
    }

    private data class RestoredCategory(
        val id: Long,
        val isCreated: Boolean,
        val isManualExisting: Boolean,
        val positionBase: Long,
    )

    private fun restoreHistory(
        workId: Long,
        history: List<HistoryRecord>,
    ): Int {
        for (entry in history) {
            val stored = queries.historyByKey(workId, entry.chapterPath).executeAsOneOrNull()

            if (stored == null) {
                queries.insertHistory(
                    work_id = workId,
                    chapter_path = entry.chapterPath,
                    last_read = entry.lastRead,
                    read_duration = entry.readDuration,
                )
            } else {
                queries.updateHistory(
                    last_read = maxOf(a = stored.last_read, b = entry.lastRead),
                    read_duration = maxOf(a = stored.read_duration, b = entry.readDuration),
                    work_id = workId,
                    chapter_path = entry.chapterPath,
                )
            }
        }

        return history.size
    }

    private fun restoreTracking(
        workId: Long,
        tracking: List<TrackingRecord>,
    ): Int {
        for (track in tracking) {
            val syncId = track.syncId.toLong()
            val query =
                queries.trackingByKey(
                    work_id = workId,
                    sync_id = syncId,
                )
            val stored = query.executeAsOneOrNull()

            if (stored == null) {
                queries.insertTracking(
                    work_id = workId,
                    sync_id = syncId,
                    library_id = track.libraryId,
                    media_id = track.mediaId,
                    tracking_url = track.trackingUrl,
                    title = track.title,
                    last_chapter_read = track.lastChapterRead.toDouble(),
                    total_chapters = track.totalChapters.toLong(),
                    score = track.score.toDouble(),
                    status = track.status.toLong(),
                    started_reading_date = track.startedReadingDate,
                    finished_reading_date = track.finishedReadingDate,
                    is_private = track.isPrivate,
                )
            } else {
                queries.updateTrackingIdentity(
                    library_id = track.libraryId,
                    media_id = track.mediaId,
                    last_chapter_read = maxOf(a = stored.last_chapter_read, b = track.lastChapterRead.toDouble()),
                    work_id = workId,
                    sync_id = syncId,
                )
            }
        }

        return tracking.size
    }

    private fun mergeFilteredScanlators(
        local: String?,
        incoming: String?,
    ): String? {
        if (incoming.isNullOrBlank()) return local

        val values = scanlators(local) + scanlators(incoming)

        return values.toSet().sorted().joinToString(SCANLATOR_SEPARATOR)
    }

    private fun scanlators(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else value.split(SCANLATOR_SEPARATOR).distinct()

    private fun workLocation(
        sourceId: Long,
        path: String,
    ): String = "work $sourceId:$path"

    private data class WorkRestoreCounts(
        val chapters: Int,
        val history: Int,
        val tracks: Int,
        val highlights: Int,
    )

    private companion object {
        const val SCANLATOR_SEPARATOR = " & "
    }

    private data class WorkRestoreTotals(
        val works: Int = 0,
        val chapters: Int = 0,
        val history: Int = 0,
        val tracks: Int = 0,
        val highlights: Int = 0,
        val mergedMembers: Int = 0,
    )
}
