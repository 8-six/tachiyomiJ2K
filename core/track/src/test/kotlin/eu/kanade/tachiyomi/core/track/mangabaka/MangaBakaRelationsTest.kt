package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.json
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.status
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.concurrent.CopyOnWriteArrayList

class MangaBakaRelationsTest {
    private val server = MockWebServer()

    private val requests = CopyOnWriteArrayList<RecordedRequest>()

    private val academy = Track(syncId = TrackerIds.MANGABAKA, mediaId = 5307L, title = "Academy")

    @BeforeEach
    @Suppress("MissingUseCall") // The server owns its dispatcher and closes with it.
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    requests += request

                    return when (request.url.encodedPath) {
                        "/v1/series/5307" -> json("series_relations.json")
                        "/v1/series/1" -> json("series_1.json")
                        "/v1/series/377" -> json("series_377.json")
                        else -> status(404)
                    }
                }
            }

        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    private fun service() = MangaBakaTestSupport.service(server = server, store = MangaBakaTestSupport.loggedInStore())

    @Test
    fun `relations read each related series of J2K's kinds, skipping one that is gone`() =
        runTest {
            val service = service()
            val relations = service.relations(academy)

            assertTrue(service.supportsRelations)
            assertEquals(listOf("sequel", "side_story"), relations.map { it.kind })
            assertEquals(listOf(1L, 377L), relations.map { it.mediaId })
            assertEquals("ONE PIECE", relations[1].title)
            assertEquals("https://mangabaka.org/377", relations[1].trackingUrl)
            assertTrue(relations.all { it.syncId == TrackerIds.MANGABAKA && it.coverUrl.isNotEmpty() })
            // The recommendation and the entry without a target are never fetched.
            assertEquals(
                listOf("/v1/series/5307", "/v1/series/1", "/v1/series/404", "/v1/series/377"),
                requests.map { it.url.encodedPath },
            )
            assertTrue(requests.all { it.headers["Authorization"] == null })
        }

    @Test
    fun `a missing series fails as not found`() {
        val stray = academy.copy(mediaId = 9L)

        assertThrows<TrackerException.Http> { runTest { service().relations(stray) } }
    }
}
