package eu.kanade.tachiyomi.data.updater

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import eu.kanade.tachiyomi.ui.main.EXTRA_SHOW_APP_UPDATE
import eu.kanade.tachiyomi.updater.AppUpdateResult
import eu.kanade.tachiyomi.updater.GithubRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AppUpdateNotifierTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val manager = application.getSystemService(NotificationManager::class.java)
    private val update =
        AppUpdateResult.NewUpdate(
            release = GithubRelease(version = "v2", releaseLink = "https://example.org/v2"),
            apkUrl = "https://example.org/app.apk",
            checksumsUrl = null,
        )

    @Test
    fun `the update notification downloads, opens the release page and offers the update when tapped`() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(true)

        AppUpdateNotifier(application).promptUpdate(update)

        val notification = shadowOf(manager).allNotifications.single()
        val tapped = shadowOf(notification.contentIntent).savedIntent
        val download = shadowOf(notification.actions.first().actionIntent).savedIntent
        val page = shadowOf(notification.actions.last().actionIntent).savedIntent

        assertTrue(tapped.getBooleanExtra(EXTRA_SHOW_APP_UPDATE, false))
        assertEquals(listOf("Download", "Release page"), notification.actions.map { it.title.toString() })
        assertEquals(AppUpdateReceiver.ACTION_DOWNLOAD, download.action)
        assertEquals(update, AppUpdateDownloadWorker.updateOf(download::getStringExtra))
        assertEquals("https://example.org/v2", page.dataString)
    }
}
