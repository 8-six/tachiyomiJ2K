package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.json
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.query
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.status
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.variables
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class AnilistRelationsTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val track = Track(syncId = TrackerIds.ANILIST, mediaId = 105_398L, title = "Solo Leveling")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `relations keep the related manga with their kind, English title first, without a login`() =
        runTest {
            AnilistTestSupport.logIn(store)
            server.enqueue(json("relations.json"))

            val anilist = AnilistTestSupport.service(server, store)
            val relations = anilist.relations(track)
            val request = server.takeRequest()

            assertTrue(anilist.supportsRelations)
            assertNull(request.headers["Authorization"])
            assertEquals(AnilistQueries.relationsQuery(), query(request))
            assertEquals(JsonPrimitive(105_398L), variables(request).getValue("id"))
            assertEquals(
                listOf(
                    TrackRelation(
                        syncId = TrackerIds.ANILIST,
                        kind = "sequel",
                        title = "Solo Leveling: Ragnarok",
                        mediaId = 105_398L,
                        coverUrl = "https://s4.anilist.co/file/manga/105398.jpg",
                        trackingUrl = "https://anilist.co/manga/105398",
                    ),
                    TrackRelation(
                        syncId = TrackerIds.ANILIST,
                        kind = "side_story",
                        title = "Solo Leveling: Side Story",
                        mediaId = 119_257L,
                        coverUrl = "https://s4.anilist.co/file/manga/119257.jpg",
                        trackingUrl = "https://anilist.co/manga/119257",
                    ),
                ),
                relations,
            )
        }

    @Test
    fun `a failed answer is reported as the tracker's error`() {
        server.enqueue(status(500))

        assertThrows<TrackerException.Http> {
            runTest { AnilistTestSupport.service(server, store).relations(track) }
        }
    }
}
