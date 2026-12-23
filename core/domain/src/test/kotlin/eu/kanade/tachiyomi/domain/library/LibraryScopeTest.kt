package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset

class LibraryScopeTest {
    private val rated =
        entry(
            key = workKey("/rated", sourceId = 1L),
            title = "Rated",
            details =
                LibraryDetails(
                    content = LibraryContent(tags = listOf("Action", "Drama")),
                    source = LibrarySource(name = "MangaDex", languageTag = "en"),
                    publication =
                        LibraryPublication(status = PublicationStatus.ONGOING, seriesType = SeriesType.MANHWA),
                    category = LibraryCategory(id = 4L, name = "Reading"),
                    activity =
                        LibraryActivity(
                            firstReadAt = millis(2024),
                            tracking = LibraryTracking(trackedBy = setOf(2L), score = 7.6f),
                        ),
                ),
            chapters = listOf(chapter("/1"), chapter("/2", isBlacklisted = true)),
        )
    private val plain = entry(key = workKey("/plain", sourceId = 2L), title = "Plain")

    @Test
    fun `an empty scope shows everything`() {
        assertEquals(listOf("Rated", "Plain"), shown(LibraryScope()))
    }

    @Test
    fun `each field narrows the works`() {
        val scopes =
            listOf(
                LibraryScope(statuses = setOf(PublicationStatus.ONGOING, PublicationStatus.COMPLETED)),
                LibraryScope(seriesTypes = setOf(SeriesType.MANHWA)),
                LibraryScope(sourceIds = setOf(1L)),
                LibraryScope(languageTags = setOf("en")),
                LibraryScope(categoryIds = setOf(4L)),
                LibraryScope(tags = listOf("drama", "ACTION")),
                LibraryScope(tracked = FilterState.INCLUDE, trackerId = 2L),
                LibraryScope(score = 8),
                LibraryScope(startYear = 2024),
                LibraryScope(chapters = 2..10),
            )

        for (scope in scopes) {
            assertEquals(listOf("Rated"), shown(scope), scope.toString())
        }
    }

    @Test
    fun `works without a value have a scope of their own`() {
        val scopes =
            listOf(
                LibraryScope(statuses = setOf(PublicationStatus.UNKNOWN)),
                LibraryScope(languageTags = setOf("")),
                LibraryScope(categoryIds = setOf(LibraryScope.NO_CATEGORY)),
                LibraryScope(tracked = FilterState.EXCLUDE),
                LibraryScope(score = LibraryScope.NOT_RATED),
                LibraryScope(startYear = LibraryScope.NOT_STARTED),
                LibraryScope(chapters = 0..0),
            )

        for (scope in scopes) {
            assertEquals(listOf("Plain"), shown(scope), scope.toString())
        }
    }

    @Test
    fun `a work must match every field and all the tags`() {
        assertEquals(emptyList<String>(), shown(LibraryScope(sourceIds = setOf(1L), score = 3)))
        assertEquals(emptyList<String>(), shown(LibraryScope(tags = listOf("Action", "Comedy"))))
    }

    @Test
    fun `a score under one still counts as rated`() {
        val low =
            entry(
                key = workKey("/low"),
                title = "Low",
                details =
                    LibraryDetails(activity = LibraryActivity(tracking = LibraryTracking(score = 0.4f))),
            )

        assertEquals(true, LibraryScope(score = 1).matches(low))
        assertEquals(false, LibraryScope(score = LibraryScope.NOT_RATED).matches(low))
    }

    private fun shown(scope: LibraryScope): List<String> =
        listOf(rated, plain).filter { work -> scope.matches(work, ZoneOffset.UTC) }.map { work -> work.title }

    private fun millis(year: Int): Long =
        LocalDate
            .of(year, 6, 1)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
}
