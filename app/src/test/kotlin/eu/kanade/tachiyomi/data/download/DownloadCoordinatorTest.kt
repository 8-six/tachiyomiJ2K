package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.ChapterDownloadSource
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadQueueCodec
import eu.kanade.tachiyomi.core.download.DownloadQueuePersistence
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.RemoteFile
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DownloadCoordinatorTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val root = File(application.cacheDir, "coordinator-test-${System.nanoTime()}")
    private val layout = DownloadLayout()
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("coordinator-test-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private lateinit var workManager: WorkManager
    private val target =
        DownloadTarget(
            work = DownloadWork(source = DownloadSource(1L, "Source"), path = "/work", title = "Work"),
            chapter = DownloadChapter(path = "/chapter", title = "Chapter 1", scanlator = null, sourceOrder = 1L),
        )

    @Before
    fun setUp() {
        val configuration =
            Configuration
                .Builder()
                .setExecutor(SynchronousExecutor())
                .build()

        WorkManagerTestInitHelper.initializeTestWorkManager(application, configuration)
        workManager = WorkManager.getInstance(application)
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `start dismisses stale progress and schedules restored pending work`() =
        runTest {
            val persistence =
                MemoryQueuePersistence(
                    DownloadQueueCodec.encode(tasks = listOf(DownloadTask(target = target)), isPaused = false),
                )
            val manager =
                manager(scope = this, source = contentSource(), persistence = persistence, networkAllowed = { false })
            val scheduler = RecordingScheduler(workManager, preferences)
            val notifier = RecordingNotifier()
            val coordinatorScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val coordinator =
                coordinator(
                    manager = manager,
                    scheduler = scheduler,
                    networkStatus = networkStatus { false },
                    notifier = notifier,
                    scope = coordinatorScope,
                )

            coordinator.start()
            advanceUntilIdle()

            assertTrue(notifier.isDismissed)
            assertEquals(listOf("enqueue"), scheduler.operations)
            assertEquals(
                DownloadStatus.QUEUED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            coordinatorScope.cancel()
        }

    @Test
    fun `enqueue pause resume cancel and remove drive the scheduler`() =
        runTest {
            val manager = manager(scope = this, source = contentSource(), networkAllowed = { false })
            val scheduler = RecordingScheduler(workManager, preferences)
            val coordinator =
                coordinator(
                    manager = manager,
                    scheduler = scheduler,
                    networkStatus = networkStatus { true },
                    notifier = RecordingNotifier(),
                )

            coordinator.enqueue(listOf(target))
            assertEquals(listOf("enqueue"), scheduler.operations)

            coordinator.run(DownloadAction.PAUSE)
            assertTrue(manager.state.value.isPaused)
            assertEquals(listOf("enqueue", "cancel"), scheduler.operations)

            coordinator.resume()
            assertFalse(manager.state.value.isPaused)
            assertEquals(listOf("enqueue", "cancel", "enqueue"), scheduler.operations)

            assertTrue(coordinator.cancel(target.key))
            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertEquals(listOf("enqueue", "cancel", "enqueue", "cancel"), scheduler.operations)

            coordinator.enqueue(listOf(target))
            assertTrue(coordinator.remove(target.key))
            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertEquals(
                listOf("enqueue", "cancel", "enqueue", "cancel", "enqueue", "cancel"),
                scheduler.operations,
            )
        }

    @Test
    fun `retry and clearCompleted act on real queue tasks`() =
        runTest {
            val emptySource =
                object : ChapterDownloadSource {
                    override fun resolve(target: DownloadTarget): ChapterContentSource? = null

                    override fun load(url: String): ByteArray = error("unused")
                }

            val manager = manager(scope = this, source = emptySource)
            val scheduler = RecordingScheduler(workManager, preferences)
            val coordinator =
                coordinator(
                    manager = manager,
                    scheduler = scheduler,
                    networkStatus = networkStatus { true },
                    notifier = RecordingNotifier(),
                )

            coordinator.enqueue(listOf(target))
            advanceUntilIdle()
            assertEquals(
                DownloadStatus.ERROR,
                manager.state.value.tasks
                    .single()
                    .status,
            )
            assertTrue(coordinator.retry(target.key))
            advanceUntilIdle()
            assertEquals(
                DownloadStatus.ERROR,
                manager.state.value.tasks
                    .single()
                    .status,
            )

            val second = target.copy(chapter = target.chapter.copy(path = "/chapter/2", title = "Chapter 2"))
            val goodManager = manager(scope = this, source = contentSource())
            val goodCoordinator =
                coordinator(
                    manager = goodManager,
                    scheduler = scheduler,
                    networkStatus = networkStatus { true },
                    notifier = RecordingNotifier(),
                )

            goodCoordinator.enqueue(listOf(second))
            advanceUntilIdle()
            assertEquals(
                DownloadStatus.DOWNLOADED,
                goodManager.state.value.tasks
                    .single()
                    .status,
            )
            assertEquals(1, goodCoordinator.clearCompleted())
            assertTrue(
                goodManager.state.value.tasks
                    .isEmpty(),
            )
        }

    @Test
    fun `a queue limited to Wi-Fi says so while there is none`() =
        runTest {
            preferences.downloadOnlyOverWifi().set(true)
            var isAllowed = false
            val coordinator =
                coordinator(
                    manager = manager(scope = this, source = contentSource(), networkAllowed = { isAllowed }),
                    scheduler = RecordingScheduler(workManager, preferences),
                    networkStatus = networkStatus { isAllowed },
                    notifier = RecordingNotifier(),
                )

            coordinator.onNetworkChanged()
            assertTrue(coordinator.waitingForWifi.value)

            isAllowed = true
            coordinator.onNetworkChanged()
            assertFalse(coordinator.waitingForWifi.value)
        }

    @Test
    fun `network changes only refresh and schedule on transitions`() =
        runTest {
            var isAllowed = false
            val manager = manager(scope = this, source = contentSource(), networkAllowed = { isAllowed })
            val scheduler = RecordingScheduler(workManager, preferences)
            val coordinator =
                coordinator(
                    manager = manager,
                    scheduler = scheduler,
                    networkStatus = networkStatus { isAllowed },
                    notifier = RecordingNotifier(),
                )

            coordinator.enqueue(listOf(target))
            assertEquals(listOf("enqueue"), scheduler.operations)

            coordinator.onNetworkChanged()
            coordinator.onNetworkChanged()
            assertEquals(listOf("enqueue"), scheduler.operations)
            assertEquals(
                DownloadStatus.QUEUED,
                manager.state.value.tasks
                    .single()
                    .status,
            )

            isAllowed = true
            coordinator.onNetworkChanged()
            coordinator.onNetworkChanged()
            assertEquals(listOf("enqueue", "enqueue"), scheduler.operations)
            advanceUntilIdle()
            assertEquals(
                DownloadStatus.DOWNLOADED,
                manager.state.value.tasks
                    .single()
                    .status,
            )
        }

    @Test
    fun `preference changes replace work and pause cancels it`() =
        runTest {
            val manager = manager(scope = this, source = contentSource(), networkAllowed = { false })
            val scheduler = RecordingScheduler(workManager, preferences)
            val coordinator =
                coordinator(
                    manager = manager,
                    scheduler = scheduler,
                    networkStatus = networkStatus { true },
                    notifier = RecordingNotifier(),
                )

            coordinator.enqueue(listOf(target))
            coordinator.onPreferencesChanged()
            assertEquals(listOf("enqueue", "replace"), scheduler.operations)

            manager.pause()
            coordinator.onPreferencesChanged()
            assertEquals(listOf("enqueue", "replace", "cancel"), scheduler.operations)
        }

    @Test
    fun `the notification buttons pause with a paused notification, resume and cancel all`() =
        runTest {
            val manager = manager(scope = this, source = contentSource(), networkAllowed = { false })
            val notifier = RecordingNotifier()
            val coordinator =
                coordinator(
                    manager = manager,
                    scheduler = RecordingScheduler(workManager, preferences),
                    networkStatus = networkStatus { true },
                    notifier = notifier,
                )

            coordinator.enqueue(listOf(target))
            coordinator.run(DownloadAction.PAUSE)
            assertTrue(manager.state.value.isPaused)
            assertTrue(notifier.isPausedShown)

            coordinator.run(DownloadAction.RESUME)
            assertFalse(manager.state.value.isPaused)
            assertFalse(notifier.isPausedShown)

            coordinator.run(DownloadAction.PAUSE)
            coordinator.run(DownloadAction.CANCEL_ALL)
            assertTrue(
                manager.state.value.tasks
                    .isEmpty(),
            )
            assertFalse(notifier.isPausedShown)
        }

    private fun coordinator(
        manager: DownloadManager,
        scheduler: DownloadWorkScheduler,
        networkStatus: DownloadNetworkStatus,
        notifier: DownloadNotifier,
        scope: CoroutineScope? = null,
    ): DownloadCoordinator =
        DownloadCoordinator(
            manager = manager,
            scheduler = scheduler,
            networkStatus = networkStatus,
            preferences = preferences,
            notifier = notifier,
            scope = scope ?: CoroutineScope(UnconfinedTestDispatcher()),
        )

    private fun manager(
        scope: CoroutineScope,
        source: ChapterDownloadSource,
        persistence: DownloadQueuePersistence = MemoryQueuePersistence(),
        networkAllowed: () -> Boolean = { true },
    ): DownloadManager =
        DownloadManager(
            storage = FileDownloadStorage(File(root, "downloads-${System.nanoTime()}")),
            layout = layout,
            indexStore = DownloadIndexStore(),
            source = source,
            persistence = persistence,
            scope = scope,
            ioDispatcher = UnconfinedTestDispatcher(),
            networkAllowed = networkAllowed,
        )

    private fun contentSource(): ChapterDownloadSource =
        object : ChapterDownloadSource {
            override fun resolve(target: DownloadTarget): ChapterContentSource =
                ChapterContentSource.Manga(
                    pages = listOf(RemoteFile(url = "https://img/1", fileName = "001.jpg")),
                )

            override fun load(url: String): ByteArray = "page".encodeToByteArray()
        }

    private fun networkStatus(allowed: () -> Boolean): DownloadNetworkStatus =
        object : DownloadNetworkStatus {
            override fun isAllowed(onlyOverWifi: Boolean): Boolean = allowed()

            override fun observe(onChanged: () -> Unit) = Unit
        }

    private class RecordingScheduler(
        workManager: WorkManager,
        preferences: Preferences,
    ) : DownloadWorkScheduler(workManager, preferences) {
        val operations = mutableListOf<String>()

        override fun enqueue() {
            operations += "enqueue"
        }

        override fun replace() {
            operations += "replace"
        }

        override fun cancel() {
            operations += "cancel"
        }
    }

    private class RecordingNotifier : DownloadNotifier {
        var isDismissed = false
        var isPausedShown = false

        override fun showProgress(state: DownloadQueueState) = Unit

        override fun onFinished(state: DownloadQueueState) = Unit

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

    private class MemoryQueuePersistence(
        private var payload: String? = null,
    ) : DownloadQueuePersistence {
        override fun load(): String? = payload

        override fun save(payload: String) {
            this.payload = payload
        }
    }
}
