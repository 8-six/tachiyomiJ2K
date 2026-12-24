package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DownloadWorkSchedulerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private lateinit var workManager: WorkManager
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val configuration =
            Configuration
                .Builder()
                .setExecutor(SynchronousExecutor())
                .build()

        WorkManagerTestInitHelper.initializeTestWorkManager(application, configuration)
        workManager = WorkManager.getInstance(application)
        preferences =
            Preferences(
                AndroidPreferenceStore(
                    application
                        .getSharedPreferences("download-scheduler-test-${System.nanoTime()}", Context.MODE_PRIVATE),
                ),
                PreferenceDefaults(),
            )
    }

    @Test
    fun `wifi only preference requests unmetered network`() {
        preferences.downloadOnlyOverWifi().set(true)
        val request = DownloadWorkScheduler(workManager, preferences).buildRequest()

        assertEquals(NetworkType.UNMETERED, request.workSpec.constraints.requiredNetworkType)
        assertTrue(DownloadWorkScheduler.TAG in request.tags)
    }

    @Test
    fun `wifi only disabled requests connected network`() {
        preferences.downloadOnlyOverWifi().set(false)
        val request = DownloadWorkScheduler(workManager, preferences).buildRequest()

        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun `request uses exponential backoff and unique replace keeps one work`() {
        preferences.downloadOnlyOverWifi().set(true)
        val scheduler = DownloadWorkScheduler(workManager, preferences)
        val request = scheduler.buildRequest()

        assertEquals(BackoffPolicy.EXPONENTIAL, request.workSpec.backoffPolicy)
        assertEquals(
            DownloadWorkScheduler.BACKOFF_SECONDS * 1000L,
            request.workSpec.backoffDelayDuration,
        )
        scheduler.enqueue()
        preferences.downloadOnlyOverWifi().set(false)
        scheduler.replace()
        val workInfos = workManager.getWorkInfosForUniqueWork(DownloadWorkScheduler.WORK_NAME).get()

        assertEquals(1, workInfos.size)
        assertEquals(
            NetworkType.CONNECTED,
            workInfos.single().constraints.requiredNetworkType,
        )
    }

    @Test
    fun `enqueue keeps a single unique work request and cancel removes it`() {
        val scheduler = DownloadWorkScheduler(workManager, preferences)

        scheduler.enqueue()
        scheduler.enqueue()

        val workInfos = workManager.getWorkInfosForUniqueWork(DownloadWorkScheduler.WORK_NAME).get()

        assertEquals(1, workInfos.size)
        assertTrue(workInfos.single().state == WorkInfo.State.ENQUEUED)
        scheduler.cancel()

        assertEquals(
            WorkInfo.State.CANCELLED,
            workManager
                .getWorkInfosForUniqueWork(DownloadWorkScheduler.WORK_NAME)
                .get()
                .single()
                .state,
        )
    }
}
