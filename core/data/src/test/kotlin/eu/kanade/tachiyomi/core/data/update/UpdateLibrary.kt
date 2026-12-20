package eu.kanade.tachiyomi.core.data.update

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterSeed
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.attachCategory
import eu.kanade.tachiyomi.core.data.insertCategoryRow
import eu.kanade.tachiyomi.core.data.insertChapterRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** An in-memory library to seed the works an update reads. */
internal class UpdateLibrary(
    private val driver: JdbcSqliteDriver,
) {
    private val database = TachiDatabase(driver)
    private val queries = database.libraryQueries

    val reader = LibraryUpdateCandidateReader(database)

    fun category(
        name: String,
        kind: MediaKind = MediaKind.MANGA,
    ): Long = queries.insertCategoryRow(name = name, kind = kind)

    /** Gives [id] J2K's update schedule: every [hours], last run at [lastRun]. */
    fun schedule(
        id: Long,
        hours: Long,
        lastRun: Long,
    ) {
        driver
            .execute(null, "UPDATE category SET update_interval = $hours, update_last_run = $lastRun WHERE id = $id", 0)
    }

    fun lastRun(id: Long): Long =
        queries
            .categories()
            .executeAsList()
            .first { row -> row.id == id }
            .update_last_run

    fun work(seed: UpdateWorkSeed): WorkKey {
        val id =
            queries.insertWorkRow(
                WorkSeed(
                    sourceId = seed.sourceId,
                    path = seed.path,
                    title = seed.title,
                    kind = seed.kind,
                    isFavorite = seed.isFavorite,
                    status = seed.status,
                ),
            )

        repeat(seed.readChapters) { index -> chapter(id, "${seed.path}/read$index", isRead = true) }
        repeat(seed.unreadChapters) { index -> chapter(id, "${seed.path}/unread$index", isRead = false) }
        seed.categoryIds.forEach { categoryId -> queries.attachCategory(workId = id, categoryId = categoryId) }
        driver.execute(null, "UPDATE work SET update_strategy = ? WHERE id = ?", 2) {
            bindLong(0, seed.strategy.ordinal.toLong())
            bindLong(1, id)
        }

        if (seed.customTitle != null) {
            queries.insertWorkCustomInfo(
                work_id = id,
                title = seed.customTitle,
                artist = null,
                author = null,
                description = null,
                status = null,
                genres_overridden = 0,
                cover = null,
            )
        }

        return WorkKey(sourceId = seed.sourceId, path = seed.path)
    }

    private fun chapter(
        workId: Long,
        path: String,
        isRead: Boolean,
    ) {
        queries.insertChapterRow(workId = workId, seed = ChapterSeed(path = path, isRead = isRead))
    }
}
