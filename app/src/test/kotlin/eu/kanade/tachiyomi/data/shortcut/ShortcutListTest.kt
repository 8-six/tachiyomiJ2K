package eu.kanade.tachiyomi.data.shortcut

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainRequest
import eu.kanade.tachiyomi.ui.main.requestFor
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.SourceRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ShortcutListTest {
    private val bothShown = ShortcutOptions(isSeriesShown = true, isSourcesShown = true)

    private fun work(
        path: String,
        usedAt: Long,
    ) = ShortcutTarget.Work(key = WorkKey(sourceId = 1L, path = path), title = path, usedAt = usedAt)

    private fun source(
        id: Long,
        usedAt: Long,
    ) = ShortcutTarget.Source(sourceId = id, name = "Source $id", usedAt = usedAt)

    @Test
    fun `works and sources mix newest first and stop at the launcher limit`() {
        val targets =
            shortcutTargets(
                options = bothShown,
                works = listOf(work("a", usedAt = 10), work("b", usedAt = 30)),
                sources = listOf(source(5, usedAt = 20), source(6, usedAt = 5)),
                maxCount = 3,
            )

        assertEquals(listOf(work("b", usedAt = 30), source(5, usedAt = 20), work("a", usedAt = 10)), targets)
    }

    @Test
    fun `a work read twice appears once at its latest read`() {
        val targets =
            shortcutTargets(
                options = bothShown,
                works = listOf(work("a", usedAt = 10), work("a", usedAt = 40)),
                sources = emptyList(),
                maxCount = 4,
            )

        assertEquals(listOf(work("a", usedAt = 40)), targets)
    }

    @Test
    fun `each kind follows its setting`() {
        val works = listOf(work("a", usedAt = 10))
        val sources = listOf(source(5, usedAt = 20))

        val noSeries = bothShown.copy(isSeriesShown = false)
        val noSources = bothShown.copy(isSourcesShown = false)
        val none = ShortcutOptions(isSeriesShown = false, isSourcesShown = false)

        assertEquals(sources, shortcutTargets(options = noSeries, works = works, sources = sources, maxCount = 4))
        assertEquals(works, shortcutTargets(options = noSources, works = works, sources = sources, maxCount = 4))
        assertEquals(
            emptyList<ShortcutTarget>(),
            shortcutTargets(options = none, works = works, sources = sources, maxCount = 4),
        )
    }

    @Test
    fun `j2k last used sources parse and skip malformed values`() {
        assertEquals(
            listOf(5L to 100L),
            parseLastUsedSources(setOf("5:100", "x:1", "7", "8:y")),
        )
    }

    @Test
    fun `each shortcut opens its own screen`() {
        assertEquals(
            MainRequest(MainDestination.LIBRARY, listOf(EntryRoute(sourceId = 1L, path = "a"))),
            requestFor(work("a", usedAt = 1).deepLink()),
        )
        assertEquals(
            MainRequest(MainDestination.BROWSE, listOf(SourceRoute(sourceId = 5L, name = "Source 5"))),
            requestFor(source(5, usedAt = 1).deepLink()),
        )
    }
}
