package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import kotlinx.coroutines.CompletableDeferred

/** A source for global search: it answers [results] covers, or waits for [gate] while one is set. */
internal class GatedSourceCatalog(
    private val sourceId: Long,
    private val meter: Meter = Meter(),
    private val filters: List<SourceFilter> = emptyList(),
) : SourceCatalog {
    override val name: String = "Source $sourceId"
    override val kind: MediaKind = MediaKind.MANGA
    override val hasLatest: Boolean = false
    override val isLocal: Boolean = false
    override val isConfigurable: Boolean = false

    override var webUrl: String? = null

    /** What the app's adapter would classify the failures as. */
    var failureIssue: CatalogWebIssue? = null

    var gate: CompletableDeferred<Unit>? = null
    var results: Int = 3

    /** The next searches that throw, as a broken extension or a lost connection would. */
    var failures: Int = 0

    /** Every search asked, with its query and filters. */
    val calls = mutableListOf<Pair<String, List<SourceFilter>>>()

    override fun webIssue(error: Throwable): CatalogWebIssue? = failureIssue

    override suspend fun defaultFilters(): List<SourceFilter> = filters

    override suspend fun page(
        section: CatalogSection,
        page: Int,
        filters: List<SourceFilter>,
    ): CatalogPage {
        calls += (section as CatalogSection.Search).query to filters
        meter.active++
        meter.peak = maxOf(a = meter.peak, b = meter.active)

        try {
            gate?.await()

            if (failures > 0) {
                failures--
                error("HTTP 503")
            }

            return CatalogPage(items = (1..results).map { index -> item("/${section.query}-$index") }, hasMore = true)
        } finally {
            meter.active--
        }
    }

    fun item(path: String): CatalogItem =
        CatalogItem(key = WorkKey(sourceId = sourceId, path = path), title = path.removePrefix("/"), kind = kind)

    /** How many searches run at once, shared by the sources of one test. */
    class Meter {
        var active: Int = 0
        var peak: Int = 0
    }
}
