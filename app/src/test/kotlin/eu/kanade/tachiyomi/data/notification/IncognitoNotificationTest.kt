package eu.kanade.tachiyomi.data.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

// The real App starts the same notification on its own scope and could cancel the one under test.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class IncognitoNotificationTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val manager = application.getSystemService(NotificationManager::class.java)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("incognito-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    @Test
    fun `the notification stands while incognito mode is on and a tap turns it off`() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(true)
        val scope = CoroutineScope(UnconfinedTestDispatcher())

        IncognitoNotification(application, preferences, scope).start()
        assertNull(shadowOf(manager).getNotification(INCOGNITO_NOTIFICATION_ID))

        preferences.incognitoMode().set(true)
        shadowOf(Looper.getMainLooper()).idle()

        val shown = shadowOf(manager).getNotification(INCOGNITO_NOTIFICATION_ID)

        assertNotNull(shown)
        assertEquals(
            IncognitoOffReceiver::class.java.name,
            shadowOf(shown.contentIntent).savedIntent.component?.className,
        )

        preferences.incognitoMode().set(false)
        shadowOf(Looper.getMainLooper()).idle()

        assertNull(shadowOf(manager).getNotification(INCOGNITO_NOTIFICATION_ID))
        scope.cancel()
    }
}
