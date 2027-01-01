package eu.kanade.tachiyomi.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryMigrationTest {
    @Test
    fun `migration 1 to 4 keeps old works and chapters and initializes v4 columns and tables`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            createVersionOneSchema(driver)
            assertForeignKeysEnabled(driver)
            driver.execute(null, INSERT_OLD_WORK, 0)
            driver.execute(null, INSERT_OLD_CHAPTER, 0)

            TachiDatabase.Schema.migrate(
                driver = driver,
                oldVersion = 1,
                newVersion = 4,
            )
            assertForeignKeysEnabled(driver)

            val queries = TachiDatabase(driver).libraryQueries
            val work = queries.workByKey(1901, "/manga/old").executeAsOne()
            val chapter = queries.chapterByKey(work.id, "/manga/old/ch1").executeAsOne()

            assertEquals("Old work", work.title)
            assertEquals("MANGA", work.kind)
            assertEquals(0L, work.status)
            assertEquals(0L, work.date_added)
            assertTrue(work.favorite)
            assertNull(work.artist)
            assertV4WorkDefaults(work)
            assertEquals(6L, chapter.position)
            assertEquals("Chapter one", chapter.title)
            assertV4ChapterDefaults(chapter)
            assertEquals(0, queries.categories().executeAsList().size)
            assertEquals(0, queries.historyByWork(work.id).executeAsList().size)
            assertEquals(0, queries.trackingByWork(work.id).executeAsList().size)
            assertNull(queries.customInfoByWork(work.id).executeAsOneOrNull())
            assertEquals(0, queries.customGenresByWork(work.id).executeAsList().size)
            assertEquals(0, queries.mergedMembers(work.id).executeAsList().size)
            assertEquals(0, queries.highlightsByWork(work.id).executeAsList().size)
            assertEquals(0, queries.pluginStorageKeys("plugin", expires = 0L).executeAsList().size)
            assertEquals(0, queries.searchMetadataAll().executeAsList().size)
            assertV4Indexes(driver)

            queries.updateWorkContentTypeLocked(content_type_locked = true, id = work.id)

            assertTrue(queries.workByKey(1901, "/manga/old").executeAsOne().content_type_locked)
        }
    }

    @Test
    fun `migration 2 to 4 keeps categories genres history and tracking`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            createVersionOneSchema(driver)
            assertForeignKeysEnabled(driver)
            TachiDatabase.Schema.migrate(
                driver = driver,
                oldVersion = 1,
                newVersion = 2,
            )
            driver.execute(null, INSERT_OLD_WORK, 0)
            driver.execute(null, INSERT_OLD_CHAPTER, 0)
            driver.execute(null, INSERT_V2_CATEGORY, 0)
            driver.execute(null, INSERT_WORK_CATEGORY, 0)
            driver.execute(null, INSERT_V2_GENRE, 0)
            driver.execute(null, INSERT_V3_GENRE, 0)
            driver.execute(null, INSERT_V2_HISTORY, 0)
            driver.execute(null, INSERT_V2_TRACKING, 0)

            TachiDatabase.Schema.migrate(
                driver = driver,
                oldVersion = 2,
                newVersion = 4,
            )
            assertForeignKeysEnabled(driver)

            val queries = TachiDatabase(driver).libraryQueries
            val work = queries.workByKey(1901, "/manga/old").executeAsOne()
            val chapter = queries.chapterByKey(work.id, "/manga/old/ch1").executeAsOne()
            val category = queries.categoriesByWork(work.id).executeAsOne()

            assertEquals("Old work", work.title)
            assertEquals("Chapter one", chapter.title)
            assertEquals("Reading", category.name)
            assertEquals("Parent", category.parent_name)
            assertEquals(3L, category.update_interval)
            assertEquals(4L, category.date_added)
            assertEquals(5L, category.date_modified)
            assertEquals(0L, category.update_last_run)
            assertEquals(listOf("Action", "Drama"), queries.genresByWork(work.id).executeAsList())
            assertEquals(6L, queries.historyByKey(work.id, "/manga/old/ch1").executeAsOne().last_read)
            assertEquals(20L, queries.trackingByKey(work_id = work.id, sync_id = 2L).executeAsOne().media_id)
            assertNull(queries.customInfoByWork(work.id).executeAsOneOrNull())
            assertEquals(0, queries.customGenresByWork(work.id).executeAsList().size)
            assertV4WorkDefaults(work)
            assertV4ChapterDefaults(chapter)
            assertEquals(0, queries.mergedMembers(work.id).executeAsList().size)
            assertEquals(0, queries.highlightsByWork(work.id).executeAsList().size)
            assertEquals(0, queries.searchMetadataAll().executeAsList().size)
            assertV4Indexes(driver)
        }
    }

    @Test
    fun `migration 3 to 4 keeps custom info cover genres categories and metadata`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            createVersionThree(driver)
            assertForeignKeysEnabled(driver)
            TachiDatabase.Schema.migrate(
                driver = driver,
                oldVersion = 3,
                newVersion = 4,
            )
            assertForeignKeysEnabled(driver)

            val queries = TachiDatabase(driver).libraryQueries
            val work = queries.workByKey(1901, "/manga/old").executeAsOne()
            val chapter = queries.chapterByKey(work.id, "/manga/old/ch1").executeAsOne()
            val category = queries.categoriesByWork(work.id).executeAsOne()
            val customInfo = queries.customInfoWithCoverByWork(work.id).executeAsOne()

            assertEquals("Old work", work.title)
            assertEquals("Artist", work.artist)
            assertEquals("Author", work.author)
            assertEquals("Description", work.description)
            assertEquals(2L, work.status)
            assertEquals("https://example.test/cover", work.thumbnail_url)
            assertEquals(1234L, work.date_added)
            assertEquals(7L, work.chapter_flags)
            assertEquals(3L, work.viewer_flags)
            assertV4WorkDefaults(work)
            assertEquals(6L, chapter.position)
            assertV4ChapterDefaults(chapter)
            assertEquals("Reading", category.name)
            assertEquals("Parent", category.parent_name)
            assertEquals(3L, category.update_interval)
            assertEquals(0L, category.update_last_run)
            assertNull(category.position)
            assertEquals(listOf("Action", "Drama"), queries.genresByWork(work.id).executeAsList())
            assertEquals("Edited", customInfo.title)
            assertEquals("Custom artist", customInfo.artist)
            assertEquals("Custom author", customInfo.author)
            assertEquals("Custom description", customInfo.description)
            assertEquals(4L, customInfo.status)
            assertEquals(1L, customInfo.genres_overridden)
            assertEquals(listOf<Byte>(1, 2, 3, 4, 5), customInfo.cover?.toList())
            assertEquals(listOf("Custom genre"), queries.customGenresByWork(work.id).executeAsList())
            assertEquals(6L, queries.historyByKey(work.id, "/manga/old/ch1").executeAsOne().last_read)
            assertEquals(20L, queries.trackingByKey(work_id = work.id, sync_id = 2L).executeAsOne().media_id)
            assertEquals(0, queries.mergedMembers(work.id).executeAsList().size)
            assertEquals(0, queries.highlightsByWork(work.id).executeAsList().size)
            assertV4Indexes(driver)

            queries.updateCategoryLastRun(
                update_last_run = 99L,
                name = "Reading",
                kind = "MANGA",
            )

            assertEquals(99L, queries.categoriesByWork(work.id).executeAsOne().update_last_run)
        }
    }

    @Test
    fun `a migrated schema matches a fresh one`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { migrated ->
            createVersionThree(migrated)
            TachiDatabase.Schema.migrate(
                driver = migrated,
                oldVersion = 3,
                newVersion = TachiDatabase.Schema.version,
            )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { fresh ->
                assertEquals(describeSchema(fresh), describeSchema(migrated))
            }
        }
    }

    private fun describeSchema(driver: JdbcSqliteDriver): Map<String, List<String>> {
        val tables =
            queryStrings(
                driver,
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
            )
        val description = mutableMapOf("tables" to tables)

        for (table in tables) {
            description["columns:$table"] =
                queryStrings(driver, "PRAGMA table_info(${quoteIdentifier(table)})", includeAllColumns = true)
        }

        description["indexes"] =
            queryStrings(
                driver,
                "SELECT name || ':' || tbl_name FROM sqlite_master " +
                    "WHERE type = 'index' AND name NOT LIKE 'sqlite_%' ORDER BY name",
            )

        return description
    }

    private fun queryStrings(
        driver: JdbcSqliteDriver,
        sql: String,
        includeAllColumns: Boolean = false,
    ): List<String> {
        val result =
            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    val rows = mutableListOf<String>()

                    while (cursor.next().value) {
                        if (includeAllColumns) {
                            val values = (0 until 6).map { index -> cursor.getString(index) }

                            rows += values.joinToString(":")
                        } else {
                            rows += cursor.getString(0).orEmpty()
                        }
                    }

                    QueryResult.Value(rows)
                },
                parameters = 0,
            )

        return result.value
    }

    private fun quoteIdentifier(name: String): String {
        val quote = "\""

        return quote + name.replace(oldValue = quote, newValue = quote + quote) + quote
    }

    private fun assertForeignKeysEnabled(driver: JdbcSqliteDriver) {
        val result =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA foreign_keys",
                mapper = { cursor ->
                    QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null)
                },
                parameters = 0,
            )

        assertEquals(1L, result.value)
    }

    private fun assertV4WorkDefaults(work: Work) {
        assertEquals(0L, work.last_update)
        assertFalse(work.initialized)
        assertFalse(work.hide_title)
        assertNull(work.filtered_scanlators)
        assertNull(work.scanlator_priority)
        assertEquals(0L, work.smart_merge_mode)
        assertEquals(0L, work.preferred_tracker)
        assertEquals(0L, work.update_strategy)
        assertEquals("{}", work.memo)
        assertFalse(work.content_type_locked)
    }

    private fun assertV4ChapterDefaults(chapter: Chapter) {
        assertNull(chapter.scanlator)
        assertEquals(0L, chapter.bookmark_color)
        assertFalse(chapter.blacklisted)
        assertEquals(0L, chapter.date_fetch)
        assertEquals(0L, chapter.date_upload)
        assertEquals(0L, chapter.pages_left)
        assertNull(chapter.chapter_number)
        assertEquals("{}", chapter.memo)
    }

    private fun assertV4Indexes(driver: JdbcSqliteDriver) {
        val result =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type = 'index' AND name NOT LIKE 'sqlite_%'",
                mapper = { cursor ->
                    val names = mutableSetOf<String>()

                    while (cursor.next().value) {
                        cursor.getString(0)?.let(names::add)
                    }

                    QueryResult.Value(names)
                },
                parameters = 0,
            )
        val indexes = result.value

        assertTrue(
            indexes.containsAll(
                setOf(
                    "merged_member_work_id",
                    "highlight_work_id",
                    "highlight_chapter_path",
                    "search_metadata_uploader",
                    "search_metadata_indexed_extra",
                    "history_last_read",
                    "tracking_work_id",
                ),
            ),
            "missing v4 indexes, found $indexes",
        )
    }

    private fun createVersionThree(driver: JdbcSqliteDriver) {
        createVersionOneSchema(driver)
        TachiDatabase.Schema.migrate(
            driver = driver,
            oldVersion = 1,
            newVersion = 3,
        )
        driver.execute(null, INSERT_V3_WORK, 0)
        driver.execute(null, INSERT_OLD_CHAPTER, 0)
        driver.execute(null, INSERT_V3_CATEGORY, 0)
        driver.execute(null, INSERT_WORK_CATEGORY, 0)
        driver.execute(null, INSERT_V2_GENRE, 0)
        driver.execute(null, INSERT_V3_GENRE, 0)
        driver.execute(null, INSERT_V3_CUSTOM_INFO, 0)
        driver.execute(null, INSERT_V3_CUSTOM_GENRE, 0)
        driver.execute(null, INSERT_V2_HISTORY, 0)
        driver.execute(null, INSERT_V2_TRACKING, 0)
    }

    private fun createVersionOneSchema(driver: JdbcSqliteDriver) {
        driver.execute(null, "PRAGMA foreign_keys = ON", 0)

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

        const val INSERT_V3_WORK =
            "INSERT INTO work(" +
                "source_id, path, title, kind, favorite, artist, author, description, status, thumbnail_url, " +
                "date_added, chapter_flags, viewer_flags) " +
                "VALUES (1901, '/manga/old', 'Old work', 'MANGA', 1, 'Artist', 'Author', 'Description', 2, " +
                "'https://example.test/cover', 1234, 7, 3)"

        const val INSERT_V2_CATEGORY =
            "INSERT INTO category(" +
                "name, kind, sort_order, flags, manga_sort, parent_name, tracker_status, update_interval, " +
                "date_added, date_modified) " +
                "VALUES ('Reading', 'MANGA', 1, 2, 'a', 'Parent', 3, 3, 4, 5)"

        const val INSERT_V3_CATEGORY =
            "INSERT INTO category(" +
                "name, kind, sort_order, flags, manga_sort, parent_name, tracker_status, update_interval, " +
                "date_added, date_modified) " +
                "VALUES ('Reading', 'MANGA', 1, 2, 'a', 'Parent', 3, 3, 4, 5)"

        const val INSERT_WORK_CATEGORY =
            "INSERT INTO work_category(work_id, category_id) VALUES (1, 1)"

        const val INSERT_V2_GENRE =
            "INSERT INTO work_genre(work_id, position, name) VALUES (1, 0, 'Action')"

        const val INSERT_V3_GENRE =
            "INSERT INTO work_genre(work_id, position, name) VALUES (1, 1, 'Drama')"

        const val INSERT_V2_HISTORY =
            "INSERT INTO history(work_id, chapter_path, last_read, read_duration) " +
                "VALUES (1, '/manga/old/ch1', 6, 7)"

        const val INSERT_V2_TRACKING =
            "INSERT INTO tracking(" +
                "work_id, sync_id, library_id, media_id, tracking_url, title, last_chapter_read, total_chapters, " +
                "score, status, started_reading_date, finished_reading_date, is_private) " +
                "VALUES (1, 2, 10, 20, '', 'Tracked', 1.5, 10, 8.5, 1, 100, 200, 0)"

        const val INSERT_V3_CUSTOM_INFO =
            "INSERT INTO work_custom_info(" +
                "work_id, title, artist, author, description, status, genres_overridden, cover) " +
                "VALUES (1, 'Edited', 'Custom artist', 'Custom author', 'Custom description', 4, 1, X'0102030405')"

        const val INSERT_V3_CUSTOM_GENRE =
            "INSERT INTO work_custom_genre(work_id, position, name) VALUES (1, 0, 'Custom genre')"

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
