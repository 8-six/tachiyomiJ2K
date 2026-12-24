package eu.kanade.tachiyomi.data.entry

import android.app.Application
import androidx.core.net.toUri
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubResult
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.io.ByteArrayOutputStream
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppEntryEpubExportTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var application: Application
    private lateinit var driver: SqlDriver
    private lateinit var downloadsRoot: File

    @Before
    @Suppress("MissingUseCall") // The test owns the driver and closes it in tearDown.
    fun setUp() {
        application = RuntimeEnvironment.getApplication() as Application
        driver = AndroidSqliteDriver(TachiDatabase.Schema, application, null)
        downloadsRoot = File(application.filesDir, "downloads").apply { deleteRecursively() }
    }

    @After
    fun tearDown() {
        driver.close()
        downloadsRoot.deleteRecursively()
    }

    @Test
    fun `a chapter saved under its group's name goes into the book`() =
        runTest {
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, testDispatcher)
            val key = WorkKey(sourceId = LocalSource.ID, path = "novel")
            val target = "content://documents/book.epub"
            val book = ByteArrayOutputStream()

            library.restore(LibraryState(works = listOf(record(key))))
            File(downloadsRoot, "Local source/Novel/Group_Chapter 1/content.html").apply {
                check(parentFile?.mkdirs() == true)
                writeText("<p>Words</p>")
            }

            shadowOf(application.contentResolver).registerOutputStream(target.toUri(), book)

            val export =
                AppEntryEpubExport(
                    application = application,
                    library = library,
                    editing = LibraryEditingRepository(database, testDispatcher),
                    reader =
                        OfflineChapterReader(storage = FileDownloadStorage(downloadsRoot), layout = DownloadLayout()),
                    sources = SourceRegistry(),
                    ioDispatcher = testDispatcher,
                )

            assertEquals(
                EntryEpubResult.Exported(chapters = 1, skipped = 0),
                export.export(key = key, chapterPaths = listOf("/c1"), target = target),
            )
            assertTrue(book.size() > 0)
        }

    private fun record(key: WorkKey): WorkRecord =
        WorkRecord(
            work = Work(key = key, title = "Novel", kind = MediaKind.NOVEL, isFavorite = true),
            chapters =
                listOf(
                    Chapter(
                        path = "/c1",
                        title = "Chapter 1",
                        sourceOrder = 0L,
                        position = ReadingPosition.Text(0),
                        isRead = false,
                        isBookmarked = false,
                    ),
                ),
            chapterDetails = listOf(ChapterRecord(path = "/c1", title = "Chapter 1", scanlator = "Group")),
        )
}
