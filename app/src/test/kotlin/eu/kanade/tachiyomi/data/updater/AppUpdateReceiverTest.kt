package eu.kanade.tachiyomi.data.updater

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageInstaller
import eu.kanade.tachiyomi.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppUpdateReceiverTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val manager = application.getSystemService(NotificationManager::class.java)
    private val question =
        Intent(AppUpdateReceiver.ACTION_INSTALL_STATUS)
            .putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_PENDING_USER_ACTION)
            .putExtra(Intent.EXTRA_INTENT, Intent("test.CONFIRM"))

    @Before
    fun setUp() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(true)
    }

    @Test
    fun `the system's question opens at once, and from the notification`() {
        AppUpdateReceiver().onReceive(application, question)

        assertEquals("test.CONFIRM", shadowOf(application).nextStartedActivity?.action)
        assertEquals(
            "test.CONFIRM",
            shadowOf(shadowOf(manager).allNotifications.single().contentIntent).savedIntent.action,
        )
    }

    @Test
    fun `a failed install says so on screen and in a notification`() {
        AppUpdateReceiver().onReceive(
            application,
            Intent(AppUpdateReceiver.ACTION_INSTALL_STATUS)
                .putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_CONFLICT),
        )

        assertEquals(application.getString(R.string.app_update_install_error), ShadowToast.getTextOfLatestToast())
        assertEquals(1, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun `after a failed install the next try goes without the profile`() {
        val apk = File(application.cacheDir, AppUpdateDownloadWorker.APK_PATH).apply { writeText("apk") }
        val profile = AppUpdateInstaller.profileOf(apk).apply { writeText("profile") }

        AppUpdateReceiver().onReceive(
            application,
            Intent(AppUpdateReceiver.ACTION_INSTALL_STATUS)
                .putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_INVALID),
        )

        assertFalse(profile.exists())
        assertTrue(apk.exists())
    }
}
