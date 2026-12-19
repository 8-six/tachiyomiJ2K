package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MetadataApplyTest {
    private fun merge(
        existing: List<String> = emptyList(),
        incoming: List<String>? = null,
        type: SeriesType? = null,
        mode: String = MetadataApply.TAGS_REPLACE,
        isAddingType: Boolean = true,
    ): List<String>? =
        MetadataApply.mergeTags(
            existing = existing,
            incoming = incoming,
            seriesType = type,
            mode = mode,
            addSeriesTypeTag = isAddingType,
        )

    @Test
    fun `replacing drops the old tags`() {
        assertEquals(
            listOf("C", "D"),
            merge(existing = listOf("A", "B"), incoming = listOf("C", "D"), isAddingType = false),
        )
    }

    @Test
    fun `adding keeps the old tags without duplicates or blanks`() {
        assertEquals(
            listOf("A", "B", "C"),
            merge(
                existing = listOf("A", " B "),
                incoming = listOf("b", " ", "C"),
                mode = MetadataApply.TAGS_ADD,
                isAddingType = false,
            ),
        )
    }

    @Test
    fun `the series type becomes a tag the reader understands`() {
        assertEquals(listOf("Action", "Manhwa"), merge(incoming = listOf("Action"), type = SeriesType.MANHWA))
    }

    @Test
    fun `the series type tag isn't added twice or when turned off`() {
        assertEquals(listOf("manhwa", "Action"), merge(incoming = listOf("manhwa", "Action"), type = SeriesType.MANHWA))
        assertEquals(
            listOf("Action"),
            merge(incoming = listOf("Action"), type = SeriesType.MANHWA, isAddingType = false),
        )
        // A work that is tagged as some kind already isn't given a second kind.
        assertEquals(
            listOf("Webtoon", "Action"),
            merge(incoming = listOf("Webtoon", "Action"), type = SeriesType.MANHWA),
        )
    }

    @Test
    fun `without new tags nothing changes`() {
        assertNull(merge(existing = listOf("A"), incoming = null, type = SeriesType.MANGA))
        assertNull(merge(existing = listOf("A"), incoming = emptyList()))
        // Unless the type is to be added to what is there.
        assertEquals(
            listOf("A", "Manga"),
            merge(existing = listOf("A"), incoming = null, type = SeriesType.MANGA, mode = MetadataApply.TAGS_ADD),
        )
    }

    @Test
    fun `alternative titles go under the description`() {
        assertEquals(
            "Story.\n\nAlternative titles: A; B",
            MetadataApply.description(
                description = "Story.\n",
                alternativeTitles = listOf("A", "B"),
                appendAlternativeTitles = true,
            ),
        )
        assertEquals(
            "Story.",
            MetadataApply.description(
                description = "Story.",
                alternativeTitles = listOf("A", "B"),
                appendAlternativeTitles = false,
            ),
        )
        assertEquals(
            "Story.",
            MetadataApply.description(
                description = "Story.",
                alternativeTitles = emptyList(),
                appendAlternativeTitles = true,
            ),
        )
    }

    @Test
    fun `alternative titles never replace a missing description`() {
        assertNull(
            MetadataApply
                .description(description = null, alternativeTitles = listOf("A"), appendAlternativeTitles = true),
        )
    }

    @Test
    fun `at most eight alternative titles are added`() {
        val description =
            MetadataApply.description(
                description = "S",
                alternativeTitles = (1..20).map { "T$it" },
                appendAlternativeTitles = true,
            )

        assertEquals((1..8).map { "T$it" }, description?.run { substringAfter(": ").split("; ") })
    }
}
