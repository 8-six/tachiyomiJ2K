package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.fixture
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.json
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.service
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.status
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.concurrent.TimeUnit

class HikkaMetadataTest {
    private val server = MockWebServer()

    private val berserk =
        Track(
            syncId = TrackerIds.HIKKA,
            workId = 10L,
            title = "Berserk",
            trackingUrl = "https://hikka.io/manga/berserk-fb9fbd",
        )

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `Hikka gives metadata with a login and no recommendations, as in J2K`() =
        runTest {
            val service = service(server)

            assertTrue(service.supportsMetadata)
            assertFalse(service.supportsAnonymousMetadata)
            assertFalse(service.supportsRecommendations)
            assertEquals(emptyList<Any>(), service.recommendations(berserk))
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `metadata is what Hikka's page of the manga gives`() =
        runTest {
            server.enqueue(json("manga_berserk.json"))

            val metadata = service(server).metadata(berserk)
            val request = checkNotNull(server.takeRequest(timeout = 5, unit = TimeUnit.SECONDS))

            assertEquals("GET", request.method)
            assertEquals("/manga/berserk-fb9fbd", request.url.encodedPath)
            assertEquals(FAKE_TOKEN, request.headers[HikkaInterceptor.AUTH_HEADER])

            assertEquals(stringToNumber("berserk-fb9fbd"), metadata.remoteId)
            assertEquals("Берсерк", metadata.title)
            assertEquals("https://cdn.hikka.io/content/manga/berserk-fb9fbd/cover.jpg", metadata.coverUrl)
            assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
            assertEquals(SeriesType.MANGA, metadata.seriesType)
            // A search result has no description, people or tags.
            assertNull(metadata.description)
            assertNull(metadata.authors)
            assertNull(metadata.tags)
        }

    @Test
    fun `the media type is read in Hikka's spelling`() =
        runTest {
            val types =
                listOf("one_shot", "doujin", "manhwa", "manhua", "light_novel").map { type ->
                    server.enqueue(body("manga_berserk.json", """media_type": "manga""" to """media_type": "$type"""))

                    service(server).metadata(berserk).seriesType
                }

            assertEquals(listOf(SeriesType.MANGA, SeriesType.MANGA, SeriesType.MANHWA, SeriesType.MANHUA, null), types)
        }

    @Test
    fun `Hikka's statuses`() {
        val statuses =
            listOf("ongoing", "finished", "paused", "discontinued", "announced").map { status ->
                HikkaMetadata.from(TrackSearch(track = berserk, publishingStatus = status)).status
            }

        assertEquals(
            listOf(
                WorkPublishingStatus.ONGOING,
                WorkPublishingStatus.COMPLETED,
                WorkPublishingStatus.ON_HIATUS,
                WorkPublishingStatus.CANCELLED,
                null,
            ),
            statuses,
        )
    }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            server.enqueue(status(401))

            val error = assertThrows<TrackerException.Unauthorized> { service(server).metadata(berserk) }

            assertEquals(TrackerIds.HIKKA, error.syncId)
            assertFalse(FAKE_TOKEN in error.message.orEmpty())
        }

    @Test
    fun `a manga Hikka doesn't have is an HTTP 404`() =
        runTest {
            server.enqueue(status(404))

            val error = assertThrows<TrackerException.Http> { service(server).metadata(berserk) }

            assertEquals(404, error.code)
        }

    @Test
    fun `a malformed manga is an invalid response`() =
        runTest {
            server.enqueue(json("malformed.txt"))

            assertThrows<TrackerException.InvalidResponse> { service(server).metadata(berserk) }
        }

    @Test
    fun `a track without its Hikka page is not found before any request`() =
        runTest {
            assertThrows<TrackerException.NotFound> { service(server).metadata(berserk.copy(trackingUrl = "")) }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `logged out, metadata is unauthorized before any request`() =
        runTest {
            val loggedOut = service(server = server, store = FakeTrackStore())

            assertThrows<TrackerException.Unauthorized> { loggedOut.metadata(berserk) }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val metadata = async(start = CoroutineStart.UNDISPATCHED) { service(server).metadata(berserk) }

            checkNotNull(server.takeRequest(timeout = 5, unit = TimeUnit.SECONDS))
            metadata.cancel()

            assertThrows<CancellationException> { metadata.await() }
            assertTrue(metadata.isCancelled)
        }

    private fun body(
        name: String,
        replacement: Pair<String, String>,
    ): MockResponse =
        MockResponse
            .Builder()
            .addHeader(name = "Content-Type", value = "application/json")
            .body(fixture(name).replace(oldValue = replacement.first, newValue = replacement.second))
            .build()
}
