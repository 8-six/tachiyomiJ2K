package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

class KitsuMetadataApiTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    // As in J2K, a bound Kitsu track's media id is the user's library entry.
    private val track =
        Track(
            syncId = TrackerIds.KITSU,
            workId = 7L,
            mediaId = 98_765_432L,
            title = "The Extra's Academy Survival Guide",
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
    fun `the flags are J2K's`() {
        val kitsu = kitsu()

        assertTrue(kitsu.supportsMetadata)
        assertFalse(kitsu.supportsAnonymousMetadata)
        assertFalse(kitsu.supportsRecommendations)
    }

    @Test
    fun `metadata finds the manga through the library entry, then asks for it with its categories and staff`() =
        runTest {
            loggedIn()
            enqueue("library_entry_with_manga.json")
            enqueue("manga_70681.json")

            val metadata = kitsu().metadata(track)
            val entry = server.takeRequest()
            val manga = server.takeRequest()

            assertEquals("GET", entry.method)
            assertEquals("/api/edge/library-entries/98765432?include=manga", entry.target)
            assertEquals("Bearer fake-token", entry.headers["Authorization"])
            assertEquals("GET", manga.method)
            assertEquals("/api/edge/manga/70681?include=categories,mangaStaff.person", manga.target)
            assertEquals("Bearer fake-token", manga.headers["Authorization"])
            assertEquals("application/vnd.api+json", manga.headers["Accept"])
            assertEquals(70_681L, metadata.remoteId)
            assertEquals("The Extra's Academy Survival Guide", metadata.title)
        }

    @Test
    fun `metadata uses the options the app gives now`() =
        runTest {
            loggedIn()
            enqueue("library_entry_with_manga.json")
            enqueue("manga_with_staff.json")
            val kitsu = kitsu(metadataOptions = { MetadataOptions(titleStyle = MetadataOptions.TITLE_NATIVE) })

            assertEquals("ベルセルク", kitsu.metadata(track).title)
        }

    @Test
    fun `metadata needs the login and sends nothing without it`() =
        runTest {
            assertThrows<TrackerException.Unauthorized> { kitsu().metadata(track) }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `an entry that doesn't point at its manga is not found`() =
        runTest {
            loggedIn()
            enqueue("library_entry_without_manga.json")

            assertThrows<TrackerException.NotFound> { kitsu().metadata(track) }
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            loggedIn()
            server.enqueue(MockResponse.Builder().code(HTTP_UNAUTHORIZED).build())

            assertThrows<TrackerException.Unauthorized> { kitsu().metadata(track) }
        }

    @Test
    fun `an entry or manga that is gone is an HTTP 404`() =
        runTest {
            loggedIn()
            server.enqueue(MockResponse.Builder().code(HTTP_NOT_FOUND).build())
            enqueue("library_entry_with_manga.json")
            server.enqueue(MockResponse.Builder().code(HTTP_NOT_FOUND).build())
            val kitsu = kitsu()

            assertEquals(HTTP_NOT_FOUND, assertThrows<TrackerException.Http> { kitsu.metadata(track) }.code)
            assertEquals(HTTP_NOT_FOUND, assertThrows<TrackerException.Http> { kitsu.metadata(track) }.code)
        }

    @Test
    fun `a malformed body is an invalid response`() =
        runTest {
            loggedIn()
            enqueue("malformed.txt")
            enqueue("library_entry_with_manga.json")
            enqueue("malformed.txt")
            val kitsu = kitsu()

            assertThrows<TrackerException.InvalidResponse> { kitsu.metadata(track) }
            assertThrows<TrackerException.InvalidResponse> { kitsu.metadata(track) }
        }

    @Test
    fun `error messages never carry the token`() =
        runTest {
            loggedIn()
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(HTTP_SERVER_ERROR)
                    .body("fake-token")
                    .build(),
            )

            val error = assertThrows<TrackerException> { kitsu().metadata(track) }

            assertFalse("fake-token" in error.toString())
        }

    @Test
    fun `cancelling the coroutine cancels the metadata call`() =
        runTest(timeout = 5.seconds) {
            loggedIn()
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val kitsu = kitsu()
            val metadata = async(start = CoroutineStart.UNDISPATCHED) { kitsu.metadata(track) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            metadata.cancel()
            metadata.join()

            assertTrue(metadata.isCancelled)
            assertThrows<CancellationException> { runBlocking { metadata.await() } }
        }

    private fun kitsu(metadataOptions: () -> MetadataOptions = { MetadataOptions() }): Kitsu =
        Kitsu(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            oauthClient = OAuthClient(clientId = "test-client", clientSecret = "test-secret"),
            endpoints =
                KitsuEndpoints(
                    baseUrl = server.url("/api/edge/").toString(),
                    loginUrl = server.url("/api/oauth/token").toString(),
                    algoliaKeyUrl = server.url("/api/edge/algolia-keys/media/").toString(),
                    algoliaUrl = server.url("/1/indexes/production_media/query/").toString(),
                ),
            metadataOptions = metadataOptions,
        )

    private fun loggedIn() {
        val token =
            fixture("oauth_token.txt")
                .replace(oldValue = "{{CREATED_AT}}", newValue = Instant.now().epochSecond.toString())

        store.putString(key = TrackPreferenceKeys.username(TrackerIds.KITSU), value = "reader")
        store.putString(key = TrackPreferenceKeys.password(TrackerIds.KITSU), value = "424242")
        store.putString(key = TrackPreferenceKeys.token(TrackerIds.KITSU), value = token)
    }

    private fun enqueue(name: String) {
        server.enqueue(MockResponse.Builder().body(fixture(name)).build())
    }

    private fun fixture(name: String): String = checkNotNull(javaClass.getResource("/trackers/kitsu/$name")).readText()

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
        const val HTTP_SERVER_ERROR = 500
    }
}
