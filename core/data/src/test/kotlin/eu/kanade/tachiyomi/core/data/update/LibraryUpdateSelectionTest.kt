package eu.kanade.tachiyomi.core.data.update

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryUpdateSelectionTest {
    private val noSkips =
        LibraryUpdateSettings(
            isSkippingCompleted = false,
            isSkippingWithUnread = false,
            isSkippingNotStarted = false,
        )

    @Test
    fun `reader maps custom title, counts, strategy and the default category`() {
        withLibrary { library ->
            val reading = library.category("Reading")
            val novels = library.category("Novels", MediaKind.NOVEL)
            val manga =
                library.work(
                    UpdateWorkSeed(
                        path = "/manga",
                        customTitle = "Custom",
                        readChapters = 2,
                        unreadChapters = 3,
                        categoryIds = listOf(reading),
                        strategy = UpdateStrategy.ONLY_FETCH_ONCE,
                    ),
                )
            // A category of the other kind does not apply, as in the library list.
            val novel =
                library.work(UpdateWorkSeed(path = "/novel", kind = MediaKind.NOVEL, categoryIds = listOf(reading)))

            library.work(UpdateWorkSeed(path = "/browsed", isFavorite = false, categoryIds = listOf(novels)))

            val candidates = library.reader.candidates().associateBy { candidate -> candidate.work.key }

            assertEquals(setOf(manga, novel), candidates.keys)
            assertEquals("Custom", candidates.getValue(manga).work.title)
            assertEquals(setOf(reading), candidates.getValue(manga).categoryIds)
            assertEquals(2L, candidates.getValue(manga).readCount)
            assertEquals(3L, candidates.getValue(manga).unreadCount)
            assertEquals(UpdateStrategy.ONLY_FETCH_ONCE, candidates.getValue(manga).updateStrategy)
            assertEquals(setOf(0L), candidates.getValue(novel).categoryIds)
        }
    }

    @Test
    fun `included categories limit the run and excluded ones win`() {
        withLibrary { library ->
            val reading = library.category("Reading")
            val paused = library.category("Paused")
            val both = library.work(UpdateWorkSeed(path = "/both", categoryIds = listOf(reading, paused)))
            val onlyReading = library.work(UpdateWorkSeed(path = "/reading", categoryIds = listOf(reading)))
            val uncategorized = library.work(UpdateWorkSeed(path = "/none"))

            assertEquals(
                listOf(both, uncategorized, onlyReading),
                library.select(settings = noSkips),
            )
            assertEquals(
                listOf(onlyReading),
                library
                    .select(
                        settings =
                            noSkips
                                .copy(includedCategories = setOf(reading), excludedCategories = setOf(paused)),
                    ),
            )
            assertEquals(
                listOf(uncategorized, onlyReading),
                library.select(settings = noSkips.copy(excludedCategories = setOf(paused))),
            )
            assertEquals(listOf(uncategorized), library.select(settings = noSkips.copy(includedCategories = setOf(0L))))
        }
    }

    @Test
    fun `a category run ignores the exclusions but keeps the restrictions`() {
        withLibrary { library ->
            val reading = library.category("Reading")
            val paused = library.category("Paused")
            val caughtUp = library.work(UpdateWorkSeed(path = "/a", categoryIds = listOf(reading, paused)))

            library.work(UpdateWorkSeed(path = "/b", unreadChapters = 1, categoryIds = listOf(reading)))
            library.work(UpdateWorkSeed(path = "/c"))

            val plan =
                library.plan(
                    request = LibraryUpdateRequest(categoryIds = setOf(reading)),
                    settings = LibraryUpdateSettings(excludedCategories = setOf(paused)),
                )

            assertEquals(listOf(caughtUp), plan.works.map { work -> work.key })
            assertEquals(1, plan.skipped)
        }
    }

    @Test
    fun `each restriction and the fetch once strategy skip works`() {
        withLibrary { library ->
            val kept = library.work(UpdateWorkSeed(path = "/kept"))
            val completed = library.work(UpdateWorkSeed(path = "/completed", status = 2L))
            val unread = library.work(UpdateWorkSeed(path = "/unread", unreadChapters = 1))
            val notStarted = library.work(UpdateWorkSeed(path = "/not-started", readChapters = 0, unreadChapters = 2))
            val empty = library.work(UpdateWorkSeed(path = "/empty", readChapters = 0))
            val once = library.work(UpdateWorkSeed(path = "/once", strategy = UpdateStrategy.ONLY_FETCH_ONCE))

            val all = library.plan(settings = LibraryUpdateSettings())

            // A work with no chapters at all is not "not started", as in J2K.
            assertEquals(listOf(empty, kept), all.works.map { work -> work.key })
            assertEquals(4, all.skipped)
            assertEquals(4, all.skippedWorks.size)
            assertEquals(
                listOf(completed, empty, kept, notStarted, unread),
                library.select(settings = noSkips),
            )
            assertEquals(
                listOf(empty, kept, notStarted, unread),
                library.select(settings = noSkips.copy(isSkippingCompleted = true)),
            )
            assertEquals(
                listOf(completed, empty, kept),
                library.select(settings = noSkips.copy(isSkippingWithUnread = true)),
            )
            assertEquals(
                listOf(completed, empty, kept, unread),
                library.select(settings = noSkips.copy(isSkippingNotStarted = true)),
            )
            assertEquals(false, once in library.select(settings = noSkips))
        }
    }

    @Test
    fun `picked works bypass every filter and details runs skip nothing`() {
        withLibrary { library ->
            val paused = library.category("Paused")
            val completed = library.work(UpdateWorkSeed(path = "/completed", status = 2L, categoryIds = listOf(paused)))
            val once = library.work(UpdateWorkSeed(path = "/once", strategy = UpdateStrategy.ONLY_FETCH_ONCE))

            library.work(UpdateWorkSeed(path = "/other"))

            val settings = LibraryUpdateSettings(excludedCategories = setOf(paused))
            val picked = library.plan(LibraryUpdateRequest(keys = setOf(completed, once)), settings)
            val details = library.plan(LibraryUpdateRequest(target = LibraryUpdateTarget.DETAILS), settings)

            assertEquals(listOf(completed, once), picked.works.map { work -> work.key })
            assertEquals(0, picked.skipped)
            assertEquals(listOf("once", "other"), details.works.map { work -> work.title })
            assertEquals(0, details.skipped)
        }
    }

    @Test
    fun `a library-wide run takes only the categories whose schedule is due and stamps them`() {
        withLibrary { library ->
            val hourMs = 60L * 60L * 1000L
            val now = 100L * hourMs
            val daily = library.category("Daily")
            val weekly = library.category("Weekly")
            val dueWork = library.work(UpdateWorkSeed(path = "/daily", categoryIds = listOf(daily)))
            val uncategorized = library.work(UpdateWorkSeed(path = "/none"))

            library.work(UpdateWorkSeed(path = "/weekly", categoryIds = listOf(weekly)))
            library.schedule(id = daily, hours = 24L, lastRun = now - 25L * hourMs)
            library.schedule(id = weekly, hours = 168L, lastRun = now - 2L * hourMs)

            val due = library.reader.dueCandidates(library.reader.candidates(), now).map { it.work.key }

            assertEquals(setOf(dueWork, uncategorized), due.toSet())
            assertEquals(now, library.lastRun(daily))
            assertEquals(now - 2L * hourMs, library.lastRun(weekly))
        }
    }

    @Test
    fun `a category stamped in the future, from a clock that was wrong, is due`() {
        withLibrary { library ->
            val hourMs = 60L * 60L * 1000L
            val now = 100L * hourMs
            val daily = library.category("Daily")
            val work = library.work(UpdateWorkSeed(path = "/daily", categoryIds = listOf(daily)))

            library.schedule(id = daily, hours = 24L, lastRun = now + 500L * hourMs)

            assertEquals(
                listOf(work),
                library.reader.dueCandidates(library.reader.candidates(), now).map { it.work.key },
            )
            assertEquals(now, library.lastRun(daily))
        }
    }

    @Test
    fun `works sort by the title the library shows`() {
        withLibrary { library ->
            val zeta = library.work(UpdateWorkSeed(path = "/1", title = "Zeta"))
            val alpha = library.work(UpdateWorkSeed(path = "/2", title = "zz", customTitle = "alpha"))
            val beta = library.work(UpdateWorkSeed(path = "/3", title = "Beta"))

            assertEquals(listOf(alpha, beta, zeta), library.select(settings = noSkips))
        }
    }

    private fun UpdateLibrary.plan(
        request: LibraryUpdateRequest = LibraryUpdateRequest(),
        settings: LibraryUpdateSettings,
    ): LibraryUpdatePlan = LibraryUpdateSelector.select(reader.candidates(), request, settings)

    private fun UpdateLibrary.select(settings: LibraryUpdateSettings): List<WorkKey> =
        plan(settings = settings).works.map { work -> work.key }

    private fun withLibrary(block: (UpdateLibrary) -> Unit) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            block(UpdateLibrary(driver))
        }
    }
}
