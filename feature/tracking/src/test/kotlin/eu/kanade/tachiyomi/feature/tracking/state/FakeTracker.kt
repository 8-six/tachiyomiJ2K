package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackStore
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import java.io.IOException

/** A tracker without a network: it records its calls and fails with [failure] when one is set. */
internal open class FakeTracker(
    id: Int,
    store: TrackStore,
    override val name: String = "Fake $id",
) : TrackService(id, TrackCredentials(store)) {
    var searchResults: List<TrackSearch> = emptyList()
    var failure: IOException? = null
    val updates = mutableListOf<Track>()
    val bound = mutableListOf<Track>()
    val removed = mutableListOf<Track>()
    val searches = mutableListOf<String>()

    override val supportsReadingDates: Boolean = true
    override val supportsPrivateTracking: Boolean = true
    override val canRemoveFromService: Boolean = true
    override val statuses: List<Int> = listOf(READING, COMPLETED, PLANNING)
    override val completedStatus: Int = COMPLETED
    override val readingStatus: Int = READING
    override val planningStatus: Int = PLANNING

    fun logIn() {
        saveCredentials(username = "reader", password = PASSWORD)
    }

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING -> TrackStatusLabel.READING
            COMPLETED -> TrackStatusLabel.COMPLETED
            PLANNING -> TrackStatusLabel.PLAN_TO_READ
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? = null

    override fun scoreList(): List<String> = (0..10).map(Int::toString)

    override fun displayScore(track: Track): String = track.score.toInt().toString()

    override suspend fun add(track: Track): Track = track

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        fail()
        updates += track

        return track
    }

    override suspend fun bind(track: Track): Track {
        fail()
        bound += track

        return track.copy(libraryId = LIBRARY_ID)
    }

    override suspend fun search(query: String): List<TrackSearch> {
        fail()
        searches += query

        return searchResults
    }

    override suspend fun refresh(track: Track): Track = track

    override suspend fun login(
        username: String,
        password: String,
    ) {
        fail()

        if (password != PASSWORD) throw TrackerException.Unauthorized(id)

        saveCredentials(username = username, password = password)
    }

    override suspend fun removeFromService(track: Track): Boolean {
        fail()
        removed += track

        return true
    }

    private fun fail() {
        failure?.let { throw it }
    }

    companion object {
        const val READING = 1
        const val COMPLETED = 2
        const val PLANNING = 3
        const val PASSWORD = "secret"
        const val LIBRARY_ID = 99L

        fun result(
            syncId: Int,
            title: String,
            mediaId: Long = title.hashCode().toLong(),
        ): TrackSearch =
            TrackSearch(
                track =
                    Track(
                        syncId = syncId,
                        mediaId = mediaId,
                        title = title,
                        totalChapters = 10,
                        trackingUrl = "https://tracker.test/$syncId/$mediaId",
                    ),
                summary = "About $title",
                publishingType = "Manga",
            )
    }
}
