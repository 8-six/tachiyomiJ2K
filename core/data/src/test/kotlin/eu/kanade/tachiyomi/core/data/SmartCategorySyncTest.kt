package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SmartCategorySyncTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `a tracker status moves the work between the bound categories of its branch`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val editing = LibraryEditingRepository(database, dispatcher)
                val tracking = TrackingRepository(database, dispatcher)

                queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))
                listOf("Reading", "Done", "Branch", "Branch reading").forEach { name ->
                    editing.createCategory(name, MediaKind.MANGA)
                }

                bind(editing, "Reading", CategoryDetails(trackerStatus = SmartCategorySync.STATUS_READING))
                bind(editing, "Done", CategoryDetails(trackerStatus = SmartCategorySync.STATUS_COMPLETED))
                bind(
                    editing,
                    "Branch reading",
                    CategoryDetails(parentName = "Branch", trackerStatus = SmartCategorySync.STATUS_READING),
                )

                // AniList (2): 1 reading, 2 completed.
                tracking.saveTracking(key, record(status = 1))
                val whileReading = membership(database)

                val work = queries.workByKey(source_id = 1L, path = "/work").executeAsOne()
                val branch = queries.categories().executeAsList().first { row -> row.name == "Branch" }

                queries.insertWorkCategory(work_id = work.id, category_id = branch.id)
                tracking.saveTracking(key, record(status = 2))
                val whenDone = membership(database)

                tracking.saveTracking(key, record(status = 1))
                val readingAgain = membership(database)

                assertEquals(setOf("Reading"), whileReading)
                assertEquals(setOf("Branch", "Done"), whenDone)
                assertEquals(setOf("Branch", "Reading", "Branch reading"), readingAgain)
            }
        }

    @Test
    fun `completed wins over reading and rereading counts for nothing`() {
        val statuses =
            listOf(
                TrackingStatus.READING,
                TrackingStatus.COMPLETED,
            )

        assertEquals(SmartCategorySync.STATUS_COMPLETED, SmartCategorySync.statusOf(statuses))
        assertEquals(
            SmartCategorySync.STATUS_NONE,
            SmartCategorySync.statusOf(listOf(TrackingStatus.REREADING)),
        )
    }

    private suspend fun bind(
        editing: LibraryEditingRepository,
        name: String,
        details: CategoryDetails,
    ) {
        editing.setCategoryDetails(CategoryKey(kind = MediaKind.MANGA, name = name), details)
    }

    private fun membership(database: TachiDatabase): Set<String> {
        val queries = database.libraryQueries
        val work = queries.workByKey(source_id = 1L, path = "/work").executeAsOne()

        return queries
            .categoriesByWork(work.id)
            .executeAsList()
            .map { row -> row.name }
            .toSet()
    }

    private fun record(status: Int): TrackingRecord =
        TrackingRecord(
            syncId = 2,
            libraryId = 10L,
            mediaId = 20L,
            trackingUrl = "https://track.example.test/work",
            title = "Tracked work",
            lastChapterRead = 0f,
            totalChapters = 12,
            score = 0f,
            status = status,
            startedReadingDate = 0L,
            finishedReadingDate = 0L,
            isPrivate = false,
        )
}
