package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrackWorkMetadataTest {
    private val full =
        TrackWorkMetadata(
            remoteId = 1,
            title = "t",
            coverUrl = "c",
            description = "d",
            authors = "a",
            artists = "r",
            tags = listOf("x"),
            status = WorkPublishingStatus.COMPLETED,
        )

    @Test
    fun `empty selection means every field`() {
        assertEquals(Field.entries.toSet(), Field.fromKeys(emptySet()))
        assertEquals(full, full.filter(Field.fromKeys(emptySet())))
    }

    @Test
    fun `only selected fields are kept`() {
        val filtered = full.filter(Field.fromKeys(setOf("title", "cover")))

        assertEquals("t", filtered.title)
        assertEquals("c", filtered.coverUrl)
        assertNull(filtered.description)
        assertNull(filtered.authors)
        assertNull(filtered.artists)
        assertNull(filtered.tags)
        assertNull(filtered.status)
        assertEquals(1L, filtered.remoteId)
    }

    @Test
    fun `a tracker that may not give the cover loses its candidates too`() {
        val withCovers = full.copy(covers = listOf(CoverCandidate(url = "big", width = 900, height = 1300)))
        val filtered = withCovers.filter(Field.entries.toSet() - Field.COVER)

        assertNull(filtered.coverUrl)
        assertEquals(emptyList<CoverCandidate>(), filtered.coverCandidates())
    }

    @Test
    fun `unknown keys are ignored`() {
        assertEquals(setOf(Field.TAGS), Field.fromKeys(setOf("tags", "bogus")))
    }

    @Test
    fun `has tells which fields have something in them`() {
        Field.entries.forEach { assertTrue(full.has(it), it.name) }
        Field.entries.forEach { assertFalse(TrackWorkMetadata().has(it), it.name) }

        val blank = TrackWorkMetadata(title = " ", authors = "", coverUrl = " ", tags = emptyList())

        assertFalse(blank.has(Field.TITLE))
        assertFalse(blank.has(Field.AUTHORS))
        assertFalse(blank.has(Field.COVER))
        assertFalse(blank.has(Field.TAGS))
        assertTrue(TrackWorkMetadata(status = WorkPublishingStatus.UNKNOWN).has(Field.STATUS))
    }

    @Test
    fun `gaps are filled from the next tracker`() {
        val first =
            TrackWorkMetadata(
                title = "A",
                authors = "X",
                tags = listOf("t1"),
                alternativeTitles = listOf("a1"),
                warnings = listOf("w1"),
            )
        val second =
            TrackWorkMetadata(
                remoteId = 9,
                title = "B",
                authors = "Y",
                artists = "Z",
                description = "D",
                tags = listOf("t2"),
                status = WorkPublishingStatus.COMPLETED,
                alternativeTitles = listOf("A1", "a2"),
                seriesType = SeriesType.MANHWA,
                warnings = listOf("w2"),
            )

        val merged = first.fillGapsFrom(second)

        assertEquals(9L, merged.remoteId)
        assertEquals("A", merged.title)
        assertEquals("X", merged.authors)
        assertEquals("Z", merged.artists)
        assertEquals("D", merged.description)
        // Tags of different services aren't mixed.
        assertEquals(listOf("t1"), merged.tags)
        assertEquals(WorkPublishingStatus.COMPLETED, merged.status)
        assertEquals(listOf("a1", "a2"), merged.alternativeTitles)
        assertEquals(SeriesType.MANHWA, merged.seriesType)
        assertEquals(listOf("w1", "w2"), merged.warnings)
    }

    @Test
    fun `blank details are gaps and no alternative titles stay null`() {
        val merged = TrackWorkMetadata(title = " ", tags = emptyList()).fillGapsFrom(TrackWorkMetadata(title = "B"))

        assertEquals("B", merged.title)
        assertNull(merged.tags)
        assertNull(merged.alternativeTitles)
    }

    @Test
    fun `covers of both are kept once each`() {
        val first = TrackWorkMetadata(coverUrl = "a")
        val second =
            TrackWorkMetadata(
                coverUrl = "b",
                covers = listOf(CoverCandidate(url = "a", source = 2), CoverCandidate(url = "b", source = 2)),
            )

        val merged = first.fillGapsFrom(second)

        assertEquals("a", merged.coverUrl)
        assertEquals(listOf("a", "b"), merged.coverCandidates().map { it.url })
        assertEquals(0, merged.coverCandidates().first().source)
    }

    @Test
    fun `the cover candidates are the offered ones or the one cover`() {
        assertEquals(listOf(CoverCandidate(url = "c")), full.coverCandidates())
        assertEquals(emptyList<CoverCandidate>(), TrackWorkMetadata(coverUrl = " ").coverCandidates())

        val offered = listOf(CoverCandidate(url = "v1"), CoverCandidate(url = "v2"))

        assertEquals(offered, full.copy(covers = offered).coverCandidates())
        assertEquals(
            listOf(2, 2),
            full
                .copy(covers = offered)
                .withCoverSource(2)
                .covers
                .map { it.source },
        )
        assertEquals(listOf(CoverCandidate(url = "c", source = 3)), full.withCoverSource(3).covers)
    }

    @Test
    fun `pixels are known only with both sizes`() {
        assertEquals(1_000_000L, CoverCandidate(url = "u", width = 1000, height = 1000).pixels)
        assertEquals(0L, CoverCandidate(url = "u", width = 1000).pixels)
        // Large covers don't overflow.
        assertEquals(4_000_000_000L, CoverCandidate(url = "u", width = 40_000, height = 100_000).pixels)
    }

    @Test
    fun `series types from names and countries`() {
        assertEquals(SeriesType.MANHWA, SeriesType.from("KR"))
        assertEquals(SeriesType.MANHWA, SeriesType.from(" Manhwa "))
        assertEquals(SeriesType.MANHUA, SeriesType.from("cn"))
        assertEquals(SeriesType.MANHUA, SeriesType.from("Hong Kong"))
        assertEquals(SeriesType.MANGA, SeriesType.from("one_shot"))
        assertEquals(SeriesType.COMIC, SeriesType.from("OEL"))
        assertEquals(SeriesType.WEBTOON, SeriesType.from("Webtoon"))
        assertNull(SeriesType.from("novel"))
        assertNull(SeriesType.from(null))
    }
}
