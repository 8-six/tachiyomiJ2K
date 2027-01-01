package eu.kanade.tachiyomi.core.data.update

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterSeed
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.insertChapterRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.ChapterRename
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadRenamesTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")
    private val calls = mutableListOf<String>()

    @Test
    fun `the downloads follow a chapter the source renames or gives to another group`() =
        withSync { sync ->
            sync.syncChapters(
                key = key,
                chapters =
                    listOf(
                        SourceChapter(path = "/c1", title = "Chapter 1: Dawn"),
                        SourceChapter(path = "/c2", title = "Chapter 2", scanlator = "Group"),
                        SourceChapter(path = "/c3", title = "Chapter 3", dateUpload = 5L),
                        SourceChapter(path = "/c4", title = "Chapter 4"),
                    ),
                fetchedAt = 1L,
            )

            assertEquals(
                listOf("Work: Chapter 1_Chapter 1: Dawn, Chapter 2_Group_Chapter 2"),
                calls,
            )
        }

    @Test
    fun `the downloads follow a new title, not the same or a blank one`() =
        withSync { sync ->
            for (title in listOf("Work", " ", "Work: Season 2")) {
                sync.updateDetails(key = key, details = SourceWorkDetails(title = title), refreshCover = false)
            }

            assertEquals(listOf("Work to Work: Season 2"), calls)
        }

    private fun withSync(block: suspend TestScope.(SourceChapterSync) -> Unit) =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val workId = database.libraryQueries.insertWorkRow(WorkSeed(title = "Work"))

                for (number in 1..3) {
                    database.libraryQueries.insertChapterRow(
                        workId,
                        ChapterSeed(path = "/c$number", title = "Chapter $number"),
                    )
                }

                block(SourceChapterSync(database, StandardTestDispatcher(testScheduler), RecordingRenames()))
            }
        }

    private inner class RecordingRenames : DownloadRenames {
        override suspend fun renameWork(
            key: WorkKey,
            oldTitle: String,
            title: String,
        ) {
            calls += "$oldTitle to $title"
        }

        override suspend fun renameChapters(
            key: WorkKey,
            workTitle: String,
            chapters: List<ChapterRename>,
        ) {
            calls +=
                "$workTitle: " +
                chapters.joinToString {
                    listOfNotNull(it.oldScanlator, it.oldTitle, it.scanlator, it.title).joinToString("_")
                }
        }
    }
}
