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

    private companion object {
        // J2K's id for the default category, which holds the works with no category row.
        const val DEFAULT_CATEGORY_ID = 0L
    }
}
