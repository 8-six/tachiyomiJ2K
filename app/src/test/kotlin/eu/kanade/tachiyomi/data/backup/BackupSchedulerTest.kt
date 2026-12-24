package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BackupSchedulerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private lateinit var workManager: WorkManager
    private lateinit var preferences: Preferences
    private lateinit var scheduler: BackupScheduler

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            application,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(application)
        val shared = application.getSharedPreferences("backup-scheduler-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
        scheduler = BackupScheduler(application, preferences, TestScope(UnconfinedTestDispatcher()))
    }

    @Test
    fun `manual backups schedule nothing and an interval schedules the periodic backup`() {
        scheduler.startScheduling()
        assertTrue(scheduled().none { it.state == WorkInfo.State.ENQUEUED })

        preferences.backupInterval().set(48)
        assertEquals(1, scheduled().count { it.state == WorkInfo.State.ENQUEUED })

        preferences.backupInterval().set(0)
        assertTrue(scheduled().none { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun `the periodic request repeats every interval and waits for a battery that is not low`() {
        val request = BackupScheduler.periodicRequest(intervalHours = 6)

        assertEquals(TimeUnit.HOURS.toMillis(6), request.workSpec.intervalDuration)
        assertTrue(request.workSpec.constraints.requiresBatteryNotLow())
    }

    private fun scheduled(): List<WorkInfo> = workManager.getWorkInfosForUniqueWork(BackupScheduler.WORK_NAME).get()
}
