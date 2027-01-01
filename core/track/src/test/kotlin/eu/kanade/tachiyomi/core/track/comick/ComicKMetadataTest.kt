package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.HID
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.fixture
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.json
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.mediaId
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.service
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.status
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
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
import kotlin.time.Duration.Companion.seconds

/**
 * ComicK's details and recommendations from its public catalog: J2K's `TrackerMetadataTest` for ComicK, on the real
 * answer for "The Extra's Academy Survival Guide", and the requests that get it.
 */
class ComicKMetadataTest {
    private val server = MockWebServer()

    private val academy =
        Track(syncId = TrackerIds.COMICK, workId = 10L, mediaId = mediaId, title = "Academy eseo Saranamgi")

    private val catalogPath = "/v1.0/comic/$HID/"

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    private fun comic(name: String = "comic.json"): JsonObject = TrackJson.decodeFromString(fixture(name))

    private fun parse(
        name: String = "comic.json",
        options: MetadataOptions = MetadataOptions(),
    ): TrackWorkMetadata =
        ComicKMetadata.parse(response = comic(name), options = options, trackerId = TrackerIds.COMICK)

    private fun takeRequest(): RecordedRequest = checkNotNull(server.takeRequest(timeout = 1, unit = TimeUnit.SECONDS))

    @Test
    fun `comick gives everything for the real series`() {
        val metadata = parse()

        assertEquals(HID.asHidToLong(), metadata.remoteId)
        assertEquals("The Extra's Academy Survival Guide", metadata.title)
        assertEquals("코리타", metadata.authors)
        assertEquals("Girin Geurin(기린그린)", metadata.artists)
        assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
        assertEquals(SeriesType.MANHWA, metadata.seriesType)

        val description = checkNotNull(metadata.description)

        assertTrue(description.startsWith("Ed Rothstaylor"))
        assertFalse(description.endsWith(" "))
        assertTrue(description.contains("\n\nNow living in the woods"))

        val tags = checkNotNull(metadata.tags)

        assertTrue(tags.containsAll(listOf("Action", "Fantasy", "Isekai", "Shounen")))
        // The genres, then the demographic, then the categories most agreed on.
        assertEquals("Shounen", tags[tags.indexOf("Academy") - 1])
        assertEquals(tags.distinctBy { it.lowercase() }, tags)
    }

    @Test
    fun `comick covers come with their size`() {
        val metadata = parse()
        val cover = metadata.covers.single()

        assertEquals("https://meo.comick.pictures/y77dL6.png", cover.url)
        assertEquals(960, cover.width)
        assertEquals(1246, cover.height)
        assertEquals(TrackerIds.COMICK, cover.source)
        assertEquals(cover.url, metadata.coverUrl)
    }

    @Test
    fun `comick title style`() {
        assertEquals(
            "Academy eseo Saranamgi",
            parse(options = MetadataOptions(titleStyle = MetadataOptions.TITLE_ROMAJI)).title,
        )
        assertEquals("아카데미에서 살아남기", parse(options = MetadataOptions(titleStyle = MetadataOptions.TITLE_NATIVE)).title)
    }

    @Test
    fun `comick alternative titles`() {
        val alternatives = checkNotNull(parse().alternativeTitles)

        assertTrue("Surviving the Academy" in alternatives)
        assertTrue("Academy eseo Saranamgi" in alternatives)
        assertFalse("The Extra's Academy Survival Guide" in alternatives)
    }

    @Test
    fun `comick offers the latest volume cover next to the series cover when wanted`() {
        val latest =
            parse(name = "comic_volume_covers.json", options = MetadataOptions(isUsingComickLatestCover = true))

        assertEquals(listOf("twelve.jpg", "mid.jpg"), latest.covers.map { it.url.substringAfterLast('/') })
        assertEquals("https://meo.comick.pictures/twelve.jpg", latest.coverUrl)

        val primary =
            parse(name = "comic_volume_covers.json", options = MetadataOptions(isUsingComickLatestCover = false))

        assertEquals(listOf("mid.jpg"), primary.covers.map { it.url.substringAfterLast('/') })
    }

    @Test
    fun `an answer without anything gives nothing, and a HID that isn't one no id`() {
        val empty = ComicKMetadata.parse(response = TrackJson.decodeFromString("""{"comic": {"hid": "not+a/id"}}"""))

        assertEquals(TrackWorkMetadata(), empty)
        assertEquals(TrackWorkMetadata(), ComicKMetadata.parse(response = JsonObject(emptyMap())))
    }

    @Test
    fun `the details come from the catalog without an account`() =
        runTest {
            server.enqueue(json("comic.json"))

            val metadata = service(server = server, store = FakeTrackStore()).metadata(academy)

            assertEquals("The Extra's Academy Survival Guide", metadata.title)
            assertEquals(TrackerIds.COMICK, metadata.covers.single().source)

            val request = takeRequest()

            assertEquals("GET", request.method)
            assertEquals(catalogPath, request.url.encodedPath)
            assertNull(request.headers["Authorization"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])
            assertEquals("application/json", request.headers["Accept"])
        }

    @Test
    fun `the catalog never gets the token, even when logged in, as in J2K`() =
        runTest {
            server.enqueue(json("comic.json"))
            server.enqueue(json("comic_recommendations.json"))

            val service = service(server)

            service.metadata(academy)
            service.recommendations(academy)

            assertNull(takeRequest().headers["Authorization"])
            assertNull(takeRequest().headers["Authorization"])
        }

    @Test
    fun `the details follow the title style and cover choice`() =
        runTest {
            server.enqueue(json("comic_volume_covers.json"))

            val metadata =
                service(server = server, options = MetadataOptions(isUsingComickLatestCover = true)).metadata(academy)

            assertEquals("https://meo.comick.pictures/twelve.jpg", metadata.coverUrl)
        }

    @Test
    fun `recommendations are the readers' votes, best first, without an account`() =
        runTest {
            server.enqueue(json("comic_recommendations.json"))

            val recommendations = service(server = server, store = FakeTrackStore()).recommendations(academy)

            assertEquals(
                listOf("The Novel's Extra", "Academy's Undercover Professor"),
                recommendations.map { it.track.title },
            )

            val first = recommendations.first()

            assertEquals(TrackerIds.COMICK, first.track.syncId)
            assertEquals("https://comick.dev/comic/the-novel-s-extra-remake", first.track.trackingUrl)
            assertEquals("https://meo.comick.pictures/0eJ7q.jpg", first.coverUrl)

            val request = takeRequest()

            assertEquals(catalogPath, request.url.encodedPath)
            assertNull(request.headers["Authorization"])
        }

    @Test
    fun `a media id that no HID stands for is NotFound without a request`() {
        val stray = academy.copy(mediaId = -1L)

        assertThrows<TrackerException.NotFound> { runTest { service(server).metadata(stray) } }
        assertThrows<TrackerException.NotFound> { runTest { service(server).recommendations(stray) } }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a title the catalog doesn't have is Http 404`() {
        server.enqueue(status(HTTP_NOT_FOUND))

        val error = assertThrows<TrackerException.Http> { runTest { service(server).metadata(academy) } }

        assertEquals(HTTP_NOT_FOUND, error.code)
        assertEquals(TrackerIds.COMICK, error.syncId)
    }

    @Test
    fun `a refused request is Unauthorized`() {
        server.enqueue(status(HTTP_UNAUTHORIZED))
        server.enqueue(status(HTTP_UNAUTHORIZED))

        assertThrows<TrackerException.Unauthorized> { runTest { service(server).metadata(academy) } }
        assertThrows<TrackerException.Unauthorized> { runTest { service(server).recommendations(academy) } }
    }

    @Test
    fun `a malformed body is InvalidResponse`() {
        server.enqueue(json("malformed.txt"))
        server.enqueue(MockResponse.Builder().body("""["not", "an", "object"]""").build())

        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).metadata(academy) } }
        assertThrows<TrackerException.InvalidResponse> { runTest { service(server).recommendations(academy) } }
    }

    @Test
    fun `ComicK offers details and recommendations without an account`() {
        val service = service(server = server, store = FakeTrackStore())

        assertTrue(service.supportsMetadata)
        assertTrue(service.supportsAnonymousMetadata)
        assertTrue(service.supportsRecommendations)
        assertFalse(service.isLogged)
    }

    @Test
    fun `cancelling the coroutine cancels the catalog request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val metadata = async(start = CoroutineStart.UNDISPATCHED) { service(server).metadata(academy) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            metadata.cancel()
            metadata.join()

            assertTrue(metadata.isCancelled)
            assertThrows<CancellationException> { runBlocking { metadata.await() } }
        }

    @Test
    fun `cancelling the coroutine cancels the recommendations request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val recommendations =
                async(start = CoroutineStart.UNDISPATCHED) { service(server).recommendations(academy) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            recommendations.cancel()
            recommendations.join()

            assertTrue(recommendations.isCancelled)
            assertThrows<CancellationException> { runBlocking { recommendations.await() } }
        }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
    }
}
