package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries

/**
 * J2K's `networkToLocalManga`: a browsed work gets a row that is not in the library, so its details screen can open
 * and fetch it. A work outside the library takes the source's title and cover again; a library work keeps its own.
 */
internal class BrowsedWorkWriter(
    private val queries: LibraryQueries,
) {
    fun store(works: List<BrowsedWork>) {
        queries.transaction {
            for (work in works) {
                val existing =
                    queries.workByKey(source_id = work.key.sourceId, path = work.key.path).executeAsOneOrNull()

                if (existing == null) {
                    insert(work)
                    storeMemo(work)
                } else if (existing.kind == work.kind.name && work.title.isNotBlank()) {
                    queries.updateBrowsedWork(title = work.title, thumbnail_url = work.thumbnailUrl, id = existing.id)

                    if (!existing.favorite) storeMemo(work)
                }
            }
        }
    }

    private fun storeMemo(work: BrowsedWork) {
        work.memo?.let { memo ->
            queries.updateWorkMemo(memo = memo, source_id = work.key.sourceId, path = work.key.path)
        }
    }

    private fun insert(work: BrowsedWork) {
        queries.insertWork(
            source_id = work.key.sourceId,
            path = work.key.path,
            title = work.title,
            kind = work.kind.name,
            favorite = false,
            artist = null,
            author = null,
            description = null,
            status = 0,
            thumbnail_url = work.thumbnailUrl,
            date_added = 0,
            chapter_flags = 0,
            viewer_flags = 0,
        )
    }
}
