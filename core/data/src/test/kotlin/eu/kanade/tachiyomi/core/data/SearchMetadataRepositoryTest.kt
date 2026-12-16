package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchMetadataRepositoryTest {
    private val firstKey = WorkKey(sourceId = 1L, path = "/first")
    private val secondKey = WorkKey(sourceId = 2L, path = "/second")

    @Test
    fun `search metadata is indexed by extra and uploader and can be updated`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seedWorks(database)
                val repository = SearchMetadataRepository(database, dispatcher)
                val first =
                    metadata(
                        workKey = firstKey,
                        uploader = "uploader-a",
                        extra = """{"pages":10}""",
                        indexedExtra = "tag-a tag-b",
                        extraVersion = 1,
                    )
                val second =
                    metadata(
                        workKey = secondKey,
                        uploader = "uploader-b",
                        extra = """{"pages":20}""",
                        indexedExtra = "tag-a",
                        extraVersion = 2,
                    )

                val isFirstSaved = repository.saveSearchMetadata(first)
                val isSecondSaved = repository.saveSearchMetadata(second)
                val stored = repository.getSearchMetadata(firstKey)
                val all = repository.getAllSearchMetadata()
                val byTag = repository.findByIndexedExtra("tag-a")
                val byUploader = repository.findByUploader("uploader-a")
                val replacement =
                    first.copy(
                        uploader = "uploader-c",
                        extra = """{"pages":99}""",
                        indexedExtra = "tag-c",
                        extraVersion = 3,
                    )
                val isReplaced = repository.saveSearchMetadata(replacement)
                val replaced = repository.getSearchMetadata(firstKey)
                val oldTag = repository.findByIndexedExtra("tag-a")
                val newTag = repository.findByIndexedExtra("tag-c")

                assertTrue(isFirstSaved)
                assertTrue(isSecondSaved)
                assertEquals(first, stored)
                assertEquals(listOf(first, second), all)
                assertEquals(listOf(secondKey), byTag.map { it.workKey })
                assertEquals(listOf(first), byUploader)
                assertTrue(isReplaced)
                assertEquals(replacement, replaced)
                assertEquals(listOf(secondKey), oldTag.map { it.workKey })
                assertEquals(listOf(replacement), newTag)
            }
        }

    @Test
    fun `search metadata rejects missing work and supports deletion and clear`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seedWorks(database)
                val repository = SearchMetadataRepository(database, dispatcher)
                val first =
                    metadata(
                        workKey = firstKey,
                        uploader = "uploader-a",
                        extra = """{"pages":10}""",
                        indexedExtra = "tag-a",
                    )
                val second =
                    metadata(
                        workKey = secondKey,
                        uploader = "uploader-b",
                        extra = """{"pages":20}""",
                        indexedExtra = "tag-b",
                    )

                repository.saveSearchMetadata(first)
                repository.saveSearchMetadata(second)
                val isMissingSaved =
                    repository.saveSearchMetadata(
                        first.copy(workKey = WorkKey(sourceId = 9L, path = "/missing")),
                    )
                val isDeleted = repository.deleteSearchMetadata(firstKey)
                val isDeletedAgain = repository.deleteSearchMetadata(firstKey)

                assertFalse(isMissingSaved)
                assertTrue(isDeleted)
                assertFalse(isDeletedAgain)
                assertNull(repository.getSearchMetadata(firstKey))
                assertEquals(listOf(second), repository.getAllSearchMetadata())

                repository.clearSearchMetadata()

                assertTrue(repository.getAllSearchMetadata().isEmpty())
            }
        }

    private fun seedWorks(database: TachiDatabase) {
        val queries = database.libraryQueries

        queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/first"))
        queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/second"))
        queries.insertWorkRow(WorkSeed(sourceId = 3L, path = "/third"))
    }

    private fun metadata(
        workKey: WorkKey,
        uploader: String,
        extra: String,
        indexedExtra: String,
        extraVersion: Int = 0,
    ): SearchMetadataRecord =
        SearchMetadataRecord(
            workKey = workKey,
            uploader = uploader,
            extra = extra,
            indexedExtra = indexedExtra,
            extraVersion = extraVersion,
        )
}
