package eu.kanade.tachiyomi.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadIndex
import eu.kanade.tachiyomi.core.download.DownloadIndexCodec
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.core.download.FileDownloadIndexPersistence
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.child
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

@OptIn(ExperimentalCoroutinesApi::class)
class AppMigrationDownloadRelocatorTest {
    @TempDir
    lateinit var directory: Path

    private val sourceKey = WorkKey(sourceId = 1L, path = "/source")
    private val destinationKey = WorkKey(sourceId = 2L, path = "/dest")
    private val sourceName = "Source One"
    private val destinationName = "Source Two"

    @Test
    fun `plan and apply move a downloaded chapter directory and persist the index`() =
        runTest {
            withStack(StandardTestDispatcher(testScheduler)) { stack ->
                val sourceWork = stack.work(id = 1L, name = sourceName, title = "Obra")

                stack.writePage(sourceWork, chapter = DownloadChapter(path = "/s1", title = "Chapter 1"))

                assertEquals(setOf("/s1"), stack.relocator.downloadedChapterPaths(sourceKey))

                val plan = stack.plan(mode = MigrationMode.MOVE)
                val report = stack.repository.apply(plan).getOrThrow()

                assertEquals(1, report.downloadRelocation.reassociated)
                assertFalse(stack.storage.exists(stack.layout.chapterDir(sourceWork, stack.sourceChapter())))
                val destinationWork = stack.work(id = 2L, name = destinationName, title = "Outra")
                val destinationDirectory =
                    stack.layout.chapterDir(
                        destinationWork,
                        DownloadChapter(path = "/d1", title = "Chapter 1"),
                    )

                assertTrue(stack.storage.exists(destinationDirectory))
                assertEquals("page", stack.storage.readBytes(destinationDirectory.child("01.jpg"))?.decodeToString())
                val persisted = stack.persistedIndex()

                assertEquals(setOf("chapter 1"), persisted[destinationWork.key])
                assertTrue(persisted[sourceWork.key].orEmpty().isEmpty())
            }
        }

    @Test
    fun `copy keeps the source artifact and lists both works in the index`() =
        runTest {
            withStack(StandardTestDispatcher(testScheduler)) { stack ->
                val sourceWork = stack.work(id = 1L, name = sourceName, title = "Obra")

                stack.writePage(sourceWork, chapter = DownloadChapter(path = "/s1", title = "Chapter 1"))

                val plan = stack.plan(mode = MigrationMode.COPY)
                val report = stack.repository.apply(plan).getOrThrow()

                assertEquals(1, report.downloadRelocation.reassociated)
                val destinationWork = stack.work(id = 2L, name = destinationName, title = "Outra")
                val destinationDirectory =
                    stack.layout.chapterDir(
                        destinationWork,
                        DownloadChapter(path = "/d1", title = "Chapter 1"),
                    )

                assertTrue(stack.storage.exists(stack.layout.chapterDir(sourceWork, stack.sourceChapter())))
                assertEquals("page", stack.storage.readBytes(destinationDirectory.child("01.jpg"))?.decodeToString())
                val persisted = stack.persistedIndex()

                assertEquals(setOf("chapter 1"), persisted[sourceWork.key])
                assertEquals(setOf("chapter 1"), persisted[destinationWork.key])
            }
        }

    @Test
    fun `unknown sources report nothing and a vanished artifact counts as missing`() =
        runTest {
            withStack(StandardTestDispatcher(testScheduler)) { stack ->
                assertEquals(emptySet<String>(), stack.relocator.downloadedChapterPaths(WorkKey(9L, "/missing")))
                assertEquals(emptySet<String>(), stack.relocator.downloadedChapterPaths(sourceKey))
                val sourceWork = stack.work(id = 1L, name = sourceName, title = "Obra")
                val artifact = stack.layout.chapterDir(sourceWork, stack.sourceChapter())

                stack.writePage(sourceWork, chapter = stack.sourceChapter())
                val plan = stack.plan(mode = MigrationMode.MOVE)

                stack.storage.delete(artifact)
                val report = stack.repository.apply(plan).getOrThrow()

                assertEquals(1, report.downloadRelocation.missing)
                assertEquals(0, report.downloadRelocation.reassociated)
                assertNull(stack.indexPersistenceFile.takeIf { file -> file.exists() })
            }
        }

    private suspend fun withStack(
        dispatcher: TestDispatcher,
        block: suspend (Stack) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, dispatcher)
            val storage = FileDownloadStorage(File(directory.toFile(), "downloads"))
            val layout = DownloadLayout()
            val index = DownloadIndex()
            val indexPersistenceFile = File(directory.toFile(), "download-index")
            val names = mapOf(1L to sourceName, 2L to destinationName)
            val relocator =
                AppMigrationDownloadRelocator(
                    library = library,
                    storage = storage,
                    layout = layout,
                    index = index,
                    indexPersistence = FileDownloadIndexPersistence(indexPersistenceFile),
                    sourceNames = { id -> names[id] },
                    ioDispatcher = dispatcher,
                )
            val repository =
                MigrationRepository(
                    database = database,
                    ioDispatcher = dispatcher,
                    downloadRelocator = relocator,
                )

            library.restore(seedState())
            block(
                Stack(
                    repository = repository,
                    relocator = relocator,
                    storage = storage,
                    layout = layout,
                    indexPersistenceFile = indexPersistenceFile,
                ),
            )
        }
    }

    private fun seedState(): LibraryState =
        LibraryState(
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = sourceKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 42L),
                        chapters = listOf(chapter(path = "/s1")),
                    ),
                    WorkRecord(
                        work = Work(key = destinationKey, title = "Outra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 10L),
                        chapters = listOf(chapter(path = "/d1")),
                    ),
                ),
        )

    private fun chapter(path: String): Chapter =
        Chapter(
            path = path,
            title = "Chapter 1",
            sourceOrder = 1L,
            position = ReadingPosition.Page(0),
            isRead = false,
            isBookmarked = false,
        )

    private class Stack(
        val repository: MigrationRepository,
        val relocator: AppMigrationDownloadRelocator,
        val storage: FileDownloadStorage,
        val layout: DownloadLayout,
        val indexPersistenceFile: File,
    ) {
        fun work(
            id: Long,
            name: String,
            title: String,
        ): DownloadWork =
            DownloadWork(
                source = DownloadSource(id = id, name = name),
                path = if (id == 1L) "/source" else "/dest",
                title = title,
            )

        fun sourceChapter(): DownloadChapter = DownloadChapter(path = "/s1", title = "Chapter 1")

        fun writePage(
            work: DownloadWork,
            chapter: DownloadChapter,
        ) {
            val pagePath = layout.chapterDir(work, chapter).child("01.jpg")

            storage.writeBytes(pagePath, "page".encodeToByteArray())
        }

        suspend fun plan(mode: MigrationMode): MigrationPlan {
            val outcome =
                repository.plan(
                    source = WorkKey(1L, "/source"),
                    destination = WorkKey(2L, "/dest"),
                    mode = mode,
                    now = 900L,
                )

            return (outcome as MigrationPlanOutcome.Planned).plan
        }

        fun persistedIndex(): Map<DownloadWorkKey, Set<String>> {
            val text = indexPersistenceFile.takeIf { file -> file.exists() }?.readText()

            return DownloadIndexCodec.decode(checkNotNull(text))
        }
    }
}
