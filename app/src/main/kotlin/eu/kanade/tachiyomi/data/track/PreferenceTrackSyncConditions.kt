package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.sync.TrackSyncConditions
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources

/** The tracking settings, incognito mode and the device's network, read again on every call. */
class PreferenceTrackSyncConditions(
    private val preferences: Preferences,
    private val network: DownloadNetworkStatus,
    private val sources: BrowseSources,
) : TrackSyncConditions {
    override val isUpdatedAfterReading: Boolean
        get() = preferences.autoUpdateTrack().get()

    override val isUpdatedWhenMarkedRead: Boolean
        get() = preferences.trackMarkedAsRead().get()

    override val isProgressSyncedFromTrackers: Boolean
        get() = preferences.autoSyncProgressFromTrackers().get()

    override val isOnline: Boolean
        get() = network.isAllowed(onlyOverWifi = false)

    override fun isIncognito(sourceId: Long): Boolean =
        preferences.incognitoMode().get() ||
            sources.packageOf(sourceId)?.let { pkgName -> pkgName in preferences.incognitoExtensions().get() } == true
}
