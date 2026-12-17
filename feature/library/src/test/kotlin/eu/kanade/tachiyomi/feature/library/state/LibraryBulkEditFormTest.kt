package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.data.WorkBulkEdit
import eu.kanade.tachiyomi.core.data.WorkBulkEditState
import eu.kanade.tachiyomi.core.data.WorkBulkTag
import eu.kanade.tachiyomi.domain.library.SeriesType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryBulkEditFormTest {
    private val form =
        libraryBulkEditForm(
            count = 2,
            state =
                WorkBulkEditState(
                    commonStatus = 1,
                    sharedTags = listOf(WorkBulkTag("Action"), WorkBulkTag("Mine", isCustom = true)),
                    sourceSharedTags = listOf(WorkBulkTag("Action"), WorkBulkTag("Drama")),
                ),
        )

    @Test
    fun `a shared value opens picked and a mixed one opens unchanged`() {
        assertEquals(LibraryBulkPick.Value(1), form.status)
        assertEquals(LibraryBulkPick.Unchanged, form.seriesType)
        assertEquals(listOf(LibraryBulkTag("Action"), LibraryBulkTag("Mine", isCustom = true)), form.tags)
        assertEquals(WorkBulkEdit(), form.toEdit())
        assertTrue(form.toEdit().isEmpty)
    }

    @Test
    fun `picks become the edit only when they differ from the shared value`() {
        val edit =
            form
                .copy(status = LibraryBulkPick.Source, seriesType = LibraryBulkPick.Value(SeriesType.WEBTOON))
                .toEdit()

        assertEquals(WorkBulkEdit(isStatusReset = true, seriesType = SeriesType.WEBTOON), edit)
        assertEquals(
            WorkBulkEdit(status = 3, isSeriesTypeReset = true),
            form.copy(status = LibraryBulkPick.Value(3), seriesType = LibraryBulkPick.Source).toEdit(),
        )
    }

    @Test
    fun `a new series type warns that the reading mode resets`() {
        val manga =
            form.copy(initialSeriesType = SeriesType.MANGA, seriesType = LibraryBulkPick.Value(SeriesType.MANGA))

        assertFalse(form.isReadingModeReset)
        assertFalse(manga.isReadingModeReset)
        assertTrue(manga.copy(seriesType = LibraryBulkPick.Value(SeriesType.COMIC)).isReadingModeReset)
        assertTrue(form.copy(seriesType = LibraryBulkPick.Source).isReadingModeReset)
    }

    @Test
    fun `typed tags split on commas, skip shown ones and a removed shared tag comes back`() {
        val added = form.withTagsAdded(" Drama, action ,, New ")

        assertEquals(listOf("Action", "Mine", "Drama", "New"), added.tags.map(LibraryBulkTag::name))
        assertEquals(listOf("Drama", "New"), added.addedTags)

        val removed = added.withoutTag("Mine").withoutTag("new")

        assertEquals(listOf("Mine"), removed.removedTags)
        assertEquals(listOf("Drama"), removed.addedTags)

        val back = removed.withTagsAdded("mine")

        assertEquals(LibraryBulkTag("Mine", isCustom = true), back.tags.last())
        assertEquals(emptyList<String>(), back.removedTags)
    }

    @Test
    fun `reset tags shows the source tags and drops every pending change`() {
        val reset = form.withTagsAdded("New").withoutTag("Action").withTagsReset()

        assertEquals(listOf(LibraryBulkTag("Action"), LibraryBulkTag("Drama")), reset.tags)
        assertEquals(WorkBulkEdit(areTagsReset = true), reset.toEdit())
        assertEquals(
            listOf("Drama"),
            reset
                .withoutTag("drama")
                .withTagsAdded("Drama")
                .tags
                .map { it.name }
                .drop(1),
        )
    }
}
