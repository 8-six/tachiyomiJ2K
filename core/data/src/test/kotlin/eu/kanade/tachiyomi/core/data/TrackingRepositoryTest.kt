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
class TrackingRepositoryTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `tracking records are inserted updated and deleted`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))
                val repository = TrackingRepository(database, dispatcher)
                val track =
                    TrackingRecord(
                        syncId = 2,
                        libraryId = 10L,
                        mediaId = 20L,
                        trackingUrl = "https://track.example.test/work",
                        title = "Tracked work",
                        lastChapterRead = 1.5f,
                        totalChapters = 12,
                        score = 8.5f,
                        status = 1,
                        startedReadingDate = 100L,
                        finishedReadingDate = 200L,
                        isPrivate = true,
                    )

                val isSaved = repository.saveTracking(key, track)
                val stored = repository.getTrack(key, syncId = 2)
                val updated =
                    track.copy(
                        libraryId = 30L,
                        mediaId = 40L,
                        lastChapterRead = 3.5f,
                        score = 9.5f,
                        status = 2,
                        isPrivate = false,
                    )
                val isUpdated = repository.saveTracking(key, updated)
                val isFirstSaved = repository.saveTracking(key, track.copy(syncId = 1))
                val storedBoth = repository.getTracking(key)
                val afterUpdate = repository.getTrack(key, syncId = 2)
                val isDeleted = repository.deleteTracking(key, syncId = 2)
                val isDeletedAgain = repository.deleteTracking(key, syncId = 2)
                val isMissingSaved =
                    repository.saveTracking(
                        WorkKey(sourceId = 9L, path = "/missing"),
                        track,
                    )

                assertTrue(isSaved)
                assertEquals(track, stored)
                assertTrue(isUpdated)
                assertEquals(updated, afterUpdate)
                assertTrue(isFirstSaved)
                assertEquals(listOf(1, 2), storedBoth.map { it.syncId })
                assertTrue(isDeleted)
                assertFalse(isDeletedAgain)
                assertFalse(isMissingSaved)
                assertNull(repository.getTrack(key, syncId = 2))
            }
        }
}
