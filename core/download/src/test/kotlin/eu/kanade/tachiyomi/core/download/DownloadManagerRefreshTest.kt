package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DownloadManagerRefreshTest {
    @TempDir
    lateinit var directory: File

    private val layout = DownloadLayout()
    private val work = testWork()
    private val other = testWork(path = "/manga/naruto", title = "Naruto")
    private val root by lazy { File(directory, "downloads") }
    private val storage by lazy { FileDownloadStorage(root) }
    private val indexFile by lazy { File(directory, "index") }
    private val indexStore by lazy { DownloadIndexStore(persistence = FileDownloadIndexPersistence(indexFile)) }

    @Test
    fun `refresh finds files added outside the app and drops deleted ones, and saves the index`() =
        runTest {
            val manager = createManager(this)

            storage.writeBytes(layout.workDir(work).child("Chapter 1.cbz"), byteArrayOf(1))
            storage.createDirectories(layout.workDir(work).child("Chapter 2"))
            indexStore.withLockedIndex { index -> index.addChapter(other, "Chapter 9") }

            assertEquals(2, manager.refreshIndex(listOf(work, other)))

            val expected = mapOf(work.key to setOf("chapter 1", "chapter 2"))

            assertEquals(expected, indexStore.withLockedIndex { index -> index.snapshot() })
            assertEquals(expected, DownloadIndexCodec.decode(indexFile.readText()))
        }

    @Test
    fun `a half written archive is not a downloaded chapter`() =
        runTest {
            val target = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1")

            storage.writeBytes(layout.tempArchive(work, target.chapter), byteArrayOf(1))

            assertEquals(0, createManager(this).refreshIndex(listOf(work)))
            assertEquals(
                false,
                indexStore.withLockedIndex { index ->
                    index.isChapterDownloaded(target = target, storage = storage, layout = layout)
                },
            )
        }

    @Test
    fun `an unreachable folder keeps the known downloads`() =
        runTest {
            indexStore.withLockedIndex { index -> index.addChapter(work, "Chapter 1") }

            assertNull(createManager(this).refreshIndex(listOf(work)))
            assertEquals(
                mapOf(work.key to setOf("chapter 1")),
                indexStore.withLockedIndex { index -> index.snapshot() },
            )
        }

    @Test
    fun `a folder that reads as empty because its card is out keeps the known downloads`() =
        runTest {
            val emptied = FakeDownloadStorage().apply { createDirectories(layout.root) }
            val gone =
                object : DownloadStorage by emptied {
                    override fun isReachable(): Boolean = false
                }

            indexStore.withLockedIndex { index -> index.addChapter(work, "Chapter 1") }

            assertNull(createManager(this, storage = gone).refreshIndex(listOf(work)))
            assertEquals(
                mapOf(work.key to setOf("chapter 1")),
                indexStore.withLockedIndex { index -> index.snapshot() },
            )
        }

    @Test
    fun `another folder starts from what it holds`() =
        runTest {
            indexStore.withLockedIndex { index -> index.addChapter(work, "Chapter 1") }

            assertEquals(0, createManager(this).refreshIndex(works = listOf(work), isOtherFolder = true))
            assertEquals(
                emptyMap<DownloadWorkKey, Set<String>>(),
                indexStore.withLockedIndex { index -> index.snapshot() },
            )
        }

    @Test
    fun `another folder that does not answer is not taken for an empty one`() =
        runTest {
            val gone = FakeDownloadStorage().apply { isFolderReachable = false }

            assertNull(createManager(this, storage = gone).refreshIndex(works = listOf(work), isOtherFolder = true))
        }

    @Test
    fun `nothing downloaded yet finds nothing`() =
        runTest {
            assertEquals(0, createManager(this).refreshIndex(listOf(work)))
        }

    @Test
    fun `works with one folder leave it to the last one`() =
        runTest {
            val twin = testWork(path = "/manga/twin")

            storage.createDirectories(layout.workDir(work).child("Chapter 1"))

            assertEquals(1, createManager(this).refreshIndex(listOf(twin, work)))
            assertEquals(setOf(work.key), indexStore.withLockedIndex { index -> index.snapshot().keys })
        }

    private fun createManager(
        scope: TestScope,
        storage: DownloadStorage = this.storage,
    ): DownloadManager =
        DownloadManager(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            source = FakeChapterDownloadSource(),
            persistence = FakeDownloadQueuePersistence(),
            scope = scope,
            ioDispatcher = StandardTestDispatcher(scope.testScheduler),
        )
}
