package eu.kanade.tachiyomi.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocator
import eu.kanade.tachiyomi.core.data.migration.MigrationPlanOutcome
import eu.kanade.tachiyomi.core.data.migration.MigrationRemainingDownloads
import eu.kanade.tachiyomi.core.data.migration.MigrationRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadIndexCodec
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.core.download.FileDownloadIndexPersistence
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.child
import eu.kanade.tachiyomi.di.DatabaseBindings
import eu.kanade.tachiyomi.di.DownloadBindings
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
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
                assertEquals(
                    MigrationRemainingDownloads(count = 1, bytes = 4),
                    stack.relocator.remaining(sourceKey),
                )

                val plan = stack.plan(mode = MigrationMode.MOVE)
                val report = stack.repository.apply(plan).getOrThrow()

                assertEquals(1, report.downloadRelocation.reassociated)
                assertEquals(MigrationRemainingDownloads(), report.remainingDownloads)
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
    fun `a chapter saved under its group's name moves to the destination's`() =
        runTest {
            withStack(StandardTestDispatcher(testScheduler), scanlator = "Group") { stack ->
                val sourceWork = stack.work(id = 1L, name = sourceName, title = "Obra")
                val sourceChapter = DownloadChapter(path = "/s1", title = "Chapter 1", scanlator = "Group")

                stack.writePage(sourceWork, chapter = sourceChapter)

                assertEquals(setOf("/s1"), stack.relocator.downloadedChapterPaths(sourceKey))

                val report = stack.repository.apply(stack.plan(mode = MigrationMode.MOVE)).getOrThrow()
                val moved =
                    stack.layout.chapterDir(
                        stack.work(id = 2L, name = destinationName, title = "Outra"),
                        DownloadChapter(path = "/d1", title = "Chapter 1", scanlator = "Group"),
                    )

                assertEquals(1, report.downloadRelocation.reassociated)
                assertEquals("page", stack.storage.readBytes(moved.child("01.jpg"))?.decodeToString())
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
    fun `library and relocator share the persisted download index across migration`() =
        runTest {
            withStack(StandardTestDispatcher(testScheduler)) { stack ->
                val sourceWork = stack.work(id = 1L, name = sourceName, title = "Obra")
                val sourceChapter = stack.sourceChapter()

                stack.writePage(sourceWork, chapter = sourceChapter)
                stack.indexPersistenceFile.writeText(
                    DownloadIndexCodec.encode(
                        mapOf(
                            DownloadWorkKey(sourceId = 1L, workPath = "/source") to
                                setOf(stack.layout.chapterDirName(sourceChapter)),
                        ),
                    ),
                )
                val before = stack.library.getLibraryEntries()

                assertEquals(1, before.downloadedChapters(sourceKey))
                assertEquals(0, before.downloadedChapters(destinationKey))
                val plan = stack.plan(mode = MigrationMode.MOVE)
                val report = stack.repository.apply(plan).getOrThrow()

                assertEquals(1, report.downloadRelocation.reassociated)
                val destinationWork = stack.work(id = 2L, name = destinationName, title = "Outra")
                val persisted = stack.persistedIndex()

                assertTrue(persisted[sourceWork.key].orEmpty().isEmpty())
                assertEquals(setOf("chapter 1"), persisted[destinationWork.key])
                val after = stack.library.getLibraryEntries()

                assertTrue(after.none { entry -> entry.work.key == sourceKey })
                assertEquals(1, after.downloadedChapters(destinationKey))
                assertEquals(setOf("/d1"), stack.relocator.downloadedChapterPaths(destinationKey))
                stack.indexPersistenceFile.writeText(DownloadIndexCodec.encode(emptyMap()))
                val afterDiskChange = stack.library.getLibraryEntries()

                assertEquals(1, afterDiskChange.downloadedChapters(destinationKey))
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
        scanlator: String? = null,
        block: suspend (Stack) -> Unit,
    ) {
        // Register SQLite JDBC in this classloader even when Robolectric tests ran earlier in the same worker.
        Class.forName("org.sqlite.JDBC")

        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val storage = FileDownloadStorage(File(directory.toFile(), "downloads"))
            val layout = DownloadLayout()
            val indexPersistenceFile = File(directory.toFile(), "download-index")
            val indexStore =
                DownloadIndexStore(
                    index = DownloadBindings.provideDownloadIndex(),
                    persistence = FileDownloadIndexPersistence(indexPersistenceFile),
                )
            val registry = SourceRegistry()

            registry.replace(
                owner = "test",
                sources =
                    listOf(
                        FakeSource(id = 1L, name = sourceName),
                        FakeSource(id = 2L, name = destinationName),
                    ),
            )
            val library =
                DatabaseBindings.provideLibraryRepository(
                    database = database,
                    sourceRegistry = registry,
                    downloadIndex = indexStore,
                    localStrings = LocalSourceStrings(),
                    ioDispatcher = dispatcher,
                )
            val relocator =
                DownloadBindings.provideDownloadRelocator(
                    library = library,
                    storage = storage,
                    layout = layout,
                    sourceRegistry = registry,
                    indexStore = indexStore,
                    ioDispatcher = dispatcher,
                )
            val repository =
                MigrationRepository(
                    database = database,
                    ioDispatcher = dispatcher,
                    downloadRelocator = relocator,
                )

            library.restore(seedState(scanlator))
            block(
                Stack(
                    repository = repository,
                    library = library,
                    relocator = relocator,
                    storage = storage,
                    layout = layout,
                    indexPersistenceFile = indexPersistenceFile,
                ),
            )
        }
    }

    private fun seedState(scanlator: String?): LibraryState =
        LibraryState(
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = sourceKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 42L),
                        chapters = listOf(chapter("/s1")),
                        chapterDetails = listOf(details(path = "/s1", scanlator = scanlator)),
                    ),
                    WorkRecord(
                        work = Work(key = destinationKey, title = "Outra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 10L),
                        chapters = listOf(chapter("/d1")),
                        chapterDetails = listOf(details(path = "/d1", scanlator = scanlator)),
                    ),
                ),
        )

    private fun List<LibraryEntry>.downloadedChapters(key: WorkKey): Int =
        single { entry -> entry.work.key == key }.details.activity.downloadedChapters

    private fun details(
        path: String,
        scanlator: String?,
    ): ChapterRecord = ChapterRecord(path = path, title = "Chapter 1", sourceOrder = 1L, scanlator = scanlator)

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
        val library: LibraryRepository,
        val relocator: MigrationDownloadRelocator,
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

    private class FakeSource(
        override val id: Long,
        override val name: String,
    ) : Source {
        override val language = "en"
        override val supportsLatest = true

        override suspend fun getPopularManga(page: Int): MangasPage = error("network must not be used")

        override suspend fun getLatestUpdates(page: Int): MangasPage = error("network must not be used")

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = error("network must not be used")
    }
}
