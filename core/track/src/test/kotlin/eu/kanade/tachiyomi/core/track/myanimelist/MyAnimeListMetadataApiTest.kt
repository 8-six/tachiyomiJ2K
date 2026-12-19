package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.json
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.service
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.status
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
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
import kotlin.time.Duration.Companion.seconds

class MyAnimeListMetadataApiTest {
    private val server = MockWebServer()

    private val berserk = Track(syncId = TrackerIds.MYANIMELIST, workId = 4L, mediaId = 2L, title = "Berserk")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `the flags are J2K's`() {
        val myAnimeList = service(server)

        assertTrue(myAnimeList.supportsMetadata)
        assertTrue(myAnimeList.supportsAnonymousMetadata)
        assertTrue(myAnimeList.supportsRecommendations)
    }

    @Test
    fun `metadata asks for the manga with the fields the parser reads`() =
        runTest {
            server.enqueue(json("manga_metadata_2.json"))

            val metadata = service(server).metadata(berserk)
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/v2/manga/2", request.url.encodedPath)
            assertEquals(MyAnimeListMetadata.FIELDS, request.url.queryParameter("fields"))
            assertEquals("Bearer $FAKE_TOKEN", request.headers["Authorization"])
            assertEquals("Berserk", metadata.title)
            assertEquals("Kentarou Miura, Kouji Mori", metadata.authors)
        }

    @Test
    fun `metadata works logged out, with the app's client id and no token`() =
        runTest {
            server.enqueue(json("manga_metadata_2.json"))

            val metadata = service(server = server, store = FakeTrackStore()).metadata(berserk)
            val request = server.takeRequest()

            assertEquals(MyAnimeListApi.CLIENT_ID, request.headers["X-MAL-CLIENT-ID"])
            assertNull(request.headers["Authorization"])
            assertEquals(2L, metadata.remoteId)
        }

    @Test
    fun `metadata uses the options the app gives now`() =
        runTest {
            server.enqueue(json("manga_metadata_2.json"))
            val myAnimeList =
                MyAnimeList(
                    credentials = TrackCredentials(FakeTrackStore()),
                    client = TrackTestClients.client(),
                    apiUrl = server.url("/v2"),
                    oauthUrl = server.url("/v1/oauth2"),
                    metadataOptions = { MetadataOptions(titleStyle = MetadataOptions.TITLE_NATIVE) },
                )

            assertEquals("ベルセルク", myAnimeList.metadata(berserk).title)
        }

    @Test
    fun `recommendations ask the manga for its recommendations`() =
        runTest {
            server.enqueue(json("recommendations_2.json"))

            val recommendations = service(server = server, store = FakeTrackStore()).recommendations(berserk)
            val request = server.takeRequest()

            // J2K escaped the `$` of this URL, so it asked for the literal "$baseApiUrl/manga" and always failed.
            assertEquals("/v2/manga/2", request.url.encodedPath)
            assertEquals("recommendations", request.url.queryParameter("fields"))
            assertEquals(MyAnimeListApi.CLIENT_ID, request.headers["X-MAL-CLIENT-ID"])
            assertNull(request.headers["Authorization"])
            assertEquals(listOf("Vagabond", "Claymore"), recommendations.map { it.track.title })
            assertEquals(656L, recommendations.first().track.mediaId)
            assertEquals("https://myanimelist.net/manga/656", recommendations.first().track.trackingUrl)
            assertEquals("https://cdn.myanimelist.net/images/manga/3/107953.jpg", recommendations[1].coverUrl)
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            server.enqueue(status(HTTP_UNAUTHORIZED))

            val error = assertThrows<TrackerException.Unauthorized> { service(server).metadata(berserk) }

            assertEquals(TrackerIds.MYANIMELIST, error.syncId)
        }

    @Test
    fun `a manga MyAnimeList doesn't have is an HTTP 404`() =
        runTest {
            server.enqueue(status(HTTP_NOT_FOUND))
            server.enqueue(status(HTTP_NOT_FOUND))
            val myAnimeList = service(server)

            assertEquals(HTTP_NOT_FOUND, assertThrows<TrackerException.Http> { myAnimeList.metadata(berserk) }.code)
            assertEquals(
                HTTP_NOT_FOUND,
                assertThrows<TrackerException.Http> { myAnimeList.recommendations(berserk) }.code,
            )
        }

    @Test
    fun `a malformed body is an invalid response`() =
        runTest {
            server.enqueue(json("malformed.txt"))
            server.enqueue(json("malformed.txt"))
            val myAnimeList = service(server)

            assertThrows<TrackerException.InvalidResponse> { myAnimeList.metadata(berserk) }
            assertThrows<TrackerException.InvalidResponse> { myAnimeList.recommendations(berserk) }
        }

    @Test
    fun `error messages never carry the token`() =
        runTest {
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(HTTP_SERVER_ERROR)
                    .body(FAKE_TOKEN)
                    .build(),
            )

            val error = assertThrows<TrackerException> { service(server).metadata(berserk) }

            assertFalse(FAKE_TOKEN in error.toString())
        }

    @Test
    fun `cancelling the coroutine cancels the metadata call`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val metadata = async(start = CoroutineStart.UNDISPATCHED) { service(server).metadata(berserk) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            metadata.cancel()
            metadata.join()

            assertTrue(metadata.isCancelled)
            assertThrows<CancellationException> { runBlocking { metadata.await() } }
        }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
        const val HTTP_SERVER_ERROR = 500
    }
}
