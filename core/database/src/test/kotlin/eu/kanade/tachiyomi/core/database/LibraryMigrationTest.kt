package eu.kanade.tachiyomi.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryMigrationTest {
    @Test
    fun `migration 1 to 3 keeps old works and chapters and adds the backup and custom tables`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            createVersionOneSchema(driver)
            driver.execute(null, INSERT_OLD_WORK, 0)
            driver.execute(null, INSERT_OLD_CHAPTER, 0)

            TachiDatabase.Schema.migrate(
                driver = driver,
                oldVersion = 1,
                newVersion = 3,
            )

            val queries = TachiDatabase(driver).libraryQueries
            val work = queries.workByKey(1901, "/manga/old").executeAsOne()
            val chapter = queries.chapterByKey(work.id, "/manga/old/ch1").executeAsOne()

            assertEquals("Old work", work.title)
            assertEquals("MANGA", work.kind)
            assertEquals(0L, work.status)
            assertEquals(0L, work.date_added)
            assertTrue(work.favorite)
            assertNull(work.artist)
            assertEquals(6L, chapter.position)
            assertEquals("Chapter one", chapter.title)
            assertEquals(0, queries.categories().executeAsList().size)
            assertEquals(0, queries.historyByWork(work.id).executeAsList().size)
            assertEquals(0, queries.trackingByWork(work.id).executeAsList().size)
            assertNull(queries.customInfoByWork(work.id).executeAsOneOrNull())
            assertEquals(0, queries.customGenresByWork(work.id).executeAsList().size)
        }
    }

    @Test
    fun `migration 2 to 3 keeps works written before the custom tables`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            createVersionOneSchema(driver)
            TachiDatabase.Schema.migrate(
                driver = driver,
                oldVersion = 1,
                newVersion = 2,
            )
            driver.execute(null, INSERT_OLD_WORK, 0)
            driver.execute(null, INSERT_OLD_CHAPTER, 0)

            TachiDatabase.Schema.migrate(
                driver = driver,
                oldVersion = 2,
                newVersion = 3,
            )

            val queries = TachiDatabase(driver).libraryQueries
            val work = queries.workByKey(1901, "/manga/old").executeAsOne()

            assertEquals("Old work", work.title)
            assertEquals("/manga/old/ch1", queries.chapterByKey(work.id, "/manga/old/ch1").executeAsOne().path)
            assertNull(queries.customInfoByWork(work.id).executeAsOneOrNull())
        }
    }

    private fun createVersionOneSchema(driver: JdbcSqliteDriver) {
        for (statement in VERSION_ONE_SCHEMA) {
            driver.execute(null, statement, 0)
        }
    }

    private companion object {
        const val INSERT_OLD_WORK =
            "INSERT INTO work(source_id, path, title, kind, favorite) " +
                "VALUES (1901, '/manga/old', 'Old work', 'MANGA', 1)"

        const val INSERT_OLD_CHAPTER =
            "INSERT INTO chapter(work_id, path, title, source_order, position, read, bookmarked) " +
                "VALUES (1, '/manga/old/ch1', 'Chapter one', 1, 6, 1, 0)"

        val VERSION_ONE_SCHEMA =
            listOf(
                "CREATE TABLE work (" +
                    "id INTEGER NOT NULL PRIMARY KEY," +
                    "source_id INTEGER NOT NULL," +
                    "path TEXT NOT NULL CHECK(length(path) > 0)," +
                    "title TEXT NOT NULL," +
                    "kind TEXT NOT NULL CHECK(kind IN ('MANGA', 'NOVEL'))," +
                    "favorite INTEGER NOT NULL," +
                    "UNIQUE(source_id, path)" +
                    ")",
                "CREATE INDEX work_library_order ON work(title COLLATE NOCASE, id) WHERE favorite = 1",
                "CREATE TABLE chapter (" +
                    "work_id INTEGER NOT NULL REFERENCES work(id) ON DELETE CASCADE," +
                    "path TEXT NOT NULL CHECK(length(path) > 0)," +
                    "title TEXT NOT NULL," +
                    "source_order INTEGER NOT NULL," +
                    "position INTEGER NOT NULL CHECK(position >= 0)," +
                    "read INTEGER NOT NULL," +
                    "bookmarked INTEGER NOT NULL," +
                    "PRIMARY KEY(work_id, path)" +
                    ")",
                "CREATE INDEX chapter_order ON chapter(work_id, source_order, path)",
            )
    }
}
