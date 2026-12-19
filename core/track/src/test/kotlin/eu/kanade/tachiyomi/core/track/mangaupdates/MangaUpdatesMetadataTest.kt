package eu.kanade.tachiyomi.core.track.mangaupdates

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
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

class MangaUpdatesMetadataTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val extra =
        Track(
            syncId = TrackerIds.MANGA_UPDATES,
            mediaId = 41_254_648_118L,
            title = "The Extra's Academy Survival Guide",
        )

    private val hellsParadise =
        Track(syncId = TrackerIds.MANGA_UPDATES, mediaId = 47_282_617_146L, title = "Hell's Paradise: Jigokuraku")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `MangaUpdates gives metadata and recommendations without a login, as in J2K`() {
        val service = service()

        assertTrue(service.supportsMetadata)
        assertTrue(service.supportsAnonymousMetadata)
        assertTrue(service.supportsRecommendations)
    }

    @Test
    fun `metadata reads the series without a session when logged out`() =
        runTest {
            server.enqueue(json("series.json"))

            val metadata = service().metadata(extra)
            val request = take()

            assertEquals("GET", request.method)
            assertEquals("/v1/series/41254648118", request.url.encodedPath)
            assertNull(request.headers["Authorization"])

            assertEquals(41_254_648_118L, metadata.remoteId)
            assertEquals("The Extra's Academy Survival Guide", metadata.title)
            assertEquals("Corita", metadata.authors)
            assertEquals("Greenkyrin", metadata.artists)
            assertEquals(SeriesType.MANHWA, metadata.seriesType)
            assertEquals("https://cdn.mangaupdates.com/image/i538828.jpg", metadata.coverUrl)
            // "(Ongoing)" is only in the free text of the status.
            assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
            assertTrue(metadata.description.orEmpty().startsWith("Ed Rothstaylor is a third-rate villain in a game"))
        }

    @Test
    fun `metadata goes out unsigned even when logged in, the series being public`() =
        runTest {
            TrackCredentials(store).saveCredentials(
                syncId = TrackerIds.MANGA_UPDATES,
                username = "12345678901",
                password = FAKE_TOKEN,
            )
            server.enqueue(json("series.json"))

            service().metadata(extra)

            assertNull(take().headers["Authorization"])
        }

    @Test
    fun `names are decoded and the completed flag gives the status`() =
        runTest {
            server.enqueue(json("series_recommendations.json"))

            val metadata = service().metadata(hellsParadise)

            assertEquals("/v1/series/47282617146", take().url.encodedPath)
            assertEquals("Hell's Paradise: Jigokuraku", metadata.title)
            // The title is among the associated ones too, escaped; decoded, it isn't another title.
            assertEquals(listOf("Jigokuraku", "地獄楽"), metadata.alternativeTitles)
            assertEquals("KAKU Yuuji", metadata.authors)
            assertEquals("KAKU Yuuji", metadata.artists)
            assertEquals(
                listOf("Action", "Shounen", "Supernatural", "Ninja/s", "Death Row & Execution"),
                metadata.tags,
            )
            assertEquals(
                "Gabimaru the Hollow, a ninja & assassin, is sentenced to death.\n\nHe is offered a pardon.",
                metadata.description,
            )
            assertEquals(WorkPublishingStatus.COMPLETED, metadata.status)
            assertEquals(SeriesType.MANGA, metadata.seriesType)
        }

    @Test
    fun `recommendations are the readers' ones, then the categories' ones, without a login`() =
        runTest {
            server.enqueue(json("series_recommendations.json"))

            val recommendations = service().recommendations(hellsParadise)
            val request = take()

            assertEquals("GET", request.method)
            assertEquals("/v1/series/47282617146", request.url.encodedPath)
            assertNull(request.headers["Authorization"])
            assertEquals(listOf("Chainsaw Man", "Jujutsu Kaisen"), recommendations.map { it.track.title })
            assertEquals(listOf(6_687_412_410L, 10_561_278_282L), recommendations.map { it.track.mediaId })
            assertEquals("https://cdn.mangaupdates.com/image/i361452.jpg", recommendations.first().coverUrl)
            assertTrue(recommendations.all { it.track.syncId == TrackerIds.MANGA_UPDATES })
        }

    @Test
    fun `a series without recommendations has none`() =
        runTest {
            server.enqueue(json("series.json"))

            assertEquals(emptyList<Any>(), service().recommendations(extra))
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(401).build())

            val error = assertThrows<TrackerException.Unauthorized> { service().metadata(extra) }

            assertEquals(TrackerIds.MANGA_UPDATES, error.syncId)
        }

    @Test
    fun `a series MangaUpdates doesn't have is an HTTP 404`() =
        runTest {
            server.enqueue(json(name = "list_not_found.json", code = 404))

            val error = assertThrows<TrackerException.Http> { service().recommendations(extra) }

            assertEquals(404, error.code)
        }

    @Test
    fun `a malformed series is an invalid response`() =
        runTest {
            server.enqueue(json("malformed.txt"))

            assertThrows<TrackerException.InvalidResponse> { service().metadata(extra) }
        }

    @Test
    fun `cancelling the coroutine cancels the request`() =
        runTest {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val metadata = async(start = CoroutineStart.UNDISPATCHED) { service().metadata(extra) }

            take()
            metadata.cancel()

            assertThrows<CancellationException> { metadata.await() }
            assertTrue(metadata.isCancelled)
        }

    // J2K's TrackerMetadataTest, on the real series.
    @Test
    fun `only categories several people voted for are kept, most voted first after the genres`() {
        val tags = MangaUpdatesMetadata.parse(series("series.json")).tags.orEmpty()

        assertTrue("Action" in tags)
        assertTrue("Academy" in tags)
        // 2 votes
        assertFalse("Alcohol" in tags)
        assertTrue(tags.indexOf("Academy") > tags.indexOf("Slice of Life"))
    }

    @Test
    fun `the completed flag wins over the text`() {
        val done = JsonObject(series("series.json") + ("completed" to JsonPrimitive(true)))

        assertEquals(WorkPublishingStatus.COMPLETED, MangaUpdatesMetadata.parse(done).status)
    }

    @Test
    fun `alternative titles hold the associated names`() {
        val titles = MangaUpdatesMetadata.parse(series("series.json")).alternativeTitles.orEmpty()

        assertTrue("Academy-eseo Saranamgi" in titles)
        assertTrue("아카데미에서 살아남기" in titles)
    }

    @Test
    fun `the last status in brackets counts`() {
        val status = JsonPrimitive("12 Chapters (Ongoing)\n\nS2 (Hiatus)")
        val metadata = MangaUpdatesMetadata.parse(JsonObject(mapOf("status" to status)))

        assertEquals(WorkPublishingStatus.ON_HIATUS, metadata.status)
    }

    @Test
    fun `missing fields never crash the parser`() {
        val metadata = MangaUpdatesMetadata.parse(JsonObject(emptyMap()))

        assertNull(metadata.title)
        assertNull(metadata.tags)
        assertNull(metadata.authors)
        assertNull(metadata.status)
        assertNull(metadata.coverUrl)
    }

    private fun service(): MangaUpdates =
        MangaUpdates(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            baseUrl = server.url("/").toString(),
        )

    private fun take(): RecordedRequest = checkNotNull(server.takeRequest(timeout = 5, unit = TimeUnit.SECONDS))

    private fun json(
        name: String,
        code: Int = 200,
    ): MockResponse =
        MockResponse
            .Builder()
            .code(code)
            .setHeader(name = "Content-Type", value = "application/json")
            .body(fixture(name))
            .build()

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/trackers/mangaupdates/$name")).readText()

    private fun series(name: String): JsonObject = Json.parseToJsonElement(fixture(name)).jsonObject

    private companion object {
        const val FAKE_TOKEN = "fake-token"
    }
}
