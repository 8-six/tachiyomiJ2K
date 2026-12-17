package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.BrowseSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GlobalSearchCoordinatorTest {
    private val meter = GatedSourceCatalog.Meter()

    @Test
    fun `at most five sources are asked at once and every source answers`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val catalogs =
                (1L..8L).map { id -> GatedSourceCatalog(sourceId = id, meter = meter).apply { this.gate = gate } }

            val results = collect(catalogs)

            advanceUntilIdle()
            assertEquals(GlobalSearchCoordinator.PARALLEL_SOURCES, meter.active)
            assertEquals(5, catalogs.count { catalog -> catalog.calls.isNotEmpty() })

            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals((1L..8L).toSet(), results.map { result -> result.sourceId }.toSet())
            assertEquals(5, meter.peak)
        }

    @Test
    fun `each source's answer arrives as soon as it is done`() =
        runTest {
            val slow = GatedSourceCatalog(sourceId = 1L, meter = meter).apply { gate = CompletableDeferred() }
            val fast = GatedSourceCatalog(sourceId = 2L, meter = meter)
            val results = collect(listOf(slow, fast))

            advanceUntilIdle()
            assertEquals(listOf(2L), results.map { result -> result.sourceId })

            slow.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(2L, 1L), results.map { result -> result.sourceId })
        }

    @Test
    fun `cancelling the collection cancels the sources still asked and never asks the rest`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val catalogs =
                (1L..8L).map { id -> GatedSourceCatalog(sourceId = id, meter = meter).apply { this.gate = gate } }

            val results = mutableListOf<GlobalSearchResult>()
            val job = launch { coordinator().search(targets(catalogs), REQUEST).collect { results += it } }

            advanceUntilIdle()
            job.cancel()
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(0, meter.active)
            assertTrue(results.isEmpty())
            assertEquals(5, catalogs.count { catalog -> catalog.calls.isNotEmpty() })
        }

    @Test
    fun `a source that throws reports its error and a retry asks it again`() =
        runTest {
            val catalog = GatedSourceCatalog(sourceId = 1L).apply { failures = 1 }
            val coordinator = coordinator()
            val target = targets(listOf(catalog)).single()

            assertEquals(GlobalSearchOutcome.Failed("HTTP 503"), coordinator.search(target, REQUEST).outcome)

            val retried = coordinator.search(target, REQUEST).outcome as GlobalSearchOutcome.Found

            assertEquals(3, retried.items.size)
            assertEquals(listOf("blue", "blue"), catalog.calls.map { call -> call.first })
        }

    @Test
    fun `only the first ten covers of a source are kept`() =
        runTest {
            val catalog = GatedSourceCatalog(sourceId = 1L).apply { results = 25 }

            val outcome = coordinator().search(targets(listOf(catalog)).single(), REQUEST).outcome

            assertEquals(GlobalSearchCoordinator.MAX_RESULTS, (outcome as GlobalSearchOutcome.Found).items.size)
        }

    @Test
    fun `a search by filters alone skips the sources the filters do not fit`() =
        runTest {
            val fits = GatedSourceCatalog(sourceId = 1L, filters = listOf(SourceFilter.CheckBox(name = "Completed")))
            val other = GatedSourceCatalog(sourceId = 2L, filters = listOf(SourceFilter.CheckBox(name = "Ongoing")))
            val request =
                GlobalSearchRequest(filters = listOf(SavedFilter.CheckBox(name = "Completed", isChecked = true)))
            val results = collect(listOf(fits, other), request).also { advanceUntilIdle() }.associateBy { it.sourceId }

            assertEquals(FilterApplyResult.ALL, results.getValue(1L).filterResult)
            assertEquals(
                SourceFilter.CheckBox(name = "Completed", isChecked = true),
                fits.calls
                    .single()
                    .second
                    .single(),
            )
            assertEquals(GlobalSearchOutcome.Skipped, results.getValue(2L).outcome)
            assertTrue(other.calls.isEmpty())
        }

    private fun TestScope.coordinator() = GlobalSearchCoordinator(StandardTestDispatcher(testScheduler))

    private fun TestScope.collect(
        catalogs: List<GatedSourceCatalog>,
        request: GlobalSearchRequest = REQUEST,
    ): List<GlobalSearchResult> {
        val results = mutableListOf<GlobalSearchResult>()

        // A foreground job: advanceUntilIdle skips background work, and the flow ends once every source answered.
        launch { coordinator().search(targets(catalogs), request).collect { results += it } }

        return results
    }

    private fun targets(catalogs: List<GatedSourceCatalog>): List<GlobalSearchTarget> =
        catalogs.mapIndexed { index, catalog ->
            GlobalSearchTarget(
                source = BrowseSource(id = index + 1L, name = catalog.name, language = "en"),
                catalog = catalog,
            )
        }

    private companion object {
        val REQUEST = GlobalSearchRequest(query = "blue")
    }
}
