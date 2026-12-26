package eu.kanade.tachiyomi.data.download

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.ChapterDownloadSource
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadQueueCodec
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.core.download.FileDownloadQueuePersistence
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppDownloadIndexRefresherTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val index = DownloadIndexStore()

    @Test
    fun `the downloads of stored works are found, the library's own work first and local titles left out`() =
        runTest {
            val chapters = File(folder.root, "downloads/Merged source/Title")

            File(chapters, "Chapter 1").mkdirs()
            File(chapters, "Chapter 2").mkdirs()
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val dispatcher = UnconfinedTestDispatcher(testScheduler)
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)

                library.restoreMissing(
                    listOf(
                        work(sourceId = MERGED_SOURCE_ID, path = "/kept", isFavorite = true),
                        work(sourceId = MERGED_SOURCE_ID, path = "/browsed", isFavorite = false),
                        work(sourceId = LocalSource.ID, path = "/local", isFavorite = true),
                    ),
                )
                val manager =
                    DownloadManager(
                        storage = FileDownloadStorage(File(folder.root, "downloads")),
                        layout = DownloadLayout(),
                        indexStore = index,
                        source = NoSource,
                        persistence = FileDownloadQueuePersistence(File(folder.root, "queue")),
                        scope = backgroundScope,
                        ioDispatcher = dispatcher,
                    )

                assertEquals(2, AppDownloadIndexRefresher(library, SourceRegistry(), manager).refresh())
            }

            assertEquals(
                mapOf(DownloadWorkKey(MERGED_SOURCE_ID, "/kept") to setOf("chapter 1", "chapter 2")),
                index.withLockedIndex { loaded -> loaded.snapshot() },
            )
        }

    @Test
    fun `changing to another folder clears old downloads in the index and queue and keeps the new ones`() =
        runTest {
            val downloads = File(folder.root, "new-downloads")
            val work =
                DownloadWork(
                    source = DownloadSource(id = MERGED_SOURCE_ID, name = "Merged source"),
                    path = "/kept",
                    title = "Title",
                )
            val first = chapterTarget(work = work, path = "/1", title = "Chapter 1")
            val second = chapterTarget(work = work, path = "/2", title = "Chapter 2")
            val firstDirectory = File(downloads, "Merged source/Title/Chapter 1").apply { mkdirs() }

            val persistence = FileDownloadQueuePersistence(File(folder.root, "queue"))

            persistence.save(
                DownloadQueueCodec.encode(
                    tasks =
                        listOf(
                            DownloadTask(target = first, status = DownloadStatus.DOWNLOADED),
                            DownloadTask(target = second, status = DownloadStatus.DOWNLOADED),
                        ),
                    isPaused = true,
                ),
            )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val dispatcher = UnconfinedTestDispatcher(testScheduler)
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)

                index.withLockedIndex { loaded -> loaded.addChapter(work, "Chapter 2") }
                library.restoreMissing(listOf(work(sourceId = MERGED_SOURCE_ID, path = "/kept", isFavorite = true)))
                val manager =
                    DownloadManager(
                        storage = FileDownloadStorage(downloads),
                        layout = DownloadLayout(),
                        indexStore = index,
                        source = NoSource,
                        persistence = persistence,
                        scope = backgroundScope,
                        ioDispatcher = dispatcher,
                    )

                manager.awaitRestored()

                assertEquals(
                    listOf(first.key),
                    manager.state.value.tasks
                        .map { task -> task.key },
                )
                assertEquals(0, index.withLockedIndex { loaded -> loaded.getDownloadCount(work) })
                assertTrue(firstDirectory.isDirectory)

                val count = AppDownloadIndexRefresher(library, SourceRegistry(), manager).refresh(isOtherFolder = true)

                assertEquals(1, count)
                assertEquals(
                    mapOf(DownloadWorkKey(MERGED_SOURCE_ID, "/kept") to setOf("chapter 1")),
                    index.withLockedIndex { loaded -> loaded.snapshot() },
                )
                assertEquals(
                    listOf(first.key),
                    manager.state.value.tasks
                        .map { task -> task.key },
                )
            }
        }

    private fun chapterTarget(
        work: DownloadWork,
        path: String,
        title: String,
    ) = DownloadTarget(work = work, chapter = DownloadChapter(path = path, title = title))

    private fun work(
        sourceId: Long,
        path: String,
        isFavorite: Boolean,
    ) = WorkChapters(
        work =
            Work(
                key = WorkKey(sourceId = sourceId, path = path),
                title = "Title",
                kind = MediaKind.MANGA,
                isFavorite = isFavorite,
            ),
        chapters = emptyList(),
    )

    private object NoSource : ChapterDownloadSource {
        override fun resolve(target: DownloadTarget): ChapterContentSource = error("nothing is downloaded")

        override fun load(url: String): ByteArray = error("nothing is downloaded")
    }
}
