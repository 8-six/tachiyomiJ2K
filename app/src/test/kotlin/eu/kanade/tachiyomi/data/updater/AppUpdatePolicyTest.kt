package eu.kanade.tachiyomi.data.updater

import androidx.work.NetworkType
import eu.kanade.tachiyomi.updater.AppUpdateChannel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours

class AppUpdatePolicyTest {
    @Test
    fun `a nightly build follows nightlies while check for nightly is on`() {
        assertEquals(AppUpdateChannel.NIGHTLY, channel("eu.kanade.tachiyomi.nightly", nightly = true, beta = true))
        assertEquals(AppUpdateChannel.BETA, channel("eu.kanade.tachiyomi.nightly", nightly = false, beta = true))
        assertEquals(AppUpdateChannel.STABLE, channel("eu.kanade.tachiyomi.nightly", nightly = false, beta = false))
    }

    @Test
    fun `other builds never follow nightlies`() {
        assertEquals(AppUpdateChannel.STABLE, channel("eu.kanade.tachiyomi", nightly = true, beta = false))
        assertEquals(AppUpdateChannel.BETA, channel("eu.kanade.tachiyomi", nightly = true, beta = true))
        assertEquals(AppUpdateChannel.STABLE, channel("eu.kanade.tachiyomi.debug", nightly = true, beta = false))
    }

    @Test
    fun `nightlies are checked every 12 hours and other channels every 48`() {
        assertEquals(12.hours, AppUpdatePolicy.checkInterval(AppUpdateChannel.NIGHTLY))
        assertEquals(48.hours, AppUpdatePolicy.checkInterval(AppUpdateChannel.BETA))
        assertEquals(48.hours, AppUpdatePolicy.checkInterval(AppUpdateChannel.STABLE))
        assertEquals(1.hours, AppUpdatePolicy.checkFlex(AppUpdateChannel.NIGHTLY))
        assertEquals(3.hours, AppUpdatePolicy.checkFlex(AppUpdateChannel.STABLE))
    }

    @Test
    fun `idle auto-update waits for the network the user allows`() {
        assertEquals(NetworkType.CONNECTED, AppUpdatePolicy.idleDownloadNetwork(AppUpdatePolicy.AUTO_UPDATE_ALWAYS))
        assertEquals(NetworkType.UNMETERED, AppUpdatePolicy.idleDownloadNetwork(AppUpdatePolicy.AUTO_UPDATE_UNMETERED))
        assertNull(AppUpdatePolicy.idleDownloadNetwork(AppUpdatePolicy.AUTO_UPDATE_NEVER))
    }

    private fun channel(
        applicationId: String,
        nightly: Boolean,
        beta: Boolean,
    ) = AppUpdatePolicy.channelFor(applicationId = applicationId, isNightlyChecked = nightly, isBetaChecked = beta)
}
