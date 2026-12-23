package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.ChapterDownloadSource
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadQueuePersistence
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.RemoteFile
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DownloadWorkerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("download-worker-test-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val layout = DownloadLayout()
    private val target =
        DownloadTarget(
            work = DownloadWork(source = DownloadSource(1L, "Source"), path = "/work", title = "Work"),
            chapter = DownloadChapter(path = "/chapter", title = "Chapter 1", scanlator = null, sourceOrder = 1L),
        )

    @Test
    fun `worker completes the queue and reports the finished state`() =
        runTest {
            val notifier = FakeDownloadNotifier()
            val manager = manager(scope = this, source = contentSource())
            val worker = worker(manager = manager, networkStatus = DownloadNetworkStatus { true }, notifier = notifier)

            manager.enqueue(listOf(target))
            val result = worker.doWork()

            assertEquals(ListenableWorker.Result.success(), result)
            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertTrue(notifier.finishedStates.isNotEmpty())
            assertTrue(notifier.progressStates.isNotEmpty())
        }

    @Test
    fun `worker reports error tasks when the queue finishes`() =
        runTest {
            val notifier = FakeDownloadNotifier()
            val emptySource =
                object : ChapterDownloadSource {
                    override fun resolve(target: DownloadTarget): ChapterContentSource? = null

                    override fun load(url: String): ByteArray = error("unused")
                }

            val manager = manager(scope = this, source = emptySource)
            val worker = worker(manager = manager, networkStatus = DownloadNetworkStatus { true }, notifier = notifier)

            manager.enqueue(listOf(target))
            val result = worker.doWork()

            assertEquals(ListenableWorker.Result.success(), result)
            assertEquals(
                DownloadStatus.ERROR,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertEquals(
                DownloadStatus.ERROR,
                notifier.finishedStates
                    .last()
                    .tasks
                    .single()
                    .status,
            )
        }

    @Test
    fun `worker retries without pausing when the network is blocked`() =
        runTest {
            val notifier = FakeDownloadNotifier()
            var isAllowed = false
            val manager = manager(scope = this, source = contentSource(), networkAllowed = { isAllowed })
            val worker =
                worker(manager = manager, networkStatus = DownloadNetworkStatus { isAllowed }, notifier = notifier)

            manager.enqueue(listOf(target))
            val blocked = worker.doWork()

            assertEquals(ListenableWorker.Result.retry(), blocked)
            assertFalse(manager.state.value.isPaused)
            assertEquals(
                DownloadStatus.QUEUED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertTrue(notifier.isDismissed)
            isAllowed = true
            val resumed = worker.doWork()

            assertEquals(ListenableWorker.Result.success(), resumed)
            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
        }

    private fun manager(
        scope: CoroutineScope,
        source: ChapterDownloadSource,
        networkAllowed: () -> Boolean = { true },
    ): DownloadManager =
        DownloadManager(
            storage = FileDownloadStorage(File(application.filesDir, "worker-downloads-${System.nanoTime()}")),
            layout = layout,
            indexStore = DownloadIndexStore(),
            source = source,
            persistence = MemoryQueuePersistence(),
            scope = scope,
            ioDispatcher = UnconfinedTestDispatcher(),
            networkAllowed = networkAllowed,
        )

    private fun contentSource(
        pages: List<RemoteFile> = listOf(RemoteFile(url = "https://img/1", fileName = "001.jpg")),
    ): ChapterDownloadSource =
        object : ChapterDownloadSource {
            override fun resolve(target: DownloadTarget): ChapterContentSource =
                ChapterContentSource.Manga(pages = pages)

            override fun load(url: String): ByteArray = "page".encodeToByteArray()
        }

    private fun worker(
        manager: DownloadManager,
        networkStatus: DownloadNetworkStatus,
        notifier: DownloadNotifier,
    ): DownloadWorker {
        val factory =
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker =
                    DownloadWorker(
                        context = appContext,
                        params = workerParameters,
                        manager = manager,
                        networkStatus = networkStatus,
                        preferences = preferences,
                        notifier = notifier,
                    )
            }

        return TestListenableWorkerBuilder<DownloadWorker>(application)
            .setWorkerFactory(factory)
            .build()
    }

    private class FakeDownloadNotifier : DownloadNotifier {
        val progressStates = mutableListOf<DownloadQueueState>()
        val finishedStates = mutableListOf<DownloadQueueState>()
        var isDismissed = false
        var isPausedShown = false

        override fun showProgress(state: DownloadQueueState) {
            progressStates += state
        }

        override fun onFinished(state: DownloadQueueState) {
            finishedStates += state
        }

        override fun warnMassDownload() = Unit

        override fun showPaused() {
            isPausedShown = true
        }

        override fun dismissPaused() {
            isPausedShown = false
        }

        override fun dismissProgress() {
            isDismissed = true
        }
    }

    private class MemoryQueuePersistence : DownloadQueuePersistence {
        private var payload: String? = null

        override fun load(): String? = payload

        override fun save(payload: String) {
            this.payload = payload
        }
    }
}
