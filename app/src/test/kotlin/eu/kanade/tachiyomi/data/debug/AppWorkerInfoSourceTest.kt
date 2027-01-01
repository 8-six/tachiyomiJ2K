package eu.kanade.tachiyomi.data.debug

import android.app.Application
import androidx.work.Configuration
import androidx.work.Data
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import eu.kanade.tachiyomi.data.backup.BackupScheduler
import eu.kanade.tachiyomi.data.download.DownloadWorker
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateWorker
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorker
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfo
import eu.kanade.tachiyomi.feature.settings.state.WorkerKind
import eu.kanade.tachiyomi.feature.settings.state.WorkerState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.UUID
import java.util.concurrent.TimeUnit

// The plain application: the real one schedules its own work in the background, which would be listed here too.
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppWorkerInfoSourceTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val libraryRequests = mutableListOf<LibraryUpdateRequest>()
    private lateinit var workManager: WorkManager
    private lateinit var source: AppWorkerInfoSource

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            application,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(application)
        source =
            AppWorkerInfoSource(
                application = application,
                libraryUpdates =
                    object : LibraryUpdateStarter {
                        override fun start(request: LibraryUpdateRequest): Boolean {
                            libraryRequests += request

                            return true
                        }

                        override fun stop() = Unit
                    },
            )
    }

    @Test
    fun `a scheduled backup is listed by its job with its next run`() =
        runBlocking {
            val request = BackupScheduler.periodicRequest(intervalHours = 12)

            workManager.enqueue(request)

            val worker = worker(request.id)

            assertEquals(WorkerKind.BACKUP, worker.kind)
            assertEquals(WorkerState.ENQUEUED, worker.state)
            assertTrue(BackupScheduler.TAG in worker.tags)
            assertTrue(checkNotNull(worker.nextRunMillis) > 0L)
            assertEquals(1, worker.attempt)
            assertTrue(worker.isRunnable)
        }

    @Test
    fun `cancel stops the work and it shows as cancelled`() =
        runBlocking {
            val request = BackupScheduler.periodicRequest(intervalHours = 12)

            workManager.enqueue(request)
            source.cancel(request.id.toString())

            val worker = worker(request.id)

            assertEquals(WorkerState.CANCELLED, worker.state)
            assertNull(worker.nextRunMillis)
            assertFalse(worker.isRunnable)
            assertFalse(worker.isCancellable)
        }

    @Test
    fun `run queues one extra check and the library update goes through its starter`() =
        runBlocking {
            val check = PeriodicWorkRequest.Builder(ExtensionUpdateWorker::class.java, 12, TimeUnit.HOURS).build()
            val library =
                OneTimeWorkRequest
                    .Builder(LibraryUpdateWorker::class.java)
                    .setInitialDelay(1, TimeUnit.HOURS)
                    .build()

            workManager.enqueue(listOf(check, library))

            assertTrue(source.run(check.id.toString()))
            assertTrue(source.run(check.id.toString()))

            val extra =
                workManager
                    .getWorkInfosForUniqueWork("${AppWorkerInfoSource.RUN_NOW_PREFIX}ExtensionUpdateWorker")
                    .get()

            assertEquals(1, extra.size)

            val libraryId =
                source
                    .workers()
                    .first()
                    .first { worker -> worker.kind == WorkerKind.LIBRARY_UPDATE }
                    .id

            assertTrue(source.run(libraryId))
            assertEquals(listOf(LibraryUpdateRequest()), libraryRequests)
        }

    @Test
    fun `downloads and unknown works cannot be run by hand`() =
        runBlocking {
            val download =
                OneTimeWorkRequest
                    .Builder(DownloadWorker::class.java)
                    .setInitialDelay(1, TimeUnit.HOURS)
                    .build()

            workManager.enqueue(download)

            assertFalse(source.run(download.id.toString()))
            assertFalse(source.run(UUID.randomUUID().toString()))
        }

    @Test
    fun `a work without a known worker is listed as another job`() {
        val info =
            WorkInfo(
                id = UUID.randomUUID(),
                state = WorkInfo.State.RUNNING,
                tags = setOf("com.example.OldWorker"),
                outputData = Data.EMPTY,
                progress = Data.EMPTY,
                runAttemptCount = 2,
            ).toWorkerInfo()

        assertEquals(WorkerKind.OTHER, info.kind)
        assertEquals(WorkerState.RUNNING, info.state)
        assertEquals(3, info.attempt)
        assertNull(info.nextRunMillis)
        assertFalse(info.isRunnable)
    }

    // Found by its id: work that another test class left running in the background can still land in the list.
    private suspend fun worker(id: UUID): WorkerInfo = source.workers().first().single { it.id == id.toString() }
}
