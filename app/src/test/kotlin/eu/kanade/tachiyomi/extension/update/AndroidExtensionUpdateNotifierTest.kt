package eu.kanade.tachiyomi.extension.update

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import eu.kanade.tachiyomi.ui.main.EXTRA_UPDATE_ALL_EXTENSIONS
import eu.kanade.tachiyomi.ui.main.SHORTCUT_EXTENSIONS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidExtensionUpdateNotifierTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val manager = application.getSystemService(NotificationManager::class.java)

    @Test
    fun `the notification opens the extensions and offers to update them all`() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(true)

        AndroidExtensionUpdateNotifier(application).notify(listOf(availableExtension("one")))

        val notification = shadowOf(manager).allNotifications.single()
        val tapped = shadowOf(notification.contentIntent).savedIntent
        val all = shadowOf(notification.actions.single().actionIntent).savedIntent

        assertEquals(SHORTCUT_EXTENSIONS, tapped.action)
        assertFalse(tapped.getBooleanExtra(EXTRA_UPDATE_ALL_EXTENSIONS, false))
        assertEquals(
            "Update all",
            notification.actions
                .single()
                .title
                .toString(),
        )
        assertEquals(SHORTCUT_EXTENSIONS, all.action)
        assertTrue(all.getBooleanExtra(EXTRA_UPDATE_ALL_EXTENSIONS, false))
    }
}
