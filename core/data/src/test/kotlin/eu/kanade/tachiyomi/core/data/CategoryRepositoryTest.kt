package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryRepositoryTest {
    @Test
    fun `category settings including update last run persist and filter by kind`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val repository = CategoryRepository(database, dispatcher)

                queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)
                queries.insertCategoryRow(name = "Novels", kind = MediaKind.NOVEL)
                val key = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
                val initial = checkNotNull(repository.getCategory(key))
                val updated =
                    initial.copy(
                        order = 4,
                        flags = 7,
                        mangaSort = 'd',
                        parentName = "Parent",
                        trackerStatus = 2,
                        updateInterval = 24,
                        updateLastRun = 500L,
                        dateAdded = 10L,
                        dateModified = 20L,
                    )

                val isSaved = repository.saveCategory(key = key, record = updated)
                val stored = repository.getCategory(key)
                val mangaCategories = repository.getCategories(MediaKind.MANGA)
                val novelCategories = repository.getCategories(MediaKind.NOVEL)
                val isLastRunSet = repository.setUpdateLastRun(key = key, timestamp = 900L)
                val isMissingSaved = repository.saveCategory(key = key, record = updated.copy(name = "Other"))
                val isMissingLastRun =
                    repository.setUpdateLastRun(
                        key = CategoryKey(kind = MediaKind.MANGA, name = "Missing"),
                        timestamp = 1000L,
                    )
                val afterLastRun = repository.getCategory(key)

                assertTrue(isSaved)
                assertEquals(updated, stored)
                assertEquals(listOf("Reading"), mangaCategories.map { it.name })
                assertEquals(listOf("Novels"), novelCategories.map { it.name })
                assertTrue(isLastRunSet)
                assertEquals(900L, afterLastRun?.updateLastRun)
                assertFalse(isMissingSaved)
                assertFalse(isMissingLastRun)
                assertNull(repository.getCategory(CategoryKey(kind = MediaKind.MANGA, name = "Missing")))
            }
        }
}
