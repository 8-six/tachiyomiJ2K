package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** J2K's `TrackerMetadataTest` for Kitsu, on its real response for "The Extra's Academy Survival Guide". */
class KitsuMetadataTest {
    private val academy = fixture("manga_70681.json")

    private val berserk = fixture("manga_with_staff.json")

    @Test
    fun `the real series gives what it has`() {
        val metadata = KitsuMetadata.parse(academy)

        assertEquals(70_681L, metadata.remoteId)
        assertEquals("The Extra's Academy Survival Guide", metadata.title)
        assertEquals(WorkPublishingStatus.ONGOING, metadata.status)
        assertEquals(SeriesType.MANHWA, metadata.seriesType)
        assertEquals(
            "https://media.kitsu.app/manga/70681/poster_image/71b4c9039fba208179d0475c4b3b466b.jpg",
            metadata.coverUrl,
        )
        assertEquals(true, metadata.description?.startsWith("I possessed"))
        assertEquals(
            listOf("Action", "Drama", "Adventure", "Fantasy", "Romance", "Seinen", "Supernatural"),
            metadata.tags,
        )
        // This series has no staff on Kitsu.
        assertNull(metadata.authors)
        assertNull(metadata.artists)
    }

    @Test
    fun `the abbreviated titles are the alternatives`() {
        assertEquals(
            listOf(
                "How to Survive at the Academy",
                "Surviving the Academy",
                "아카데미에서 살아남기",
                "Academy-eseo Saranamgi",
            ),
            KitsuMetadata.parse(academy).alternativeTitles,
        )
    }

    @Test
    fun `staff is read from the included people`() {
        val metadata = KitsuMetadata.parse(berserk)

        assertEquals("Kentarou Miura, Kouji Mori", metadata.authors)
        // The staff entry of a person that isn't included is skipped.
        assertEquals("Kentarou Miura, Studio Gaga", metadata.artists)
    }

    @Test
    fun `the synopsis loses its HTML and BBCode`() {
        val synopsis =
            listOf(
                """Guts, a former mercenary now known as the "Black Swordsman," is out for revenge.""",
                "After a tumultuous childhood, he finally finds someone he respects.",
            ).joinToString(separator = "\n\n")

        assertEquals(synopsis, KitsuMetadata.parse(berserk).description)
    }

    @Test
    fun `categories without duplicates, the large poster without an original, and the other names`() {
        val metadata = KitsuMetadata.parse(berserk)

        assertEquals(176L, metadata.remoteId)
        assertEquals(listOf("Action", "Dark Fantasy"), metadata.tags)
        assertEquals("https://media.kitsu.app/manga/176/poster_image/large-0d1b7b0b2a.jpeg", metadata.coverUrl)
        assertEquals(listOf("ベルセルク", "Berserk: The Prototype"), metadata.alternativeTitles)
        assertEquals(SeriesType.MANGA, metadata.seriesType)
    }

    @Test
    fun `the title follows the chosen style`() {
        val native = MetadataOptions(titleStyle = MetadataOptions.TITLE_NATIVE)

        assertEquals("ベルセルク", KitsuMetadata.parse(response = berserk, options = native).title)
        assertEquals(
            "The Extra's Academy Survival Guide",
            KitsuMetadata.parse(response = academy, options = native).title,
        )
    }

    @Test
    fun `missing fields never crash the parser`() {
        val metadata = KitsuMetadata.parse(JsonObject(emptyMap()))

        assertNull(metadata.remoteId)
        assertNull(metadata.title)
        assertNull(metadata.tags)
        assertNull(metadata.authors)
        assertNull(metadata.coverUrl)
        assertNull(metadata.status)
    }

    private fun fixture(name: String): JsonObject =
        TrackJson
            .parseToJsonElement(checkNotNull(javaClass.getResource("/trackers/kitsu/$name")).readText())
            .jsonObject
}
