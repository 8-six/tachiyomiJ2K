package eu.kanade.tachiyomi.feature.migration.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationOptionsTest {
    private val rows =
        listOf(
            MigrationSourceRow(id = 1L, name = "Zeta", language = "en"),
            MigrationSourceRow(id = 2L, name = "Alpha", language = "pt"),
            MigrationSourceRow(id = 3L, name = "Beta", language = "en"),
            MigrationSourceRow(id = 4L, name = "Gamma", language = "ar"),
        )
    private val browse =
        MigrationBrowseChoices(
            enabledLanguages = setOf("en", "pt"),
            hiddenIds = setOf(1L),
            pinnedIds = setOf(1L, 2L),
        )

    @Test
    fun `without a saved pick the enabled sources of the enabled languages are searched`() {
        val options = options()

        assertEquals(listOf(3L, 1L, 2L), options.sources.map { row -> row.id })
        assertEquals(listOf(3L, 2L), options.search().sourceIds)
    }

    @Test
    fun `a saved pick keeps its order and drops sources that are not installed`() {
        val options = options(sourceIds = listOf(2L, 99L, 1L))

        assertEquals(listOf(2L, 1L), options.search().sourceIds)
        assertEquals(listOf(2L, 1L, 3L), options.orderedSources.map { row -> row.id })
    }

    @Test
    fun `a saved pick without any installed source falls back to the enabled ones`() {
        val options = options(sourceIds = listOf(98L, 99L))

        assertNull(options.values.sourceIds)
        assertEquals(listOf(3L, 2L), options.search().sourceIds)
    }

    @Test
    fun `sources of other languages are listed when no enabled language has one`() {
        val options =
            migrationOptions(
                values = MigrationSettingsValues(),
                sources = rows,
                browse = MigrationBrowseChoices(enabledLanguages = setOf("ja")),
            )

        assertEquals(4, options.sources.size)
    }

    @Test
    fun `the menu picks none, all, the enabled and the pinned sources`() {
        val options = options()

        val picked =
            MigrationSourceMatch.entries.associateWith { match ->
                options.reduce(MigrationOptionsEvent.SourcesMatched(match)).pickedIds
            }

        assertEquals(emptyList<Long>(), picked[MigrationSourceMatch.NONE])
        assertEquals(setOf(1L, 2L, 3L), picked[MigrationSourceMatch.ALL]?.toSet())
        assertEquals(listOf(3L, 2L), picked[MigrationSourceMatch.ENABLED])
        assertEquals(listOf(1L, 2L), picked[MigrationSourceMatch.PINNED])
    }

    @Test
    fun `start needs a picked source`() {
        val none = options().reduce(MigrationOptionsEvent.SourcesMatched(MigrationSourceMatch.NONE))
        val one = none.reduce(MigrationOptionsEvent.SourceToggled(2L))

        assertFalse(none.isStartAvailable)
        assertTrue(one.isStartAvailable)
        assertEquals(listOf(2L), one.pickedIds)
        assertTrue(MigrationOptions().isStartAvailable)
    }

    @Test
    fun `most chapters and the extra parameter reach the search`() {
        val search =
            options()
                .reduce(MigrationOptionsEvent.MostChaptersSelected(isMostChapters = true))
                .reduce(MigrationOptionsEvent.ExtraSearchChanged("language:english"))
                .search()

        assertTrue(search.isMostChapters)
        assertEquals("language:english", search.extraSearchParams)
        assertNull(options().reduce(MigrationOptionsEvent.ExtraSearchChanged("  ")).search().extraSearchParams)
    }

    private fun options(sourceIds: List<Long>? = null): MigrationOptions =
        migrationOptions(values = MigrationSettingsValues(sourceIds = sourceIds), sources = rows, browse = browse)
}
