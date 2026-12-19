package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SourceSearchHistoryTest {
    private val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
    private var now = 0L
    private val history = SourceSearchHistory(preferences = preferences, clock = BrowseClock { ++now })

    @Test
    fun `the last 20 searches are kept, newest first, and a repeat moves up`() =
        runTest {
            repeat(times = 25) { index -> history.record(query = "q$index", filters = emptyList(), sourceId = SOURCE) }
            history.record(query = "Q10", filters = emptyList(), sourceId = SOURCE)

            val recent =
                history
                    .lists(SOURCE)
                    .first()
                    .recent
                    .map { entry -> entry.query }

            assertEquals(20, recent.size)
            assertEquals(listOf("Q10", "q24", "q23"), recent.take(3))
            assertEquals(1, recent.count { query -> query.equals("q10", ignoreCase = true) })
        }

    @Test
    fun `a search with filters shows only on its own source and the setting turns the history off`() =
        runTest {
            history.record(query = "", filters = listOf(SavedFilter.CheckBox("Completed", true)), sourceId = SOURCE)
            history.record(query = "blue", filters = emptyList(), sourceId = SOURCE)

            assertEquals(
                listOf("blue"),
                history
                    .lists(OTHER)
                    .first()
                    .recent
                    .map { entry -> entry.query },
            )

            preferences.showBrowseSearchHistory().set(false)
            history.record(query = "red", filters = emptyList(), sourceId = SOURCE)

            assertTrue(
                history
                    .lists(SOURCE)
                    .first()
                    .recent
                    .isEmpty(),
            )
        }

    @Test
    fun `global search lists every recent search, filters included, and records one with no source`() =
        runTest {
            history.record(query = "", filters = listOf(SavedFilter.CheckBox("Completed", true)), sourceId = SOURCE)
            history.record(query = "blue", filters = emptyList(), sourceId = null)

            val recent = history.lists(sourceId = null).first().recent

            assertEquals(listOf("blue", ""), recent.map { entry -> entry.query })
            assertEquals(listOf(null, SOURCE), recent.map { entry -> entry.sourceId })
        }

    @Test
    fun `a saved search shows on other sources only when asked to and replaces one of the same name`() =
        runTest {
            val draft = SearchHistoryEntry(id = 0L, query = "blue", sourceId = SOURCE)

            history.save(draft = draft, name = "Mine", isOnAllSources = false)
            history.save(draft = draft.copy(query = "red"), name = "Mine", isOnAllSources = false)
            history.save(draft = draft, name = "Shared", isOnAllSources = true)

            assertEquals(
                listOf("Shared", "Mine"),
                history
                    .lists(SOURCE)
                    .first()
                    .saved
                    .map { entry -> entry.name },
            )
            assertEquals(
                "red",
                history
                    .lists(SOURCE)
                    .first()
                    .saved
                    .last()
                    .query,
            )
            assertEquals(
                listOf("Shared"),
                history
                    .lists(OTHER)
                    .first()
                    .saved
                    .map { entry -> entry.name },
            )
        }

    @Test
    fun `J2K's stored searches are read and a broken list reads as empty`() =
        runTest {
            preferences.savedSearches().set(J2K_SAVED)
            preferences.browseSearchHistory().set("not json")

            val lists = history.lists(SOURCE).first()

            assertEquals(
                SearchHistoryEntry(
                    id = 5L,
                    query = "blue",
                    filters = listOf(SavedFilter.Sort(name = "Sort", value = "Latest", isAscending = false)),
                    sourceId = SOURCE,
                    name = "Mine",
                ),
                lists.saved.single(),
            )
            assertTrue(lists.recent.isEmpty())
        }

    private companion object {
        const val SOURCE = 7L
        const val OTHER = 8L
        const val J2K_SAVED =
            """[{"id":5,"query":"blue",""" +
                """"filters":[{"type":"sort","name":"Sort","value":"Latest","ascending":false}],""" +
                """"sourceId":7,"name":"Mine","showOnAllSources":false}]"""
    }
}
