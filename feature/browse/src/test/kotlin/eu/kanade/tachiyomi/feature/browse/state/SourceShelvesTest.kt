package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val SOURCE = FakeSourceCatalog.SOURCE_ID

@OptIn(ExperimentalCoroutinesApi::class)
class SourceShelvesTest {
    private var now = 0L

    @Test
    fun `a source shows its latest works, or its popular ones when it has no latest`() =
        runTest {
            val latest = FakeSourceCatalog()
            val popular = FakeSourceCatalog(hasLatest = false)

            shelves(latest).load(SOURCE)
            shelves(popular).load(SOURCE)

            assertEquals(listOf(CatalogSection.Latest), latest.calls.map { it.section })
            assertEquals(listOf(CatalogSection.Popular), popular.calls.map { it.section })
        }

    @Test
    fun `a long page is cut`() =
        runTest {
            val catalog = FakeSourceCatalog()
            val shelves = shelves(catalog)

            catalog.pages = { _, _ -> CatalogPage(items = (1..50).map { catalog.item("/$it") }, hasMore = true) }
            shelves.load(SOURCE)

            assertEquals(20, shelves.shelf()?.items?.size)
        }

    @Test
    fun `fresh covers are not asked for again until they are old or the user asks`() =
        runTest {
            val catalog = FakeSourceCatalog()
            val shelves = shelves(catalog)

            shelves.load(SOURCE)
            pass(29.minutes)
            shelves.load(SOURCE)
            assertEquals(1, catalog.calls.size)

            shelves.load(SOURCE, isForced = true)
            assertEquals(2, catalog.calls.size)

            pass(30.minutes)
            shelves.load(SOURCE)
            assertEquals(3, catalog.calls.size)
        }

    @Test
    fun `a source being asked is not asked twice`() =
        runTest {
            val catalog = FakeSourceCatalog().apply { blockedSection = CatalogSection.Latest }
            val shelves = shelves(catalog)

            launch { shelves.load(SOURCE) }
            launch { shelves.load(SOURCE, isForced = true) }
            advanceUntilIdle()
            assertTrue(shelves.shelf()?.isLoading == true)

            catalog.gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(1, catalog.calls.size)
            assertFalse(shelves.shelf()?.isLoading == true)
        }

    @Test
    fun `a failure says why and is asked again after a minute`() =
        runTest {
            val catalog = FakeSourceCatalog()
            val shelves = shelves(catalog)

            catalog.failures = 1
            catalog.failureIssue = CatalogWebIssue.CLOUDFLARE
            shelves.load(SOURCE)

            assertEquals("HTTP 503", shelves.shelf()?.failure?.message)
            assertEquals(CatalogWebIssue.CLOUDFLARE, shelves.shelf()?.failure?.webIssue)
            assertEquals(catalog.webUrl, shelves.shelf()?.webUrl)

            pass(59.seconds)
            shelves.load(SOURCE)
            assertNotNull(shelves.shelf()?.failure)

            pass(1.seconds)
            shelves.load(SOURCE)
            assertNull(shelves.shelf()?.failure)
            assertEquals(3, shelves.shelf()?.items?.size)
        }

    @Test
    fun `a failure keeps the covers of an earlier load`() =
        runTest {
            val catalog = FakeSourceCatalog()
            val shelves = shelves(catalog)

            shelves.load(SOURCE)
            catalog.failures = 1
            shelves.load(SOURCE, isForced = true)

            assertNotNull(shelves.shelf()?.failure)
            assertEquals(3, shelves.shelf()?.items?.size)
        }

    @Test
    fun `a source that is not found fails`() =
        runTest {
            val shelves = shelves(catalog = null)

            shelves.load(SOURCE)

            assertNotNull(shelves.shelf()?.failure)
        }

    @Test
    fun `leaving before the answer lets the next screen ask`() =
        runTest {
            val catalog = FakeSourceCatalog().apply { blockedSection = CatalogSection.Latest }
            val shelves = shelves(catalog)
            val left = launch { shelves.load(SOURCE) }

            advanceUntilIdle()
            left.cancel()
            advanceUntilIdle()
            assertNull(shelves.shelf())

            catalog.blockedSection = null
            shelves.load(SOURCE)
            assertEquals(3, shelves.shelf()?.items?.size)
        }

    private fun pass(time: Duration) {
        now += time.inWholeMilliseconds
    }

    private fun SourceShelves.shelf(): SourceShelf? = shelves.value[SOURCE]

    private fun TestScope.shelves(catalog: FakeSourceCatalog?): SourceShelves =
        SourceShelves(
            catalogs = { catalog },
            clock = { now },
            dispatcher = StandardTestDispatcher(testScheduler),
        )
}
