package eu.kanade.tachiyomi.domain.browse

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BrowseSourcePreferencesTest {
    @Test
    fun `toggle pinned adds then removes the id`() {
        val pinned = BrowseSourcePreferences.togglePinned(pinnedIds = setOf("1"), sourceId = 2L)

        assertEquals(setOf("1", "2"), pinned)
        assertEquals(setOf("1"), BrowseSourcePreferences.togglePinned(pinnedIds = pinned, sourceId = 2L))
    }

    @Test
    fun `hide and unhide change only the given id`() {
        val hidden = BrowseSourcePreferences.hide(hiddenIds = setOf("1"), sourceId = 2L)

        assertEquals(setOf("1", "2"), hidden)
        assertEquals(hidden, BrowseSourcePreferences.hide(hiddenIds = hidden, sourceId = 2L))
        assertEquals(setOf("1"), BrowseSourcePreferences.unhide(hiddenIds = hidden, sourceId = 2L))
        assertEquals(setOf("1"), BrowseSourcePreferences.unhide(hiddenIds = setOf("1"), sourceId = 3L))
    }

    @Test
    fun `opening a source records it as last and keeps the two newest entries`() {
        val update =
            record(lastUsedSources = setOf("1:100", "2:200"), sourceId = 3L)

        assertEquals(LastUsedUpdate(lastSourceId = 3L, lastUsedSources = setOf("3:$NOW", "2:200")), update)
    }

    @Test
    fun `reopening a source replaces its entry`() {
        val update = record(lastUsedSources = setOf("1:100", "2:200"), sourceId = 1L)

        assertEquals(setOf("1:$NOW", "2:200"), update?.lastUsedSources)
    }

    @Test
    fun `an id that only starts like another is kept apart`() {
        val update = record(lastUsedSources = setOf("12:100"), sourceId = 1L)

        assertEquals(setOf("1:$NOW", "12:100"), update?.lastUsedSources)
    }

    @Test
    fun `the first entry is recorded alone`() {
        assertEquals(setOf("1:$NOW"), record(lastUsedSources = emptySet(), sourceId = 1L)?.lastUsedSources)
    }

    @Test
    fun `malformed entries are dropped instead of failing`() {
        val update = record(lastUsedSources = setOf("1:abc", "2", "3:4:5", "4:300"), sourceId = 9L)

        assertEquals(setOf("9:$NOW", "4:300"), update?.lastUsedSources)
    }

    @Test
    fun `local updates the last source but not the last used list`() {
        val update = record(lastUsedSources = setOf("1:100"), sourceId = 0L, isLocal = true)

        assertEquals(LastUsedUpdate(lastSourceId = 0L, lastUsedSources = setOf("1:100")), update)
    }

    @Test
    fun `incognito records nothing`() {
        assertNull(record(lastUsedSources = setOf("1:100"), sourceId = 2L, isIncognito = true))
        assertNull(record(lastUsedSources = emptySet(), sourceId = 0L, isLocal = true, isIncognito = true))
    }

    private fun record(
        lastUsedSources: Set<String>,
        sourceId: Long,
        isLocal: Boolean = false,
        isIncognito: Boolean = false,
    ): LastUsedUpdate? =
        BrowseSourcePreferences.recordLastUsed(
            lastUsedSources = lastUsedSources,
            sourceId = sourceId,
            nowMillis = NOW,
            isLocal = isLocal,
            isIncognito = isIncognito,
        )

    private companion object {
        const val NOW = 1_000L
    }
}
