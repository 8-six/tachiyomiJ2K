package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsFilter
import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatsScopeTest {
    @Test
    fun `each group scopes the library to its own value`() {
        val expected =
            mapOf(
                StatsKey.Series(SeriesType.COMIC) to LibraryScope(seriesTypes = setOf(SeriesType.COMIC)),
                StatsKey.Status(2) to LibraryScope(statuses = setOf(PublicationStatus.COMPLETED)),
                StatsKey.Source(5L) to LibraryScope(sourceIds = setOf(5L)),
                StatsKey.Language("pt") to LibraryScope(languageTags = setOf("pt")),
                StatsKey.Category(id = 3L, name = "Reading") to LibraryScope(categoryIds = setOf(3L)),
                StatsKey.Tag("Drama") to LibraryScope(tags = listOf("Drama")),
                StatsKey.Score(8) to LibraryScope(score = 8),
                StatsKey.StartYear(2024) to LibraryScope(startYear = 2024),
                StatsKey.Length(first = 11, last = 25) to LibraryScope(chapters = 11..25),
                StatsKey.Length(first = 201, last = null) to LibraryScope(chapters = 201..Int.MAX_VALUE),
                StatsKey.Tracker(2) to LibraryScope(tracked = FilterState.INCLUDE, trackerId = 2L),
            )

        assertEquals(expected, expected.mapValues { (key, _) -> key.toScope(StatsFilter()) })
    }

    @Test
    fun `groups without a value scope to the works without one`() {
        assertEquals(LibraryScope(languageTags = setOf("")), StatsKey.Language(null).toScope(StatsFilter()))
        assertEquals(LibraryScope(score = LibraryScope.NOT_RATED), StatsKey.Score(null).toScope(StatsFilter()))
        assertEquals(
            LibraryScope(startYear = LibraryScope.NOT_STARTED),
            StatsKey.StartYear(null).toScope(StatsFilter()),
        )
        assertEquals(LibraryScope(tracked = FilterState.EXCLUDE), StatsKey.Tracker(null).toScope(StatsFilter()))
    }

    @Test
    fun `the filter chips narrow the scope except for the shown stat`() {
        val filter = StatsFilter(statuses = setOf(1), sources = setOf(5L, 6L))

        assertEquals(
            LibraryScope(statuses = setOf(PublicationStatus.ONGOING), sourceIds = setOf(7L)),
            StatsKey.Source(7L).toScope(filter),
        )
    }
}
