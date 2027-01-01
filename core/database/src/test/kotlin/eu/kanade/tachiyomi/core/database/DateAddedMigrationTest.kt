package eu.kanade.tachiyomi.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.measureTime

class DateAddedMigrationTest {
    @Test
    fun `a work without a date gets the one of its first chapter list`() {
        migrated(
            work(id = 1),
            chapter(workId = 1, path = "/1", dateFetch = FETCHED),
            chapter(workId = 1, path = "/2", dateFetch = FETCHED + 1),
            chapter(workId = 1, path = "/3", dateFetch = FETCHED + DAY),
        ) { driver ->
            assertEquals(FETCHED + MINUTE, driver.dateAdded(1))
        }
    }

    @Test
    fun `a chapter without a fetch date does not count`() {
        migrated(
            work(id = 1),
            chapter(workId = 1, path = "/1", dateFetch = 0),
            chapter(workId = 1, path = "/2", dateFetch = FETCHED),
        ) { driver ->
            assertEquals(FETCHED + MINUTE, driver.dateAdded(1))
        }
    }

    @Test
    fun `a work that has a date keeps it`() {
        migrated(
            work(id = 1, dateAdded = 1234),
            chapter(workId = 1, path = "/1", dateFetch = FETCHED),
        ) { driver ->
            assertEquals(1234, driver.dateAdded(1))
        }
    }

    @Test
    fun `a work out of the library stays without a date`() {
        migrated(
            work(id = 1, favorite = false),
            chapter(workId = 1, path = "/1", dateFetch = FETCHED),
        ) { driver ->
            assertEquals(0, driver.dateAdded(1))
        }
    }

    @Test
    fun `a work without dated chapters stays without a date`() {
        migrated(
            work(id = 1),
            work(id = 2),
            chapter(workId = 2, path = "/1", dateFetch = 0),
        ) { driver ->
            assertEquals(0, driver.dateAdded(1))
            assertEquals(0, driver.dateAdded(2))
        }
    }

    @Test
    fun `a large library migrates in a few seconds`() {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            TachiDatabase.Schema.create(driver)
            driver.execute(
                null,
                "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 2000) " +
                    "INSERT INTO work(id, source_id, path, title, kind, favorite) " +
                    "SELECT i, 1, '/' || i, 'Work', 'MANGA', 1 FROM n",
                0,
            )
            driver.execute(
                null,
                "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 150) " +
                    "INSERT INTO chapter(work_id, path, title, source_order, position, read, bookmarked, date_fetch) " +
                    "SELECT work.id, '/' || i, 'Chapter', i, 0, 0, 0, $FETCHED + i FROM work, n",
                0,
            )

            val elapsed = measureTime { driver.migrate() }

            assertEquals(FETCHED + 1 + MINUTE, driver.dateAdded(2000))
            assertTrue(elapsed.inWholeSeconds < 5, "took $elapsed")
        }
    }

    private fun migrated(
        vararg rows: String,
        check: (JdbcSqliteDriver) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
            // Version 5 changes rows only, so the current schema is also the one of version 4.
            TachiDatabase.Schema.create(driver)

            for (row in rows) driver.execute(null, row, 0)

            driver.migrate()
            check(driver)
        }
    }

    private fun JdbcSqliteDriver.migrate() {
        TachiDatabase.Schema.migrate(driver = this, oldVersion = 4, newVersion = 5)
    }

    private fun JdbcSqliteDriver.dateAdded(id: Long): Long? =
        executeQuery(
            identifier = null,
            sql = "SELECT date_added FROM work WHERE id = $id",
            mapper = { cursor ->
                cursor.next()
                QueryResult.Value(cursor.getLong(0))
            },
            parameters = 0,
        ).value

    private fun work(
        id: Long,
        favorite: Boolean = true,
        dateAdded: Long = 0,
    ): String =
        "INSERT INTO work(id, source_id, path, title, kind, favorite, date_added) " +
            "VALUES ($id, 1, '/$id', 'Work', 'MANGA', ${if (favorite) 1 else 0}, $dateAdded)"

    private fun chapter(
        workId: Long,
        path: String,
        dateFetch: Long,
    ): String =
        "INSERT INTO chapter(work_id, path, title, source_order, position, read, bookmarked, date_fetch) " +
            "VALUES ($workId, '$path', 'Chapter', 1, 0, 0, 0, $dateFetch)"

    private companion object {
        const val FETCHED = 1_766_000_000_000L
        const val MINUTE = 60_000L
        const val DAY = 86_400_000L
    }
}
