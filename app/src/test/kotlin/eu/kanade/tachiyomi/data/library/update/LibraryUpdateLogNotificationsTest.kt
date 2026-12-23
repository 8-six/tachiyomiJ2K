package eu.kanade.tachiyomi.data.library.update

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.core.content.FileProvider
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkipReason
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LibraryUpdateLogNotificationsTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val manager = application.getSystemService(NotificationManager::class.java)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("update-log-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    // FileProvider keeps the first cache folder it saw for the whole JVM, and each test has its own.
    @After
    fun forgetProviderPaths() {
        val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }

        (cache.get(null) as MutableMap<*, *>).clear()
    }

    @Test
    fun `skipped works are listed by reason in a log the notification opens`() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(true)
        val skip =
            LibraryUpdateSkip(
                work = LibraryUpdateWork(key = WorkKey(sourceId = 1L, path = "/a"), title = "Done Work"),
                reason = LibraryUpdateSkipReason.COMPLETED,
            )

        AndroidLibraryUpdateNotifier(application, preferences).showSkipped(listOf(skip))

        val notification = shadowOf(manager).allNotifications.single()

        assertEquals(listOf("Open log", "Learn why"), notification.actions.map { it.title.toString() })
        assertEquals(
            "! Skipped because series is complete\n  - Done Work\n",
            File(application.cacheDir, "logs/tachiyomi_update_skipped.txt").readText(),
        )
    }
}
