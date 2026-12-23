package eu.kanade.tachiyomi.data.notification

import android.app.Application
import android.content.Context
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.ChapterDownloadSource
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadQueuePersistence
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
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
class NotificationPermissionTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val dispatcher = UnconfinedTestDispatcher()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val library = LibraryRepository(TachiDatabase(driver), dispatcher)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("notification-permission-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    @After
    fun closeDriver() {
        driver.close()
    }

    @Test
    fun `it asks once for a library and again when an automatic job is turned on`() =
        runTest(dispatcher) {
            val asked = mutableListOf<Boolean>()
            val collecting = launch { permission().needs().collect(asked::add) }

            assertEquals(emptyList<Boolean>(), asked)

            library.restoreMissing(
                listOf(
                    WorkChapters(
                        work =
                            Work(
                                key = WorkKey(1L, "/work"),
                                title = "Work",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                        chapters = emptyList(),
                    ),
                ),
            )
            preferences.backupInterval().set(24)

            assertEquals(listOf(false, true), asked)
            collecting.cancel()
        }

    @Test
    fun `the prompt is claimed once unless forced, and never when granted`() =
        runTest(dispatcher) {
            val permission = permission()

            assertFalse(permission.claimPrompt(isGranted = true, isForced = true))
            assertTrue(permission.claimPrompt(isGranted = false, isForced = false))
            assertFalse(permission.claimPrompt(isGranted = false, isForced = false))
            assertTrue(permission.claimPrompt(isGranted = false, isForced = true))
            assertTrue(preferences.hasShownNotifPermission().get())
        }

    private fun TestScope.permission() =
        NotificationPermission(
            library = library,
            downloads =
                DownloadManager(
                    storage = FileDownloadStorage(File(application.cacheDir, "permission-${System.nanoTime()}")),
                    layout = DownloadLayout(),
                    indexStore = DownloadIndexStore(),
                    source =
                        object : ChapterDownloadSource {
                            override fun resolve(target: DownloadTarget): ChapterContentSource? = null

                            override fun load(url: String): ByteArray = error("unused")
                        },
                    persistence =
                        object : DownloadQueuePersistence {
                            override fun load(): String? = null

                            override fun save(payload: String) = Unit
                        },
                    scope = backgroundScope,
                    ioDispatcher = dispatcher,
                ),
            preferences = preferences,
        )
}
