package eu.kanade.tachiyomi.core.track.sync

/** [TrackSyncConditions] the test sets by hand. */
internal class FakeSyncConditions : TrackSyncConditions {
    override var isUpdatedAfterReading: Boolean = true
    override var isUpdatedWhenMarkedRead: Boolean = true
    override var isProgressSyncedFromTrackers: Boolean = false
    override var isOnline: Boolean = true
    val incognitoSources = mutableSetOf<Long>()

    override fun isIncognito(sourceId: Long): Boolean = sourceId in incognitoSources
}
