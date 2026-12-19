package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MyAnimeListMetadataTest {
    private val berserk =
        TrackJson.parseToJsonElement(MyAnimeListTestSupport.fixture("manga_metadata_2.json")).jsonObject

    @Test
    fun `a manga gives everything MyAnimeList has`() {
        val metadata = MyAnimeListMetadata.parse(berserk)

        assertEquals(2L, metadata.remoteId)
        assertEquals("Berserk", metadata.title)
        assertEquals("https://cdn.myanimelist.net/images/manga/1/157897l.jpg", metadata.coverUrl)
        assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
        assertEquals(SeriesType.MANGA, metadata.seriesType)
        assertEquals(listOf("Action", "Adventure", "Award Winning", "Drama"), metadata.tags)
    }

    @Test
    fun `the synopsis loses its markup and extra blank lines`() {
        val synopsis =
            listOf(
                """Guts, a former mercenary now known as the "Black Swordsman," is out for revenge.""",
                "[Written by MAL Rewrite]",
            ).joinToString(separator = "\n\n")

        assertEquals(synopsis, MyAnimeListMetadata.parse(berserk).description)
    }

    @Test
    fun `authors and artists come from the roles, names in reading order`() {
        val metadata = MyAnimeListMetadata.parse(berserk)

        assertEquals("Kentarou Miura, Kouji Mori", metadata.authors)
        // A person with only a last name, like a studio, keeps it alone.
        assertEquals("Kentarou Miura, Studio Gaga", metadata.artists)
    }

    @Test
    fun `the title follows the chosen style and the other names are the alternatives`() {
        val native = MetadataOptions(titleStyle = MetadataOptions.TITLE_NATIVE)

        assertEquals("ベルセルク", MyAnimeListMetadata.parse(manga = berserk, options = native).title)
        assertEquals(listOf("ベルセルク", "Berserk: The Prototype"), MyAnimeListMetadata.parse(berserk).alternativeTitles)
    }

    @Test
    fun `J2K's documented response`() {
        val manga = TrackJson.parseToJsonElement(MyAnimeListTestSupport.fixture("manga_metadata_13.json")).jsonObject
        val romaji = MetadataOptions(titleStyle = MetadataOptions.TITLE_ROMAJI)
        val metadata = MyAnimeListMetadata.parse(manga)

        assertEquals("One Piece (EN)", metadata.title)
        assertEquals("One Piece", MyAnimeListMetadata.parse(manga = manga, options = romaji).title)
        assertEquals("Eiichiro Oda", metadata.authors)
        assertEquals("Eiichiro Oda", metadata.artists)
        assertEquals("Pirates & treasure.", metadata.description)
        assertEquals(listOf("One Piece", "OP"), metadata.alternativeTitles)
    }

    @Test
    fun `a medium picture is used when there is no large one`() {
        val manga = TrackJson.parseToJsonElement("""{"main_picture":{"medium":"https://m/m.jpg"}}""").jsonObject

        assertEquals("https://m/m.jpg", MyAnimeListMetadata.parse(manga).coverUrl)
    }

    @Test
    fun `missing fields never crash the parser`() {
        val metadata = MyAnimeListMetadata.parse(JsonObject(emptyMap()))

        assertNull(metadata.remoteId)
        assertNull(metadata.title)
        assertNull(metadata.tags)
        assertNull(metadata.authors)
        assertNull(metadata.coverUrl)
        assertNull(metadata.status)
    }
}
