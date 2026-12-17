package eu.kanade.tachiyomi.core.track.shikimori

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.code
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.failureOf
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.json
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.read
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.take
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
import java.util.concurrent.Executors

class ShikimoriMetadataTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val baseUrl
        get() = server.url("/").toString().trimEnd('/')

    private val berserk = Track(syncId = TrackerIds.SHIKIMORI, mediaId = 2, title = "Berserk")

    @BeforeEach
    fun setUp() {
        server.start()
        ShikimoriFixtures.logIn(store)
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `Shikimori gives metadata with a login and no recommendations, as in J2K`() =
        runTest {
            val service = service()

            assertTrue(service.supportsMetadata)
            assertFalse(service.supportsAnonymousMetadata)
            assertFalse(service.supportsRecommendations)
            assertEquals(emptyList<Any>(), service.recommendations(berserk))
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `metadata reads the manga and the people who made it`() =
        runTest {
            server.enqueue(json("manga_details.json"))
            server.enqueue(json("roles.json"))

            val metadata = service().metadata(berserk)
            val manga = take(server)
            val roles = take(server)

            assertEquals("GET", manga.method)
            assertEquals("/api/mangas/2", manga.url.encodedPath)
            assertEquals("Bearer ${ShikimoriFixtures.TOKEN}", manga.headers["Authorization"])
            assertEquals(Shikimori.DEFAULT_USER_AGENT, manga.headers["User-Agent"])
            assertEquals("GET", roles.method)
            assertEquals("/api/mangas/2/roles", roles.url.encodedPath)
            assertEquals("Bearer ${ShikimoriFixtures.TOKEN}", roles.headers["Authorization"])

            assertEquals(2L, metadata.remoteId)
            assertEquals("Berserk", metadata.title)
            assertEquals("$baseUrl/system/mangas/original/2.jpg?1705000000", metadata.coverUrl)
            assertEquals(
                listOf(
                    "Гатс, известный как Чёрный мечник, ищет убежища от демонов.",
                    """Его прошлое "настигает" его.""",
                ).joinToString("\n"),
                metadata.description,
            )
            // A supervisor neither wrote nor drew it, and a character is no person.
            assertEquals("Kentarou Miura", metadata.authors)
            assertEquals("Kentarou Miura, Studio Gaga", metadata.artists)
            assertEquals(listOf("Action", "Fantasy", "Seinen"), metadata.tags)
            assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
            assertEquals(SeriesType.MANGA, metadata.seriesType)
            assertEquals(listOf("ベルセルク", "Берсерк", "Berserk: The Prototype"), metadata.alternativeTitles)
        }

    @Test
    fun `the manga is kept without its people when they can't be loaded`() =
        runTest {
            server.enqueue(json("manga_details.json"))
            server.enqueue(code(500))

            val metadata = service().metadata(berserk)

            assertEquals("Berserk", metadata.title)
            assertNull(metadata.authors)
            assertNull(metadata.artists)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `unreadable people are left out too`() =
        runTest {
            server.enqueue(json("manga_details.json"))
            server.enqueue(json("malformed.txt"))

            assertNull(service().metadata(berserk).authors)
        }

    @Test
    fun `a 401 on the manga is unauthorized and asks for no people`() =
        runTest {
            server.enqueue(code(401))

            val error = assertThrows<TrackerException.Unauthorized> { service().metadata(berserk) }

            assertEquals(TrackerIds.SHIKIMORI, error.syncId)
            assertFalse(ShikimoriFixtures.TOKEN in error.message.orEmpty())
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `a manga Shikimori doesn't have is an HTTP 404`() =
        runTest {
            server.enqueue(code(404))

            val error = assertThrows<TrackerException.Http> { service().metadata(berserk) }

            assertEquals(404, error.code)
        }

    @Test
    fun `a malformed manga is an invalid response`() =
        runTest {
            server.enqueue(json("malformed.txt"))

            assertThrows<TrackerException.InvalidResponse> { service().metadata(berserk) }
        }

    @Test
    fun `a list where the manga should be is an invalid response`() =
        runTest {
            server.enqueue(json("roles.json"))

            assertThrows<TrackerException.InvalidResponse> { service().metadata(berserk) }
        }

    @Test
    fun `logged out, metadata is unauthorized before any request`() =
        runTest {
            val loggedOut = ShikimoriFixtures.service(server = server, store = FakeTrackStore())

            assertThrows<TrackerException.Unauthorized> { loggedOut.metadata(berserk) }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `cancelling while the manga loads cancels the request`() =
        runTest {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            val metadata = async(start = CoroutineStart.UNDISPATCHED) { service().metadata(berserk) }

            take(server)
            metadata.cancel()

            failureOf<CancellationException> { metadata.await() }
            assertTrue(metadata.isCancelled)
        }

    @Test
    fun `cancelling while the people load is not taken for missing people`() =
        runTest {
            server.enqueue(json("manga_details.json"))
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            // On a thread of its own: the manga's answer resumes it while the test waits for the second request.
            Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { thread ->
                val metadata = async(thread) { service().metadata(berserk) }

                take(server)
                take(server)
                metadata.cancel()

                failureOf<CancellationException> { metadata.await() }
                assertTrue(metadata.isCancelled)
            }
        }

    @Test
    fun `Shikimori's placeholder for a missing cover is no cover`() {
        val manga = fixture("manga_details.json")
        val missing =
            JsonObject(
                manga + ("image" to Json.parseToJsonElement("""{"original":"/assets/globals/missing_original.jpg"}""")),
            )
        val absolute =
            JsonObject(manga + ("image" to Json.parseToJsonElement("""{"original":"https://cdn.example/2.jpg"}""")))

        assertNull(ShikimoriMetadata.parse(missing).coverUrl)
        assertEquals("https://cdn.example/2.jpg", ShikimoriMetadata.parse(absolute).coverUrl)
        assertEquals(
            "https://shikimori.one/system/mangas/original/2.jpg?1705000000",
            ShikimoriMetadata.parse(manga).coverUrl,
        )
    }

    // J2K's TrackerMetadataTest, on Shikimori's documented response.
    @Test
    fun `J2K's documented response`() {
        val manga = fixture("documented_manga.json")
        val roles = Json.parseToJsonElement(read("documented_roles.json")).jsonArray

        val metadata = ShikimoriMetadata.parse(manga = manga, roles = roles)

        assertEquals("Berserk", metadata.title)
        assertEquals("https://shikimori.one/system/mangas/original/2.jpg", metadata.coverUrl)
        assertEquals("Kentaro Miura", metadata.authors)
        assertEquals("Kentaro Miura", metadata.artists)
        assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
        assertEquals("Guts.\nGriffith.", metadata.description)
        assertTrue("Берсерк" in metadata.alternativeTitles.orEmpty())
    }

    @Test
    fun `the plain description is used when there is no HTML one`() {
        val manga = JsonObject(fixture("manga_details.json") - "description_html")

        assertEquals(manga.getValue("description").jsonPrimitive.content, ShikimoriMetadata.parse(manga).description)
    }

    @Test
    fun `missing fields never crash the parser`() {
        val metadata = ShikimoriMetadata.parse(manga = JsonObject(emptyMap()), roles = JsonArray(emptyList()))

        assertNull(metadata.title)
        assertNull(metadata.tags)
        assertNull(metadata.authors)
        assertNull(metadata.coverUrl)
        assertNull(metadata.remoteId)
    }

    private fun service(): Shikimori = ShikimoriFixtures.service(server = server, store = store)

    private fun fixture(name: String): JsonObject = Json.parseToJsonElement(read(name)).jsonObject
}
