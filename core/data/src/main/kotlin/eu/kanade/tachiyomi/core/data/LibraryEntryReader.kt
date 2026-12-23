package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.Category
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryActivity
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryContent
import eu.kanade.tachiyomi.domain.library.LibraryCover
import eu.kanade.tachiyomi.domain.library.LibraryCredits
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryPublication
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.library.LibraryTracking
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow
import eu.kanade.tachiyomi.core.database.FavoriteCategories as CategoryRow
import eu.kanade.tachiyomi.core.database.FavoriteCustomInfo as CustomInfoRow
import eu.kanade.tachiyomi.core.database.History as HistoryRow
import eu.kanade.tachiyomi.core.database.Tracking as TrackingRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow
import eu.kanade.tachiyomi.core.database.Work_genre as WorkGenreRow

internal class LibraryEntryReader(
    private val queries: LibraryQueries,
    private val sourceProvider: (Long) -> LibrarySource,
    private val downloadedChapters: (WorkKey) -> Int,
) {
    /** [includeSubcategories] also lists each work in every ancestor of its categories, as J2K's option does. */
    fun entries(includeSubcategories: Boolean = false): List<LibraryEntry> {
        val (rows, orders) =
            queries.transactionWithResult {
                val read = readRows()
                val categories = queries.categories().executeAsList()
                val listed = if (includeSubcategories) read.withAncestors(categories) else read

                listed to categories.treeOrders()
            }

        return rows.workRows.flatMap { sourceRow ->
            val custom = rows.customByWork[sourceRow.id]
            val row = custom?.let { info -> sourceRow.withOverrides(info) } ?: sourceRow
            val sourceGenres = rows.genresByWork[row.id].orEmpty()
            val isGenresEdited = custom != null && custom.genres_overridden != 0L

            entriesForWork(
                row = row,
                relations =
                    WorkRelations(
                        chapterRows = rows.chaptersByWork[row.id].orEmpty(),
                        genres = if (isGenresEdited) rows.customGenresByWork[row.id].orEmpty() else sourceGenres,
                        history = rows.historyByWork[row.id].orEmpty(),
                        tracking = rows.trackingByWork[row.id].orEmpty(),
                        // Sections and tabs sort by this, so it is the place in the tree, not the saved number.
                        categories =
                            rows.categoriesByWork[row.id]
                                .orEmpty()
                                .map { category ->
                                    category.copy(
                                        sort_order = orders[category.id]?.toLong() ?: category.sort_order,
                                    )
                                },
                    ),
            )
        }
    }

    private fun readRows(): LibraryRows =
        LibraryRows(
            workRows = queries.favoriteWorks().executeAsList(),
            chaptersByWork = queries.favoriteChapters().executeAsList().groupBy(ChapterRow::work_id),
            genresByWork =
                queries
                    .favoriteGenres()
                    .executeAsList()
                    .groupBy(keySelector = WorkGenreRow::work_id, valueTransform = WorkGenreRow::name),
            historyByWork = queries.favoriteHistory().executeAsList().groupBy(HistoryRow::work_id),
            trackingByWork = queries.favoriteTracking().executeAsList().groupBy(TrackingRow::work_id),
            categoriesByWork = queries.favoriteCategories().executeAsList().groupBy(CategoryRow::work_id),
            customByWork = queries.favoriteCustomInfo().executeAsList().associateBy(CustomInfoRow::work_id),
            customGenresByWork =
                queries
                    .favoriteCustomGenres()
                    .executeAsList()
                    .groupBy(keySelector = { genre -> genre.work_id }, valueTransform = { genre -> genre.name }),
        )

    // The user's edits win over the source, as J2K shows the edited title, credits and status.
    private fun WorkRow.withOverrides(info: CustomInfoRow): WorkRow =
        copy(
            title = info.title ?: title,
            author = info.author ?: author,
            artist = info.artist ?: artist,
            description = info.description ?: description,
            status = info.status ?: status,
        )

    private fun entriesForWork(
        row: WorkRow,
        relations: WorkRelations,
    ): List<LibraryEntry> {
        val kind = MediaKind.valueOf(row.kind)
        val work =
            Work(
                key = WorkKey(sourceId = row.source_id, path = row.path),
                title = row.title,
                kind = kind,
                isFavorite = row.favorite,
            )
        val chapters = relations.chapterRows.map { chapter -> mapChapter(chapter, kind) }
        val lastFetchedAt = relations.chapterRows.maxOfOrNull { chapter -> chapter.date_fetch }?.takeIf { it > 0L }
        val source = sourceProvider(row.source_id)
        val details =
            LibraryDetails(
                credits = LibraryCredits(author = row.author, artist = row.artist),
                content = LibraryContent(description = row.description, tags = relations.genres),
                source = source,
                publication =
                    LibraryPublication(
                        status = publicationStatus(row.status),
                        seriesType =
                            SeriesTypeClassifier.classify(
                                tags = relations.genres,
                                sourceName = source.name,
                            ),
                    ),
                activity =
                    LibraryActivity(
                        dateAdded = row.date_added,
                        lastUpdatedAt = row.last_update.takeIf { it > 0L },
                        lastReadAt = relations.history.maxOfOrNull { it.last_read }?.takeIf { it > 0L },
                        firstReadAt = firstReadAt(relations),
                        lastFetchedAt = lastFetchedAt,
                        downloadedChapters = downloadedChapters(work.key),
                        tracking =
                            LibraryTracking(
                                trackedBy = relations.tracking.map { it.sync_id }.toSet(),
                                status = trackingStatus(relations.tracking),
                                score = trackingScore(relations.tracking),
                            ),
                    ),
                updateStrategy = UpdateStrategy.fromStored(row.update_strategy.toInt()),
                filteredScanlators = row.filtered_scanlators,
                scanlatorPriority = row.scanlator_priority,
                smartMergeMode = SmartMergeMode.fromStored(row.smart_merge_mode.toInt()),
                cover = LibraryCover(thumbnailUrl = row.thumbnail_url),
            )

        return mapEntries(
            row = row,
            work = work,
            chapters = chapters,
            details = details,
            categories = relations.categories,
        )
    }

    private fun mapEntries(
        row: WorkRow,
        work: Work,
        chapters: List<Chapter>,
        details: LibraryDetails,
        categories: List<CategoryRow>,
    ): List<LibraryEntry> =
        if (categories.isEmpty()) {
            listOf(LibraryEntry(id = row.id, work = work, chapters = chapters, details = details))
        } else {
            categories.map { category ->
                LibraryEntry(
                    id = row.id,
                    work = work,
                    chapters = chapters,
                    details = details.copy(category = mapCategory(category)),
                )
            }
        }

    private fun mapCategory(row: CategoryRow): LibraryCategory =
        LibraryCategory(
            id = row.id,
            name = row.name,
            order = row.sort_order.toInt(),
            mangaSort = row.manga_sort?.firstOrNull(),
            parentName = row.parent_name,
        )

    private fun mapChapter(
        row: ChapterRow,
        kind: MediaKind,
    ): Chapter {
        val position =
            when (kind) {
                MediaKind.MANGA -> ReadingPosition.Page(row.position)
                MediaKind.NOVEL -> ReadingPosition.Text(row.position)
            }

        return Chapter(
            path = row.path,
            title = row.title,
            sourceOrder = row.source_order,
            position = position,
            isRead = row.read,
            isBookmarked = row.bookmarked,
            scanlator = row.scanlator,
            chapterNumber = row.chapter_number,
            isBlacklisted = row.blacklisted,
            bookmarkColor = row.bookmark_color.toInt(),
            dateUpload = row.date_upload,
        )
    }

    private fun firstReadAt(relations: WorkRelations): Long? {
        if (relations.chapterRows.none { chapter -> chapter.read }) return null

        return relations.history
            .map { history -> history.last_read }
            .filter { lastRead -> lastRead > 0L }
            .minOrNull()
    }

    private fun trackingScore(tracking: List<TrackingRow>): Float {
        val scores =
            tracking.mapNotNull { track ->
                val score = track.score

                if (score > 0.0) {
                    val normalized = if (track.sync_id == ANILIST_SYNC_ID) score / ANILIST_SCALE else score

                    normalized
                } else {
                    null
                }
            }

        return if (scores.isEmpty()) 0f else scores.average().toFloat()
    }

    private fun trackingStatus(tracking: List<TrackingRow>) =
        tracking.firstNotNullOfOrNull { track ->
            TrackingStatusMapper.map(syncId = track.sync_id.toInt(), status = track.status.toInt())
        }

    private fun publicationStatus(status: Long): PublicationStatus =
        PublicationStatus.entries.getOrNull(status.toInt()) ?: PublicationStatus.UNKNOWN

    internal data class LibraryRows(
        val workRows: List<WorkRow>,
        val chaptersByWork: Map<Long, List<ChapterRow>>,
        val genresByWork: Map<Long, List<String>>,
        val historyByWork: Map<Long, List<HistoryRow>>,
        val trackingByWork: Map<Long, List<TrackingRow>>,
        val categoriesByWork: Map<Long, List<CategoryRow>>,
        val customByWork: Map<Long, CustomInfoRow>,
        val customGenresByWork: Map<Long, List<String>>,
    )

    private data class WorkRelations(
        val chapterRows: List<ChapterRow>,
        val genres: List<String>,
        val history: List<HistoryRow>,
        val tracking: List<TrackingRow>,
        val categories: List<CategoryRow>,
    )

    private companion object {
        const val ANILIST_SYNC_ID = 2L
        const val ANILIST_SCALE = 10.0
    }
}

// Adds each category's ancestors, found by `parent_name` within its kind, to the works filed under it.
private fun LibraryEntryReader.LibraryRows.withAncestors(categories: List<Category>): LibraryEntryReader.LibraryRows {
    val byName = categories.associateBy { category -> category.kind to category.name }

    fun ancestors(row: CategoryRow): List<CategoryRow> {
        val found = mutableListOf<CategoryRow>()
        val seen = mutableSetOf(row.name)
        var parent = byName[row.kind to row.name]?.parent_name

        while (parent != null && seen.add(parent)) {
            val category = byName[row.kind to parent] ?: break

            found +=
                CategoryRow(
                    work_id = row.work_id,
                    id = category.id,
                    name = category.name,
                    kind = category.kind,
                    sort_order = category.sort_order,
                    manga_sort = category.manga_sort,
                    parent_name = category.parent_name,
                )
            parent = category.parent_name
        }

        return found
    }

    val expanded =
        categoriesByWork.mapValues { (_, rows) ->
            (rows + rows.flatMap(::ancestors)).distinctBy { row -> row.id }
        }

    return copy(categoriesByWork = expanded)
}
