package eu.kanade.tachiyomi.di

import android.content.Context
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.update.DownloadRenames
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.MARK_DUPLICATE_CHAPTER_READ_EXISTING
import eu.kanade.tachiyomi.core.preferences.MARK_DUPLICATE_CHAPTER_READ_NEW
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.ChapterRename
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class LibraryUpdateBindingsTest {
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val shared =
        RuntimeEnvironment.getApplication().getSharedPreferences("update-${System.nanoTime()}", Context.MODE_PRIVATE)
    private val preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())

    @Test
    fun `the setting decides, at each update, whether a duplicate of a read chapter arrives read`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val dispatcher = UnconfinedTestDispatcher(testScheduler)
                val library = LibraryRepository(database, dispatcher)
                val sync =
                    LibraryUpdateBindings.provideLibraryChapterSync(
                        database = database,
                        preferences = preferences,
                        downloads = NoDownloads,
                        ioDispatcher = dispatcher,
                    )
                val known = listOf(chapter("/a"))
                val duplicates = preferences.markDuplicateReadChapterAsRead()

                library.restoreMissing(listOf(readWork()))
                duplicates.set(setOf(MARK_DUPLICATE_CHAPTER_READ_EXISTING))

                val second = known + chapter("/b")

                assertEquals(listOf("/b"), sync.syncChapters(key, second, fetchedAt = 1L)?.added)

                duplicates.set(setOf(MARK_DUPLICATE_CHAPTER_READ_NEW))

                assertEquals(
                    emptyList<String>(),
                    sync.syncChapters(key, second + chapter("/c"), fetchedAt = 2L)?.added,
                )
                assertEquals(
                    listOf(true, false, true),
                    listOf("/a", "/b", "/c").map { path -> library.chapterProgress(key, path)?.isRead },
                )
            }
        }

    private fun chapter(path: String) = SourceChapter(path = path, title = path, chapterNumber = 1.0)

    private fun readWork() =
        WorkChapters(
            work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = true),
            chapters =
                listOf(
                    Chapter(
                        path = "/a",
                        title = "/a",
                        sourceOrder = 0L,
                        position = ReadingPosition.Page(0),
                        isRead = true,
                        isBookmarked = false,
                        chapterNumber = 1.0,
                    ),
                ),
        )

    private object NoDownloads : DownloadRenames {
        override suspend fun renameWork(
            key: WorkKey,
            oldTitle: String,
            title: String,
        ) = Unit

        override suspend fun renameChapters(
            key: WorkKey,
            workTitle: String,
            chapters: List<ChapterRename>,
        ) = Unit
    }
}
