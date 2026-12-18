package eu.kanade.tachiyomi.data.updater

import androidx.work.NetworkType
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.updater.AppUpdateChannel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** J2K's choices of what to check, how often, and when an update may download by itself. */
object AppUpdatePolicy {
    /** J2K's `should_auto_update` values. */
    const val AUTO_UPDATE_ALWAYS = 0
    const val AUTO_UPDATE_UNMETERED = 1
    const val AUTO_UPDATE_NEVER = 2

    private const val NIGHTLY_SUFFIX = ".nightly"

    /**
     * Only a nightly build follows the nightly release: a stable build would otherwise "update" to a nightly that is
     * another app id. J2K's `check_for_nightly` still lets a nightly user stop following it.
     */
    fun channelFor(
        applicationId: String,
        isNightlyChecked: Boolean,
        isBetaChecked: Boolean,
    ): AppUpdateChannel =
        when {
            applicationId.endsWith(NIGHTLY_SUFFIX) && isNightlyChecked -> AppUpdateChannel.NIGHTLY
            isBetaChecked -> AppUpdateChannel.BETA
            else -> AppUpdateChannel.STABLE
        }

    fun channelFor(
        applicationId: String,
        preferences: Preferences,
    ): AppUpdateChannel =
        channelFor(
            applicationId = applicationId,
            isNightlyChecked = preferences.checkForNightly().get(),
            isBetaChecked = preferences.checkForBetas().get(),
        )

    /** J2K's `AppUpdateJob` period: nightlies change every day. */
    fun checkInterval(channel: AppUpdateChannel): Duration =
        if (channel == AppUpdateChannel.NIGHTLY) 12.hours else 48.hours

    fun checkFlex(channel: AppUpdateChannel): Duration = if (channel == AppUpdateChannel.NIGHTLY) 1.hours else 3.hours

    /** The network an idle auto-download waits for, or null when the user never wants one. */
    fun idleDownloadNetwork(autoUpdate: Int): NetworkType? =
        when (autoUpdate) {
            AUTO_UPDATE_NEVER -> null
            AUTO_UPDATE_ALWAYS -> NetworkType.CONNECTED
            else -> NetworkType.UNMETERED
        }
}
