package eu.kanade.tachiyomi.data.track

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

// 8SIX -->
class TrackRecommendationsTest {
    private fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    @Test
    fun `anilist keeps manga recommendations and skips missing ones`() {
        val response =
            parse(
                """
                {"data":{"Media":{"recommendations":{"nodes":[
                  {"mediaRecommendation":{"id":30026,"type":"MANGA","title":{"userPreferred":"HUNTER×HUNTER"},
                    "coverImage":{"large":"https://img/1.jpg"},"siteUrl":"https://anilist.co/manga/30026"}},
                  {"mediaRecommendation":null},
                  {"mediaRecommendation":{"id":1,"type":"ANIME","title":{"userPreferred":"An anime"}}}
                ]}}}}
                """,
            )
        val result = TrackRecommendations.anilist(2, response)
        assertEquals(1, result.size)
        assertEquals("HUNTER×HUNTER", result[0].title)
        assertEquals(30026L, result[0].media_id)
        assertEquals("https://img/1.jpg", result[0].cover_url)
        assertEquals("https://anilist.co/manga/30026", result[0].tracking_url)
        assertEquals(2, result[0].sync_id)
    }

    @Test
    fun `myanimelist builds the url from the id`() {
        val manga =
            parse(
                """
                {"id":2,"recommendations":[
                  {"node":{"id":13,"title":"One Piece","main_picture":{"medium":"m.jpg","large":"l.jpg"}},"num_recommendations":5},
                  {"node":{"id":14}}
                ]}
                """,
            )
        val result = TrackRecommendations.myAnimeList(1, manga)
        assertEquals(listOf("One Piece"), result.map { it.title })
        assertEquals("l.jpg", result[0].cover_url)
        assertEquals("https://myanimelist.net/manga/13", result[0].tracking_url)
    }

    @Test
    fun `comick sorts by votes and builds cover urls`() {
        val response =
            parse(
                """
                {"comic":{"recommendations":[
                  {"total":1,"relates":{"title":"Low","slug":"low","md_covers":[]}},
                  {"total":9,"relates":{"title":"High","slug":"high","md_covers":[{"b2key":"abc.jpg"}]}}
                ]}}
                """,
            )
        val result = TrackRecommendations.comicK(5, response)
        assertEquals(listOf("High", "Low"), result.map { it.title })
        assertEquals("https://meo.comick.pictures/abc.jpg", result[0].cover_url)
        assertEquals("", result[1].cover_url)
        assertEquals("https://comick.io/comic/high", result[0].tracking_url)
    }
}
// 8SIX <--
