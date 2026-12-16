package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.shadows.ShadowNetworkInfo

@Suppress("DEPRECATION") // Robolectric's connectivity shadow sets the active network through NetworkInfo.
@RunWith(RobolectricTestRunner::class)
class AndroidReaderNetworkStatusTest {
    @Test
    fun `available when the active network has internet capability`() {
        val application = RuntimeEnvironment.getApplication() as Application
        val manager = checkNotNull(application.getSystemService(ConnectivityManager::class.java))
        val shadow = shadowOf(manager)

        shadow.setActiveNetworkInfo(
            ShadowNetworkInfo.newInstance(
                NetworkInfo.DetailedState.CONNECTED,
                ConnectivityManager.TYPE_WIFI,
                0,
                true,
                true,
            ),
        )
        val capabilities = ShadowNetworkCapabilities.newInstance()

        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadow.setNetworkCapabilities(checkNotNull(manager.activeNetwork), capabilities)

        assertTrue(AndroidReaderNetworkStatus(application).isAvailable())
    }

    @Test
    fun `unavailable without an active network`() {
        val application = RuntimeEnvironment.getApplication() as Application
        val manager = checkNotNull(application.getSystemService(ConnectivityManager::class.java))

        shadowOf(manager).setActiveNetworkInfo(null)

        assertFalse(AndroidReaderNetworkStatus(application).isAvailable())
    }

    @Test
    fun `unavailable when the active network lacks internet capability`() {
        val application = RuntimeEnvironment.getApplication() as Application
        val manager = checkNotNull(application.getSystemService(ConnectivityManager::class.java))
        val shadow = shadowOf(manager)

        shadow.setActiveNetworkInfo(
            ShadowNetworkInfo.newInstance(
                NetworkInfo.DetailedState.CONNECTED,
                ConnectivityManager.TYPE_WIFI,
                0,
                true,
                true,
            ),
        )
        shadow.setNetworkCapabilities(
            checkNotNull(manager.activeNetwork),
            ShadowNetworkCapabilities.newInstance(),
        )

        assertFalse(AndroidReaderNetworkStatus(application).isAvailable())
    }
}
