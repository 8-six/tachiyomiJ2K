package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.json
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.query
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.status
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.variables
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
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

class AnilistMetadataApiTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val track = Track(syncId = TrackerIds.ANILIST, workId = 3L, mediaId = 172_619L, title = "Academy")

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
        val anilist = AnilistTestSupport.service(server, store)

        assertTrue(anilist.supportsMetadata)
        assertTrue(anilist.supportsAnonymousMetadata)
        assertTrue(anilist.supportsRecommendations)
    }

    @Test
    fun `metadata asks for the media's details without a login`() =
        runTest {
            server.enqueue(json("media.json"))

            val metadata = AnilistTestSupport.service(server, store).metadata(track)
            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/", request.url.encodedPath)
            assertNull(request.headers["Authorization"])
            assertEquals(AnilistQueries.metadataQuery(), query(request))
            assertEquals(JsonPrimitive(172_619L), variables(request).getValue("id"))
            assertEquals("The Extra’s Academy Survival Guide", metadata.title)
            assertEquals("Korita, Green Kyrin", metadata.authors)
        }

    @Test
    fun `metadata stays unsigned when logged in, as J2K sends it`() =
        runTest {
            AnilistTestSupport.logIn(store)
            server.enqueue(json("media.json"))

            AnilistTestSupport.service(server, store).metadata(track)

            assertNull(server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `an expired login doesn't stop the public calls`() =
        runTest {
            AnilistTestSupport.logIn(store = store, expires = AnilistTestSupport.now.toEpochMilli() - 1)
            server.enqueue(json("media.json"))
            server.enqueue(json("recommendations.json"))
            val anilist = AnilistTestSupport.service(server, store)

            assertEquals(172_619L, anilist.metadata(track).remoteId)
            assertEquals(2, anilist.recommendations(track).size)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `metadata uses the options the app gives now`() =
        runTest {
            server.enqueue(json("media.json"))
            server.enqueue(json("media.json"))
            var options = MetadataOptions()
            val anilist =
                Anilist(
                    credentials = TrackCredentials(store),
                    client = TrackTestClients.client(),
                    apiUrl = server.url("/").toString(),
                    clock = AnilistTestSupport.clock,
                    metadataOptions = { options },
                )

            assertEquals("The Extra’s Academy Survival Guide", anilist.metadata(track).title)

            options = MetadataOptions(titleStyle = MetadataOptions.TITLE_ROMAJI)

            assertEquals("Academy-eseo Saranamgi", anilist.metadata(track).title)
        }

    @Test
    fun `recommendations keep the recommended manga, best rated first`() =
        runTest {
            server.enqueue(json("recommendations.json"))

            val recommendations = AnilistTestSupport.service(server, store).recommendations(track)
            val request = server.takeRequest()

            assertNull(request.headers["Authorization"])
            assertEquals(AnilistQueries.recommendationsQuery(), query(request))
            assertTrue("recommendations(sort: RATING_DESC, perPage: 30)" in query(request))
            assertEquals(JsonPrimitive(172_619L), variables(request).getValue("id"))
            assertEquals(listOf("Berserk", "Vagabond"), recommendations.map { it.track.title })
            assertEquals(30_002L, recommendations.first().track.mediaId)
            assertEquals("https://anilist.co/manga/30002", recommendations.first().track.trackingUrl)
            assertTrue(recommendations.all { it.track.syncId == TrackerIds.ANILIST })
        }

    @Test
    fun `a media AniList doesn't have is not found`() =
        runTest {
            server.enqueue(json("media_not_found.json"))

            val error =
                assertThrows<TrackerException.NotFound> { AnilistTestSupport.service(server, store).metadata(track) }

            assertEquals(TrackerIds.ANILIST, error.syncId)
        }

    @Test
    fun `AniList's 404 is an HTTP error`() =
        runTest {
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(HTTP_NOT_FOUND)
                    .body(AnilistTestSupport.fixture("media_not_found.json"))
                    .build(),
            )

            val error =
                assertThrows<TrackerException.Http> { AnilistTestSupport.service(server, store).metadata(track) }

            assertEquals(HTTP_NOT_FOUND, error.code)
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            server.enqueue(status(HTTP_UNAUTHORIZED))

            assertThrows<TrackerException.Unauthorized> { AnilistTestSupport.service(server, store).metadata(track) }
        }

    @Test
    fun `a malformed body is an invalid response, for metadata and recommendations`() =
        runTest {
            server.enqueue(json("malformed.txt"))
            server.enqueue(json("malformed.txt"))
            val anilist = AnilistTestSupport.service(server, store)

            assertThrows<TrackerException.InvalidResponse> { anilist.metadata(track) }
            assertThrows<TrackerException.InvalidResponse> { anilist.recommendations(track) }
        }

    @Test
    fun `error messages never carry the token`() =
        runTest {
            AnilistTestSupport.logIn(store)
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(HTTP_SERVER_ERROR)
                    .body(AnilistTestSupport.FAKE_TOKEN)
                    .build(),
            )

            val error = assertThrows<TrackerException> { AnilistTestSupport.service(server, store).metadata(track) }

            assertFalse(AnilistTestSupport.FAKE_TOKEN in error.toString())
        }

    @Test
    fun `cancelling the coroutine cancels the metadata call`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val anilist = AnilistTestSupport.service(server, store)
            val metadata = async(start = CoroutineStart.UNDISPATCHED) { anilist.metadata(track) }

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
