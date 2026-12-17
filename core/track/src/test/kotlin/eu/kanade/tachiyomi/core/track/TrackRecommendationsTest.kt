package eu.kanade.tachiyomi.core.track

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrackRecommendationsTest {
    @Test
    fun `anilist keeps manga recommendations and skips missing ones`() {
        val result = TrackRecommendations.anilist(syncId = TrackerIds.ANILIST, response = fixture("anilist.json"))

        assertEquals(listOf("HUNTER×HUNTER", "No type"), result.map { it.track.title })
        assertEquals(
            TrackSearch(
                track =
                    Track(
                        syncId = TrackerIds.ANILIST,
                        mediaId = 30_026,
                        title = "HUNTER×HUNTER",
                        trackingUrl = "https://anilist.co/manga/30026",
                    ),
                coverUrl = "https://img/1.jpg",
            ),
            result.first(),
        )
        assertEquals("", result[1].coverUrl)
        assertEquals("", result[1].track.trackingUrl)
    }

    @Test
    fun `myanimelist builds the url from the id`() {
        val result =
            TrackRecommendations.myAnimeList(syncId = TrackerIds.MYANIMELIST, manga = fixture("myanimelist.json"))

        assertEquals(listOf("One Piece", "Vagabond", "No id"), result.map { it.track.title })
        assertEquals("https://cdn/l.jpg", result[0].coverUrl)
        assertEquals("https://cdn/v.jpg", result[1].coverUrl)
        assertEquals(13L, result[0].track.mediaId)
        assertEquals("https://myanimelist.net/manga/13", result[0].track.trackingUrl)
        assertEquals(0L, result[2].track.mediaId)
        assertEquals("", result[2].track.trackingUrl)
        assertTrue(result.all { it.track.syncId == TrackerIds.MYANIMELIST })
    }

    @Test
    fun `mangaupdates leaves out novels and decodes names`() {
        val result =
            TrackRecommendations.mangaUpdates(
                syncId = TrackerIds.MANGA_UPDATES,
                series = fixture("mangaupdates.json"),
            )

        assertEquals(listOf("Tower of God & More", "The Gamer"), result.map { it.track.title })
        assertEquals(13_400_000_001L, result[0].track.mediaId)
        assertEquals("https://cdn.mangaupdates.com/image/i1.jpg", result[0].coverUrl)
        assertEquals("https://www.mangaupdates.com/series/abc/tower-of-god", result[0].track.trackingUrl)
        // Only the original image is used.
        assertEquals("", result[1].coverUrl)
    }

    @Test
    fun `comick sorts by votes and builds cover urls`() {
        val result = TrackRecommendations.comicK(syncId = TrackerIds.COMICK, response = fixture("comick.json"))

        assertEquals(listOf("High", "Low", "No votes"), result.map { it.track.title })
        assertEquals("https://meo.comick.pictures/abc.jpg", result[0].coverUrl)
        assertEquals("", result[1].coverUrl)
        assertEquals("", result[2].coverUrl)
        assertEquals("https://comick.dev/comic/high", result[0].track.trackingUrl)
        assertEquals("", result[2].track.trackingUrl)
        assertEquals(0L, result[0].track.mediaId)
    }

    @Test
    fun `comick also reads a title that isn't wrapped`() {
        val result =
            TrackRecommendations.comicK(syncId = TrackerIds.COMICK, response = fixture("comick_unwrapped.json"))

        assertEquals(listOf("Unwrapped"), result.map { it.track.title })
    }

    @Test
    fun `answers of an unexpected shape give no recommendations`() {
        val wrong = fixture("wrong_types.json")

        assertTrue(TrackRecommendations.anilist(syncId = TrackerIds.ANILIST, response = wrong).isEmpty())
        assertTrue(TrackRecommendations.myAnimeList(syncId = TrackerIds.MYANIMELIST, manga = wrong).isEmpty())
        assertTrue(TrackRecommendations.mangaUpdates(syncId = TrackerIds.MANGA_UPDATES, series = wrong).isEmpty())
        assertTrue(TrackRecommendations.comicK(syncId = TrackerIds.COMICK, response = wrong).isEmpty())
        assertTrue(
            TrackRecommendations.anilist(syncId = TrackerIds.ANILIST, response = JsonObject(emptyMap())).isEmpty(),
        )
    }

    private fun fixture(name: String): JsonObject {
        val text = checkNotNull(javaClass.getResource("/trackers/recommendations/$name")).readText()

        return Json.parseToJsonElement(text).jsonObject
    }
}
