package eu.kanade.tachiyomi.core.track.suggest

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import java.io.IOException

/** A tracker without a network that answers suggestions with what a test set, counting the calls. */
@Suppress("BooleanPropertyNaming") // The flags override TrackService's J2K names.
internal class SuggestionTracker(
    id: Int,
    override val supportsRecommendations: Boolean = true,
    override val supportsRelations: Boolean = false,
    override val supportsAnonymousMetadata: Boolean = false,
) : TrackService(id, TrackCredentials(FakeTrackStore())) {
    var recommended: List<TrackSearch> = emptyList()
    var related: List<TrackRelation> = emptyList()
    var searched: List<TrackSearch> = emptyList()
    var isFailing = false
    val recommendationCalls = mutableListOf<Track>()
    val relationCalls = mutableListOf<Track>()
    val searchCalls = mutableListOf<String>()

    override val name: String = "Tracker $id"
    override val statuses: List<Int> = listOf(1)
    override val completedStatus: Int = 1
    override val readingStatus: Int = 1
    override val planningStatus: Int = 1

    override fun statusLabel(status: Int): TrackStatusLabel? = null

    override fun globalStatus(status: Int): TrackingStatus? = null

    override fun scoreList(): List<String> = emptyList()

    override fun displayScore(track: Track): String = ""

    override suspend fun add(track: Track): Track = track

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track = track

    override suspend fun bind(track: Track): Track = track

    override suspend fun search(query: String): List<TrackSearch> {
        searchCalls += query
        failIfAsked()

        return searched
    }

    override suspend fun recommendations(track: Track): List<TrackSearch> {
        recommendationCalls += track
        failIfAsked()

        return recommended
    }

    override suspend fun relations(track: Track): List<TrackRelation> {
        relationCalls += track
        failIfAsked()

        return related
    }

    override suspend fun refresh(track: Track): Track = track

    override suspend fun login(
        username: String,
        password: String,
    ) = Unit

    private fun failIfAsked() {
        if (isFailing) throw IOException("Tracker $id is offline")
    }
}
