package eu.kanade.tachiyomi.core.track.sync

/**
 * J2K's `pref_tracking_for_online`: the tracker updates that wait for the network, one [PendingTrackUpdate] per entry.
 * [TrackSyncer] reads and writes it under its own lock.
 */
interface TrackBacklog {
    fun entries(): Set<String>

    fun save(entries: Set<String>)

    /** Has [TrackSyncer.flushBacklog] run once the device is online, again with a backoff while it returns false. */
    fun scheduleFlush()
}
