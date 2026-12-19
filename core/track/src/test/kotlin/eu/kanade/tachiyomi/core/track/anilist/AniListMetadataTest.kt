package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** J2K's `TrackerMetadataTest` for AniList, on its real response for "The Extra's Academy Survival Guide". */
class AniListMetadataTest {
    private val academy = media("media.json")

    private val onePiece = media("media_one_piece.json")

    @Test
    fun `the real series gives everything`() {
        val metadata = AniListMetadata.parse(academy)

        assertEquals(172_619L, metadata.remoteId)
        assertEquals("The Extra’s Academy Survival Guide", metadata.title)
        assertEquals("Korita, Green Kyrin", metadata.authors)
        assertEquals("Green Kyrin", metadata.artists)
        assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
        assertEquals(SeriesType.MANHWA, metadata.seriesType)
        assertEquals(
            "https://s4.anilist.co/file/anilistcdn/media/manga/cover/large/bx172619-LSoXY45QAas4.jpg",
            metadata.coverUrl,
        )
        val description = checkNotNull(metadata.description)

        assertTrue(description.startsWith("Ed Rothstaylor"))
        assertTrue(description.endsWith("limelight?\n\n(Source: WEBTOON)"))
        assertEquals(listOf("Action", "Fantasy"), metadata.tags.orEmpty().take(2))
        assertTrue("Isekai" in metadata.tags.orEmpty())
    }

    @Test
    fun `the title follows the chosen style`() {
        val romaji = MetadataOptions(titleStyle = MetadataOptions.TITLE_ROMAJI)
        val native = MetadataOptions(titleStyle = MetadataOptions.TITLE_NATIVE)

        assertEquals("Academy-eseo Saranamgi", AniListMetadata.parse(media = academy, options = romaji).title)
        assertEquals("아카데미에서 살아남기", AniListMetadata.parse(media = academy, options = native).title)
    }

    @Test
    fun `alternative titles hold the other names but not the title`() {
        val alternatives = AniListMetadata.parse(academy).alternativeTitles.orEmpty()

        assertTrue("Academy-eseo Saranamgi" in alternatives)
        assertTrue("아카데미에서 살아남기" in alternatives)
        assertTrue("三流反派的學院生存記" in alternatives)
        assertFalse("The Extra’s Academy Survival Guide" in alternatives)
        assertEquals(listOf("ワンピース", "OP"), AniListMetadata.parse(onePiece).alternativeTitles)
    }

    @Test
    fun `tags below the relevance asked for are left out`() {
        val all = AniListMetadata.parse(media = academy, options = MetadataOptions(minTagRank = 0)).tags.orEmpty()
        val relevant = AniListMetadata.parse(media = academy, options = MetadataOptions(minTagRank = 85)).tags.orEmpty()

        assertTrue(all.size > relevant.size)
        assertTrue("Male Protagonist" in relevant)
        assertFalse("Unrequited Love" in relevant)
    }

    @Test
    fun `genres come first, then the relevant tags without spoilers, most relevant first`() {
        val metadata = AniListMetadata.parse(onePiece)

        assertEquals(
            listOf("Action", "Adventure", "Comedy", "Fantasy", "Pirates", "Shounen", "Ensemble Cast"),
            metadata.tags,
        )
    }

    @Test
    fun `spoiler tags are kept when the user wants them`() {
        val options = MetadataOptions(isHidingSpoilerTags = false, minTagRank = 0)

        assertEquals(
            listOf(
                "Action",
                "Adventure",
                "Comedy",
                "Fantasy",
                "Pirates",
                "Shounen",
                "Time Skip",
                "Ensemble Cast",
                "Tragedy",
                "Cyborg",
            ),
            AniListMetadata.parse(media = onePiece, options = options).tags,
        )
    }

    @Test
    fun `the description loses its HTML and extra blank lines`() {
        val description =
            listOf(
                """Gol D. Roger, a man referred to as the "Pirate King," is set to be executed.""",
                "Monkey D. Luffy sets out to find the One Piece & become the next Pirate King.",
                "(Source: VIZ Media)",
            ).joinToString(separator = "\n\n")

        assertEquals(description, AniListMetadata.parse(onePiece).description)
    }

    @Test
    fun `the staff of translated editions is no author or artist`() {
        val metadata = AniListMetadata.parse(onePiece)

        assertEquals("Eiichirou Oda", metadata.authors)
        assertEquals("Eiichirou Oda, Guest Artist", metadata.artists)
    }

    @Test
    fun `status, type and cover of a Japanese series`() {
        val metadata = AniListMetadata.parse(onePiece)

        assertEquals(30_013L, metadata.remoteId)
        assertEquals("One Piece", metadata.title)
        assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
        assertEquals(SeriesType.MANGA, metadata.seriesType)
        assertEquals(
            "https://s4.anilist.co/file/anilistcdn/media/manga/cover/large/bx30013-tZVlfBCHbrNL.jpg",
            metadata.coverUrl,
        )
    }

    @Test
    fun `missing fields never crash the parser`() {
        val metadata = AniListMetadata.parse(JsonObject(emptyMap()))

        assertNull(metadata.remoteId)
        assertNull(metadata.title)
        assertNull(metadata.tags)
        assertNull(metadata.authors)
        assertNull(metadata.coverUrl)
        assertNull(metadata.status)
    }

    private fun media(name: String): JsonObject =
        TrackJson
            .parseToJsonElement(AnilistTestSupport.fixture(name))
            .jsonObject
            .getValue("data")
            .jsonObject
            .getValue("Media")
            .jsonObject
}
