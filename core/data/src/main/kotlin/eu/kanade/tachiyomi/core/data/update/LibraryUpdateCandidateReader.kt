package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork

/** Reads the favorite works with what the update filters need, in one transaction. */
class LibraryUpdateCandidateReader(
    database: TachiDatabase,
) {
    private val queries = database.libraryUpdateQueries

    internal fun candidates(): List<LibraryUpdateCandidate> =
        queries.transactionWithResult {
            val categories =
                queries
                    .updateCandidateCategories()
                    .executeAsList()
                    .groupBy(keySelector = { row -> row.work_id }, valueTransform = { row -> row.category_id })

            queries.updateCandidates().executeAsList().map { row ->
                LibraryUpdateCandidate(
                    work =
                        LibraryUpdateWork(
                            key = WorkKey(sourceId = row.source_id, path = row.path),
                            title = row.title,
                        ),
                    categoryIds = categories[row.id]?.toSet() ?: setOf(DEFAULT_CATEGORY_ID),
                    status = row.status,
                    unreadCount = row.unread_count,
                    readCount = row.read_count,
                    updateStrategy = UpdateStrategy.fromStored(row.update_strategy.toInt()),
                )
            }
        }

    /**
     * J2K's per-category schedule for a library-wide run: keeps the works of the categories that are due at [now]
     * (no interval, or the interval passed since their last run, plus the default category) and stamps the
     * scheduled categories that came due.
     */
    internal fun dueCandidates(
        candidates: List<LibraryUpdateCandidate>,
        now: Long,
    ): List<LibraryUpdateCandidate> =
        queries.transactionWithResult {
            val categories = queries.scheduledCategories().executeAsList()
            val due =
                categories.filter { category ->
                    // A clock that was wrong may have left a last run in the future.
                    category.update_interval <= 0L ||
                        category.update_last_run > now ||
                        now - category.update_last_run >= category.update_interval * HOUR_MS
                }

            for (category in due.filter { row -> row.update_interval > 0L }) {
                queries.stampCategoryRun(update_last_run = now, id = category.id)
            }

            val dueIds = due.map { category -> category.id }.toSet() + DEFAULT_CATEGORY_ID

            candidates.filter { candidate -> candidate.categoryIds.any { id -> id in dueIds } }
        }

    private companion object {
        const val HOUR_MS = 60L * 60L * 1000L

        // J2K's id for the default category, which holds the works with no category row.
        const val DEFAULT_CATEGORY_ID = 0L
    }
}
