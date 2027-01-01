package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.database.Category as CategoryRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow

internal class MembershipEditor(
    private val queries: LibraryQueries,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun moveWork(
        key: WorkKey,
        from: CategoryKey?,
        to: CategoryKey?,
    ): Boolean =
        queries.transactionWithResult {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
            val fromRow = from?.let { queries.findCategory(it) }
            val toRow = to?.let { queries.findCategory(it) }
            val isValid =
                work != null &&
                    canMove(work = work, from = from, to = to, fromRow = fromRow, toRow = toRow)

            if (!isValid) {
                false
            } else {
                if (fromRow != null && fromRow.id != toRow?.id) {
                    queries.deleteWorkCategory(work_id = work.id, category_id = fromRow.id)
                }

                if (toRow != null) {
                    queries.insertWorkCategory(work_id = work.id, category_id = toRow.id)
                }

                true
            }
        }

    fun addToLibrary(
        work: Work,
        categories: List<CategoryKey> = emptyList(),
    ): Boolean =
        queries.transactionWithResult {
            val existing = queries.workByKey(source_id = work.key.sourceId, path = work.key.path).executeAsOneOrNull()
            val categoryRows = categories.map { key -> queries.findCategory(key) }
            val isValid =
                isValidAddition(work = work, existing = existing, categories = categories, rows = categoryRows)

            if (!isValid) {
                false
            } else {
                val workId = writeLibraryWork(work = work, existing = existing)

                for (category in categoryRows) {
                    if (category != null) {
                        queries.insertWorkCategory(work_id = workId, category_id = category.id)
                    }
                }

                true
            }
        }

    fun removeFromLibrary(key: WorkKey): Boolean =
        queries.transactionWithResult {
            val existing = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            if (existing == null) {
                false
            } else {
                queries.updateWorkFavorite(favorite = false, id = existing.id)
                queries.deleteWorkMemberships(work_id = existing.id)
                true
            }
        }

    private fun canMove(
        work: WorkRow,
        from: CategoryKey?,
        to: CategoryKey?,
        fromRow: CategoryRow?,
        toRow: CategoryRow?,
    ): Boolean =
        (from != null || to != null) &&
            fromRow.isUsableFor(key = from, workKind = work.kind) &&
            toRow.isUsableFor(key = to, workKind = work.kind) &&
            (
                fromRow == null ||
                    queries
                        .workCategoryCount(work_id = work.id, category_id = fromRow.id)
                        .executeAsOne() > 0L
            )

    private fun isValidAddition(
        work: Work,
        existing: WorkRow?,
        categories: List<CategoryKey>,
        rows: List<CategoryRow?>,
    ): Boolean =
        (existing == null || existing.kind == work.kind.name) &&
            categories.all { it.kind == work.kind } &&
            rows.all { it != null }

    private fun writeLibraryWork(
        work: Work,
        existing: WorkRow?,
    ): Long =
        if (existing == null) {
            queries.insertWork(
                source_id = work.key.sourceId,
                path = work.key.path,
                title = work.title,
                kind = work.kind.name,
                favorite = true,
                artist = null,
                author = null,
                description = null,
                status = 0,
                thumbnail_url = null,
                date_added = now(),
                chapter_flags = 0,
                viewer_flags = 0,
            )
            queries.workByKey(source_id = work.key.sourceId, path = work.key.path).executeAsOne().id
        } else {
            if (!existing.favorite) {
                queries.updateWorkFavorite(favorite = true, id = existing.id)
                queries.updateWorkDateAdded(date_added = now(), id = existing.id)
            }

            existing.id
        }

    private fun CategoryRow?.isUsableFor(
        key: CategoryKey?,
        workKind: String,
    ): Boolean =
        when {
            key == null -> this == null
            this == null -> false
            else -> this.kind == workKind
        }
}
