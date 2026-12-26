package eu.kanade.tachiyomi.data.library.update

import android.app.Application
import android.content.Context
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import eu.kanade.tachiyomi.appwidget.UpdatesWidgetRefresher
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_COMPLETED
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.data.extension.SourcesReady
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateFailure
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateReport
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class LibraryUpdateWorkerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences(
                    "library-update-worker-test-${System.nanoTime()}",
                    Context.MODE_PRIVATE,
                ),
            ),
            PreferenceDefaults(),
        )
    private val runState = LibraryUpdateRunState()
    private var widgetRefreshes = 0
    private var sourcesReady = SourcesReady {}
    private val notifier = FakeLibraryUpdateNotifier(application)
    private val work = LibraryUpdateWork(key = WorkKey(sourceId = 1L, path = "/work"), title = "Work")
    private val newChapters =
        LibraryUpdateNewChapters(work = work, chapterPaths = listOf("/c2"), chapterTitles = listOf("Chapter 2"))
    private val report =
        LibraryUpdateReport(
            target = LibraryUpdateTarget.CHAPTERS,
            newChapters = listOf(newChapters),
            failures = listOf(LibraryUpdateFailure(work = work, reason = "HTTP 503")),
            removedChapterPaths = mapOf(work.key to listOf("/c0")),
        )

    @Test
    fun `manual run updates with the preference settings, notifies and follows up the downloads`() =
        runTest {
            preferences.libraryUpdateMangaRestriction().set(setOf(MANGA_NON_COMPLETED))
            val progress = LibraryUpdateProgress(done = 0, total = 1, current = listOf(work))
            val engine = FakeLibraryUpdateEngine(report = { report }, progress = listOf(progress))
            val downloads = FakeLibraryUpdateDownloads()
            val request = LibraryUpdateRequest(keys = setOf(work.key))

            val result = worker(engine = engine, downloads = downloads, input = request.toInputData()).doWork()

            assertEquals(ListenableWorker.Result.success(), result)
            assertEquals(listOf(request), engine.requests)
            assertEquals(preferences.libraryUpdateSettings(), engine.settings.single())
            assertEquals(listOf(progress), notifier.progress)
            assertEquals(listOf(listOf(newChapters)), notifier.newChapters)
            assertEquals(report.failures, notifier.failures.single())
            assertEquals(listOf(listOf(newChapters)), downloads.downloaded)
            assertEquals(listOf(report.removedChapterPaths), downloads.removed)
            assertTrue(notifier.dismissals > 0)
            assertTrue(preferences.libraryUpdateLastTimestamp().get() > 0L)
            assertEquals(1, widgetRefreshes)
        }

    @Test
    fun `an update that starts the app waits for its extensions`() =
        runTest {
            val loaded = CompletableDeferred<Unit>()
            val engine = FakeLibraryUpdateEngine()

            sourcesReady = SourcesReady { loaded.await() }

            val run = launch { worker(engine = engine, input = LibraryUpdateRequest().toInputData()).doWork() }

            runCurrent()
            assertTrue(engine.requests.isEmpty())

            loaded.complete(Unit)
            run.join()
            assertEquals(1, engine.requests.size)
        }

    @Test
    fun `more than sixty works of one source warn once`() =
        runTest {
            val progress =
                listOf(
                    LibraryUpdateProgress(done = 0, total = 61, largestMeteredQueue = 61),
                    LibraryUpdateProgress(done = 1, total = 61, largestMeteredQueue = 61),
                )

            worker(FakeLibraryUpdateEngine(progress = progress), LibraryUpdateRequest().toInputData()).doWork()

            assertEquals(1, notifier.largeWarnings)
        }

    @Test
    fun `details run leaves the last chapter update time alone`() =
        runTest {
            val request = LibraryUpdateRequest(target = LibraryUpdateTarget.DETAILS)

            worker(engine = FakeLibraryUpdateEngine(), input = request.toInputData()).doWork()

            assertEquals(0L, preferences.libraryUpdateLastTimestamp().get())
        }

    @Test
    fun `automatic run limited to wifi fails without wifi and asks no source`() =
        runTest {
            preferences.libraryUpdateDeviceRestriction().set(setOf(DEVICE_ONLY_ON_WIFI))
            val engine = FakeLibraryUpdateEngine()
            val input = LibraryUpdateRequest(isAutomatic = true).toInputData()

            val result =
                worker(engine = engine, input = input, networkStatus = { onlyOverWifi -> !onlyOverWifi })
                    .doWork()

            assertEquals(ListenableWorker.Result.failure(), result)
            assertTrue(engine.requests.isEmpty())
        }

    @Test
    fun `automatic run while another update runs is retried later`() =
        runTest {
            preferences.libraryUpdateDeviceRestriction().set(emptySet())
            val release = CompletableDeferred<Unit>()
            val running =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    runState.runExclusive(request = LibraryUpdateRequest(), isWaiting = true) { release.await() }
                }

            val engine = FakeLibraryUpdateEngine()

            val input = LibraryUpdateRequest(isAutomatic = true).toInputData()

            val result = worker(engine = engine, input = input).doWork()

            assertEquals(ListenableWorker.Result.retry(), result)
            assertTrue(engine.requests.isEmpty())
            release.complete(Unit)
            running.join()
        }

    @Test
    fun `a busy automatic run keeps its works for the retry`() =
        runTest {
            preferences.libraryUpdateDeviceRestriction().set(emptySet())
            val release = CompletableDeferred<Unit>()
            val running =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    runState.runExclusive(request = LibraryUpdateRequest(), isWaiting = true) { release.await() }
                }

            val engine = FakeLibraryUpdateEngine()
            val request = LibraryUpdateRequest(keys = setOf(work.key), isAutomatic = true)
            val input = request.toInputData(keysTicket = runState.holdKeys(setOf(work.key)))

            assertEquals(ListenableWorker.Result.retry(), worker(engine = engine, input = input).doWork())
            release.complete(Unit)
            running.join()

            assertEquals(ListenableWorker.Result.success(), worker(engine = engine, input = input).doWork())
            assertEquals(listOf(request), engine.requests)
        }

    @Test
    fun `keys held by a process that died update nothing`() =
        runTest {
            val engine = FakeLibraryUpdateEngine()
            val input = LibraryUpdateRequest(keys = setOf(work.key)).toInputData(keysTicket = "lost")

            val result = worker(engine = engine, input = input).doWork()

            assertEquals(ListenableWorker.Result.success(), result)
            assertTrue(engine.requests.isEmpty())
        }

    @Test
    fun `keys held in memory reach the engine`() =
        runTest {
            val engine = FakeLibraryUpdateEngine()
            val ticket = runState.holdKeys(setOf(work.key))
            val input = LibraryUpdateRequest(keys = setOf(work.key)).toInputData(keysTicket = ticket)

            worker(engine = engine, input = input).doWork()

            assertEquals(setOf(work.key), engine.requests.single().keys)
        }

    @Test
    fun `a download failure keeps the run successful and its notifications`() =
        runTest {
            val engine = FakeLibraryUpdateEngine(report = { report })
            val downloads = FakeLibraryUpdateDownloads(failure = IOException("disk full"))

            val result =
                worker(engine = engine, downloads = downloads, input = LibraryUpdateRequest().toInputData()).doWork()

            assertEquals(ListenableWorker.Result.success(), result)
            assertEquals(listOf(listOf(newChapters)), notifier.newChapters)
        }

    @Test
    fun `a cancelled run still reports what finished`() =
        runTest {
            val engine = FakeLibraryUpdateEngine(report = { report.copy(isCancelled = true) })
            val downloads = FakeLibraryUpdateDownloads()

            worker(engine = engine, downloads = downloads, input = LibraryUpdateRequest().toInputData()).doWork()

            assertEquals(listOf(listOf(newChapters)), notifier.newChapters)
            assertEquals(listOf(report.removedChapterPaths), downloads.removed)
            assertEquals(1, widgetRefreshes)
        }

    @Test
    fun `a widget that cannot redraw keeps the run successful`() =
        runTest {
            val engine = FakeLibraryUpdateEngine(report = { report })

            val result =
                worker(
                    engine = engine,
                    input = LibraryUpdateRequest().toInputData(),
                    widgets = { throw IllegalStateException("no host") },
                ).doWork()

            assertEquals(ListenableWorker.Result.success(), result)
            assertEquals(listOf(listOf(newChapters)), notifier.newChapters)
        }

    private fun worker(
        engine: FakeLibraryUpdateEngine,
        input: Data,
        downloads: FakeLibraryUpdateDownloads = FakeLibraryUpdateDownloads(),
        networkStatus: DownloadNetworkStatus = DownloadNetworkStatus { true },
        widgets: UpdatesWidgetRefresher = UpdatesWidgetRefresher { widgetRefreshes++ },
    ): LibraryUpdateWorker {
        val runner =
            LibraryUpdateRunner(
                engine = engine,
                preferences = preferences,
                notifier = notifier,
                downloads = downloads,
                runState = runState,
                networkStatus = networkStatus,
                widgets = widgets,
                webhook = unusedWebhook(preferences),
            )
        val factory =
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker =
                    LibraryUpdateWorker(
                        context = appContext,
                        params = workerParameters,
                        runner = runner,
                        runState = runState,
                        notifier = notifier,
                        sourcesReady = sourcesReady,
                    )
            }

        return TestListenableWorkerBuilder<LibraryUpdateWorker>(application)
            .setInputData(input)
            .setWorkerFactory(factory)
            .build()
    }
}
