package eu.kanade.tachiyomi.core.track

import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Request
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class TrackServiceTest {
    private val store = FakeTrackStore()
    private val service = FakeService(TrackCredentials(store))

    @Test
    fun `reading a planned entry moves it to reading`() {
        val track = Track(syncId = SYNC_ID, status = PLANNING, lastChapterRead = 2f)

        assertEquals(READING, service.updateTrackStatus(track, setToReadStatus = true).status)
    }

    @Test
    fun `reading the last chapter completes the entry, also a reread`() {
        val reading = Track(syncId = SYNC_ID, status = READING, lastChapterRead = 10f, totalChapters = 10)
        val rereading = reading.copy(status = REREADING)
        val onHold = reading.copy(status = ON_HOLD)

        val reread = service.completeIfRead(rereading)
        val paused = service.completeIfRead(onHold)

        assertEquals(COMPLETED, service.updateTrackStatus(reading, setToReadStatus = true, setToComplete = true).status)
        assertEquals(
            COMPLETED,
            reread.status,
        )
        assertEquals(
            ON_HOLD,
            paused.status,
        )
    }

    @Test
    fun `new track info sets progress, dates and status`() {
        val track = Track(syncId = SYNC_ID, status = READING)
        val finished =
            service.withNewTrackInfo(
                track,
                NewTrackInfo(isAllRead = true, lastChapterRead = 0f, firstReadAt = FIRST_READ, lastReadAt = LAST_READ),
            )
        val unread =
            service
                .withNewTrackInfo(
                    track,
                    NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0, lastReadAt = 0),
                )

        assertEquals(
            Track(
                syncId = SYNC_ID,
                lastChapterRead = 1f,
                status = COMPLETED,
                startedReadingDate = FIRST_READ,
                finishedReadingDate = LAST_READ,
            ),
            finished,
        )
        assertEquals(PLANNING, unread.status)
        assertEquals(0L, unread.finishedReadingDate)
    }

    @Test
    fun `logout clears every credential`() {
        TrackCredentials(store).saveCredentials(syncId = SYNC_ID, username = "user", password = "fake-token")
        TrackCredentials(store).saveToken(syncId = SYNC_ID, token = "{}")

        assertTrue(service.isLogged)
        service.logout()
        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `http failures are typed and bodies are capped`() =
        runTest {
            MockWebServer().use { server ->
                server.enqueue(
                    MockResponse
                        .Builder()
                        .code(UNAUTHORIZED)
                        .body("fake-token")
                        .build(),
                )
                server.enqueue(MockResponse.Builder().code(SERVER_ERROR).build())
                server.enqueue(MockResponse.Builder().body("x".repeat(LARGE_BODY)).build())
                server.enqueue(MockResponse.Builder().body("{not json").build())
                server.start()
                val client = TrackTestClients.client()
                val request = Request.Builder().url(server.url("/")).build()

                assertThrows<TrackerException.Unauthorized> { client.awaitSuccess(SYNC_ID, request).close() }
                assertEquals(
                    SERVER_ERROR,
                    assertThrows<TrackerException.Http> { client.awaitSuccess(SYNC_ID, request).close() }.code,
                )
                assertThrows<TrackerException.InvalidResponse> {
                    client.awaitSuccess(SYNC_ID, request).bodyText(SYNC_ID)
                }

                val invalid =
                    assertThrows<TrackerException.InvalidResponse> {
                        client.awaitSuccess(SYNC_ID, request).parseAs<Map<String, String>>(SYNC_ID)
                    }

                assertEquals(null, invalid.cause)
            }
        }

    private fun TrackService.completeIfRead(track: Track): Track =
        updateTrackStatus(track = track, setToReadStatus = true, setToComplete = true, mustReadToComplete = true)

    private class FakeService(
        credentials: TrackCredentials,
    ) : TrackService(SYNC_ID, credentials) {
        override val name: String = "Fake"
        override val supportsReadingDates: Boolean = true
        override val statuses: List<Int> = listOf(READING, COMPLETED, ON_HOLD, PLANNING, REREADING)
        override val completedStatus: Int = COMPLETED
        override val readingStatus: Int = READING
        override val planningStatus: Int = PLANNING
        override val rereadingStatus: Int = REREADING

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
        const val SYNC_ID = 99
        const val READING = 1
        const val COMPLETED = 2
        const val ON_HOLD = 3
        const val PLANNING = 4
        const val REREADING = 5
        const val FIRST_READ = 1_000L
        const val LAST_READ = 2_000L
        const val UNAUTHORIZED = 401
        const val SERVER_ERROR = 503
        const val LARGE_BODY = 9 * 1024 * 1024
    }
}
