package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class TrackServiceMetadataTest {
    private val service = PlainService(TrackCredentials(FakeTrackStore()))
    private val track = Track(syncId = SYNC_ID, mediaId = 1)

    @Test
    fun `a tracker supports neither metadata nor recommendations unless it says so`() {
        assertFalse(service.supportsMetadata)
        assertFalse(service.supportsAnonymousMetadata)
        assertFalse(service.supportsRecommendations)
    }

    @Test
    fun `a tracker without recommendations has none`() =
        runTest {
            assertTrue(service.recommendations(track).isEmpty())
        }

    @Test
    fun `a tracker without metadata refuses to give it`() {
        assertThrows<UnsupportedOperationException> { runBlocking { service.metadata(track) } }
    }

    private class PlainService(
        credentials: TrackCredentials,
    ) : TrackService(SYNC_ID, credentials) {
        override val name: String = "Plain"
        override val statuses: List<Int> = listOf(STATUS)
        override val completedStatus: Int = STATUS
        override val readingStatus: Int = STATUS
        override val planningStatus: Int = STATUS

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

        override suspend fun search(query: String): List<TrackSearch> = emptyList()

        override suspend fun refresh(track: Track): Track = track

        override suspend fun login(
            username: String,
            password: String,
        ) = Unit
    }

    private companion object {
        const val SYNC_ID = 98
        const val STATUS = 1
    }
}
