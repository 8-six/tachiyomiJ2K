package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.data.track.anilist.AnilistApi
import eu.kanade.tachiyomi.data.track.mangaupdates.MangaUpdatesApi
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeListApi
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX -->

/** The search filters that make AniList, MyAnimeList, Kitsu and MangaUpdates find novels for a novel, and manga otherwise. */
class NovelTrackingTest {
    @Test
    fun `AniList asks for the NOVEL format only for novels`() {
        assertTrue("format_in: [NOVEL]" in AnilistApi.searchQuery(novel = true))
        assertFalse("format_not_in" in AnilistApi.searchQuery(novel = true))
        assertTrue("format_not_in: [NOVEL]" in AnilistApi.searchQuery(novel = false))
    }

    @Test
    fun `MyAnimeList keeps light novels and novels for a novel, the rest for manga`() {
        assertTrue(MyAnimeListApi.isWantedType("light_novel", novel = true))
        assertTrue(MyAnimeListApi.isWantedType("novel", novel = true))
        assertFalse(MyAnimeListApi.isWantedType("manga", novel = true))
        assertTrue(MyAnimeListApi.isWantedType("manhwa", novel = false))
        assertFalse(MyAnimeListApi.isWantedType("light_novel", novel = false))
    }

    @Test
    fun `Kitsu filters on the novel subtype`() {
        val novel = java.net.URLDecoder.decode(eu.kanade.tachiyomi.data.track.kitsu.KitsuApi.ALGOLIA_NOVEL_FILTER, "UTF-8")
        assertTrue("facetFilters=[\"kind:manga\",\"subtype:novel\"]" in novel)
        assertTrue("attributesToRetrieve=" in novel)
    }

    @Test
    fun `MangaUpdates asks for the Novel type or leaves novels out`() {
        val novel = MangaUpdatesApi.searchBody("A Will Eternal", novel = true)
        assertEquals("A Will Eternal", novel["search"]!!.jsonPrimitive.content)
        assertEquals(listOf("Novel"), novel["type"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertNull(novel["filter_types"])
        val manga = MangaUpdatesApi.searchBody("Solo Leveling", novel = false)
        assertEquals(listOf("drama cd", "novel"), manga["filter_types"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertNull(manga["type"])
    }
}
// 8SIX <--
