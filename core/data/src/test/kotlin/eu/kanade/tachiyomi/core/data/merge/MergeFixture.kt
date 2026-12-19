package eu.kanade.tachiyomi.core.data.merge

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.data.update.SourceChapterSync
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.CoroutineDispatcher

/** An in-memory library, foreign keys on as in the app, with helpers to build merged works. */
internal class MergeFixture(
    dispatcher: CoroutineDispatcher,
) : AutoCloseable {
    private val driver =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).also { opened ->
            opened.execute(null, "PRAGMA foreign_keys = ON", 0)
        }
    val database = TachiDatabase(driver)
    val queries: LibraryQueries = database.libraryQueries
    val chapterSync = SourceChapterSync(database, dispatcher)

    fun work(
        key: WorkKey,
        isFavorite: Boolean,
    ): Long = queries.insertWorkRow(WorkSeed(sourceId = key.sourceId, path = key.path, isFavorite = isFavorite))

    fun member(
        mergeId: Long,
        memberId: Long,
        priority: Long,
        isInfo: Boolean = false,
        getChapterUpdates: Boolean = true,
    ) {
        queries.insertMergedMember(
            merge_id = mergeId,
            work_id = memberId,
            priority = priority,
            is_info = isInfo,
            get_chapter_updates = getChapterUpdates,
        )
    }

    suspend fun store(
        key: WorkKey,
        vararg numbers: Double,
    ) {
        chapterSync.syncChapters(
            key = key,
            chapters = numbers.map { number -> chapter(key, number) },
            fetchedAt = 1L,
        )
    }

    fun chapterPaths(key: WorkKey): List<String> {
        val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

        return work?.let { row -> queries.chapters(row.id).executeAsList().map { chapter -> chapter.path } }.orEmpty()
    }

    fun exists(key: WorkKey): Boolean =
        queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull() != null

    override fun close() {
        driver.close()
    }

    companion object {
        fun chapter(
            key: WorkKey,
            number: Double,
        ): SourceChapter =
            SourceChapter(path = "${key.path}/$number", title = "Chapter $number", chapterNumber = number)
    }
}
