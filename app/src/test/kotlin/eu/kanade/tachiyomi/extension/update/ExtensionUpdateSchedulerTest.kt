package eu.kanade.tachiyomi.extension.update

import android.app.Application
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ExtensionUpdateSchedulerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private lateinit var workManager: WorkManager

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            application,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(application)
    }

    private fun unmeteredWorks(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(ExtensionUpdateWorker.UNMETERED_WORK_NAME).get()

    @Test
    fun `a wifi only retry runs once on an unmetered network`() {
        scheduleUnmeteredUpdateCheck(workManager)

        val work = unmeteredWorks().single()

        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(NetworkType.UNMETERED, work.constraints.requiredNetworkType)
        assertNull(work.periodicityInfo)
    }

    @Test
    fun `a second retry keeps the queued one`() {
        scheduleUnmeteredUpdateCheck(workManager)
        val first = unmeteredWorks().single().id

        scheduleUnmeteredUpdateCheck(workManager)

        assertEquals(first, unmeteredWorks().single().id)
    }

    @Test
    fun `turning checks off cancels the retry too`() {
        scheduleUnmeteredUpdateCheck(workManager)

        scheduleExtensionUpdateCheck(
            workManager = workManager,
            settings =
                object : ExtensionUpdateSettings {
                    override val isUpdateCheckEnabled: Boolean = false
                },
        )

        assertEquals(WorkInfo.State.CANCELLED, unmeteredWorks().single().state)
    }
}
