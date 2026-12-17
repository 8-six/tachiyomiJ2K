package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.LibraryActivity
import eu.kanade.tachiyomi.domain.library.LibraryContent
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibrarySource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class LibrarySearchSuggestionTest {
    private val manyTags = listOf("Drama", "Comedy", "Romance", "Action", "Mystery", "Horror", "Sports", "Music")

    private val entries =
        listOf(
            entry(
                title = "A title that is far too long to show whole in the hint",
                source = "MangaDex",
                tags = manyTags,
                lastRead = 2L,
            ),
            entry(title = "Frieren", source = "Comick", tags = listOf("Fantasy", "Drama"), lastRead = 1L),
            entry(title = "Unread", source = "Comick", tags = listOf("Never read"), lastRead = null, sourceId = 2L),
        )

    @Test
    fun `titles are cut at whole words`() {
        assertEquals("A title that is far too long", librarySearchSuggestion(entries.take(1), randomFor(kind = 3)))
        assertEquals(
            "Supercalifragilisticexpialido…",
            librarySearchSuggestion(
                listOf(entry(title = "Supercalifragilisticexpialidocious!", source = "", tags = emptyList())),
                randomFor(kind = 3),
            ),
        )
    }

    @Test
    fun `sources come from distinct library sources`() {
        repeat(SEEDS) { seed ->
            val random = randomFor(kind = 4, from = seed)

            assertTrue(librarySearchSuggestion(entries, random) in setOf("MangaDex", "Comick"))
        }
    }

    @Test
    fun `tags come from the works read last and pairs never repeat a tag`() {
        repeat(SEEDS) { seed ->
            listOf(0, 1, 2).forEach { kind ->
                val suggestion = librarySearchSuggestion(entries, randomFor(kind = kind, from = seed))
                val tags = suggestion.split(", ").map { tag -> tag.removePrefix("-") }

                assertFalse("Never read" in tags)
                assertTrue(tags.all { tag -> tag in manyTags + "Fantasy" }, suggestion)

                if (tags.size == 2) assertNotEquals(tags[0], tags[1])
                if (kind == 2 && tags.size == 2) assertTrue(suggestion.contains(", -"))
            }
        }
    }

    @Test
    fun `few tags give a single popular tag instead of a pair`() {
        val few = listOf(entry(title = "Frieren", source = "Comick", tags = manyTags.take(7), lastRead = 1L))

        repeat(SEEDS) { seed ->
            val suggestion = librarySearchSuggestion(few, randomFor(kind = 1, from = seed))

            assertTrue(suggestion in manyTags, suggestion)
        }
    }

    @Test
    fun `an empty library suggests nothing`() {
        (0 until 5).forEach { kind -> assertEquals("", librarySearchSuggestion(emptyList(), randomFor(kind))) }
    }

    @Test
    fun `the hint holds for the whole hour`() {
        val hour = 3_600_000L * 400_000

        assertEquals(
            searchSuggestionRandom(hour + 1).nextLong(),
            searchSuggestionRandom(hour + 3_599_999).nextLong(),
        )
    }

    @Test
    fun `a new hint is due two hours after the last one while hints are on`() {
        val store = FakePreferenceStore()
        val adapter =
            LibraryPreferencesAdapter(
                Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false)),
            )

        assertFalse(adapter.isSearchSuggestionDue(nowMillis = Long.MAX_VALUE / 2))

        store.put("show_library_search_suggestions", true)
        adapter.saveSearchSuggestion(suggestion = "Drama", nowMillis = 1_000L)

        assertEquals("Drama", adapter.read(MediaKind.MANGA).searchSuggestion)
        assertFalse(adapter.isSearchSuggestionDue(nowMillis = 1_000L + SEARCH_SUGGESTION_INTERVAL_MILLIS - 1))
        assertTrue(adapter.isSearchSuggestionDue(nowMillis = 1_000L + SEARCH_SUGGESTION_INTERVAL_MILLIS))
    }

    // A generator whose first pick is [kind], so each branch is tested on purpose.
    private fun randomFor(
        kind: Int,
        from: Int = 0,
    ): Random {
        val seed =
            generateSequence(from.toLong() * SEEDS) { it + 1 }.first { Random(it).nextInt(from = 0, until = 5) == kind }

        return Random(seed)
    }

    private fun entry(
        title: String,
        source: String,
        tags: List<String>,
        lastRead: Long? = null,
        sourceId: Long = if (source == "MangaDex") 1L else 2L,
    ): LibraryEntry =
        LibraryEntry(
            work =
                Work(
                    key = WorkKey(sourceId = sourceId, path = "/$title"),
                    title = title,
                    kind = MediaKind.MANGA,
                    isFavorite = true,
                ),
            chapters = emptyList(),
            details =
                LibraryDetails(
                    content = LibraryContent(tags = tags),
                    source = LibrarySource(name = source),
                    activity = LibraryActivity(lastReadAt = lastRead),
                ),
        )

    private companion object {
        const val SEEDS = 40
    }
}
