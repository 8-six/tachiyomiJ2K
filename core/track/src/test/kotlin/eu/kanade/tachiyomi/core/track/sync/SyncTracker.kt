package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackStore
import eu.kanade.tachiyomi.domain.library.TrackingStatus

/** A tracker without a network: it records what it was sent and fails with [failure] when one is set. */
internal open class SyncTracker(
    id: Int,
    store: TrackStore,
) : TrackService(id, TrackCredentials(store)) {
    var failure: Exception? = null

    /** The tracker's own progress, which a refresh returns; null keeps the stored one. */
    var remoteLastRead: Float? = null
    val updates = mutableListOf<Track>()
    val refreshes = mutableListOf<Track>()

    override val name: String = "Sync $id"
    override val statuses: List<Int> = listOf(READING)
    override val completedStatus: Int = READING
    override val readingStatus: Int = READING
    override val planningStatus: Int = READING

    fun logIn() {
        saveCredentials(username = "reader", password = "secret")
    }

    override fun statusLabel(status: Int): TrackStatusLabel? = null

    override fun globalStatus(status: Int): TrackingStatus? = null

    override fun scoreList(): List<String> = emptyList()

    override fun displayScore(track: Track): String = ""

    override suspend fun add(track: Track): Track = track

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        failure?.let { throw it }
        updates += track

        return track
    }

    override suspend fun bind(track: Track): Track = track

    override suspend fun search(query: String): List<TrackSearch> = emptyList()

    override suspend fun refresh(track: Track): Track {
        failure?.let { throw it }
        refreshes += track

        return remoteLastRead?.let { remote -> track.copy(lastChapterRead = remote) } ?: track
    }

    override suspend fun login(
        username: String,
        password: String,
    ) = Unit

    private companion object {
        const val READING = 1
    }
}
