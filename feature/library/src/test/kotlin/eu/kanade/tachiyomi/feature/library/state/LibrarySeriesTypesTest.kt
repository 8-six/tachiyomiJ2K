package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryPublication
import eu.kanade.tachiyomi.domain.library.SeriesType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibrarySeriesTypesTest {
    @Test
    fun `an empty library only offers manga`() {
        assertEquals(listOf(SeriesType.MANGA), availableSeriesTypes(emptyList()))
    }

    @Test
    fun `only the series types present in the library are offered`() {
        val entries =
            listOf(
                entry(SeriesType.MANGA),
                entry(SeriesType.MANHWA),
                entry(SeriesType.COMIC),
                entry(null),
            )

        assertEquals(
            listOf(SeriesType.MANGA, SeriesType.MANHWA, SeriesType.COMIC),
            availableSeriesTypes(entries),
        )
    }

    @Test
    fun `webtoons count as manhwa`() {
        assertEquals(
            listOf(SeriesType.MANGA, SeriesType.MANHWA),
            availableSeriesTypes(listOf(entry(SeriesType.WEBTOON))),
        )
    }

    @Test
    fun `manhua comes before comic as in j2k`() {
        val entries = listOf(entry(SeriesType.COMIC), entry(SeriesType.MANHUA))

        assertEquals(
            listOf(SeriesType.MANGA, SeriesType.MANHUA, SeriesType.COMIC),
            availableSeriesTypes(entries),
        )
    }

    private fun entry(seriesType: SeriesType?) =
        LibraryEntry(
            work =
                Work(
                    key = WorkKey(sourceId = 1L, path = "/a"),
                    title = "A",
                    kind = MediaKind.MANGA,
                    isFavorite = true,
                ),
            chapters = emptyList(),
            details = LibraryDetails(publication = LibraryPublication(seriesType = seriesType)),
        )
}
