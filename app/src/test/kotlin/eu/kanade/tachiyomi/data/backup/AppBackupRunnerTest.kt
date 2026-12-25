package eu.kanade.tachiyomi.data.backup

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.net.toUri
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.backup.BackupConst
import eu.kanade.tachiyomi.core.backup.LibraryBackup
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateRunState
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateScheduler
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorker
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupStatus
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerSources
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppBackupRunnerTest {
    init {
        // DriverManager only sees the drivers loaded through the test's own class loader.
        Class.forName("org.sqlite.JDBC")
    }

    private val application = RuntimeEnvironment.getApplication() as Application
    private val uri = "content://documents/restore.tachibk"
    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val source = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val target = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val database = TachiDatabase(target)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("backup-runner-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    private lateinit var workManager: WorkManager
    private lateinit var runner: AppBackupRunner

    @Before
    fun setUp() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        WorkManagerTestInitHelper.initializeTestWorkManager(
            application,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(application)
        runner = runner()
    }

    @After
    fun tearDown() {
        source.close()
        target.close()
    }

    @Test
    fun `a finished restore schedules the three jobs from the restored settings`() =
        runTest(dispatcher) {
            preferences.backupInterval().set(12)
            preferences.libraryUpdateInterval().set(24)
            offerBackup()

            runner.restore(uri = uri, flags = BackupConst.RESTORE_ALL)

            assertTrue(runner.status.value is SettingsBackupStatus.Restored)
            assertEquals(2, works())
            assertTrue(isScheduled(BackupScheduler.WORK_NAME))
            assertTrue(isScheduled(LibraryUpdateScheduler.AUTO_WORK_NAME))
            assertTrue(isScheduled(ExtensionUpdateWorker.WORK_NAME))
        }

    @Test
    fun `a restore without the app settings leaves the jobs alone`() =
        runTest(dispatcher) {
            preferences.backupInterval().set(12)
            offerBackup()

            runner.restore(uri = uri, flags = BackupConst.RESTORE_LIBRARY)

            assertEquals(2, works())
            assertTrue(!isScheduled(BackupScheduler.WORK_NAME))
            assertTrue(!isScheduled(ExtensionUpdateWorker.WORK_NAME))
        }

    @Test
    fun `stopping a restore keeps nothing of it and says so`() =
        runTest(dispatcher) {
            offerBackup(onRead = { runner.stopRestore() })

            runner.restore(uri = uri, flags = BackupConst.RESTORE_ALL)

            assertEquals(SettingsBackupStatus.Idle, runner.status.value)
            assertEquals(0, works())
            assertEquals("Canceled restore", resultTitle())

            // A stop doesn't carry over to the next restore.
            offerBackup()
            runner.restore(uri = uri, flags = BackupConst.RESTORE_ALL)
            assertEquals(2, works())
        }

    private fun runner(): AppBackupRunner {
        val library = LibraryRepository(database, dispatcher)
        val settings =
            object : ExtensionUpdateSettings {
                override val isUpdateCheckEnabled: Boolean = true
            }

        return AppBackupRunner(
            application = application,
            backup = LibraryBackup(library, dispatcher),
            notifier = BackupNotifier(application = application, preferences = preferences),
            checker =
                BackupRestoreChecker(
                    SourceRegistry(),
                    TrackerCatalog(services = emptyList(), sources = NoSources),
                ),
            errorLog = RestoreErrorLog(application),
            followUp =
                RestoreFollowUp(
                    application = application,
                    preferences = preferences,
                    extensionSettings = settings,
                    libraryUpdates =
                        LibraryUpdateScheduler(
                            application = application,
                            preferences = preferences,
                            runState = LibraryUpdateRunState(),
                            scope = scope,
                            ioDispatcher = dispatcher,
                        ),
                    backups = BackupScheduler(application, preferences, scope),
                ),
            miuiWarning = MiuiBackupWarning(application),
            scope = scope,
            ioDispatcher = dispatcher,
        )
    }

    // A backup of two works, offered by the content resolver at [uri]. [onRead] runs when the restore reads it.
    private suspend fun offerBackup(onRead: () -> Unit = {}) {
        val origin = TachiDatabase(source)

        if (origin.libraryQueries
                .works()
                .executeAsList()
                .isEmpty()
        ) {
            insertWork(origin, "/one")
            insertWork(origin, "/two")
        }

        val bytes = ByteArrayOutputStream()

        LibraryBackup(LibraryRepository(origin, dispatcher), dispatcher).write(bytes).getOrThrow()
        shadowOf(application.contentResolver).registerInputStreamSupplier(uri.toUri()) {
            onRead()
            ByteArrayInputStream(bytes.toByteArray())
        }
    }

    private fun insertWork(
        database: TachiDatabase,
        path: String,
    ) {
        database.libraryQueries.insertWork(
            source_id = 1L,
            path = path,
            title = path,
            kind = MediaKind.MANGA.name,
            favorite = true,
            artist = null,
            author = null,
            description = null,
            status = 1L,
            thumbnail_url = null,
            date_added = 0L,
            chapter_flags = 0L,
            viewer_flags = 0L,
        )
    }

    private fun works(): Int =
        database.libraryQueries
            .works()
            .executeAsList()
            .size

    private fun isScheduled(name: String): Boolean {
        val works = workManager.getWorkInfosForUniqueWork(name).get()

        return works.any { it.state == WorkInfo.State.ENQUEUED }
    }

    private fun resultTitle(): String? {
        val manager = shadowOf(application.getSystemService(NotificationManager::class.java))

        return manager.getNotification(COMPLETE_ID)?.extras?.getString(Notification.EXTRA_TITLE)
    }

    private object NoSources : TrackerSources {
        override fun className(sourceId: Long): String? = null

        override fun installedClassNames(): Set<String> = emptySet()
    }

    private companion object {
        const val COMPLETE_ID = -503
    }
}
