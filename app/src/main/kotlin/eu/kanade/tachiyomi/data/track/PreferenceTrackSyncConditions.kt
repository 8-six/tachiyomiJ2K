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
        preferences.isIncognitoFor(sourceId = sourceId, sources = sources)
}

/** J2K's `isIncognitoModeForSource`: incognito for the whole app or for the extension of [sourceId]. */
internal fun Preferences.isIncognitoFor(
    sourceId: Long,
    sources: BrowseSources,
): Boolean =
    incognitoMode().get() ||
        sources.packageOf(sourceId)?.let { pkgName -> pkgName in incognitoExtensions().get() } == true
