package eu.kanade.tachiyomi.core.track.sync

/** A [TrackBacklog] in memory that counts the flushes it was asked to schedule. */
internal class FakeTrackBacklog : TrackBacklog {
    var stored: Set<String> = emptySet()
    var scheduledFlushes = 0

    override fun entries(): Set<String> = stored

    override fun save(entries: Set<String>) {
        stored = entries
    }

    override fun scheduleFlush() {
        scheduledFlushes++
    }
}
