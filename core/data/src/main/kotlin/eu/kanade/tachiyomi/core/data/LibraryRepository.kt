package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow
import eu.kanade.tachiyomi.core.database.FavoriteDisplayMetadata as MetadataRow

@Suppress("TooManyFunctions") // One query wrapper per library read and write operation.
class LibraryRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
    sourceProvider: (Long) -> LibrarySource,
    downloadedChapters: (WorkKey) -> Int,
    /** The least time between two reads of the library stream. */
    private val reloadGapMillis: Long = 0L,
) {
    private val queries: LibraryQueries = database.libraryQueries
    private val snapshotReader = LibrarySnapshotReader(queries)
    private val restoreWriter = LibraryRestoreWriter(queries)
    private val entryReader = LibraryEntryReader(queries, sourceProvider, downloadedChapters)

    // Keeps test fixtures that do not assert source or download metadata source-compatible.
    constructor(
        database: TachiDatabase,
        ioDispatcher: CoroutineDispatcher,
    ) : this(
        database = database,
        ioDispatcher = ioDispatcher,
        sourceProvider = { LibrarySource() },
        downloadedChapters = { 0 },
    )

    fun getLibraryStream(): Flow<List<Work>> = queries.library(::mapWork).asFlow().mapToList(ioDispatcher)

    /** The keys of the library, without reading the works. */
    fun getLibraryKeysStream(): Flow<Set<WorkKey>> =
        queries
            .libraryKeys { sourceId, path -> WorkKey(sourceId, path) }
            .asFlow()
            .mapToList(ioDispatcher)
            .map { keys -> keys.toSet() }
            .distinctUntilChanged()

    suspend fun hasFavoriteWorks(): Boolean =
        withContext(ioDispatcher) {
            queries.statistics().executeAsOne().library_works > 0L
        }

    fun getLibraryEntriesStream(includeSubcategories: Boolean = false): Flow<List<LibraryEntry>> =
        queries
            .libraryEntriesTrigger()
            .asFlow()
            .conflate()
            .readSpacedOut(reloadGapMillis) { entryReader.entries(includeSubcategories) }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    suspend fun getLibraryEntries(includeSubcategories: Boolean = false): List<LibraryEntry> =
        withContext(ioDispatcher) {
            entryReader.entries(includeSubcategories)
        }

    /**
     * Adds per-category manual positions and custom cover presence to already loaded entries in one batch query.
     * Kept out of [getLibraryEntriesStream] so the reactive stream stays at a constant query count.
     */
    suspend fun enrichDisplayMetadata(entries: List<LibraryEntry>): List<LibraryEntry> =
        withContext(ioDispatcher) {
            if (entries.isEmpty()) {
                entries
            } else {
                val metadataByWork =
                    queries
                        .favoriteDisplayMetadata()
                        .executeAsList()
                        .groupBy { row -> row.work_id }

                entries.map { entry -> entry.withDisplayMetadata(metadataByWork[entry.id].orEmpty()) }
            }
        }

    suspend fun getCustomCover(workId: Long): ByteArray? =
        withContext(ioDispatcher) {
            queries.customInfoWithCoverByWork(workId).executeAsOneOrNull()?.cover
        }

    suspend fun getWork(key: WorkKey): WorkChapters? =
        withContext(ioDispatcher) {
            snapshotReader.getWork(key)
        }

    /** When each chapter of [key] in the history was last read, by chapter path. */
    suspend fun readTimes(key: WorkKey): Map<String, Long> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            work
                ?.let { queries.historyByWork(it.id).executeAsList() }
                .orEmpty()
                .filter { row -> row.last_read > 0 }
                .associate { row -> row.chapter_path to row.last_read }
        }

    suspend fun getWorkMetadata(key: WorkKey): WorkMetadata? =
        withContext(ioDispatcher) {
            snapshotReader.metadata(key)
        }

    /** The details of [key] as its source last sent them, without the person's own info. */
    suspend fun getSourceDetails(key: WorkKey): SourceWorkDetails? =
        withContext(ioDispatcher) {
            queries.sourceDetails(key)
        }

    /** What names one chapter's download, or null when the work or chapter is not stored. */
    suspend fun chapterDownloadInfo(
        key: WorkKey,
        chapterPath: String,
    ): DownloadChapterInfo? =
        withContext(ioDispatcher) {
            val query =
                queries.chapterDownloadInfo(
                    sourceId = key.sourceId,
                    workPath = key.path,
                    chapterPath = chapterPath,
                )
            val row = query.executeAsOneOrNull()

            row?.let { info ->
                DownloadChapterInfo(
                    workTitle = info.work_title,
                    chapterTitle = info.chapter_title,
                    scanlator = info.scanlator,
                    sourceOrder = info.source_order,
                )
            }
        }

    suspend fun snapshot(): List<WorkChapters> =
        withContext(ioDispatcher) {
            snapshotReader.snapshot()
        }

    suspend fun fullSnapshot(): LibraryState =
        withContext(ioDispatcher) {
            snapshotReader.read(includeCovers = true)
        }

    /** The number each category has in this library, which is another one in any other. */
    suspend fun categoryIds(): Map<CategoryKey, Long> =
        withContext(ioDispatcher) {
            queries.categories().executeAsList().associate { row ->
                CategoryKey(kind = MediaKind.valueOf(row.kind), name = row.name) to row.id
            }
        }

    suspend fun restoreMissing(entries: List<WorkChapters>): Unit =
        withContext(ioDispatcher) {
            restoreWriter.restoreMissing(entries)
        }

    suspend fun restore(
        state: LibraryState,
        options: LibraryRestoreOptions = LibraryRestoreOptions(),
        progress: RestoreProgressListener? = null,
    ): RestoreSummary =
        withContext(ioDispatcher) {
            restoreWriter.restore(state = state, options = options, progress = progress)
        }

    internal suspend fun restoreWithSearchMetadata(
        state: LibraryState,
        searchMetadata: List<SearchMetadataRecord>,
    ): LibraryRestoreOutcome =
        withContext(ioDispatcher) {
            restoreWithMetadata(state = state, searchMetadata = searchMetadata)
        }

    private fun restoreWithMetadata(
        state: LibraryState,
        searchMetadata: List<SearchMetadataRecord>,
    ): LibraryRestoreOutcome =
        queries.transactionWithResult {
            val existingCategories = existingCategoryKeys()
            val existingWorkKinds = existingWorkKinds()
            val conflicts = mutableListOf<RestoreIssue>()

            recordCategoryConflicts(
                categories = state.categories,
                existingCategories = existingCategories,
                conflicts = conflicts,
            )
            val filteredState =
                filterExistingWorks(
                    state = state,
                    existingWorkKinds = existingWorkKinds,
                    conflicts = conflicts,
                )
            val mergeFilteredState =
                filterMergedMembers(
                    state = filteredState,
                    existingWorkKinds = existingWorkKinds,
                    conflicts = conflicts,
                )
            val summary = restoreWriter.restore(mergeFilteredState)
            val newCategories =
                state.categories.count { category ->
                    CategoryKey(kind = category.kind, name = category.name) !in existingCategories
                }

            val summaryWithConflicts =
                summary.copy(
                    restoredCategories = newCategories,
                    ignored = conflicts + summary.ignored,
                )
            val acceptedWorkIds = acceptedWorkIds(mergeFilteredState)
            val metadataIssues = mutableListOf<RestoreIssue>()
            val restoredMetadata =
                restoreSearchMetadata(
                    searchMetadata = searchMetadata,
                    plannedKeys = state.works.mapTo(mutableSetOf()) { record -> record.work.key },
                    acceptedWorkIds = acceptedWorkIds,
                    issues = metadataIssues,
                )
            val combinedSummary =
                if (metadataIssues.isEmpty()) {
                    summaryWithConflicts
                } else {
                    summaryWithConflicts.copy(ignored = summaryWithConflicts.ignored + metadataIssues)
                }

            LibraryRestoreOutcome(
                summary = combinedSummary,
                acceptedKeys = acceptedWorkIds.keys,
                restoredSearchMetadata = restoredMetadata,
                restoredMergedMembers =
                    acceptedMergedMembers(
                        state = mergeFilteredState,
                        acceptedWorkIds = acceptedWorkIds,
                    ),
            )
        }

    private fun existingCategoryKeys(): Set<CategoryKey> =
        queries
            .categories()
            .executeAsList()
            .mapTo(mutableSetOf()) { row ->
                CategoryKey(kind = MediaKind.valueOf(row.kind), name = row.name)
            }

    private fun existingWorkKinds(): Map<WorkKey, String> =
        queries
            .works()
            .executeAsList()
            .associate { row -> WorkKey(sourceId = row.source_id, path = row.path) to row.kind }

    private fun recordCategoryConflicts(
        categories: List<CategoryRecord>,
        existingCategories: Set<CategoryKey>,
        conflicts: MutableList<RestoreIssue>,
    ) {
        for (category in categories) {
            val key = CategoryKey(kind = category.kind, name = category.name)

            if (key in existingCategories) {
                conflicts +=
                    RestoreIssue(
                        location = "category ${category.kind}:${category.name}",
                        reason = "existing category already exists",
                    )
            }
        }
    }

    private fun filterExistingWorks(
        state: LibraryState,
        existingWorkKinds: Map<WorkKey, String>,
        conflicts: MutableList<RestoreIssue>,
    ): LibraryState {
        val worksToRestore =
            state.works.filter { record ->
                val existingKind = existingWorkKinds[record.work.key]

                if (existingKind == null) {
                    true
                } else {
                    val reason =
                        if (existingKind == record.work.kind.name) {
                            "existing work already exists"
                        } else {
                            "existing kind $existingKind differs from legacy kind ${record.work.kind.name}"
                        }

                    conflicts +=
                        RestoreIssue(
                            location = "work ${record.work.key.sourceId}:${record.work.key.path}",
                            reason = reason,
                        )
                    false
                }
            }

        return state.copy(works = worksToRestore)
    }

    private fun filterMergedMembers(
        state: LibraryState,
        existingWorkKinds: Map<WorkKey, String>,
        conflicts: MutableList<RestoreIssue>,
    ): LibraryState {
        val restorableKinds =
            state.works
                .filter { record -> record.work.key !in existingWorkKinds }
                .associate { record -> record.work.key to record.work.kind }

        val works =
            state.works.map { record ->
                val mergeKind = restorableKinds[record.work.key]

                if (mergeKind == null || record.mergedMembers.isEmpty()) {
                    record
                } else {
                    val retained =
                        record.mergedMembers.filter { member ->
                            val reason =
                                mergedMemberConflict(
                                    record = record,
                                    member = member,
                                    mergeKind = mergeKind,
                                    restorableKinds = restorableKinds,
                                    existingWorkKinds = existingWorkKinds,
                                )

                            if (reason != null) {
                                conflicts +=
                                    RestoreIssue(
                                        location = "work ${record.work.key.sourceId}:${record.work.key.path}",
                                        reason = reason,
                                    )
                            }

                            reason == null
                        }

                    record.copy(mergedMembers = retained)
                }
            }

        return state.copy(works = works)
    }

    private fun mergedMemberConflict(
        record: WorkRecord,
        member: MergedMemberRecord,
        mergeKind: MediaKind,
        restorableKinds: Map<WorkKey, MediaKind>,
        existingWorkKinds: Map<WorkKey, String>,
    ): String? {
        val memberKey = member.memberKey
        val memberLabel = "${memberKey.sourceId}:${memberKey.path}"
        val memberKind = restorableKinds[memberKey]

        return when {
            memberKey == record.work.key -> {
                "self merged member $memberLabel"
            }

            memberKind == null && memberKey in existingWorkKinds -> {
                "merged member $memberLabel already exists"
            }

            memberKind == null -> {
                "missing merged member $memberLabel"
            }

            memberKind != mergeKind -> {
                "merged member $memberLabel kind ${memberKind.name} differs from " +
                    "merge kind ${mergeKind.name}"
            }

            else -> {
                null
            }
        }
    }

    private fun acceptedMergedMembers(
        state: LibraryState,
        acceptedWorkIds: Map<WorkKey, Long>,
    ): Int =
        state.works
            .filter { record -> record.work.key in acceptedWorkIds }
            .sumOf { record ->
                record.mergedMembers.count { member -> member.memberKey in acceptedWorkIds }
            }

    private fun restoreSearchMetadata(
        searchMetadata: List<SearchMetadataRecord>,
        plannedKeys: Set<WorkKey>,
        acceptedWorkIds: Map<WorkKey, Long>,
        issues: MutableList<RestoreIssue>,
    ): Int {
        var restoredMetadata = 0

        for (record in searchMetadata) {
            val workId = acceptedWorkIds[record.workKey]

            if (workId != null) {
                queries.upsertSearchMetadata(
                    work_id = workId,
                    uploader = record.uploader,
                    extra = record.extra,
                    indexed_extra = record.indexedExtra,
                    extra_version = record.extraVersion.toLong(),
                )
                restoredMetadata += 1
            } else if (record.workKey !in plannedKeys) {
                issues +=
                    RestoreIssue(
                        location = "work ${record.workKey.sourceId}:${record.workKey.path}",
                        reason = "missing work for search metadata",
                    )
            }
        }

        return restoredMetadata
    }

    private fun acceptedWorkIds(state: LibraryState): Map<WorkKey, Long> {
        val result = mutableMapOf<WorkKey, Long>()

        for (record in state.works) {
            val key = record.work.key
            val stored = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            if (stored != null && stored.kind == record.work.kind.name) {
                result[key] = stored.id
            }
        }

        return result
    }

    suspend fun saveProgress(
        key: WorkKey,
        chapterPath: String,
        position: ReadingPosition,
        read: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val kind =
                    when (position) {
                        is ReadingPosition.Page -> MediaKind.MANGA
                        is ReadingPosition.Text -> MediaKind.NOVEL
                    }

                if (work == null || work.kind != kind.name || position.index < 0) {
                    false
                } else if (queries.chapterByKey(work_id = work.id, path = chapterPath).executeAsOneOrNull() == null) {
                    false
                } else {
                    queries.saveProgress(
                        position = position.index,
                        read = read,
                        work_id = work.id,
                        path = chapterPath,
                    )
                    true
                }
            }
        }

    suspend fun chapterProgress(
        key: WorkKey,
        chapterPath: String,
    ): ProgressSnapshot? =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
            val chapter =
                work?.let {
                    queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull()
                }

            if (work == null || chapter == null) {
                null
            } else {
                val position =
                    when (MediaKind.valueOf(work.kind)) {
                        MediaKind.MANGA -> {
                            ReadingPosition.Page(chapter.position)
                        }

                        MediaKind.NOVEL -> {
                            ReadingPosition.Text(chapter.position)
                        }
                    }

                ProgressSnapshot(chapterPath = chapter.path, position = position, isRead = chapter.read)
            }
        }

    /** Marks one chapter read or unread; marking unread resets its stored position to zero. */
    suspend fun setChapterRead(
        key: WorkKey,
        chapterPath: String,
        read: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val chapter =
                    work?.let {
                        queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull()
                    }

                if (work == null || chapter == null) {
                    false
                } else {
                    val position = if (read) chapter.position else 0L

                    queries.saveProgress(
                        position = position,
                        read = read,
                        work_id = work.id,
                        path = chapterPath,
                    )
                    true
                }
            }
        }

    /**
     * J2K's "mark duplicate read chapter as read": the other unread chapters of the work that carry the same chapter
     * number as [chapterPath], which another scanlator posted, become read.
     */
    suspend fun markDuplicatesRead(
        key: WorkKey,
        chapterPath: String,
    ): List<String> =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val chapters = work?.let { queries.chapters(it.id).executeAsList() }.orEmpty()
                val number = chapters.find { chapter -> chapter.path == chapterPath }?.chapter_number

                if (work == null || number == null || number < 0.0) {
                    emptyList()
                } else {
                    val duplicates = chapters.filter { chapter -> isDuplicate(chapter, chapterPath, number) }

                    duplicates.forEach { chapter -> queries.markChapterRead(work.id, chapter) }
                    duplicates.map { chapter -> chapter.path }
                }
            }
        }

    /**
     * Stores reading progress for one chapter. [previous] is what the session last knew was stored; if the chapter
     * was reset to unread after that snapshot, the stale write is ignored and the reset progress is returned.
     */

    suspend fun saveReaderProgress(
        key: WorkKey,
        progress: ProgressSnapshot,
        previous: ProgressSnapshot? = null,
    ): ProgressSnapshot? =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val kind =
                    when (progress.position) {
                        is ReadingPosition.Page -> MediaKind.MANGA
                        is ReadingPosition.Text -> MediaKind.NOVEL
                    }

                val chapter =
                    work?.let {
                        queries.chapterByKey(work_id = it.id, path = progress.chapterPath).executeAsOneOrNull()
                    }

                if (work == null || chapter == null || progress.position.index < 0) {
                    null
                } else if (work.kind != kind.name) {
                    null
                } else {
                    saveChapterProgress(queries = queries, progress = progress, chapter = chapter, previous = previous)
                }
            }
        }

    private fun LibraryEntry.withDisplayMetadata(rows: List<MetadataRow>): LibraryEntry {
        val positions = rows.mapNotNull { row -> row.categoryPosition() }.toMap()
        val hasCustomCover = rows.any { row -> row.has_cover != 0L }
        val coverRevision = rows.maxOfOrNull { row -> row.cover_size } ?: 0L
        val categoryId = details.category?.id

        return copy(
            categoryPosition = categoryId?.let(positions::get),
            details =
                details.copy(
                    cover = details.cover.copy(hasCustomCover = hasCustomCover, customCoverRevision = coverRevision),
                ),
        )
    }
}

private fun MetadataRow.categoryPosition(): Pair<Long, Int>? {
    val categoryId = category_id
    val position = position

    return if (categoryId != null && position != null) categoryId to position.toInt() else null
}

private fun saveChapterProgress(
    queries: LibraryQueries,
    progress: ProgressSnapshot,
    chapter: ChapterRow,
    previous: ProgressSnapshot?,
): ProgressSnapshot {
    val storedPosition =
        when (progress.position) {
            is ReadingPosition.Page -> ReadingPosition.Page(chapter.position)
            is ReadingPosition.Text -> ReadingPosition.Text(chapter.position)
        }

    val isReset =
        previous != null &&
            previous.chapterPath == progress.chapterPath &&
            isChapterProgressReset(previous = previous, chapter = chapter)

    if (isReset) {
        return ProgressSnapshot(chapterPath = chapter.path, position = storedPosition, isRead = chapter.read)
    }

    val index = maxOf(a = chapter.position, b = progress.position.index)
    val position =
        when (progress.position) {
            is ReadingPosition.Page -> ReadingPosition.Page(index)
            is ReadingPosition.Text -> ReadingPosition.Text(index)
        }

    val merged = progress.copy(position = position, isRead = chapter.read || progress.isRead)

    queries.saveProgress(
        position = index,
        read = merged.isRead,
        work_id = chapter.work_id,
        path = chapter.path,
    )

    val pagesLeft = progress.pagesLeft

    // Only a save that moves the stored offset to this one also stores how much of the chapter is left.
    if (pagesLeft != null && progress.position.index >= chapter.position) {
        queries.savePagesLeft(pages_left = pagesLeft.toLong(), work_id = chapter.work_id, path = chapter.path)
    }

    return merged
}

private fun isChapterProgressReset(
    previous: ProgressSnapshot,
    chapter: ChapterRow,
): Boolean =
    when {
        previous.position.index > chapter.position -> true
        previous.isRead && !chapter.read -> true
        else -> false
    }

private fun mapWork(
    sourceId: Long,
    path: String,
    title: String,
    kind: String,
    favorite: Boolean,
): Work =
    Work(
        key = WorkKey(sourceId, path),
        title = title,
        kind = MediaKind.valueOf(kind),
        isFavorite = favorite,
    )

private fun isDuplicate(
    chapter: Chapter,
    readPath: String,
    number: Double,
): Boolean = !chapter.read && chapter.path != readPath && chapter.chapter_number == number

private fun LibraryQueries.markChapterRead(
    workId: Long,
    chapter: Chapter,
) = saveProgress(position = chapter.position, read = true, work_id = workId, path = chapter.path)
