package eu.kanade.tachiyomi.data.library.update

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.DEVICE_BATTERY_NOT_LOW
import eu.kanade.tachiyomi.core.preferences.DEVICE_CHARGING
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class LibraryUpdateSchedulerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val dispatcher = UnconfinedTestDispatcher()
    private val runState = LibraryUpdateRunState()
    private lateinit var workManager: WorkManager
    private lateinit var preferences: Preferences
    private lateinit var scheduler: LibraryUpdateScheduler

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            application,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(application)
        preferences =
            Preferences(
                AndroidPreferenceStore(
                    application.getSharedPreferences(
                        "library-scheduler-test-${System.nanoTime()}",
                        Context.MODE_PRIVATE,
                    ),
                ),
                PreferenceDefaults(),
            )
        scheduler =
            LibraryUpdateScheduler(
                application = application,
                preferences = preferences,
                runState = runState,
                scope = CoroutineScope(dispatcher),
                ioDispatcher = dispatcher,
            )
    }

    @Test
    fun `interval zero schedules no automatic update`() {
        preferences.libraryUpdateInterval().set(12)
        scheduler.schedulePeriodic()
        preferences.libraryUpdateInterval().set(0)
        scheduler.schedulePeriodic()

        assertTrue(automaticWorks().all { info -> info.state == WorkInfo.State.CANCELLED })
    }

    @Test
    fun `automatic update repeats every interval with the device restrictions`() {
        preferences.libraryUpdateInterval().set(12)
        preferences.libraryUpdateDeviceRestriction().set(setOf(DEVICE_ONLY_ON_WIFI, DEVICE_CHARGING))
        scheduler.schedulePeriodic()

        val work = automaticWorks().single()

        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(TimeUnit.HOURS.toMillis(12), work.periodicityInfo?.repeatIntervalMillis)
        assertEquals(NetworkType.UNMETERED, work.constraints.requiredNetworkType)
        assertTrue(work.constraints.requiresCharging())
        assertFalse(work.constraints.requiresBatteryNotLow())
        assertTrue(LibraryUpdateScheduler.TAG in work.tags)
    }

    @Test
    fun `restrictions map to WorkManager constraints`() {
        val none = libraryUpdateConstraints(emptySet())
        val battery = libraryUpdateConstraints(setOf(DEVICE_BATTERY_NOT_LOW))

        assertEquals(NetworkType.CONNECTED, none.requiredNetworkType)
        assertFalse(none.requiresCharging())
        assertTrue(battery.requiresBatteryNotLow())
    }

    @Test
    fun `a delayed automatic update waits one interval before its first run`() {
        val request = scheduler.periodicRequest(intervalHours = 24, isDelayed = true)

        assertEquals(TimeUnit.HOURS.toMillis(24), request.workSpec.initialDelay)
        assertEquals(0L, scheduler.periodicRequest(intervalHours = 24, isDelayed = false).workSpec.initialDelay)
    }

    @Test
    fun `manual requests queue one after another and a repeated one is dropped`() {
        val library = LibraryUpdateRequest()
        val picked = LibraryUpdateRequest(keys = setOf(WorkKey(sourceId = 1L, path = "/work")))

        assertTrue(scheduler.start(library))
        assertFalse(scheduler.start(library))
        assertTrue(scheduler.start(picked))
        assertEquals(2, manualWorks().size)
    }

    @Test
    fun `stop cancels every manual update and lets the same request start again`() {
        val request = LibraryUpdateRequest()

        scheduler.start(request)
        scheduler.stop()

        assertTrue(manualWorks().all { info -> info.state == WorkInfo.State.CANCELLED })
        assertTrue(scheduler.start(request))
    }

    @Test
    fun `stopping an automatic run schedules the next one an interval later`() =
        runTest {
            preferences.libraryUpdateInterval().set(12)
            scheduler.schedulePeriodic()
            val release = CompletableDeferred<Unit>()
            val running =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    runState.runExclusive(LibraryUpdateRequest(isAutomatic = true), isWaiting = true) {
                        release.await()
                    }
                }

            scheduler.stop()
            release.complete(Unit)
            running.join()

            val enqueued = automaticWorks().filter { info -> info.state == WorkInfo.State.ENQUEUED }

            assertEquals(1, enqueued.size)
            assertEquals(TimeUnit.HOURS.toMillis(12), enqueued.single().initialDelayMillis)
        }

    @Test
    fun `an automatic request is dropped while an update runs`() =
        runTest {
            val release = CompletableDeferred<Unit>()
            val running =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    runState.runExclusive(LibraryUpdateRequest(), isWaiting = true) { release.await() }
                }

            assertFalse(scheduler.start(LibraryUpdateRequest(isAutomatic = true)))
            release.complete(Unit)
            running.join()
        }

    @Test
    fun `a large pick is held in memory instead of the work input`() {
        val keys = (1..500).mapTo(mutableSetOf()) { index -> WorkKey(sourceId = 1L, path = "/manga/$index-title") }
        val request = LibraryUpdateRequest(keys = keys)

        assertFalse(request.isKeysInline)
        assertTrue(scheduler.start(request))
        assertEquals(1, manualWorks().size)
    }

    private fun automaticWorks(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(LibraryUpdateScheduler.AUTO_WORK_NAME).get()

    private fun manualWorks(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(LibraryUpdateScheduler.MANUAL_WORK_NAME).get()
}
